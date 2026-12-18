package com.gaaoge.monumentvalleyspace.content

import kotlin.math.abs

/** @author gaoge */
internal enum class Target {
    BRIDGE, BRIDGE_B, BRIDGE_C, LANDING, LIFT, GATE, BOAT, MOON, MOON_B, MOON_C, MOON_D,
    LEFT, CENTER, RIGHT, FOUR, FIVE, SIX, TRAVELER
}

internal data class Point(val x: Float, val y: Float, val z: Float) {
    fun toward(end: Point, t: Float) = Point(
        x + (end.x - x) * t, y + (end.y - y) * t, z + (end.z - z) * t
    )
}

internal enum class Chapter(val title: String, val start: Point, val goal: Point) {
    GALLERY("云上星图", Point(0f, 0f, 0f), Point(0f, 0f, 0f)),
    COURT("壹 · 晨光石廊", Point(-3f, 0f, 0f), Point(2f, .6f, -2f)),
    LAMPS("贰 · 暮色灯庭", Point(-2f, 0f, 0f), Point(2f, 0f, 0f)),
    TIDE("叁 · 月夜水港", Point(-3f, 0f, 1f), Point(3f, 1f, -1f))
}

internal enum class Kind { START, GATE, TILE, BRIDGE, LIFT, BOAT, LAMP, SWITCH, STAR }

internal data class Piece(
    val kind: Kind,
    val position: Point,
    val target: Target? = null,
    val label: Int = 0,
    val angle: Float = 0f,
    val lit: Boolean = false
)

internal val chapters = Chapter.entries.filterNot { it == Chapter.GALLERY }
internal val switches = listOf(Target.LEFT, Target.CENTER, Target.RIGHT, Target.FOUR, Target.FIVE, Target.SIX)

internal data class Level(val name: String, val layout: Puzzle.() -> Unit)
internal data class State(val phase: Int = 0, val bits: Int = 0, val slot: Int = 0)
internal data class Move(val title: String, val next: State, val via: List<Int>)

/** 机关编号从 1 开始，路线索引指向当前关卡的固定实体序列。 */
internal class Puzzle(val state: State, val yaw: Float) {
    val pieces = mutableListOf<Piece>()
    val moves = linkedMapOf<Target, Move>()
    var stand = 0
    var hint = ""
    var snap: Float? = null
    val phase get() = state.phase
    val bits get() = state.bits
    val slot get() = state.slot

    fun at(kind: Kind, x: Int, z: Int, y: Float = 0f, key: Int = 0, on: Boolean = false, angle: Float = 0f): Int {
        val target = when {
            kind == Kind.GATE -> Target.GATE
            key > 0 -> switches[key - 1]
            else -> null
        }
        pieces += Piece(kind, Point(x.toFloat(), y, z.toFloat()), target, key, angle, on)
        return pieces.lastIndex
    }

    fun begin(x: Int, z: Int, y: Float = 0f) = at(Kind.START, x, z, y)
    fun tile(x: Int, z: Int, y: Float = 0f) = at(Kind.TILE, x, z, y)
    fun bridge(x: Int, z: Int, key: Int, open: Boolean, vertical: Boolean = false, y: Float = 0f) =
        at(Kind.BRIDGE, x, z, y, key, open, if (open == vertical) 90f else 0f)

    fun act(key: Int, label: String, next: State, vararg via: Int) {
        moves[switches[key - 1]] = Move(label, next, via.toList())
    }

    fun gate(x: Int, z: Int, y: Float, ready: Boolean, vararg via: Int) {
        val end = at(Kind.GATE, x, z, y, on = ready)
        if (ready) moves[Target.GATE] = Move("进门", state, via.toList() + end)
    }

    fun aligned(degree: Float): Boolean {
        snap = degree
        return abs(yaw - degree) <= 5f
    }

    fun has(index: Int) = bits and (1 shl index) != 0
}

internal val Chapter.levels: List<Level> get() = when (this) {
    Chapter.COURT -> dawn
    Chapter.LAMPS -> dusk
    Chapter.TIDE -> tides
    Chapter.GALLERY -> emptyList()
}

// 存档位按主题固定，不随选章顺序变化。
private val Chapter.saveSlot: Int get() = when (this) {
    Chapter.COURT -> 0
    Chapter.LAMPS -> 2
    Chapter.TIDE -> 1
    Chapter.GALLERY -> error("群岛不记录关卡进度")
}

internal fun Chapter.star(index: Int) = 1 shl (saveSlot * 6 + index)

internal fun migrateStars(old: Int) = chapters.fold(0) { bits, chapter ->
    if (old and (1 shl chapter.saveSlot) != 0) bits or chapter.star(0) else bits
}
