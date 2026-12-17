package com.gaaoge.monumentvalleyspace.content

/** @author gaoge@corp.netease.com */
internal val dawn = listOf(
    Level("初阶") {
        begin(-3, 0)
        val step = tile(-2, 0)
        val span = bridge(-1, 0, 1, has(0))
        val joined = aligned(0f)
        val near = at(Kind.STAR, 0, 0, key = 2, on = joined)
        val far = at(Kind.STAR, 0, -2, -.8f, 3, joined)
        val lift = at(Kind.LIFT, 1, -2, if (phase == 3) .6f else -.8f, 4, phase == 3)
        stand = when (phase) { 0 -> 0; 1 -> near; else -> lift }
        hint = when (phase) {
            0 -> if (has(0)) "桥已接通，登上星台" else "把第一座桥转成横向"
            1 -> if (joined) "两星相叠，踏上远端的星台" else "转动石廊，让两枚星标重合"
            else -> "升起脚下的平台"
        }
        if (phase == 0) {
            act(1, "转桥", state.copy(bits = bits xor 1))
            if (has(0)) act(2, "登台", state.copy(phase = 1), step, span)
        }
        if (phase == 1 && joined) {
            act(2, "跨近星", state.copy(phase = 2), far)
            act(3, "跨远星", state.copy(phase = 2), far)
        }
        if (phase == 2) act(4, "升起", state.copy(phase = 3))
        gate(2, -2, .6f, phase == 3)
    },
    Level("折角") {
        begin(-2, 2)
        val a = bridge(-1, 2, 1, has(0))
        val elbow = at(Kind.SWITCH, 0, 2, key = 2, on = phase > 0)
        val b = bridge(0, 1, 3, !has(0), vertical = true)
        val corner = tile(0, 0)
        val c = bridge(1, 0, 4, has(1))
        val dock = tile(2, 0)
        hint = if (phase == 0) "两座桥共用一根轴，先到转角" else "调回共轴桥，再接通末桥"
        stand = if (phase == 0) 0 else elbow
        act(1, "横桥", state.copy(bits = bits xor 1))
        act(3, "纵桥", state.copy(bits = bits xor 1))
        act(4, "末桥", state.copy(bits = bits xor 2))
        if (phase == 0 && has(0)) act(2, "转角", state.copy(phase = 1), a)
        gate(2, -1, 0f, phase == 1 && bits == 2, b, corner, c, dock)
    },
    Level("天平") {
        begin(-2, 1, -.8f)
        val a = at(Kind.LIFT, -1, 1, (slot - 1) * .8f, 1, slot == 1)
        val joint = at(Kind.TILE, 0, 1, key = 2, on = phase >= 2)
        val mid = tile(0, 0)
        val b = at(Kind.LIFT, 0, -1, (1 - slot) * .8f, 3, slot == 1)
        val last = tile(1, -1, .8f)
        at(Kind.SWITCH, -2, -1, key = 4, on = slot == 1)
        stand = listOf(0, a, joint, b)[phase]
        hint = listOf("低台接人 · 先登左台", "调平两台，到中央支点", "水平时才可换台", "压低左台，送右台上升")[phase]
        act(4, "调天平", state.copy(slot = (slot + 1) % 3))
        if (phase == 0 && slot == 0) act(1, "上左台", state.copy(phase = 1))
        if (phase == 1 && slot == 1) act(2, "到支点", state.copy(phase = 2))
        if (phase == 2 && slot == 1) act(3, "换台", state.copy(phase = 3), mid)
        gate(2, -1, .8f, phase == 3 && slot == 0, last)
    },
    Level("滑廊") {
        begin(-3, 1)
        val cart = at(Kind.LIFT, slot - 2, 1 - bits, key = 1, on = slot == 3 && bits == 2)
        at(Kind.SWITCH, -2, -2, .4f, 2, slot == 3)
        at(Kind.SWITCH, 2, 2, .4f, 3, bits == 2)
        val pier = tile(2, -1)
        stand = if (phase == 0) 0 else cart
        hint = if (phase == 0) "登上滑台" else "横轨四档、纵轨三档 · 滑至石门前的白台"
        if (phase == 0) act(1, "上滑台", State(1)) else {
            act(2, "横移", state.copy(slot = (slot + 1) % 4))
            act(3, "纵移", state.copy(bits = (bits + 1) % 3))
        }
        gate(3, -1, 0f, phase == 1 && slot == 3 && bits == 2, pier)
    },
    Level("双影") {
        begin(-2, 0)
        val s = tile(-1, 0)
        val match = aligned(if (phase == 0) 0f else 90f)
        val a = at(Kind.STAR, 0, 0, key = 1, on = phase > 0 || match)
        val b = at(Kind.STAR, 0, -2, -.8f, 2, phase > 0 || match)
        val c = at(Kind.STAR, 2, -2, -1.6f, 3, phase > 0 && match)
        val bend = tile(2, -1, -1.6f)
        val landing = tile(2, 0, -1.6f)
        stand = if (phase == 0) 0 else b
        hint = if (phase == 0) "让一号星与二号星重合" else "向右转四分之一圈，让二号星与三号星重合"
        if (phase == 0 && match) {
            act(1, "前往二星", State(1), s, a)
            act(2, "穿影", State(1), s, a)
        }
        gate(2, 1, -1.6f, phase == 1 && match, c, bend, landing)
    },
    Level("齿轮") {
        begin(-3, 1)
        val a = bridge(-2, 1, 1, has(0))
        val p = tile(-1, 1)
        val b = bridge(-1, 0, 2, has(1), true)
        val q = tile(-1, -1)
        val c = bridge(0, -1, 3, has(2))
        val r = tile(1, -1)
        val d = bridge(2, -1, 4, has(3))
        hint = "齿轮带动自身和下一桥，末桥只转自身 · 四桥接通"
        for (i in 0..3) act(i + 1, "轮${i + 1}", state.copy(bits = bits xor ((3 shl i) and 15)))
        gate(3, -1, 0f, bits == 15, a, p, b, q, c, r, d)
    }
)
