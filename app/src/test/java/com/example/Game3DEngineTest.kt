package com.example

import com.example.game3d.Game3DEngine
import com.example.model.LevelCatalog
import com.example.model.WorldTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Game3DEngineTest {

    @Test
    fun allWorldsAndLevelsLoadValidGeometryAndGoals() {
        val engine = Game3DEngine()
        assertEquals(25, LevelCatalog.allLevels.size)
        for (world in WorldTheme.entries) {
            val levels = LevelCatalog.getLevelsForWorld(world.worldNumber)
            assertEquals(5, levels.size)
            for (spec in levels) {
                engine.loadLevel(spec)
                assertFalse(engine.isIntroMode)
                assertTrue(engine.platforms.size >= 7)
                assertTrue(engine.coins.isNotEmpty())
                assertTrue(engine.chests.isNotEmpty())
                assertTrue(engine.finishZ < -20f)
            }
        }
    }

    @Test
    fun collectingCoinAndReachingGoalCompletesLevel() {
        var coinsHeard = 0
        var winsHeard = 0
        val engine = Game3DEngine(
            onCoinSound = { coinsHeard++ },
            onWinSound = { winsHeard++ }
        )
        engine.loadLevel(LevelCatalog.getLevel("1_1"))

        // Step enough frames so player lands on starting platform
        repeat(35) { engine.step(0.016f) }
        assertTrue(engine.isGrounded)

        // Move player onto first coin
        val firstCoin = engine.coins.first()
        engine.playerX = firstCoin.x
        engine.playerY = firstCoin.y - 0.5f
        engine.playerZ = firstCoin.z
        engine.step(0.016f)
        assertTrue(firstCoin.collected)
        assertEquals(1, coinsHeard)

        // Move player to finish portal
        engine.playerX = engine.finishX
        engine.playerY = engine.finishY
        engine.playerZ = engine.finishZ
        engine.step(0.016f)
        assertEquals(1, winsHeard)
        val (stars, coinsEarned, _) = engine.computeEarnedSummary()
        assertTrue(stars in 1..3)
        assertTrue(coinsEarned >= engine.currentLevel.baseRewardCoins)
    }
}
