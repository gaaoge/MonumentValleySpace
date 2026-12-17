package com.gaaoge.monumentvalleyspace.content

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlin.math.abs
import kotlin.math.sin

internal class Crossing(val chapter: Chapter = Chapter.COURT, val index: Int = 0) {
    enum class Step { PLAY, EXIT, DONE }

    val level = if (chapter == Chapter.GALLERY) Level("") {} else chapter.levels[index]
    private val opening = if (chapter == Chapter.COURT) -36f else -24f
    var yaw by mutableStateOf(opening)
        private set
    var zoom = 1f
        private set
    private fun board(state: State) = Puzzle(state, yaw).apply(level.layout)
    private var puzzle by mutableStateOf(board(State()))
    var pieces: List<Piece> = puzzle.pieces
        private set
    val start = pieces.firstOrNull { it.kind == Kind.START }?.position ?: chapter.start
    val goal = pieces.firstOrNull { it.kind == Kind.GATE }?.position ?: chapter.goal
    var traveler = start
        private set
    var glow = 0f
        private set
    var busy by mutableStateOf(false)
        private set
    var notice by mutableStateOf("")
        private set
    var step by mutableStateOf(Step.PLAY)
        private set
    val hint get() = when (step) {
        Step.PLAY -> puzzle.hint
        Step.EXIT -> "星门已亮，捏合星门进入下一程"
        Step.DONE -> "星门已开启 · 本关完成"
    }
    val actions get() = if (step == Step.DONE) emptyList() else puzzle.moves.map { (key, move) -> move.title to key }
    val dragTargets = pieces.filter { it.kind == Kind.BRIDGE }.mapNotNull { it.target }.toSet()
    private var elapsed = 0f
    private var motion: ((Float) -> Unit)? = null

    fun reset() {
        motion = null
        busy = false
        yaw = opening
        zoom = 1f
        glow = 0f
        show(board(State()))
    }

    private fun show(next: Puzzle) {
        puzzle = next
        pieces = next.pieces
        traveler = pieces.getOrNull(next.stand)?.position ?: start
        notice = ""
        step = if (Target.GATE in next.moves) Step.EXIT else Step.PLAY
    }

    fun view(degrees: Float, factor: Float, snap: Boolean = false) {
        if (!busy && degrees.isFinite() && factor.isFinite() && factor > 0f) {
            val angle = degrees % 360f
            yaw = when {
                angle >= 180f -> angle - 360f
                angle < -180f -> angle + 360f
                else -> angle
            }
            zoom = factor.coerceIn(.65f, 1.45f)
            val focus = puzzle.snap
            if (snap && focus != null && abs(yaw - focus) <= 5f) yaw = focus
            if (focus != null && step != Step.DONE) show(board(puzzle.state))
        }
    }

    fun tick(seconds: Float) {
        if (seconds > 0f && seconds.isFinite()) motion?.invoke(seconds)
    }

    fun select(target: Target) {
        if (busy || step == Step.DONE || chapter == Chapter.GALLERY) return
        val move = puzzle.moves[target]
        if (move == null) {
            notice = hint
            return
        }
        val exit = target == Target.GATE
        val from = pieces
        val next = board(move.next)
        val route = mutableListOf(traveler)
        move.via.forEach { route.add(next.pieces[it].position) }
        val destination = if (exit) goal else next.pieces[next.stand].position
        if (destination != route.last()) route.add(destination)
        val ride = !exit && puzzle.stand == next.stand && move.via.isEmpty()
        val walking = route.size > 1 && !ride
        val duration = when {
            walking -> .39f * (route.size - 1)
            route.size > 1 -> .85f
            else -> .37f
        }
        val total = duration + if (exit) .5f else 0f
        elapsed = 0f
        busy = true
        notice = ""
        motion = { dt ->
            elapsed += dt
            val u = (elapsed / duration).coerceIn(0f, 1f)
            val t = u * u * (3f - 2f * u)
            pieces = from.mapIndexed { i, a ->
                val b = next.pieces[i]
                if (a == b) a else b.copy(position = a.position.toward(b.position, t), angle = a.angle + (b.angle - a.angle) * t)
            }
            if (route.size > 1) {
                val progress = t * route.lastIndex
                val i = progress.toInt().coerceAtMost(route.lastIndex - 1)
                val p = route[i].toward(route[i + 1], progress - i)
                traveler = if (walking) p.copy(y = p.y + .058f * abs(sin(progress * 6.2831855f))) else p
            }
            if (exit) glow = ((elapsed - duration) / .5f).coerceIn(0f, 1f)
            if (elapsed >= total) {
                motion = null
                busy = false
                if (exit) {
                    traveler = goal
                    glow = 1f
                    step = Step.DONE
                } else show(next)
            }
        }
    }
}
