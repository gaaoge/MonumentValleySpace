package com.gaaoge.monumentvalleyspace.content

import kotlin.math.abs

/** @author gaoge@corp.netease.com */
internal val dusk = listOf(
    Level("微火") {
        begin(-2, 0)
        val lit = bits xor 2
        hint = "触灯翻转自身及相邻两灯，让石板全部升起"
        repeat(3) { i ->
            val on = lit and (1 shl i) != 0
            at(Kind.LAMP, i - 1, 0, if (on) 0f else -.75f, i + 1, on)
            act(i + 1, "灯${i + 1}", state.copy(bits = bits xor ((7 shl i) shr 1 and 7)))
        }
        gate(2, 0, 0f, lit == 7, 1, 2, 3)
    },
    Level("回声") {
        begin(-2, 1)
        val echo = listOf(3, 1, 4, 2, 1)
        val lanterns = listOf(-1 to 1, 0 to 1, 0 to 0, 1 to 0)
        hint = if (phase == 0) "按 3 · 1 · 4 · 2 · 1 复现灯序，按错重来" else "回声已收集 $phase / 5 · 最后回到一号灯"
        lanterns.forEachIndexed { i, (x, z) ->
            at(Kind.LAMP, x, z, key = i + 1, on = phase == echo.size || echo.getOrNull(phase - 1) == i + 1)
            if (phase < echo.size) act(i + 1, "灯${i + 1}", State(if (echo[phase] == i + 1) phase + 1 else 0))
        }
        val step = at(Kind.LIFT, 1, -1, if (phase == echo.size) 0f else -1f, on = phase == echo.size)
        gate(2, -1, 0f, phase == echo.size, 1, 2, 3, 4, step)
    },
    Level("熄星") {
        begin(0, 2)
        val lit = bits xor 23
        val cross = listOf(0 to 1, -1 to 0, 0 to 0, 1 to 0, 0 to -1)
        hint = "熄灭十字灯 · 外灯带动中心，中心只翻转四周"
        cross.forEachIndexed { i, (x, z) ->
            val on = lit and (1 shl i) != 0
            at(Kind.LAMP, x, z, if (on) .56f else 0f, i + 1, on)
            val mask = if (i == 2) 27 else (1 shl i) or 4
            act(i + 1, "灯${i + 1}", state.copy(bits = bits xor mask))
        }
        gate(0, -2, 0f, lit == 0, 1, 3, 5)
    },
    Level("巡灯") {
        begin(-2, 0)
        stand = slot
        hint = "从一号开始走遍六灯，不走回头路，最后停在六号"
        for (i in 0..5) {
            val x = i % 3 - 1
            val z = i / 3
            at(Kind.LAMP, x, z, key = i + 1, on = has(i))
            val previous = slot - 1
            val adjacent = if (slot == 0) i == 0 else abs(i % 3 - previous % 3) + abs(i / 3 - previous / 3) == 1
            if (adjacent && !has(i)) act(i + 1, "去${i + 1}", State(bits = bits or (1 shl i), slot = i + 1))
        }
        if (slot != 0 && (bits != 63 || slot != 6)) act(slot, "重走", State())
        gate(2, 1, 0f, slot == 6 && bits == 63)
    },
    Level("同辉") {
        begin(-2, -1)
        val heights = listOf(phase, bits, slot)
        hint = "按灯上升一档，连带下一灯下降 · 三灯都调到中档"
        val path = listOf(-1 to -1, -1 to 0, 0 to 0)
        path.forEachIndexed { i, (x, z) ->
            val value = heights[i]
            at(Kind.LAMP, x, z, .62f * (value - 1), i + 1, value == 1)
            val next = heights.toMutableList()
            next[i] = (value + 1) % 3
            val other = (i + 1) % 3
            next[other] = (heights[other] + 2) % 3
            act(i + 1, "灯${i + 1}升", State(next[0], next[1], next[2]))
        }
        val stair = tile(0, 1)
        val corner = tile(1, 1)
        gate(2, 1, 0f, heights.all { it == 1 }, 1, 2, 3, stair, corner)
    },
    Level("星阵") {
        begin(-2, -1)
        hint = "外圈灯带动下一盏，六号回到一号 · 点亮整圈"
        val circle = listOf(-1 to -1, 0 to -1, 1 to -1, 1 to 0, 0 to 0, -1 to 0)
        circle.forEachIndexed { i, (x, z) ->
            at(Kind.LAMP, x, z, if (has(i)) 0f else -.72f, i + 1, has(i))
            val mask = (1 shl i) or (1 shl ((i + 1) % 6))
            act(i + 1, "灯${i + 1}", state.copy(bits = bits xor mask))
        }
        val end = at(Kind.STAR, -1, 1, on = bits == 63)
        gate(0, 1, 0f, bits == 63, 1, 2, 3, 4, 5, 6, end)
    }
)
