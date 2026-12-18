package com.gaaoge.monumentvalleyspace.content

import com.pico.spatial.core.ecs.CollisionComponent
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.HoverEffectComponent
import com.pico.spatial.core.ecs.InteractableComponent
import com.pico.spatial.core.ecs.ModelEntity
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.ecs.resource.MaterialCullingMode
import com.pico.spatial.core.ecs.resource.MeshModel
import com.pico.spatial.core.ecs.resource.MeshResource
import com.pico.spatial.core.ecs.resource.PhysicsMaterialResource
import com.pico.spatial.core.ecs.resource.ShapeResource
import com.pico.spatial.core.ecs.resource.UnlitMaterial
import com.pico.spatial.core.math.Color4
import com.pico.spatial.core.math.EulerAngles
import com.pico.spatial.core.math.Vector3
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

internal const val IVORY = 0xfff4d9
internal const val STONE = 0xeebfa9
internal const val SHADE = 0xbc94a3
internal const val JADE = 0x65b5ad
internal const val TEAL = 0x397f89
internal const val INK = 0x33465b
internal const val GOLD = 0xf3b362
internal const val MINT = 0xa4eee1
internal const val ROSE = 0xde716b
internal const val SNOW = 0xfffefa

internal val Entity.pose get() = requireNotNull(components[TransformComponent::class.java])

internal class Courtyard(val destination: Destination) {
    private val theme = destination.theme
    val chapter = if (destination.screen == Screen.PLAY) theme else Chapter.GALLERY
    val game = Crossing(chapter, destination.index)
    val level = game.level
    val root = Entity()
    val board = Entity()
    private val traveler by lazy { Entity() }
    private val figure by lazy { Entity() }
    private val head by lazy { Entity() }
    private val feet by lazy { List(2) { Entity() } }
    private var lastPoint = game.start
    private var stride = 0f
    private var movement = 0f
    private val targets = mutableMapOf<Long, Target>()
    private var greetingRequested = false
    // 旧实体销毁时 SDK 会关闭其网格，缓存不能跨场景共享。
    private val meshes = mutableMapOf<String, MeshResource>()
    private val paints = mutableMapOf<Int, UnlitMaterial>()
    private var previousYaw = Float.NaN
    private var previousScale = Float.NaN
    private var previousGlow = Float.NaN
    private var celebrationTime = -1f
    val fireworksActive get() = celebrationTime >= 0f
    private var cheerStart = -1f
    private lateinit var victoryTitle: Entity
    var cheering = false
        private set
    private val bursts by lazy {
        val colors = listOf(GOLD, SNOW, MINT, ROSE)
        List(5) { index ->
            val side = if (index % 2 == 0) -1f else 1f
            val wave = index / 2
            val group = if (index == 4) {
                Entity().place(board, game.goal.x, game.goal.y + 2.55f, game.goal.z)
            } else {
                Entity().place(board, game.goal.x + side * (.64f + wave * .48f),
                    game.goal.y + 1.45f + index * .24f, game.goal.z - wave * .38f)
            }
            group.enabled = false
            val sparks = List(16) { i ->
                group.block(0f, 0f, 0f, .058f, .092f, .058f, colors[(i + index) % colors.size]).pose
            }
            group to sparks
        }
    }
    private val animate: (Float) -> Unit

    fun target(entity: Entity?) = entity?.let { targets[it.getUUID()] }

    private fun Entity.highlight(action: Target, vararg shapes: ShapeResource) {
        components.set(CollisionComponent(shapes.toList(), PhysicsMaterialResource()))
        components.set(InteractableComponent())
        components.set(HoverEffectComponent())
        targets[getUUID()] = action
    }

    internal fun Entity.place(parent: Entity, x: Float, y: Float, z: Float): Entity {
        parent.addChild(this)
        pose.setPosition(Vector3(x, y, z))

        return this
    }

    private fun paint(rgb: Int) = paints.getOrPut(rgb) {
        val tone = when (theme) {
            Chapter.TIDE -> when (rgb) {
                STONE -> 0x719cc1
                SHADE -> 0x435889
                IVORY -> 0xd5f3f5
                JADE -> 0x5ac7d8
                TEAL -> 0x234369
                ROSE -> 0xe58c63
                else -> rgb
            }
            Chapter.LAMPS -> when (rgb) {
                STONE -> 0xc57b78
                SHADE -> 0x713d61
                IVORY -> 0xffdfae
                JADE -> 0xa04a64
                TEAL -> 0x542f55
                ROSE -> 0xff895c
                GOLD -> 0xffce65
                else -> rgb
            }
            else -> rgb
        }
        fun channel(shift: Int): Float {
            val value = ((tone shr shift) and 255) / 255f

            return value * value
        }

        UnlitMaterial.create().apply { setBaseColor(Color4(channel(16), channel(8), channel(0), 1f)) }
    }

    internal fun Entity.part(mesh: MeshResource, color: Int, x: Float, y: Float, z: Float, action: Target? = null): Entity {
        val model = ModelEntity(mesh, paint(color)).place(this, x, y, z)
        if (action != null) {
            model.createCollisionShapes(false)
            model.components.set(InteractableComponent())
            model.components.set(HoverEffectComponent())
            targets[model.getUUID()] = action
        }

        return model
    }

    internal fun Entity.block(x: Float, y: Float, z: Float, w: Float, h: Float, d: Float, color: Int, action: Target? = null) =
        part(meshes.getOrPut("b$w/$h/$d") { MeshResource.createBox(Vector3(w, h, d)) }, color, x, y, z, action)

    internal fun Entity.disc(x: Float, y: Float, z: Float, r: Float, h: Float, color: Int, action: Target? = null) =
        part(meshes.getOrPut("c$r/$h") { MeshResource.createCylinder(h, r) }, color, x, y, z, action)

    internal fun Entity.ring(x: Float, y: Float, z: Float, r: Float, thickness: Float, color: Int) =
        part(meshes.getOrPut("r$r/$thickness") { MeshResource.createTorus(r, r - thickness) }, color, x, y, z)

    internal fun Entity.orb(x: Float, y: Float, z: Float, r: Float, color: Int) =
        part(meshes.getOrPut("s$r") { MeshResource.createSphere(r) }, color, x, y, z)

    internal fun Entity.stone(x: Float, top: Float, z: Float, w: Float, h: Float, d: Float) {
        block(x, top - h / 2, z, w, h, d, STONE)
        // 固定局部明暗，让建筑旋转时仍能辨认不同朝向的切面。
        for (side in listOf(-1, 1)) {
            block(x + side * (w / 2 + .002f), top - h / 2, z, .005f, h, d, SHADE)
        }
        block(x, top - .012f, z, w + .01f, .026f, d + .01f, IVORY)
    }

    internal fun Entity.arch(x: Float, base: Float, z: Float, radius: Float, rise: Float, color: Int) {
        disc(x, base + rise, z, radius, .018f, color).pose.setEulerAngles(EulerAngles(pitch = 90f))
        block(x, base + rise / 2, z + .002f, radius * 2, rise, .018f, color)
    }

    internal fun tower(x: Float, y: Float, z: Float, height: Float) {
        val shaft = Entity().place(board, x, y, z)
        shaft.stone(0f, -.13f, 0f, .82f, height, .82f)
        shaft.block(0f, -.21f, 0f, .92f, .085f, .92f, SHADE)
        shaft.block(0f, -.29f, 0f, .88f, .075f, .88f, STONE)
        val base = -.13f - height
        shaft.stone(0f, base, 0f, .93f, .19f, .93f)
        shaft.block(0f, base - .31f, 0f, .68f, .24f, .68f, TEAL)
        shaft.block(0f, base - .5f, 0f, .46f, .14f, .46f, JADE)
        shaft.disc(0f, base - .68f, 0f, .048f, .22f, GOLD)
        for (side in 0..1) {
            val face = Entity().place(shaft, 0f, 0f, 0f)
            face.pose.setEulerAngles(EulerAngles(yaw = 90f * side))
            val sill = base + .26f
            face.arch(0f, sill, .424f, .23f, height - .85f, if (side == 0) SHADE else TEAL)
            face.arch(.032f, sill, .443f, .182f, height - .89f, INK)
            face.block(0f, sill, .467f, .55f, .055f, .14f, IVORY)
        }
    }

    private fun Entity.cloth(name: String, color: Int, rows: Int, sides: Int, closed: Boolean = false, sample: (Float, Float) -> Vector3) {
        paint(color).setCullingMode(MaterialCullingMode.NONE)
        val cached = meshes[name]
        if (cached != null) {
            part(cached, color, 0f, 0f, 0f)
            return
        }
        val vertices = ArrayList<Vector3>((rows + 1) * sides)
        val faces = ArrayList<Int>(rows * sides * 6)
        for (row in 0..rows) {
            for (column in 0 until sides) {
                vertices.add(sample(row.toFloat() / rows, column * 6.2831855f / sides))
                if (row < rows) {
                    val a = row * sides + column
                    val b = row * sides + (column + 1) % sides
                    faces.addAll(listOf(a, b, a + sides, b, b + sides, a + sides))
                }
            }
        }
        if (closed) {
            val top = rows * sides
            for (i in 1 until sides - 1) {
                faces.addAll(listOf(0, i, i + 1, top, top + i + 1, top + i))
            }
        }
        val model = MeshModel(vertices, faces)
        MeshModel.validateOrThrow(model)
        val mesh = MeshResource.createWithMeshModel(model, name = name)
        meshes[name] = mesh
        part(mesh, color, 0f, 0f, 0f)
    }

    private fun travelerModel(): List<Entity> {
        traveler.place(board, 0f, 0f, 0f)
        val shadow = if (destination.screen == Screen.COVER) board else traveler
        val size = if (destination.screen == Screen.COVER) 2.3f else 1f
        shadow.disc(0f, .009f * size, 0f, .115f, .009f, 0xb2a6ad).pose.setScaleVector(Vector3(size, size, .7f * size))
        figure.place(traveler, 0f, 0f, 0f)
        val arms = List(feet.size) { i ->
            val side = i * 2 - 1
            feet[i].place(traveler, .045f * side, .06f, 0f)
            feet[i].block(0f, 0f, 0f, .055f, .10f, .08f, 0x64828c)
            figure.block(.115f * side, .285f, 0f, .042f, .162f, .077f, 0xd4e7ec).also {
                it.pose.setEulerAngles(EulerAngles(roll = 14f * side))
            }
        }
        figure.cloth("PorcelainCoat", SNOW, 2, 5, true) { t, a ->
            val radius = if (t == 0f) .151f else if (t == 1f) .107f else .078f
            Vector3(radius * sin(a), .093f + .286f * t, radius * cos(a))
        }
        figure.cloth("FoldedMantle", 0xc6dee2, 1, 5, true) { t, a ->
            val radius = .177f - t * .105f
            Vector3(radius * sin(a), .326f + .107f * t + .034f * cos(a), radius * cos(a))
        }
        figure.block(0f, .367f, .165f, .039f, .039f, .018f, GOLD).pose.setEulerAngles(EulerAngles(roll = 45f))
        head.place(figure, 0f, .418f, 0f)
        head.cloth("IvoryKite", SNOW, 3, 5, true) { t, a ->
            val r = when {
                t < .25f -> .05f
                t < .5f -> .122f
                t < .9f -> .135f
                else -> .075f
            }
            Vector3(r * sin(a), .214f * t + .031f * sin(a) * t, r * cos(a) - .04f * t)
        }
        head.block(-.112f, .113f, -.044f, .026f, .102f, .095f, 0xc1d9e0)
            .pose.setEulerAngles(EulerAngles(roll = 12f))

        return arms
    }

    fun greet() {
        greetingRequested = true
    }

    fun prepareVictory() {
        victoryTitle = victoryText().also { it.enabled = false }
    }

    fun startCheer(time: Float) {
        if (cheerStart < 0f) {
            cheerStart = time
            cheering = true
        }
    }

    private fun welcome(): (Float) -> Unit {
        val arms = travelerModel()
        traveler.pose.setScaleVector(Vector3(2.3f, 2.3f, 2.3f))
        traveler.highlight(Target.TRAVELER,
            ShapeResource.createBox(Vector3(.41f, .68f, .38f)).offsetByTranslation(Vector3(0f, .32f, -.12f)))
        var action = (0..2).random()
        val reactions = intArrayOf(3, 4, 0, 1, 2)
        var next = 0
        var start = -1f

        return { time ->
            if (start < 0f) start = time
            if (cheering && action != 5) {
                action = 5
                start = cheerStart
            } else if (greetingRequested) {
                greetingRequested = false
                if (reactions[next] == action) next = (next + 1) % reactions.size
                action = reactions[next]
                next = (next + 1) % reactions.size
                start = time
            } else if (time - start >= 4.5f) {
                action = if (action < 3) (action + (1..2).random()) % 3 else (0..2).random()
                start = time
            }
            val t = time - start
            val lift = (t / .55f).coerceIn(0f, 1f) * ((3.2f - t) / .85f).coerceIn(0f, 1f)
            val amount = lift * lift * (3f - 2f * lift)
            val wave = if (action == 0) amount else 0f
            val bow = if (action == 1) amount else 0f
            val stretch = if (action == 2) amount else 0f
            val spin = if (action == 3) (t / 1.25f).coerceIn(0f, 1f) else 0f
            val cheer = if (action == 5) (t / 1.6f).coerceIn(0f, 1f) else 0f
            val bounce = abs(sin(cheer * 6.2831855f))
            val raised = if (action == 5) (t / .24f).coerceIn(0f, 1f) * ((2.1f - t) / .5f).coerceIn(0f, 1f) else 0f
            val jump = 4f * spin * (1f - spin) + bounce * (.68f + .32f * cheer)
            val step = if (action == 4) (t / 2.1f).coerceIn(0f, 1f) else 0f
            val sway = sin(step * 6.2831855f) * sin(step * 3.1415927f)
            val hop = abs(sin(step * 12.566371f))
            traveler.pose.setPosition(Vector3(.61f * sway, .45f * jump + .2f * hop, 0f))
            traveler.pose.setEulerAngles(EulerAngles(yaw = 360f * spin * spin * (3f - 2f * spin), roll = -24f * sway))
            feet.forEachIndexed { i, foot ->
                val side = i * 2 - 1
                foot.pose.setPosition(Vector3(side * (.045f + .035f * hop), .06f + .04f * jump, side * .055f * sway))
            }
            figure.pose.setPosition(Vector3(0f, .006f * sin(time * 2.1f) + .009f * stretch, 0f))
            figure.pose.setEulerAngles(EulerAngles(pitch = -21.80141f + 13f * bow))
            head.pose.setEulerAngles(EulerAngles(pitch = -3f + 12f * bow - 14f * stretch - 12f * raised, roll = -6f * wave))
            arms.forEachIndexed { i, arm ->
                val side = i * 2 - 1
                val angle = 14f + 68f * stretch + 95f * jump + 75f * hop + raised * (96f - 58f * bounce) +
                    if (i == 1) wave * (102f + 14f * sin(t * 10f)) else 0f
                // 绕肩部摆动，静止时保持关内手臂的位置。
                val radians = angle * .017453293f
                val x = .115f + .081f * (sin(radians) - sin(.2443461f))
                val y = .285f + .081f * (cos(.2443461f) - cos(radians))
                arm.pose.setPosition(Vector3(side * x, y, 0f))
                arm.pose.setEulerAngles(EulerAngles(roll = side * angle))
            }
            if (cheerStart >= 0f) {
                val elapsed = time - cheerStart - 1.6f
                if (elapsed >= 0f) {
                    val title = victoryTitle
                    if (!title.selfEnabled) title.enabled = true
                    val u = (elapsed / .42f).coerceIn(0f, 1f) - 1f
                    val size = (1f + 2.5f * u * u * u + 1.5f * u * u).coerceAtLeast(.001f)
                    title.pose.setScaleVector(Vector3(size, size, size))
                    title.pose.setPosition(Vector3(0f, 2.14f + .02f * sin(elapsed * 2f), -.856f))
                    if (elapsed >= .5f) cheering = false
                }
            }
        }
    }

    private fun walk(time: Float, dt: Float) {
        val p = game.traveler
        val distance = abs(p.x - lastPoint.x) + abs(p.z - lastPoint.z)
        lastPoint = p
        val speed = if (game.busy && dt > 0f) (distance / dt).coerceAtMost(1f) else 0f
        movement += (speed - movement) * (dt * 10f).coerceAtMost(1f)
        stride += distance * 9f
        val step = sin(stride) * movement
        figure.pose.setPosition(Vector3(0f, .007f * sin(time * 2.1f) + .018f * abs(step), 0f))
        figure.pose.setEulerAngles(EulerAngles(yaw = 8f + 18f * movement, roll = 4f * step))
        head.pose.setEulerAngles(EulerAngles(pitch = -4f + 3f * sin(time * 1.8f), yaw = 9f * sin(time)))
        feet.forEachIndexed { i, foot ->
            val side = i * 2 - 1
            foot.pose.setPosition(Vector3(.045f * side, .06f + .043f * (step * side).coerceAtLeast(0f), .08f * step * side))
        }
    }

    private fun Entity.island(accent: Int, scale: Float) {
        pose.setScaleVector(Vector3(scale, scale, scale))
        disc(0f, -.095f, 0f, .84f, .19f, IVORY)
        ring(0f, .004f, 0f, .807f, .018f, GOLD)
        disc(0f, -.21f, 0f, .846f, .04f, GOLD)
        disc(0f, -.31f, 0f, .775f, .16f, accent)
        disc(0f, -.49f, 0f, .615f, .2f, STONE)
        disc(0f, -.675f, 0f, .444f, .17f, SHADE)
        disc(0f, -.84f, 0f, .265f, .16f, accent)
        disc(0f, -.975f, 0f, .108f, .11f, GOLD)
    }

    private fun Entity.landmark(item: Chapter) {
        when (item) {
            Chapter.COURT -> {
                repeat(5) { i ->
                    val height = .13f * (i + 1)
                    block(-.54f + .19f * i, height / 2, .13f, .19f, height, .55f, 0x74bcb3)
                }
                for (x in listOf(.24f, .56f)) block(x, .55f, -.1f, .12f, 1.1f, .35f, IVORY)
                block(.4f, 1.11f, -.1f, .56f, .12f, .43f, GOLD)
            }
            Chapter.TIDE -> {
                disc(0f, .055f, 0f, .6f, .11f, 0x375680)
                ring(0f, .61f, -.13f, .52f, .058f, 0x74dce6).pose.setEulerAngles(EulerAngles(pitch = 90f))
                disc(0f, .61f, -.11f, .245f, .09f, GOLD).pose.setEulerAngles(EulerAngles(pitch = 90f))
                block(-.28f, .16f, .29f, .55f, .12f, .23f, 0xe58c63)
            }
            Chapter.LAMPS -> for (i in -1..1) {
                val h = if (i == 0) 1.02f else .55f
                val x = i * .46f
                block(x, h / 2, 0f, .32f, h, .35f, 0x8c3855)
                block(x, h - .18f, .19f, .13f, .23f, .043f, GOLD)
                block(x, h, 0f, .45f, .09f, .49f, 0x502d54)
                block(x, h + .11f, 0f, .29f, .13f, .32f, 0xf69769)
            }
            Chapter.GALLERY -> Unit
        }
    }

    private fun Entity.miniature(index: Int): Float {
        val pieces = Crossing(theme, index).pieces
        val cx = (pieces.minOf { it.position.x } + pieces.maxOf { it.position.x }) / 2
        val cz = (pieces.minOf { it.position.z } + pieces.maxOf { it.position.z }) / 2
        val base = pieces.minOf { it.position.y }
        val span = pieces.maxOf {
            val dx = abs(it.position.x - cx) + .455f
            val dz = abs(it.position.z - cz) + .455f
            sqrt(dx * dx + dz * dz)
        }
        val scale = .736f / span
        var top = 0f
        for (piece in pieces) {
            val x = (piece.position.x - cx) * scale
            val z = (piece.position.z - cz) * scale
            val height = .105f + (piece.position.y - base) * scale + if (piece.kind == Kind.GATE) .36f else 0f
            val color = when (piece.kind) {
                Kind.GATE -> GOLD
                Kind.START -> TEAL
                Kind.TILE -> STONE
                else -> JADE
            }
            top = maxOf(top, height)
            block(x, height / 2, z, .91f * scale, height, .91f * scale, color)
        }

        return top
    }

    private fun Entity.numberDots(index: Int) {
        repeat(index + 1) { n ->
            val angle = (n - index * .5f) * .164f
            orb(.84f * sin(angle), -.095f, .84f * cos(angle), .037f, INK)
        }
    }

    private val islands = mutableListOf<Entity>()
    private val badges = mutableListOf<Entity>()
    private val browsing = destination.screen == Screen.CHAPTERS
    private val islandCount = when (destination.screen) {
        Screen.CHAPTERS -> chapters.size
        Screen.LEVELS -> theme.levels.size
        else -> 0
    }

    fun prepareIsland(): Boolean {
        val i = islands.size
        if (i < islandCount) {
            val action = switches[i]
            val island = Entity().place(board, 0f, 0f, 0f)
            island.island(TEAL, if (browsing) 1.2f else 1.04f)
            island.numberDots(i)
            val height = if (browsing) {
                island.landmark(chapters[i])
                1.18f
            } else island.miniature(i)
            val badge = island.block(0f, 1.42f, 0f, .18f, .18f, .18f, GOLD)
            badge.pose.setEulerAngles(EulerAngles(roll = 45f))
            island.highlight(action,
                ShapeResource.createBox(Vector3(1.6f, .4f, 1.6f)).offsetByTranslation(Vector3(0f, -.2f, 0f)),
                ShapeResource.createBox(Vector3(.95f, .5f, .95f)).offsetByTranslation(Vector3(0f, -.65f, 0f)),
                ShapeResource.createBox(Vector3(1.42f, height, if (browsing) .8f else 1.42f))
                    .offsetByTranslation(Vector3(0f, height / 2, 0f)))
            badges.add(badge)
            islands.add(island)
        }

        return islands.size == islandCount
    }

    fun showProgress(completed: Int) {
        badges.forEachIndexed { i, badge ->
            badge.enabled = if (browsing) {
                chapters[i].levels.indices.all { completed and chapters[i].star(it) != 0 }
            } else {
                completed and theme.star(i) != 0
            }
        }
    }

    private fun archipelago(): (Float) -> Unit {
        return { time ->
            islands.forEachIndexed { i, island ->
                val col = i % 3 - 1
                val row = i / 3
                val x = col * (if (browsing) 2.94f else 2.51f)
                val y = if (browsing) -.05f else .73f - 1.37f * row
                val z = if (browsing) -.54f * abs(col) else row * 1.66f - .83f
                island.pose.setPosition(Vector3(x, y + .065f * sin(time * 1.2f + i), z))
                island.pose.setEulerAngles(EulerAngles(yaw = -8f + 4f * sin(time * .55f + i)))
            }
        }
    }

    init {
        root.pose.setPosition(Vector3(0f, 1.38f, -1.35f))
        root.pose.setEulerAngles(EulerAngles(pitch = 21.80141f))
        root.addChild(board)
        animate = when (destination.screen) {
            Screen.COVER -> {
                val base = Entity().place(board, 0f, 0f, 0f)
                base.island(JADE, 1.85f)
                welcome()
            }
            Screen.CHAPTERS, Screen.LEVELS -> archipelago()
            Screen.PLAY -> {
                travelerModel()
                buildStage()
            }
        }
    }

    fun celebrate() {
        celebrationTime = 0f
    }

    private fun updateCelebration(dt: Float) {
        if (celebrationTime < 0f) return
        celebrationTime += dt
        val interval = .4f
        val duration = 1.4f
        val finished = game.step != Crossing.Step.DONE || celebrationTime >= bursts.lastIndex * interval + duration
        bursts.forEachIndexed { index, (group, sparks) ->
            val t = (celebrationTime - index * interval) / duration
            val visible = !finished && t >= 0f && t < 1f
            if (group.selfEnabled != visible) group.enabled = visible
            if (visible) {
                val radius = t * (2f - t)
                val size = 1f - t * t
                sparks.forEachIndexed { i, pose ->
                    val angle = i * .3926991f + index * .22f
                    val reach = radius * (if (i % 2 == 0) .72f else .48f)
                    pose.setPosition(Vector3(reach * cos(angle), reach * sin(angle) - .42f * t * t,
                        .3f * radius * sin(3f * angle)))
                    pose.setScaleVector(Vector3(size, size, size))
                    pose.setEulerAngles(EulerAngles(roll = i * 22.5f + 90f + t * 105f))
                }
            }
        }
        if (finished) celebrationTime = -1f
    }

    fun render(time: Float, dt: Float, visibility: Float) {
        val playing = destination.screen == Screen.PLAY
        val scale = (if (playing) .14f * game.zoom else .147f) * visibility.coerceAtLeast(.001f)
        if (previousScale != scale) {
            board.pose.setScaleVector(Vector3(scale, scale, scale))
            root.pose.setPosition(Vector3(0f, 1.38f - .16f * (1f - visibility), -1.35f))
            previousScale = scale
        }
        if (playing && previousYaw != game.yaw) {
            board.pose.setEulerAngles(EulerAngles(yaw = game.yaw))
            previousYaw = game.yaw
        }
        animate(time)
        updateCelebration(dt)
        if (playing) {
            if (previousGlow != game.glow) {
                val size = 1f - game.glow * .99f
                traveler.pose.setScaleVector(Vector3(size, size, size))
                traveler.enabled = game.glow < 1f
                previousGlow = game.glow
            }
            val p = game.traveler
            traveler.pose.setPosition(Vector3(p.x, p.y, p.z))
            if (game.glow < 1f) walk(time, dt)
        }
    }
}
