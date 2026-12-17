package com.gaaoge.monumentvalleyspace.content

/** @author gaoge@corp.netease.com */
internal val tides = listOf(
    Level("新月") {
        begin(-3, 1)
        val boat = at(Kind.BOAT, listOf(2, -2, 0)[slot], if (slot == 1) 1 else -1,
            listOf(1f, 0f, .5f)[slot], 1, phase > 0)
        at(Kind.LAMP, 0, -2, .5f, 2, has(0))
        stand = if (phase == 0) 0 else boat
        hint = when {
            phase == 0 -> "召回浮舟，靠岸后登船"
            slot == 2 && !has(0) -> "在月灯旁捏合取光"
            !has(0) -> "行至中途取月光，错过可再绕一圈"
            else -> "携月光驶向右岸"
        }
        if (phase == 0 && slot == 1) act(1, "登船", state.copy(phase = 1))
        else act(1, "行舟", state.copy(slot = (slot + 1) % 3))
        if (phase == 1 && slot == 2 && !has(0)) act(2, "取光", state.copy(bits = 1))
        gate(3, -1, 1f, phase == 1 && slot == 0 && has(0))
    },
    Level("换渡") {
        begin(-3, 2)
        val a = at(Kind.BOAT, -2, if (has(0)) 0 else 2, key = 1, on = has(0))
        val pier = at(Kind.STAR, -1, 0, key = 2, on = phase >= 2)
        val b = at(Kind.BOAT, if (has(1)) 0 else 2, if (has(1)) 0 else -2, key = 3, on = has(1))
        stand = listOf(0, a, pier, b)[phase]
        hint = listOf("捏合近岸小船登船", "乘一号船抵达中转台并下船", "召来另一艘船再换乘", "驶向远岸")[phase]
        if (phase == 0) act(1, "登船", State(1))
        if (phase == 1) {
            act(1, "摆渡", state.copy(bits = bits xor 1))
            if (has(0)) act(2, "上码头", state.copy(phase = 2))
        }
        if (phase == 2 && has(1)) act(3, "换乘", state.copy(phase = 3))
        else act(3, "调二船", state.copy(bits = bits xor 2))
        gate(3, -2, 0f, phase == 3 && !has(1))
    },
    Level("潮闸") {
        begin(-2, 1, -.8f)
        val boat = at(Kind.BOAT, slot - 1, 1, (bits - 1) * .8f, 1, phase == 1)
        at(Kind.SWITCH, -1, -1, -.8f, 2, bits == 0)
        at(Kind.SWITCH, 1, -1, .8f, 3, bits == 2)
        val bend = tile(2, 1, .8f)
        stand = if (phase == 0) 0 else boat
        hint = when {
            phase == 0 -> "低潮时登上浮舟"
            slot == 0 -> "平潮通第一闸 · 水位 $bits / 2"
            slot == 1 -> "涨至高潮通第二闸 · 水位 $bits / 2"
            else -> "保持高潮对接码头"
        }
        if (bits > 0) act(2, "降潮", state.copy(bits = bits - 1))
        if (bits < 2) act(3, "涨潮", state.copy(bits = bits + 1))
        if (phase == 0 && bits == 0) act(1, "登船", State(1))
        if (phase == 1 && bits == slot + 1) act(1, "过闸", state.copy(slot = slot + 1))
        gate(2, 0, .8f, phase == 1 && slot == 2 && bits == 2, bend)
    },
    Level("岔港") {
        begin(0, 2)
        val boat = at(Kind.BOAT, listOf(0, -2, 2, 0)[slot], listOf(1, 0, 0, -1)[slot], key = 1, on = phase > 0)
        at(Kind.LAMP, -3, 0, key = 2, on = has(0))
        at(Kind.LAMP, 3, 0, key = 3, on = has(1))
        stand = if (phase == 0) 0 else boat
        hint = when {
            phase == 0 -> "在南岸登船"
            slot == 1 || slot == 2 -> "捏合岸灯取火，再回到分岔口"
            bits != 3 -> "选择左右航道，把两岸火种带回"
            else -> "捏合船首，沿中线驶入北港"
        }
        when {
            phase == 0 -> act(1, "登船", State(1))
            slot == 0 && bits != 3 -> {
                act(2, "向左", state.copy(slot = 1))
                act(3, "向右", state.copy(slot = 2))
            }
            slot == 0 -> act(1, "入北港", state.copy(slot = 3))
            slot < 3 -> {
                if (!has(slot - 1)) act(slot + 1, "取火", state.copy(bits = bits or (1 shl (slot - 1))))
                act(1, "返航", state.copy(slot = 0))
            }
        }
        gate(0, -2, 0f, slot == 3 && bits == 3)
    },
    Level("镜帆") {
        begin(-3, 1)
        val a = at(Kind.BOAT, -2 + slot, 1, key = 1, on = phase == 1)
        val b = at(Kind.BOAT, 2 - slot, -1, key = 2, on = phase == 3)
        val joint = at(Kind.STAR, 0, 0, key = 3, on = slot == 2)
        stand = listOf(0, a, joint, b)[phase]
        hint = when (phase) {
            0 -> "一船靠左时登船，两船始终镜像移动"
            1 -> "让船在中轴两侧相会，登上星台"
            2 -> "两船相会时换乘二船"
            else -> "反向拉开镜帆，靠右岸进门"
        }
        if (phase == 0 && slot == 0) act(1, "登一船", State(1))
        else if (slot < 2) act(1, "合帆", state.copy(slot = slot + 1))
        if (phase == 2 && slot == 2) act(2, "登二船", state.copy(phase = 3))
        else if (slot > 0) act(2, "分帆", state.copy(slot = slot - 1))
        if (phase == 1 && slot == 2) act(3, "登星台", state.copy(phase = 2))
        gate(3, -1, 0f, phase == 3 && slot == 0)
    },
    Level("逆流") {
        begin(-3, 0)
        val boat = at(Kind.BOAT, listOf(-2, -1, 1, 2, 0)[slot], listOf(0, -1, -1, 0, 1)[slot], key = 1, on = phase > 0)
        at(Kind.SWITCH, 0, -2, .4f, 2, has(0))
        at(Kind.LAMP, 0, 2, key = 3, on = has(1))
        at(Kind.LAMP, -1, -2, key = 4, on = has(2))
        stand = if (phase == 0) 0 else boat
        val direction = if (has(0)) "逆行" else "顺行"
        hint = when {
            phase == 0 -> "登船 · 二号闸可切换水流方向"
            !has(1) -> "逆行到南灯取光 · 当前$direction"
            !has(2) -> "顺行到西北灯取光 · 当前$direction"
            else -> "逆流驶入东岸 · 当前$direction"
        }
        if (phase == 0) act(1, "登船", State(1)) else {
            act(1, direction, state.copy(slot = (slot + if (has(0)) 4 else 1) % 5))
            act(2, "换向", state.copy(bits = bits xor 1))
            if (slot == 4 && has(0) && !has(1)) act(3, "南灯", state.copy(bits = bits or 2))
            if (slot == 1 && !has(0) && has(1) && !has(2)) act(4, "北灯", state.copy(bits = bits or 4))
        }
        gate(3, 0, 0f, bits == 7 && slot == 3)
    }
)
