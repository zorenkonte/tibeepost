package com.zorenkonte.tibeepost.fish

import kotlin.math.abs
import kotlin.math.sign
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FishMotionTest {
    private val room = -5f..FishMotion.ROOM + 5

    private fun fish(seed: Long, stay: Float = 12f, across: Float = 0f, lean: Float = 0f) =
        FishMotion(FishVisit(0.9f, lean, stay, across), seed)

    @Test
    fun theLookaheadIsExact() {
        for (seed in 1L..40L) {
            val motion = fish(seed)
            repeat(200) { motion.step() }
            val exit = motion.exit()
            var steps = 0
            while (!motion.hasLeft()) {
                motion.step()
                steps++
            }
            assertEquals(exit.inSeconds, steps * FishMotion.STEP_S, 0.02f)
            assertEquals(exit.across, motion.x / FishMotion.ROOM - 0.5f, 1e-4f)
        }
    }

    @Test
    fun itDropsBackIntoTheTankLeaningAcrossIt() {
        for (seed in 1L..300L) {
            val exit = fish(seed).exit()
            assertTrue("seed=$seed across=${exit.across}", abs(exit.across) < 0.4f)
            assertTrue("seed=$seed lean=${exit.lean}", abs(exit.lean) < 0.6f)
            if (abs(exit.across) > 0.15f) assertTrue("seed=$seed $exit", exit.lean * exit.across.sign < 0.2f)
        }
    }

    @Test
    fun itGoesHomeSoonAfterItsStay() {
        for (seed in 1L..300L) {
            val seconds = fish(seed).exit().inSeconds
            assertTrue("seed=$seed: $seconds", seconds in 12f..17f)
        }
    }

    @Test
    fun itStaysInItsRoom() {
        for (across in listOf(-0.4f, 0f, 0.4f)) for (lean in listOf(-0.2f, 0.2f)) for (seed in 1L..50L) {
            val motion = fish(seed, stay = 30f, across = across, lean = lean)
            while (!motion.hasLeft()) {
                motion.step()
                if (motion.state != FishMotion.State.SWIMMING) continue
                assertTrue("x=${motion.x} y=${motion.y}", motion.x in room && motion.y in room)
            }
        }
    }

    @Test
    fun aRecalledFishComesStraightBack() {
        for (seed in 1L..100L) {
            val motion = fish(seed, stay = 600f)
            repeat(600) { motion.step() }
            motion.goHome()
            assertTrue(motion.exit().inSeconds < 5f)
        }
    }
}
