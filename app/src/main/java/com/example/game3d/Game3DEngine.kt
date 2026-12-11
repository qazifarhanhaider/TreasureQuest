package com.example.game3d

import com.example.model.LevelCatalog
import com.example.model.LevelSpec
import com.example.model.WorldTheme
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class Platform3D(
    val x: Float,
    val y: Float,
    val z: Float,
    val width: Float,
    val height: Float,
    val depth: Float,
    val isMoving: Boolean = false,
    val baseX: Float = x,
    val moveRangeX: Float = 0f,
    val moveSpeed: Float = 0f,
    var curX: Float = x
)

data class Coin3D(
    val x: Float,
    val y: Float,
    val z: Float,
    val value: Int = 5,
    var collected: Boolean = false,
    var collectAnim: Float = 0f
)

data class Chest3D(
    val x: Float,
    val y: Float,
    val z: Float,
    val bonusCoins: Int = 35,
    var opened: Boolean = false,
    var lidAngle: Float = 0f
)

data class Obstacle3D(
    val baseX: Float,
    val y: Float,
    val z: Float,
    val radius: Float,
    val height: Float,
    val rangeX: Float,
    val speed: Float,
    val phase: Float,
    var x: Float = baseX
)

data class SceneryProp3D(
    val x: Float,
    val y: Float,
    val z: Float,
    val scale: Float,
    val kind: Int // 0=tree/palm, 1=pillar/crystal, 2=pine/pyramid
)

data class Particle3D(
    var x: Float,
    var y: Float,
    var z: Float,
    var vx: Float,
    var vy: Float,
    var vz: Float,
    var life: Float,
    var r: Float,
    var g: Float,
    var b: Float
)

data class GameHudSnapshot(
    val coinsCollected: Int = 0,
    val totalCoinsInLevel: Int = 0,
    val chestsOpened: Int = 0,
    val totalChestsInLevel: Int = 0,
    val health: Int = 3,
    val elapsedSeconds: Int = 0,
    val progressFraction: Float = 0f,
    val isVictory: Boolean = false,
    val isDefeat: Boolean = false
)

class Game3DEngine(
    private val onCoinSound: () -> Unit = {},
    private val onJumpSound: () -> Unit = {},
    private val onChestSound: () -> Unit = {},
    private val onHitSound: () -> Unit = {},
    private val onWinSound: () -> Unit = {},
    private val onHudUpdate: (GameHudSnapshot) -> Unit = {}
) {
    @Volatile
    var isIntroMode: Boolean = true

    @Volatile
    var isPaused: Boolean = false

    @Volatile
    var cameraYawOffset: Float = 0f

    var currentLevel: LevelSpec = LevelCatalog.allLevels.first()
        private set

    // Input state (written from UI thread, read on GL thread)
    @Volatile var inputX: Float = 0f
    @Volatile var inputZ: Float = 0f
    @Volatile private var jumpQueued: Boolean = false

    // Player physics state
    var playerX = 0f
    var playerY = 1.2f
    var playerZ = 0f
    var playerVx = 0f
    var playerVy = 0f
    var playerVz = 0f
    var playerYaw = 0f
    var isGrounded = false
    var jumpsRemaining = 2
    var runCycle = 0f
    var hurtCooldown = 0f
    var health = 3
    var winAnimTime = 0f
    var worldTime = 0f

    // Level entities
    val platforms = mutableListOf<Platform3D>()
    val coins = mutableListOf<Coin3D>()
    val chests = mutableListOf<Chest3D>()
    val obstacles = mutableListOf<Obstacle3D>()
    val scenery = mutableListOf<SceneryProp3D>()
    val particles = mutableListOf<Particle3D>()

    var finishX = 0f
    var finishY = 0f
    var finishZ = -60f

    private var elapsedTime = 0f
    private var coinsCollectedCount = 0
    private var chestsOpenedCount = 0
    private var coinValueSum = 0
    private var victoryReached = false
    private var defeatReached = false
    private var hudTimer = 0f

    fun loadLevel(levelSpec: LevelSpec) {
        isIntroMode = false
        isPaused = false
        currentLevel = levelSpec
        platforms.clear()
        coins.clear()
        chests.clear()
        obstacles.clear()
        scenery.clear()
        particles.clear()

        playerX = 0f
        playerY = 1.5f
        playerZ = 0f
        playerVx = 0f
        playerVy = 0f
        playerVz = 0f
        playerYaw = 0f
        isGrounded = false
        jumpsRemaining = 2
        hurtCooldown = 0f
        health = 3
        elapsedTime = 0f
        coinsCollectedCount = 0
        chestsOpenedCount = 0
        coinValueSum = 0
        victoryReached = false
        defeatReached = false
        winAnimTime = 0f
        cameraYawOffset = 0f

        buildProceduralLevel(levelSpec)
        emitHud(force = true)
    }

    fun queueJump() {
        jumpQueued = true
    }

    fun rotateCamera(deltaYaw: Float) {
        cameraYawOffset = (cameraYawOffset + deltaYaw).coerceIn(-0.85f, 0.85f)
    }

    private fun buildProceduralLevel(spec: LevelSpec) {
        val segmentCount = (5 + spec.levelNumber).coerceIn(6, 10)
        var curZ = 0f
        var curY = 0f
        var curX = 0f

        // Start platform
        platforms.add(Platform3D(x = 0f, y = -0.5f, z = 0f, width = 7.5f, height = 1.0f, depth = 8.5f))
        scenery.add(SceneryProp3D(-3.0f, 0f, 2.2f, 1.1f, 0))
        scenery.add(SceneryProp3D(3.0f, 0f, 2.2f, 1.0f, 1))

        for (i in 1..segmentCount) {
            val gap = if (i % 2 == 0) 2.2f else 1.5f
            val segDepth = 8.0f + (if (i % 3 == 0) 1.5f else 0f)
            curZ -= (segDepth * 0.5f + gap + (platforms.last().depth * 0.5f))
            val heightStep = when {
                i % 3 == 1 -> 0.55f
                i % 3 == 2 -> 0.35f
                else -> -0.25f
            }
            curY = (curY + heightStep).coerceIn(-0.4f, 3.2f)
            val laneShift = when (i % 3) {
                1 -> 1.4f
                2 -> -1.4f
                else -> 0f
            }
            curX = laneShift * (if (spec.world.worldNumber >= 2) 1.0f else 0.7f)

            val isMovingPlat = spec.hasMovingObstacles && i == segmentCount - 2 && spec.levelNumber >= 3
            val platWidth = if (isMovingPlat) 4.8f else (6.2f - spec.levelNumber * 0.22f).coerceAtLeast(4.6f)

            platforms.add(
                Platform3D(
                    x = curX,
                    y = curY - 0.5f,
                    z = curZ,
                    width = platWidth,
                    height = 1.0f,
                    depth = segDepth,
                    isMoving = isMovingPlat,
                    baseX = curX,
                    moveRangeX = if (isMovingPlat) 1.8f else 0f,
                    moveSpeed = if (isMovingPlat) spec.obstacleSpeed * 0.55f else 0f,
                    curX = curX
                )
            )

            // Line of spinning coins along platform
            val coinsOnSeg = if (i % 2 == 0) 3 else 2
            for (c in 0 until coinsOnSeg) {
                val cz = curZ + segDepth * 0.28f - c * 2.1f
                val cx = curX + sin((i + c).toDouble()).toFloat() * 0.85f
                coins.add(Coin3D(cx, curY + 0.75f, cz, value = 5 + spec.world.worldNumber))
            }

            // Add obstacle on middle segments
            if (i in 2 until segmentCount && !isMovingPlat) {
                val range = (platWidth * 0.34f)
                obstacles.add(
                    Obstacle3D(
                        baseX = curX,
                        y = curY + 0.55f,
                        z = curZ,
                        radius = 0.58f,
                        height = 1.1f,
                        rangeX = if (spec.hasMovingObstacles) range else 0f,
                        speed = spec.obstacleSpeed,
                        phase = i * 1.1f
                    )
                )
            }

            // Treasure chest on side alcove or mid-level
            if (i == segmentCount / 2 || (spec.levelNumber >= 3 && i == segmentCount - 1)) {
                chests.add(
                    Chest3D(
                        x = curX + (if (i % 2 == 0) -1.5f else 1.5f),
                        y = curY + 0.35f,
                        z = curZ - 1.2f,
                        bonusCoins = 30 + spec.world.worldNumber * 10
                    )
                )
            }

            // Scenery props flanking platform
            scenery.add(SceneryProp3D(curX - platWidth * 0.43f, curY, curZ + 1.5f, 0.9f + (i % 2) * 0.2f, i % 3))
            scenery.add(SceneryProp3D(curX + platWidth * 0.43f, curY, curZ - 1.5f, 0.95f, (i + 1) % 3))
        }

        // Finish Shrine Platform
        val finishPlatDepth = 9.0f
        curZ -= (finishPlatDepth * 0.5f + 1.8f + platforms.last().depth * 0.5f)
        curY = (curY + 0.4f).coerceIn(0f, 3.6f)
        platforms.add(Platform3D(x = 0f, y = curY - 0.5f, z = curZ, width = 8.2f, height = 1.0f, depth = finishPlatDepth))
        finishX = 0f
        finishY = curY
        finishZ = curZ - 1.2f

        // Bonus coins before portal
        coins.add(Coin3D(-1.2f, curY + 0.75f, curZ + 2.2f, value = 10))
        coins.add(Coin3D(0f, curY + 0.75f, curZ + 2.2f, value = 10))
        coins.add(Coin3D(1.2f, curY + 0.75f, curZ + 2.2f, value = 10))
        scenery.add(SceneryProp3D(-3.3f, curY, curZ - 1.2f, 1.3f, 1))
        scenery.add(SceneryProp3D(3.3f, curY, curZ - 1.2f, 1.3f, 1))
    }

    fun step(dtRaw: Float) {
        val dt = dtRaw.coerceIn(0.001f, 0.045f)
        worldTime += dt

        if (isIntroMode || isPaused) {
            return
        }

        if (victoryReached) {
            winAnimTime += dt
            updateParticles(dt)
            return
        }
        if (defeatReached) {
            updateParticles(dt)
            return
        }

        elapsedTime += dt
        if (hurtCooldown > 0f) hurtCooldown = (hurtCooldown - dt).coerceAtLeast(0f)

        // Update moving platforms
        for (plat in platforms) {
            if (plat.isMoving) {
                val prevX = plat.curX
                plat.curX = plat.baseX + sin((worldTime * plat.moveSpeed).toDouble()).toFloat() * plat.moveRangeX
                if (isGrounded && abs(playerZ - plat.z) <= plat.depth * 0.52f && abs(playerX - prevX) <= plat.width * 0.55f) {
                    playerX += (plat.curX - prevX)
                }
            }
        }

        // Update moving obstacles
        for (obs in obstacles) {
            obs.x = obs.baseX + sin((worldTime * obs.speed + obs.phase).toDouble()).toFloat() * obs.rangeX
        }

        // Player movement relative to camera yaw
        val rawX = inputX
        val rawZ = inputZ
        val mag = sqrt(rawX * rawX + rawZ * rawZ)
        val moveSpeed = 7.4f
        if (mag > 0.08f) {
            val nx = rawX / mag.coerceAtLeast(1f)
            val nz = rawZ / mag.coerceAtLeast(1f)
            val cosY = cos(cameraYawOffset.toDouble()).toFloat()
            val sinY = sin(cameraYawOffset.toDouble()).toFloat()
            val worldDirX = nx * cosY - nz * sinY
            val worldDirZ = nx * sinY + nz * cosY
            playerVx = worldDirX * moveSpeed * mag.coerceAtMost(1f)
            playerVz = worldDirZ * moveSpeed * mag.coerceAtMost(1f)
            playerYaw = atan2(worldDirX, worldDirZ)
            if (isGrounded) {
                runCycle += dt * 11.5f * mag.coerceAtMost(1f)
            }
        } else {
            playerVx *= 0.78f
            playerVz *= 0.78f
        }

        // Jump handling (supports smooth double-jump)
        if (jumpQueued) {
            jumpQueued = false
            if (isGrounded || jumpsRemaining > 0) {
                playerVy = currentLevel.world.jumpVelocity
                isGrounded = false
                jumpsRemaining = (jumpsRemaining - 1).coerceAtLeast(0)
                onJumpSound()
                spawnBurst(playerX, playerY, playerZ, 0.9f, 0.95f, 1.0f, 6)
            }
        }

        // Apply gravity
        playerVy += currentLevel.world.gravity * dt

        val prevY = playerY
        playerX += playerVx * dt
        playerY += playerVy * dt
        playerZ += playerVz * dt

        // Platform collision resolution
        var landedPlatform: Platform3D? = null
        for (plat in platforms) {
            val topY = plat.y + plat.height * 0.5f
            val halfW = plat.width * 0.5f + 0.25f
            val halfD = plat.depth * 0.5f + 0.25f
            if (abs(playerX - plat.curX) <= halfW && abs(playerZ - plat.z) <= halfD) {
                if (playerVy <= 0f && prevY >= topY - 0.35f && playerY <= topY + 0.08f) {
                    landedPlatform = plat
                    break
                }
            }
        }

        if (landedPlatform != null) {
            val topY = landedPlatform.y + landedPlatform.height * 0.5f
            if (!isGrounded && playerVy < -4f) {
                spawnBurst(playerX, topY + 0.05f, playerZ, 0.85f, 0.88f, 0.92f, 5)
            }
            playerY = topY
            playerVy = 0f
            isGrounded = true
            jumpsRemaining = 2
        } else {
            isGrounded = false
        }

        // Fall into abyss -> respawn on nearest previous platform and lose 1 heart
        if (playerY < -6.5f) {
            handleDamage(fell = true)
        }

        // Collect coins
        for (coin in coins) {
            if (!coin.collected) {
                val dx = playerX - coin.x
                val dy = (playerY + 0.75f) - coin.y
                val dz = playerZ - coin.z
                if (dx * dx + dy * dy + dz * dz < 1.25f * 1.25f) {
                    coin.collected = true
                    coinsCollectedCount++
                    coinValueSum += coin.value
                    onCoinSound()
                    spawnBurst(coin.x, coin.y, coin.z, 1.0f, 0.84f, 0.18f, 10)
                    emitHud(force = true)
                }
            } else if (coin.collectAnim < 1f) {
                coin.collectAnim = (coin.collectAnim + dt * 4f).coerceAtMost(1f)
            }
        }

        // Open treasure chests
        for (chest in chests) {
            if (!chest.opened) {
                val dx = playerX - chest.x
                val dy = playerY - chest.y
                val dz = playerZ - chest.z
                if (dx * dx + dy * dy + dz * dz < 1.6f * 1.6f) {
                    chest.opened = true
                    chestsOpenedCount++
                    coinValueSum += chest.bonusCoins
                    onChestSound()
                    spawnBurst(chest.x, chest.y + 0.5f, chest.z, 0.15f, 0.95f, 0.60f, 18)
                    emitHud(force = true)
                }
            } else if (chest.lidAngle < 1.15f) {
                chest.lidAngle = (chest.lidAngle + dt * 3.2f).coerceAtMost(1.15f)
            }
        }

        // Obstacle collision
        if (hurtCooldown <= 0f) {
            for (obs in obstacles) {
                val dx = playerX - obs.x
                val dy = (playerY + 0.6f) - obs.y
                val dz = playerZ - obs.z
                val hitR = obs.radius + 0.35f
                if (dx * dx + dz * dz < hitR * hitR && abs(dy) < 0.9f) {
                    handleDamage(fell = false)
                    break
                }
            }
        }

        // Reach Finish Portal
        val fdx = playerX - finishX
        val fdz = playerZ - finishZ
        if (fdx * fdx + fdz * fdz < 1.8f * 1.8f && abs(playerY - finishY) < 2.0f) {
            victoryReached = true
            onWinSound()
            spawnBurst(finishX, finishY + 1.5f, finishZ, 1.0f, 0.88f, 0.25f, 26)
            emitHud(force = true)
        }

        updateParticles(dt)
        hudTimer += dt
        if (hudTimer >= 0.25f) {
            hudTimer = 0f
            emitHud(force = false)
        }
    }

    private fun handleDamage(fell: Boolean) {
        health = (health - 1).coerceAtLeast(0)
        hurtCooldown = 1.4f
        onHitSound()
        spawnBurst(playerX, playerY + 0.6f, playerZ, 1.0f, 0.3f, 0.35f, 12)
        if (health <= 0) {
            defeatReached = true
            emitHud(force = true)
            return
        }
        if (fell) {
            val safePlat = platforms
                .filter { it.z >= playerZ - 2f }
                .minByOrNull { abs(it.z - playerZ) } ?: platforms.first()
            playerX = safePlat.curX
            playerY = safePlat.y + safePlat.height * 0.5f + 1.2f
            playerZ = safePlat.z
            playerVx = 0f
            playerVy = 0f
            playerVz = 0f
        } else {
            playerVy = 6.5f
            playerZ += 1.6f
        }
        emitHud(force = true)
    }

    private fun spawnBurst(x: Float, y: Float, z: Float, r: Float, g: Float, b: Float, count: Int) {
        for (i in 0 until count) {
            val angle = (2.0 * PI * i / count).toFloat()
            val speed = 2.0f + (i % 3) * 1.1f
            particles.add(
                Particle3D(
                    x = x,
                    y = y,
                    z = z,
                    vx = cos(angle) * speed,
                    vy = 2.5f + (i % 4) * 0.9f,
                    vz = sin(angle) * speed,
                    life = 0.75f,
                    r = r,
                    g = g,
                    b = b
                )
            )
        }
    }

    private fun updateParticles(dt: Float) {
        val iter = particles.iterator()
        while (iter.hasNext()) {
            val p = iter.next()
            p.life -= dt
            if (p.life <= 0f) {
                iter.remove()
            } else {
                p.vy -= 12f * dt
                p.x += p.vx * dt
                p.y += p.vy * dt
                p.z += p.vz * dt
            }
        }
    }

    fun computeEarnedSummary(): Triple<Int, Long, Int> {
        val coinRatio = if (coins.isEmpty()) 1f else coinsCollectedCount.toFloat() / coins.size
        val stars = when {
            coinRatio >= 0.7f && health >= 2 -> 3
            coinRatio >= 0.35f || chestsOpenedCount > 0 -> 2
            else -> 1
        }
        val totalCoins = currentLevel.baseRewardCoins + coinValueSum + (stars * 15L)
        return Triple(stars, totalCoins, elapsedTime.toInt().coerceAtLeast(1))
    }

    private fun emitHud(force: Boolean) {
        val totalDist = abs(finishZ).coerceAtLeast(1f)
        val progress = (abs(playerZ) / totalDist).coerceIn(0f, 1f)
        onHudUpdate(
            GameHudSnapshot(
                coinsCollected = coinValueSum,
                totalCoinsInLevel = coins.sumOf { it.value },
                chestsOpened = chestsOpenedCount,
                totalChestsInLevel = chests.size,
                health = health,
                elapsedSeconds = elapsedTime.toInt(),
                progressFraction = progress,
                isVictory = victoryReached,
                isDefeat = defeatReached
            )
        )
    }
}
