package com.example.model

enum class WorldTheme(
    val worldNumber: Int,
    val title: String,
    val subtitle: String,
    val description: String,
    val baseRewardCoins: Long,
    val gravity: Float,
    val jumpVelocity: Float
) {
    GREEN_ISLAND(
        worldNumber = 1,
        title = "Green Island",
        subtitle = "Lush Archipelago & Coral Bridges",
        description = "Sunlit emerald cliffs, swaying palms, and ancient wooden walkways.",
        baseRewardCoins = 80L,
        gravity = -22f,
        jumpVelocity = 10.6f
    ),
    DESERT_ADVENTURE(
        worldNumber = 2,
        title = "Desert Adventure",
        subtitle = "Golden Dunes & Pharaoh Ruins",
        description = "Warm sandstone temples, thorny cacti, and rolling canyon boulders.",
        baseRewardCoins = 110L,
        gravity = -22f,
        jumpVelocity = 10.8f
    ),
    SNOW_MOUNTAINS(
        worldNumber = 3,
        title = "Snow Mountains",
        subtitle = "Aurora Peaks & Frosted Glaciers",
        description = "Crisp alpine ridges, crystal spires, and sliding ice hazards.",
        baseRewardCoins = 140L,
        gravity = -22f,
        jumpVelocity = 11.0f
    ),
    JUNGLE_ADVENTURE(
        worldNumber = 4,
        title = "Jungle Adventure",
        subtitle = "Emerald Canopy & Temple Vaults",
        description = "Overgrown jade stone sanctuaries guarded by moving totem traps.",
        baseRewardCoins = 175L,
        gravity = -23f,
        jumpVelocity = 11.2f
    ),
    SPACE_ADVENTURE(
        worldNumber = 5,
        title = "Space Adventure",
        subtitle = "Starlight Nebula & Crystal Orbit",
        description = "Low-gravity cosmic islands with neon energy barriers and star chests.",
        baseRewardCoins = 220L,
        gravity = -16.5f,
        jumpVelocity = 10.2f
    );

    companion object {
        fun byNumber(num: Int): WorldTheme =
            entries.firstOrNull { it.worldNumber == num } ?: GREEN_ISLAND
    }
}

data class LevelSpec(
    val id: String,
    val world: WorldTheme,
    val levelNumber: Int,
    val name: String,
    val coinTarget: Int,
    val baseRewardCoins: Long,
    val hasMovingObstacles: Boolean,
    val obstacleSpeed: Float,
    val lengthFactor: Float
)

object LevelCatalog {
    val allLevels: List<LevelSpec> by lazy {
        val namesByWorld = mapOf(
            1 to listOf("Coral Landing", "Palm Crossing", "Lagoon Steps", "Tiki Ridge", "Emerald Gate"),
            2 to listOf("Dune Path", "Sun Obelisk", "Canyon Leap", "Mirage Bridge", "Pharaoh Vault"),
            3 to listOf("Frost Trail", "Glacier Step", "Pine Summit", "Aurora Arch", "Ice Crown"),
            4 to listOf("Vine Gate", "Moss Ruins", "Totem Walk", "Canopy Spire", "Jaguar Shrine"),
            5 to listOf("Orbit Dock", "Meteor Hop", "Nebula Deck", "Plasma Core", "Star Citadel")
        )
        WorldTheme.entries.flatMap { world ->
            val names = namesByWorld[world.worldNumber] ?: emptyList()
            (1..5).map { lvl ->
                LevelSpec(
                    id = "${world.worldNumber}_$lvl",
                    world = world,
                    levelNumber = lvl,
                    name = names.getOrElse(lvl - 1) { "Stage $lvl" },
                    coinTarget = 10 + lvl * 2 + world.worldNumber * 2,
                    baseRewardCoins = world.baseRewardCoins + (lvl - 1) * 20L,
                    hasMovingObstacles = lvl >= 2 || world.worldNumber >= 2,
                    obstacleSpeed = 1.6f + world.worldNumber * 0.45f + lvl * 0.25f,
                    lengthFactor = 1.0f + (lvl - 1) * 0.14f
                )
            }
        }
    }

    fun getLevel(id: String): LevelSpec =
        allLevels.firstOrNull { it.id == id } ?: allLevels.first()

    fun getLevelsForWorld(worldNumber: Int): List<LevelSpec> =
        allLevels.filter { it.world.worldNumber == worldNumber }

    fun nextLevelId(currentId: String): String? {
        val idx = allLevels.indexOfFirst { it.id == currentId }
        return if (idx >= 0 && idx + 1 < allLevels.size) allLevels[idx + 1].id else null
    }

    val defaultMissions: List<MissionCatalog> = listOf(
        MissionCatalog(
            id = "daily_coins_30",
            title = "Gold Collector",
            description = "Collect 30 in-game coins in adventure levels today.",
            type = "daily",
            metric = "coins_collected",
            target = 30,
            rewardCoins = 60,
            active = true
        ),
        MissionCatalog(
            id = "daily_levels_2",
            title = "Trailblazer",
            description = "Complete 2 adventure levels today.",
            type = "daily",
            metric = "levels_completed",
            target = 2,
            rewardCoins = 80,
            active = true
        ),
        MissionCatalog(
            id = "daily_chest_1",
            title = "Chest Hunter",
            description = "Open 1 hidden 3D treasure chest inside a level.",
            type = "daily",
            metric = "chests_opened",
            target = 1,
            rewardCoins = 75,
            active = true
        ),
        MissionCatalog(
            id = "weekly_stars_9",
            title = "Star Master",
            description = "Earn 3-star finishes on 3 levels this week.",
            type = "weekly",
            metric = "three_stars",
            target = 3,
            rewardCoins = 200,
            active = true
        ),
        MissionCatalog(
            id = "weekly_levels_7",
            title = "Grand Explorer",
            description = "Finish 7 levels across any worlds this week.",
            type = "weekly",
            metric = "levels_completed",
            target = 7,
            rewardCoins = 250,
            active = true
        ),
        MissionCatalog(
            id = "ach_first_quest",
            title = "First Treasure",
            description = "Complete your very first adventure stage.",
            type = "achievement",
            metric = "levels_completed",
            target = 1,
            rewardCoins = 100,
            active = true
        ),
        MissionCatalog(
            id = "ach_ad_supporter",
            title = "Bonus Seeker",
            description = "Complete 3 verified rewarded ads.",
            type = "achievement",
            metric = "ads_watched",
            target = 3,
            rewardCoins = 150,
            active = true
        )
    )
}
