package com.gaaoge.monumentvalleyspace.content

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CrossingTest {
    // 数字为机关编号，A、B 分别为零度和九十度观察角。
    private val scripts = mapOf(
        Chapter.COURT to listOf("12A24", "1243", "142344", "122233", "A1B", "13"),
        Chapter.LAMPS to listOf("13", "31421", "34", "145236", "122", "135"),
        Chapter.TIDE to listOf("11121", "112333", "13131", "12213311", "1113222", "121321142111")
    )

    private fun play(game: Crossing, target: Target) {
        assertTrue("${game.level.name} · $target · ${game.hint}", game.actions.any { it.second == target })
        val keys = game.pieces.map { it.kind to it.target }
        game.select(target)
        assertTrue(game.busy)
        game.tick(.15f)
        assertEquals(keys, game.pieces.map { it.kind to it.target })
        game.tick(5f)
        assertFalse(game.busy)
    }

    @Test
    fun eachLevelCanFinishAndRestart() {
        chapters.forEach { chapter ->
            assertEquals(6, chapter.levels.size)
            chapter.levels.indices.forEach { i ->
                val game = Crossing(chapter, i)
                val initial = game.pieces
                game.select(Target.GATE)
                assertFalse(game.busy)
                for (input in scripts.getValue(chapter)[i]) {
                    when (input) {
                        'A' -> repeat(6) { game.view(game.yaw + 6f, 1f, true) }
                        'B' -> repeat(15) { game.view(game.yaw + 6f, 1f, true) }
                        else -> play(game, switches[input - '1'])
                    }
                }
                assertEquals(game.level.name, Crossing.Step.EXIT, game.step)
                play(game, Target.GATE)
                assertEquals(Crossing.Step.DONE, game.step)
                assertEquals(game.goal, game.traveler)
                game.reset()
                assertEquals(game.start, game.traveler)
                assertEquals(initial, game.pieces)
                assertEquals(Crossing.Step.PLAY, game.step)
            }
        }
    }

    @Test
    fun everyReachableBoardKeepsBindingsAndCanRecover() {
        for (chapter in chapters) for (level in chapter.levels) {
            val initial = State() to -36f
            val pending = ArrayDeque<Pair<State, Float>>()
            pending.add(initial)
            val links = mutableMapOf<Pair<State, Float>, Set<Pair<State, Float>>>()
            val wins = mutableSetOf<Pair<State, Float>>()
            val original = Puzzle(initial.first, initial.second).apply(level.layout).pieces
            val ids = original.map { Triple(it.kind, it.target, it.label) }
            while (pending.isNotEmpty()) {
                val key = pending.removeFirst()
                if (key in links) continue
                val board = Puzzle(key.first, key.second).apply(level.layout)
                assertEquals(ids, board.pieces.map { Triple(it.kind, it.target, it.label) })
                assertEquals(level.name, board.pieces.size, board.pieces.map { it.position }.distinct().size)
                assertTrue(board.stand in board.pieces.indices)
                val next = mutableSetOf<Pair<State, Float>>()
                if (board.snap != null) for (angle in listOf(-36f, 0f, 90f)) next.add(key.first to angle)
                for ((target, move) in board.moves) {
                    assertTrue(board.pieces.any { it.target == target })
                    assertTrue(move.via.all { it in board.pieces.indices })
                    if (target == Target.GATE) wins.add(key) else next.add(move.next to key.second)
                }
                links[key] = next
                pending.addAll(next)
            }
            do {
                val changed = wins.addAll(links.filterValues { nodes -> nodes.any { it in wins } }.keys)
            } while (changed)
            assertEquals(level.name, links.keys, wins)
        }
    }

    @Test
    fun passingFullTurnsKeepsAlignmentAndSnap() {
        val game = Crossing()
        play(game, switches[0])
        play(game, switches[1])
        game.view(354f, 1f, true)
        assertTrue(game.actions.isEmpty())
        game.view(355f, 1f, true)
        assertEquals(0f, game.yaw, .001f)
        assertEquals(2, game.actions.size)
        game.view(-725f, 1f, true)
        assertEquals(0f, game.yaw, .001f)
        game.view(-726f, 1f, true)
        assertTrue(game.actions.isEmpty())
        game.view(179f, 1f)
        game.view(game.yaw + 3f, 1f)
        assertEquals(-178f, game.yaw, .001f)
        game.view(game.yaw - 3f, 1f)
        assertEquals(179f, game.yaw, .001f)
    }

    @Test
    fun separateStarsAndLegacyProgress() {
        assertEquals(listOf(Chapter.COURT, Chapter.LAMPS, Chapter.TIDE), chapters)
        assertEquals(64, Chapter.TIDE.star(0))
        assertEquals(4096, Chapter.LAMPS.star(0))
        assertEquals(Chapter.TIDE.star(0), migrateStars(2))
        assertEquals(Chapter.LAMPS.star(0), migrateStars(4))
        val stars = chapters.flatMap { chapter -> chapter.levels.indices.map { chapter.star(it) } }
        assertEquals(18, stars.toSet().size)
        assertEquals(1 + 64 + 4096, migrateStars(7))
        assertEquals(0, migrateStars(0))
    }

    @Test
    fun resetCancelsIntermediateTransform() {
        val game = Crossing()
        val initial = game.pieces
        game.select(switches[0])
        game.tick(.2f)
        assertTrue(game.busy)
        game.reset()
        game.tick(3f)
        assertFalse(game.busy)
        assertEquals(initial, game.pieces)
    }
}
