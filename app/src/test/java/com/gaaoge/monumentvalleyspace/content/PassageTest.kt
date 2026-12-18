package com.gaaoge.monumentvalleyspace.content

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** @author gaoge */
class PassageTest {
    @Test
    fun finaleWaitsForFireworksAndCoverRegardlessOfLastLevel() {
        val all = (1 shl 18) - 1
        for (chapter in chapters) for (index in chapter.levels.indices) {
            val star = chapter.star(index)
            val journey = Journey(all xor star)
            journey.complete(chapter.star((index + 1) % chapter.levels.size))
            assertEquals(false, journey.finale)
            journey.complete(star)
            assertTrue(journey.locked)
            journey.advanceFinale(Screen.PLAY, true, false)
            assertNull(journey.pending)
            journey.advanceFinale(Screen.PLAY, false, false)
            assertEquals(Destination(Screen.COVER), journey.pending)
            journey.pending = null
            journey.visibility = .5f
            journey.advanceFinale(Screen.COVER, false, false)
            assertTrue(journey.finale)
            journey.visibility = 1f
            journey.advanceFinale(Screen.COVER, false, true)
            assertTrue(journey.locked)
            journey.advanceFinale(Screen.COVER, false, false)
            assertEquals(false, journey.locked)
            journey.complete(star)
            assertEquals(false, journey.finale)
        }
    }

    @Test
    fun twoIslandLayersAndReturn() {
        val selection = Destination(Screen.CHAPTERS)
        assertEquals(Chapter.COURT, selection.theme)
        assertNull(selection.choose(3))
        for ((i, theme) in chapters.withIndex()) {
            val levels = requireNotNull(selection.choose(i))
            assertEquals(Screen.LEVELS, levels.screen)
            assertEquals(Destination(Screen.CHAPTERS, theme), levels.back())
            assertNull(levels.choose(6))
            for (j in 0..5) {
                val play = requireNotNull(levels.choose(j))
                assertEquals(Destination(Screen.PLAY, theme, j), play)
                assertNull(play.choose(0))
                assertEquals(levels, play.back())
                val next = when {
                    j < 5 -> levels.choose(j + 1)
                    i < 2 -> selection.choose(i + 1)
                    else -> levels.back()
                }
                assertEquals(next, play.afterWin())
            }
        }
    }

    @Test
    fun startsInVrAndTogglesBothWays() {
        val journey = Journey(0)
        assertTrue(journey.virtual)
        journey.toggleMode()
        assertEquals(false, journey.virtual)
        journey.toggleMode()
        assertTrue(journey.virtual)
    }

    @Test
    fun repeatedPressCannotSkipPagesOrChangeMode() {
        val journey = Journey(0)
        val first = Destination(Screen.CHAPTERS)
        journey.open(first)
        journey.open(Destination(Screen.PLAY))
        journey.toggleMode()
        assertEquals(first, journey.pending)
        assertTrue(journey.virtual)
        journey.visibility = .5f
        journey.pending = null
        journey.open(Destination(Screen.PLAY))
        journey.toggleMode()
        assertNull(journey.pending)
        assertTrue(journey.virtual)
    }

    @Test
    fun skyKeepsMovingAcrossSceneSwap() {
        for (rate in listOf(20, 24, 60, 72, 90, 120)) {
            val fade = Passage()
            val dt = 1f / rate
            repeat(2) {
                var before: Float
                do {
                    before = fade.skyProgress
                } while (fade.advance(dt, true) > 0f)
                val middle = fade.skyProgress
                fade.advance(dt, false)
                assertTrue(middle - before > dt)
                assertTrue(fade.skyProgress - middle > dt)
                repeat(rate) { fade.advance(dt, false) }
                assertEquals(1f, fade.skyProgress, 0f)
            }
        }
    }

    @Test
    fun transitionIsMonotonicAndClamped() {
        val fade = Passage()
        for (rate in listOf(24, 60, 72, 90, 120)) {
            var visible = 1f
            repeat(rate) {
                val next = fade.advance(1f / rate, true)
                assertTrue(next in 0f..visible)
                visible = next
            }
            assertEquals(0f, visible, 0f)
            repeat(rate) {
                val next = fade.advance(1f / rate, false)
                assertTrue(next in visible..1f)
                visible = next
            }
            assertEquals(1f, visible, 0f)
        }
    }
}
