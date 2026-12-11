const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";
const ADMIN_UID = "admin_owner";
const ADMIN_EMAIL = "fa5703563@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

function validUserPayload(uid, extra = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    displayName: "Explorer Alice",
    email: "alice@example.com",
    avatarId: "explorer_1",
    coins: 100,
    promoPoints: 0,
    unlockedLevelIds: ["1_1"],
    completedLevelIds: [],
    totalStars: 0,
    totalCoinsEarned: 100,
    totalAdsWatched: 0,
    dailyStreak: 0,
    lastDailyClaimDay: "",
    referralCode: "TQALICE1",
    referredByCode: "",
    referralRewardClaimed: false,
    referralCount: 0,
    accountStatus: "active",
    soundEnabled: true,
    musicEnabled: true,
    createdAt: now,
    updatedAt: now,
    ...extra,
  };
}

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("config").doc("gameSettings").get());
  await assertFails(unauthDb.collection("levelCompletions").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID)));
});

test("User profile creation, partial update, anti-cheat bounds, and cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();

  // Valid create
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID)));

  // Reject hacked starting coins or promo points
  await assertFails(bobDb.collection("users").doc(BOB_UID).set(validUserPayload(BOB_UID, { coins: 99999 })));
  await assertFails(bobDb.collection("users").doc(BOB_UID).set(validUserPayload(BOB_UID, { promoPoints: 500 })));

  // Cross-user read/write blocked
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ displayName: "Hacked" }));
  await assertFails(bobDb.collection("users").get()); // list blocked for non-admin

  // Valid partial update (level reward <= +1500 coins)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      coins: 220,
      totalCoinsEarned: 220,
      completedLevelIds: ["1_1"],
      unlockedLevelIds: ["1_1", "1_2"],
      totalStars: 3,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject coin cheat (> +1500 jump), promoPoints escalation, or ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      coins: 50000,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      promoPoints: 100,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Transactions subcollection is owner-readable, append-only for coins, and immutable", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const txRef = aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_1");

  await assertSucceeds(
    txRef.set({
      userId: ALICE_UID,
      title: "Level 1-1 Reward",
      category: "level_reward",
      currency: "COINS",
      amount: 120,
      status: "verified",
      adVerified: false,
      createdAt: new Date(Date.now() - 1000),
    })
  );

  // List own subcollection works
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("transactions").get());
  // Cannot self-grant PROMO currency
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_promo").set({
      userId: ALICE_UID,
      title: "Fake Promo",
      category: "admin_adjustment",
      currency: "PROMO",
      amount: 100,
      status: "verified",
      adVerified: false,
      createdAt: new Date(Date.now() - 1000),
    })
  );
  // Cannot update or delete existing transaction
  await assertFails(txRef.update({ amount: 1500 }));
  await assertFails(txRef.delete());
  // Cross-user denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("transactions").get());
});

test("Level completions enforce filtered queries and ownership", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("levelCompletions").doc("comp_1").set({
      userId: ALICE_UID,
      worldId: 1,
      levelNumber: 1,
      stars: 3,
      coinsEarned: 120,
      multiplierApplied: 1,
      adVerified: false,
      durationSeconds: 45,
      createdAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(aliceDb.collection("levelCompletions").where("userId", "==", ALICE_UID).get());
  await assertFails(aliceDb.collection("levelCompletions").get()); // unfiltered denied
  await assertFails(bobDb.collection("levelCompletions").where("userId", "==", ALICE_UID).get());
});

test("Referral anti-abuse prevents self-referral and duplicate claims", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("referralCodes").doc("TQALICE1").set({
      code: "TQALICE1",
      ownerUid: ALICE_UID,
      ownerName: "Alice",
      createdAt: now,
    })
  );

  // Self-referral fails
  await assertFails(
    aliceDb.collection("referrals").doc(ALICE_UID).set({
      referredUid: ALICE_UID,
      referredName: "Alice",
      referrerUid: ALICE_UID,
      referrerCode: "TQALICE1",
      status: "pending",
      rewardCoins: 250,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob claims Alice's code validly
  await assertSucceeds(
    bobDb.collection("referrals").doc(BOB_UID).set({
      referredUid: BOB_UID,
      referredName: "Bob",
      referrerUid: ALICE_UID,
      referrerCode: "TQALICE1",
      status: "pending",
      rewardCoins: 250,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice cannot jump directly to rewarded before Bob qualifies
  await assertFails(
    aliceDb.collection("referrals").doc(BOB_UID).update({
      status: "rewarded",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob qualifies after completing Level 1-1
  await assertSucceeds(
    bobDb.collection("referrals").doc(BOB_UID).update({
      status: "qualified",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Alice claims qualified referral
  await assertSucceeds(
    aliceDb.collection("referrals").doc(BOB_UID).update({
      status: "rewarded",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Alice can query her referrals
  await assertSucceeds(aliceDb.collection("referrals").where("referrerUid", "==", ALICE_UID).get());
});

test("Admin security: spoofed unverified email rejected, verified admin succeeds", async () => {
  const spoofedAdmin = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: false }).firestore();
  const realAdmin = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const now = new Date(Date.now() - 1000);

  const settingsPayload = {
    rewardedAdUnitId: "ca-app-pub-3940256099942544/5224354917",
    adsEnabled: true,
    adGateAfterLevel: 3,
    fallbackUnlockCostCoins: 200,
    watchAdBonusCoins: 75,
    dailyBaseCoins: 100,
    referralBonusCoins: 250,
    surveyPartnerEnabled: false,
    surveyPartnerName: "Not Configured",
    doubleMultiplierEnabled: true,
    tripleMultiplierEnabled: true,
    updatedAt: now,
  };

  // Non-admin & unverified-email admin cannot write config
  await assertFails(aliceDb.collection("config").doc("gameSettings").set(settingsPayload));
  await assertFails(spoofedAdmin.collection("config").doc("gameSettings").set(settingsPayload));

  // Verified admin succeeds
  await assertSucceeds(realAdmin.collection("config").doc("gameSettings").set(settingsPayload));
  // Regular user can read settings
  await assertSucceeds(aliceDb.collection("config").doc("gameSettings").get());
});
