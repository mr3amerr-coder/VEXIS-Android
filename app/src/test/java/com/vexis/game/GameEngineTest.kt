package com.vexis.game

import com.vexis.game.engine.GameEngine
import com.vexis.game.engine.GameMode
import com.vexis.game.engine.GamePhase
import com.vexis.game.engine.Medal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GameEngineTest {

    @Test
    fun switchRing_togglesBetweenInnerAndOuter() {
        val engine = GameEngine(mode = GameMode.ARCADE, seedOverride = 42L)
        assertEquals(1, engine.targetRing)
        engine.switchRing()
        assertEquals(0, engine.targetRing)
        engine.switchRing()
        assertEquals(1, engine.targetRing)
    }

    @Test
    fun reverseOrbit_flipsDirection() {
        val engine = GameEngine(mode = GameMode.ARCADE, seedOverride = 42L)
        val initialDir = engine.orbitDirection
        engine.reverseOrbit()
        assertEquals(-initialDir, engine.orbitDirection)
    }

    @Test
    fun dailySeed_isDeterministicForSameSeed() {
        val e1 = GameEngine(mode = GameMode.DAILY, seedOverride = 20261201L)
        val e2 = GameEngine(mode = GameMode.DAILY, seedOverride = 20261201L)
        assertEquals(e1.nodes.size, e2.nodes.size)
        assertEquals(e1.nodes.first().angleRad, e2.nodes.first().angleRad, 0.0001f)
    }

    @Test
    fun zenMode_neverSpawnsHazards() {
        val engine = GameEngine(mode = GameMode.ZEN, seedOverride = 99L)
        repeat(400) {
            engine.update(0.016f)
        }
        assertTrue(engine.hazards.isEmpty())
        assertTrue(engine.lasers.isEmpty())
        assertFalse(engine.isGameOver)
    }

    @Test
    fun phaseAndMedalProgression_matchesThresholds() {
        assertEquals(GamePhase.CALIBRATION, GamePhase.forScore(0))
        assertEquals(GamePhase.TWIN_ARCS, GamePhase.forScore(500))
        assertEquals(GamePhase.PULSE_WAVES, GamePhase.forScore(1500))
        assertEquals(GamePhase.SINGULARITY, GamePhase.forScore(3000))

        assertEquals(Medal.NONE, Medal.forScore(100))
        assertEquals(Medal.BRONZE, Medal.forScore(450))
        assertEquals(Medal.SILVER, Medal.forScore(1200))
        assertEquals(Medal.GOLD, Medal.forScore(2200))
        assertEquals(Medal.OBSIDIAN, Medal.forScore(4000))
        assertNotEquals(Medal.NONE, Medal.forScore(400))
    }
}
