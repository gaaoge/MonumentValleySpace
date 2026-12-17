package com.gaaoge.monumentvalleyspace.content

import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.math.EulerAngles
import com.pico.spatial.core.math.Vector3
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** @author gaoge@corp.netease.com */
internal fun Courtyard.buildStage(): (Float) -> Unit {
    val backdrop = when (chapter) {
        Chapter.COURT -> arcade()
        Chapter.TIDE -> lagoon()
        Chapter.LAMPS -> festival()
        Chapter.GALLERY -> return {}
    }
    val models = game.pieces.map { piece -> buildPiece(piece) }

    return { time ->
        backdrop(time)
        val pieces = game.pieces
        models.forEachIndexed { i, draw -> draw(pieces[i], time) }
    }
}

private fun Courtyard.buildPiece(piece: Piece): (Piece, Float) -> Unit {
    val p = piece.position
    val base = Entity().place(board, p.x, p.y, p.z)
    val active = Entity().place(base, 0f, 0f, 0f)
    val action = piece.target
    val light = when (chapter) {
        Chapter.COURT -> MINT
        Chapter.TIDE -> IVORY
        else -> GOLD
    }
    var animate: ((Float) -> Unit)? = null
    when (piece.kind) {
        Kind.GATE -> animate = portal(base, active, action, light)
        Kind.START -> {
            base.block(0f, -.107f, 0f, .99f, .214f, .99f, IVORY, action)
            base.block(0f, -.26f, 0f, .83f, .096f, .83f, SHADE)
            base.ring(0f, .009f, 0f, .334f, .026f, JADE)
            active.ring(0f, .014f, 0f, .29f, .024f, light)
            base.disc(0f, -.4f, 0f, .305f, .19f, TEAL)
        }
        Kind.TILE -> {
            base.block(0f, -.088f, 0f, .987f, .176f, .987f, IVORY, action)
            base.block(0f, -.201f, 0f, .934f, .057f, .934f, SHADE)
            active.block(0f, .006f, 0f, .78f, .012f, .78f, light)
            when (chapter) {
                Chapter.COURT -> base.stone(0f, -.235f, 0f, .74f, .33f, .74f)
                Chapter.TIDE -> base.disc(0f, -.32f, 0f, .399f, .18f, TEAL)
                else -> base.block(0f, -.32f, 0f, .7f, .18f, .7f, ROSE)
            }
        }
        Kind.BRIDGE -> {
            base.block(0f, -.067f, 0f, 1f, .134f, .45f, GOLD, action)
            base.disc(0f, -.24f, 0f, .18f, .225f, TEAL)
            base.disc(0f, -.38f, 0f, .13f, .055f, STONE)
            for (side in listOf(-1f, 1f)) {
                base.block(side * .406f, .004f, 0f, .126f, .008f, .038f, INK)
                active.block(0f, .009f, side * .197f, 1f, .022f, .05f, light)
            }
            if (chapter == Chapter.COURT && game.index == 5) {
                repeat(8) { i ->
                    val a = .7853982f * i
                    base.block(.284f * cos(a), -.218f, .284f * sin(a), .137f, .091f, .077f, ROSE)
                        .pose.setEulerAngles(EulerAngles(yaw = -45f * i))
                }
                base.disc(0f, -.22f, 0f, .245f, .106f, ROSE)
            }
        }
        Kind.BOAT -> {
            base.disc(0f, -.079f, 0f, .496f, .158f, ROSE, action)
            base.disc(0f, -.222f, 0f, .42f, .13f, TEAL)
            base.disc(0f, -.324f, 0f, .24f, .079f, GOLD)
            base.ring(0f, .006f, 0f, .465f, .028f, IVORY)
            active.ring(0f, .017f, 0f, .407f, .058f, light)
            val wake = base.ring(0f, -.376f, 0f, .48f, .026f, MINT)
            animate = { time ->
                val w = .95f + .147f * sin(time * 2.8f)
                wake.pose.setScaleVector(Vector3(w, 1f, w))
            }
        }
        Kind.LIFT -> {
            base.disc(0f, -.09f, 0f, .5f, .18f, ROSE, action)
            base.disc(0f, -.236f, 0f, .38f, .11f, TEAL)
            base.disc(0f, -.36f, 0f, .26f, .14f, GOLD)
            base.ring(0f, .006f, 0f, .4f, .033f, IVORY)
            active.ring(0f, .011f, 0f, .34f, .034f, light)
            for (i in -1..1 step 2) {
                base.block(i * .063f, .012f, -.278f, .16f, .017f, .038f, IVORY)
                    .pose.setEulerAngles(EulerAngles(yaw = -i * 33f))
            }
        }
        Kind.LAMP, Kind.SWITCH, Kind.STAR -> {
            val lamp = piece.kind == Kind.LAMP
            val star = piece.kind == Kind.STAR
            val color = if (lamp) TEAL else if (star) STONE else JADE
            base.block(0f, -.114f, 0f, .98f, .228f, .98f, color, action)
            base.block(0f, -.258f, 0f, .843f, .06f, .843f, SHADE)
            base.disc(0f, -.356f, 0f, .231f, .136f, INK)
            base.disc(0f, .005f, 0f, .369f, .015f, INK)
            active.disc(0f, .017f, 0f, .349f, .014f, light)
            active.block(0f, -.092f, 0f, .994f, .062f, .994f, light)
            if (star) {
                for (angle in listOf(0f, 45f)) {
                    base.block(0f, .029f, 0f, .398f, .018f, .398f, ROSE)
                        .pose.setEulerAngles(EulerAngles(yaw = angle))
                }
            } else if (lamp) {
                base.ring(0f, .017f, 0f, .404f, .034f, ROSE)
                active.disc(0f, -.426f, 0f, .14f, .099f, light)
            } else {
                for (s in listOf(-1f, 1f)) base.block(s * .425f, .006f, 0f, .036f, .012f, .43f, IVORY)
            }
        }
    }
    if (piece.label > 0) {
        val stride = if (piece.kind == Kind.BRIDGE) .088f else .118f
        val rows = if (piece.label > 3) 2 else 1
        val columns = (piece.label + rows - 1) / rows
        val y = if (piece.kind == Kind.STAR) .048f else .033f
        base.block(0f, y, 0f, stride * (columns + .35f), .022f, stride * (rows + .38f), INK)
        repeat(piece.label) { i ->
            val row = i / columns
            val width = minOf(columns, piece.label - row * columns)
            base.disc((i % columns - (width - 1) * .5f) * stride, y + .015f,
                (row - (rows - 1) * .5f) * stride, stride * .317f, .011f, SNOW)
        }
    }
    var x = p.x
    var y = p.y
    var z = p.z
    var angle = piece.angle
    if (angle != 0f) base.pose.setEulerAngles(EulerAngles(yaw = angle))
    var lit = piece.lit
    active.enabled = lit

    return { state, time ->
        val q = state.position
        if (q.x != x || q.y != y || q.z != z) {
            x = q.x
            y = q.y
            z = q.z
            base.pose.setPosition(Vector3(x, y, z))
        }
        if (angle != state.angle) {
            angle = state.angle
            base.pose.setEulerAngles(EulerAngles(yaw = angle))
        }
        if (lit != state.lit) {
            lit = state.lit
            active.enabled = lit
        }
        animate?.invoke(time)
    }
}

private fun Courtyard.portal(base: Entity, active: Entity, action: Target?, light: Int): (Float) -> Unit {
    base.block(0f, -.107f, 0f, .99f, .214f, .99f, IVORY, action)
    base.block(0f, -.27f, 0f, .864f, .112f, .864f, SHADE)
    val end = game.goal
    val nearest = game.pieces.filter { it.kind != Kind.GATE }.minBy { tile ->
        abs(tile.position.x - end.x) + abs(tile.position.z - end.z)
    }.position
    val alongX = when (chapter) {
        Chapter.TIDE -> game.index != 2 && game.index != 3
        Chapter.LAMPS -> game.index != 2
        else -> abs(nearest.x - end.x) > abs(nearest.z - end.z)
    }
    val frame = Entity().place(base, 0f, 0f, 0f)
    if (alongX) frame.pose.setEulerAngles(EulerAngles(yaw = 90f))
    val unit = minOf(1f, (2.18f - end.y) / 1.32f).coerceAtLeast(.81f)
    frame.pose.setScaleVector(Vector3(1f, unit, 1f))
    for (s in listOf(-1f, 1f)) {
        frame.block(s * .4f, .45f, 0f, .126f, .9f, .18f, STONE, action)
        frame.block(s * .4f, .13f, 0f, .164f, .26f, .22f, TEAL)
        frame.block(s * .4f, .835f, 0f, .17f, .079f, .222f, GOLD)
    }
    when (chapter) {
        Chapter.COURT -> {
            frame.stone(0f, 1f, 0f, .985f, .104f, .406f)
            frame.orb(0f, 1f, 0f, .305f, JADE).pose.setScaleVector(Vector3(1f, .78f, .69f))
            frame.disc(0f, 1.258f, 0f, .024f, .17f, GOLD)
        }
        Chapter.TIDE -> {
            frame.ring(0f, .627f, 0f, .515f, .066f, MINT).pose.setEulerAngles(EulerAngles(pitch = 90f))
            frame.orb(0f, 1.16f, 0f, .086f, GOLD)
        }
        else -> {
            repeat(3) { i ->
                frame.block(0f, .947f + i * .114f, 0f, 1.13f - i * .32f, .12f, .526f - i * .122f,
                    if (i == 1) ROSE else TEAL)
            }
        }
    }
    active.ring(0f, .014f, 0f, .354f, .058f, light)
    val crystal = active.block(0f, .5f, 0f, .232f, .232f, .232f, light, action)
    val halo = active.ring(0f, .5f, 0f, .267f, .022f, GOLD)
    halo.pose.setEulerAngles(EulerAngles(pitch = 90f, yaw = if (alongX) 90f else 0f))

    return { time ->
        val glow = game.glow
        if (active.selfEnabled) {
            crystal.pose.setEulerAngles(EulerAngles(pitch = 35f, yaw = time * 62f, roll = 45f))
            val size = 1f + .07f * sin(time * 3f) + 1.47f * glow
            halo.pose.setScaleVector(Vector3(size, size, size))
        }
    }
}

private fun Courtyard.arcade(): (Float) -> Unit {
    val start = game.start
    val goal = game.goal
    for (p in listOf(start, goal)) {
        val height = p.y + 1.44f
        if (height >= 1f) tower(p.x, p.y - .16f, p.z, height)
        else board.stone(p.x, p.y - .34f, p.z, .72f, .38f, .72f)
    }
    when (game.index) {
        0 -> {
            // 隐入台面下的层层券脚，留出中庭视错觉通道。
            repeat(4) { i ->
                board.stone(-2f, -.59f - i * .32f, 0f, .74f - i * .12f, .31f, .7f - i * .12f)
            }
            board.disc(1f, -1.793f, -2f, .14f, 1.04f, TEAL)
            board.ring(1f, -1.275f, -2f, .329f, .054f, GOLD)
        }
        1 -> {
            board.block(-.5f, -.53f, 2f, 1.32f, .123f, .123f, TEAL)
            board.block(0f, -.53f, 1.5f, .123f, .123f, 1.32f, TEAL)
            board.disc(0f, -.573f, 2f, .235f, .26f, GOLD)
            for (x in listOf(0f, 2f)) {
                board.stone(x, -.57f, 0f, .56f, 1.64f, .55f)
                board.arch(x, -1.94f, .29f, .145f, .61f, SHADE)
            }
            board.stone(1f, -1.97f, 0f, 2.72f, .31f, .68f)
        }
        2 -> {
            val fulcrum = Entity().place(board, -.5f, -1.46f, 0f)
            fulcrum.pose.setEulerAngles(EulerAngles(yaw = 63.435f))
            board.disc(-.5f, -1.895f, 0f, .175f, .87f, TEAL)
            board.disc(-.5f, -2.37f, 0f, .48f, .112f, GOLD)
            val beam = fulcrum.block(0f, 0f, 0f, 2.51f, .106f, .24f, GOLD)
            val left = game.pieces.indexOfFirst { it.kind == Kind.LIFT }
            var height = Float.NaN
            return {
                val y = game.pieces[left].position.y
                if (height != y) {
                    height = y
                    beam.pose.setEulerAngles(EulerAngles(roll = -y * 36f))
                }
            }
        }
        3 -> {
            for (x in -2..1) board.block(x.toFloat(), -.645f, 0f, .068f, .075f, 2.5f, TEAL)
            for (z in -1..1) board.block(-.5f, -.568f, z.toFloat(), 3.52f, .071f, .068f, GOLD)
            for (x in listOf(-2f, 2f)) board.stone(x, -.04f, x, .52f, 1.55f, .52f)
        }
        4 -> {
            for (star in game.pieces.filter { it.kind == Kind.STAR }) {
                val p = star.position
                board.ring(p.x, p.y - .51f, p.z, .38f, .036f, GOLD)
                board.disc(p.x, p.y - .62f, p.z, .044f, .26f, TEAL)
            }
        }
        5 -> {
            for (x in listOf(-1f, 1f)) {
                board.stone(x, -.59f, -1f, .5f, 1.34f, .48f)
                board.ring(x, -1.16f, -.73f, .418f, .052f, GOLD).pose.setEulerAngles(EulerAngles(pitch = 90f))
            }
            board.block(0f, -1.96f, -1f, 2.85f, .22f, .65f, TEAL)
            board.block(-1f, -1.96f, .16f, .58f, .22f, 1.66f, TEAL)
            board.stone(-1f, -.57f, 1f, .5f, 1.49f, .48f)
        }
    }
    return {}
}

private fun Courtyard.lagoon(): (Float) -> Unit {
    val sea = if (game.index == 2) -1.47f else -.744f
    val radius = if (game.index == 2) 2.69f else 3.36f
    val lake = Entity().place(board, 0f, sea, 0f)
    lake.disc(0f, -.12f, 0f, radius, .22f, TEAL)
    lake.disc(0f, -.29f, 0f, radius - .22f, .145f, INK)
    lake.ring(0f, .003f, 0f, radius - .112f, .033f, JADE)
    for (p in listOf(game.start, game.goal)) {
        val h = p.y - sea - .31f
        board.disc(p.x, sea + h / 2f, p.z, .341f, h, JADE)
        board.disc(p.x, sea - .15f, p.z, .414f, .328f, GOLD)
        board.ring(p.x, sea + .016f, p.z, .53f, .024f, MINT)
    }
    fun buoy(x: Float, z: Float) {
        lake.ring(x, .03f, z, .236f, .027f, JADE)
        lake.disc(x, .084f, z, .098f, .152f, IVORY)
        lake.orb(x, .184f, z, .061f, GOLD)
    }
    when (game.index) {
        0 -> {
            board.ring(0f, .7f, -2.64f, 1.08f, .067f, MINT).pose.setEulerAngles(EulerAngles(pitch = 90f))
            for (s in listOf(-1f, 1f)) board.disc(s * .834f, -.43f, -2.64f, .095f, 1.02f, JADE)
            buoy(-2f, 1f)
            buoy(0f, -1f)
            buoy(2f, -1f)
        }
        1 -> {
            lake.block(-2f, .014f, 1f, .044f, .019f, 2f, MINT)
            lake.block(1f, .014f, -1f, 2.82f, .019f, .044f, GOLD).pose.setEulerAngles(EulerAngles(yaw = 45f))
            for (p in listOf(-2f to 2f, -2f to 0f, 0f to 0f, 2f to -2f)) buoy(p.first, p.second)
            board.disc(-1f, -.572f, 0f, .17f, .281f, STONE)
        }
        2 -> {
            for (s in listOf(-1f, 1f)) {
                board.block(s * .5f, -.65f, .28f, .156f, 1.865f, .156f, TEAL)
                for (i in -1..1) board.block(s * .5f, .8f * i, .372f, .221f, .043f, .056f, GOLD)
                lake.block(0f, .015f, 1f + s * .61f, 3.42f, .056f, .094f, MINT)
            }
            for (x in -1..1) buoy(x.toFloat(), 1f)
        }
        3 -> {
            lake.block(0f, .01f, 0f, 4.05f, .025f, .027f, JADE)
            lake.block(0f, .01f, 0f, .027f, .025f, 2.15f, MINT)
            for (s in listOf(-1f, 1f)) {
                buoy(s * 2f, 0f)
                buoy(0f, s)
                lake.ring(s * 3f, .02f, 0f, .46f, .04f, GOLD)
            }
            lake.ring(0f, .045f, 0f, .62f, .041f, GOLD)
        }
        4 -> {
            for (s in listOf(-1f, 1f)) {
                lake.block(s, .02f, -s, 2.56f, .056f, .068f, MINT)
                for (i in 0..2) buoy(i * s, -s)
                val sail = Entity().place(lake, s * 2.14f, 0f, s * 1.44f)
                sail.disc(0f, .78f, 0f, .037f, 1.56f, GOLD)
                repeat(5) { i ->
                    val w = .09f * (5 - i)
                    sail.block(-s * w / 2f, .67f + i * .176f, 0f, w, .174f, .048f, IVORY)
                }
            }
        }
        5 -> {
            for (p in listOf(-2f to 0f, -1f to -1f, 1f to -1f, 2f to 0f, 0f to 1f)) buoy(p.first, p.second)
            val current = Entity().place(lake, 0f, .064f, 0f)
            current.ring(0f, 0f, 0f, .716f, .045f, JADE)
            repeat(5) { i ->
                val a = i * 1.2566371f
                current.orb(.693f * cos(a), 0f, .693f * sin(a), .072f, MINT)
            }
            val control = game.pieces.indexOfFirst { it.kind == Kind.SWITCH }
            var last = 0f
            var angle = 0f
            return { time ->
                angle += (time - last) * if (game.pieces[control].lit) 33f else -33f
                last = time
                current.pose.setEulerAngles(EulerAngles(yaw = angle))
            }
        }
    }
    return {}
}

private fun Courtyard.festival(): (Float) -> Unit {
    val garden = Entity().place(board, 0f, -1.68f, 0f)
    fun lantern(x: Float, z: Float, h: Float) {
        garden.block(x, h / 2, z, .096f, h, .096f, TEAL)
        garden.block(x, h, z, .367f, .48f, .367f, ROSE)
        garden.block(x, h, z + .19f, .182f, .326f, .026f, GOLD)
        garden.block(x, h + .29f, z, .59f, .114f, .59f, INK)
        garden.block(x, h + .4f, z, .35f, .11f, .35f, TEAL)
        garden.disc(x, h + .522f, z, .043f, .15f, GOLD)
    }
    fun terrace(x: Float, z: Float, w: Float, d: Float) {
        garden.block(x, -.1f, z, w, .2f, d, SHADE)
        garden.block(x, -.248f, z, w - .14f, .097f, d - .14f, TEAL)
        garden.block(x, -.329f, z, w - .32f, .065f, d - .32f, GOLD)
    }
    when (game.index) {
        0 -> {
            terrace(0f, 0f, 5.21f, 1.39f)
            for (x in -1..1) garden.disc(x.toFloat(), .26f, 0f, .21f, .52f, TEAL)
            for (s in listOf(-1f, 1f)) lantern(2f * s, -.61f, 2.21f)
        }
        1 -> {
            terrace(-1f, 1f, 3f, 1f)
            terrace(.5f, 0f, 2f, 1f)
            terrace(1.5f, -1f, 2f, 1f)
            for (i in 0..2) {
                garden.ring(-1.36f, 1.46f, -1.47f, .44f + .252f * i, .035f, if (i == 1) ROSE else GOLD)
                    .pose.setEulerAngles(EulerAngles(pitch = 90f))
            }
            lantern(-2.52f, -1.47f, 2.31f)
        }
        2 -> {
            garden.disc(0f, -.13f, 0f, 2.62f, .242f, TEAL)
            garden.ring(0f, .018f, 0f, 2.38f, .065f, ROSE)
            for (s in listOf(-1f, 1f)) {
                lantern(1.64f * s, -1.46f, 2.09f)
                lantern(1.64f * s, 1.46f, .918f)
            }
            for (i in 0..3) garden.block(0f, .025f + i * .012f, 0f, 4.42f, .014f, .046f, GOLD)
                .pose.setEulerAngles(EulerAngles(yaw = 45f * i))
        }
        3 -> {
            terrace(0f, .5f, 3.26f, 2.42f)
            for (i in -1..1) {
                lantern(i.toFloat(), -.694f, if (i == 0) 2.59f else 2.18f)
                garden.block(i.toFloat(), .635f, .5f, .438f, 1.27f, 1.54f, TEAL)
            }
            garden.block(0f, 1.82f, -.694f, 2.94f, .063f, .068f, GOLD)
        }
        4 -> {
            terrace(-1.5f, -1f, 2f, 1f)
            terrace(-.5f, 0f, 2f, 1f)
            terrace(1f, 1f, 3f, 1f)
            for (i in 0..2) {
                val h = 1.68f + .62f * (i - 1)
                garden.block(1.15f + i * .62f, h / 2f, -1f, .54f, h, .57f, TEAL)
                garden.block(1.15f + i * .62f, h, -1f, .556f, .054f, .584f, if (i == 1) GOLD else ROSE)
            }
        }
        5 -> {
            terrace(0f, 0f, 4.9f, 3.38f)
            for (s in listOf(-1f, 1f)) {
                lantern(s * 2f, 1f, 1.06f)
                lantern(s * 2f, -1.65f, 2.55f)
            }
            val wheel = Entity().place(garden, 0f, 1.975f, -2.35f)
            wheel.ring(0f, 0f, 0f, 1.37f, .033f, GOLD).pose.setEulerAngles(EulerAngles(pitch = 90f))
            for (i in 0..5) {
                val a = 1.0471976f * i
                wheel.block(1.35f * cos(a), 1.35f * sin(a), 0f, .182f, .182f, .091f, GOLD)
                    .pose.setEulerAngles(EulerAngles(roll = 45f))
            }
            return { time -> wheel.pose.setEulerAngles(EulerAngles(roll = time * 5f)) }
        }
    }
    return {}
}
