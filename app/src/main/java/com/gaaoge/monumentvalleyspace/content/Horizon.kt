package com.gaaoge.monumentvalleyspace.content

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.ModelEntity
import com.pico.spatial.core.ecs.resource.BlendingMode
import com.pico.spatial.core.ecs.resource.MaterialCullingMode
import com.pico.spatial.core.ecs.resource.MeshModel
import com.pico.spatial.core.ecs.resource.MeshResource
import com.pico.spatial.core.ecs.resource.TextureResource
import com.pico.spatial.core.ecs.resource.UnlitMaterial
import com.pico.spatial.core.math.Color4
import com.pico.spatial.core.math.EulerAngles
import com.pico.spatial.core.math.Vector2
import com.pico.spatial.core.math.Vector3
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** @author gaoge */
internal class Horizon(parent: Entity, private val controls: Entity?) {
    private val sky = Entity()
    private val dome = panoramaMesh()
    private val textures = chapters.associateWith { TextureResource.create(paintSky(it)) }
    private val layers = chapters.associateWith { chapter ->
        val material = UnlitMaterial.create().apply {
            setCullingMode(MaterialCullingMode.NONE)
            setBaseColor(Color4(1f, 1f, 1f, 1f))
            setBaseColorTexture(textures.getValue(chapter))
        }
        ModelEntity(dome, material).apply {
            sky.addChild(this)
            enabled = chapter == Chapter.COURT
        }
    }
    private val blend = UnlitMaterial.create(BlendingMode.TRANSPARENT).apply {
        setCullingMode(MaterialCullingMode.NONE)
        setDepthWrite(false)
        setBaseColor(Color4(1f, 1f, 1f, 1f))
        setOpacity(0f)
    }
    private val overlay = ModelEntity(dome, blend)
    private val cloudBank = Entity()
    private val distant = Entity()
    private val stone = UnlitMaterial.create()
    private val light = UnlitMaterial.create()
    private val cloud = UnlitMaterial.create()
    private var theme = Chapter.COURT
    private val scenery = listOf(stone, light, cloud)
    private val palettes = mapOf(
        Chapter.COURT to intArrayOf(0xb2b7c3, 0xffe9c8, 0xffe4d7),
        Chapter.TIDE to intArrayOf(0x36567d, 0x89cada, 0x456c91),
        Chapter.LAMPS to intArrayOf(0x995674, 0xffce87, 0xdd8692)
    )
    private var blendingTo: Chapter? = null

    init {
        parent.addChild(sky)
        sky.pose.setPosition(Vector3(0f, 1.4f, 0f))
        sky.addChild(overlay)
        // 错开两层球面，避免深度冲突。
        overlay.pose.setScaleVector(Vector3(.995f, .995f, .995f))
        overlay.enabled = false
        sky.addChild(cloudBank)
        sky.addChild(distant)
        val ellipse = MeshResource.createSphere(1f)
        val box = MeshResource.createBox(Vector3(1f, 1f, 1f))
        val disc = MeshResource.createCylinder(1f, .5f)
        fun piece(base: Entity, mesh: MeshResource, material: UnlitMaterial, x: Float, y: Float, z: Float, w: Float, h: Float, depth: Float) {
            val model = ModelEntity(mesh, material)
            base.addChild(model)
            model.pose.setPosition(Vector3(x, y, z))
            model.pose.setScaleVector(Vector3(w, h, depth))
        }
        repeat(12) { i ->
            val a = i * .523599f
            val x = 3.64f * cos(a)
            val z = 3.64f * sin(a)
            val y = -1.18f - (i * 7 % 5) * .16f
            piece(cloudBank, ellipse, cloud, x, y, z, .79f, .057f, .49f)
            piece(cloudBank, ellipse, cloud, x + .16f, y + .054f, z, .38f, .055f, .27f)
        }
        // 中心区域留给可交互的关卡，两翼和后方保留空间视差。
        for (degrees in listOf(-132, -66, -39, 43, 78, 150)) {
            val a = (degrees * PI / 180).toFloat()
            val tower = Entity()
            distant.addChild(tower)
            tower.pose.setPosition(Vector3(3.85f * sin(a), -.68f + .21f * sin(5f * a), -3.85f * cos(a)))
            tower.pose.setEulerAngles(EulerAngles(yaw = -degrees.toFloat() + 18f))
            piece(tower, box, stone, 0f, -.45f, 0f, .35f, .9f, .35f)
            piece(tower, box, light, 0f, 0f, 0f, .43f, .055f, .43f)
            for (side in listOf(-1, 1)) piece(tower, box, stone, side * .139f, .184f, 0f, .061f, .34f, .19f)
            piece(tower, box, light, 0f, .36f, 0f, .415f, .06f, .31f)
            piece(tower, disc, stone, 0f, .43f, 0f, .22f, .09f, .22f)
            piece(tower, ellipse, light, 0f, .48f, 0f, .11f, .095f, .11f)
        }
        palette(theme, 1f)
    }

    private fun palette(target: Chapter, progress: Float) {
        val from = palettes.getValue(theme)
        val to = palettes.getValue(target)
        scenery.forEachIndexed { i, material ->
            fun channel(shift: Int): Float {
                val a = ((from[i] shr shift) and 255) / 255f
                val b = ((to[i] shr shift) and 255) / 255f

                return a * a * (1f - progress) + b * b * progress
            }
            material.setBaseColor(Color4(channel(16), channel(8), channel(0), 1f))
        }
    }

    fun update(virtual: Boolean, target: Chapter, progress: Float, time: Float) {
        if (sky.selfEnabled != virtual) sky.enabled = virtual
        if (target != theme) {
            if (virtual && progress < 1f) {
                if (blendingTo != target) {
                    controls?.enabled = false
                    blend.setBaseColorTexture(textures.getValue(target))
                    blendingTo = target
                }
                blend.setOpacity(progress)
                if (!overlay.selfEnabled) overlay.enabled = true
                palette(target, progress)
            } else {
                // 先接上不透明天空，再撤掉混合层和恢复面板。
                layers.getValue(target).enabled = true
                layers.getValue(theme).enabled = false
                palette(target, 1f)
                theme = target
                if (blendingTo != null) {
                    overlay.enabled = false
                    blendingTo = null
                    controls?.enabled = true
                }
            }
        }
        if (virtual) cloudBank.pose.setEulerAngles(EulerAngles(yaw = 3.4f * sin(time * .095f)))
    }
}

// 独立经纬坐标让画布中央对应正前方，接缝位于身后。
private fun panoramaMesh(): MeshResource {
    val points = mutableListOf<Vector3>()
    val uv = mutableListOf<Vector2>()
    val indices = mutableListOf<Int>()
    val columns = 96
    val rows = 48
    for (y in 0..rows) {
        val v = y.toFloat() / rows
        val latitude = (v * PI).toFloat()
        val r = if (y == 0 || y == rows) 0f else 4.85f * sin(latitude)
        for (x in 0..columns) {
            val u = x.toFloat() / columns
            val a = ((u - .5f) * 2 * PI).toFloat()
            points.add(Vector3(if (x == 0 || x == columns) 0f else r * sin(a), 4.85f * cos(latitude), -r * cos(a)))
            uv.add(Vector2(u, v))
            if (x < columns && y < rows) {
                val i = y * (columns + 1) + x
                val j = i + columns + 1
                if (y != 0) indices.addAll(listOf(i, j, i + 1))
                if (y != rows - 1) indices.addAll(listOf(i + 1, j, j + 1))
            }
        }
    }
    val model = MeshModel(points, indices, uv0 = uv)
    MeshModel.validateOrThrow(model)
    return MeshResource.createWithMeshModel(model, name = "CloudAtlasDome")
}

private fun paintSky(chapter: Chapter): Bitmap {
    val bitmap = Bitmap.createBitmap(2048, 1024, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    val random = Random(when (chapter) {
        Chapter.GALLERY -> 317
        Chapter.COURT -> 318
        Chapter.LAMPS -> 320
        Chapter.TIDE -> 319
    })
    val sea = chapter == Chapter.TIDE
    val dusk = chapter == Chapter.LAMPS
    val tones = when {
        sea -> intArrayOf(0x101636, 0x233865, 0x537db0, 0x9bdbdc, 0x45789b, 0x182949)
        dusk -> intArrayOf(0x33274e, 0x734470, 0xd37380, 0xffc78d, 0xbd6380, 0x512e56)
        else -> intArrayOf(0x5eabc3, 0x8acccb, 0xe1e7d5, 0xffe5c9, 0xf6bcae, 0xb994ae)
    }
    fun rgb(c: Int) = c or (255 shl 24)
    fun ink(c: Int, alpha: Int = 255) {
        paint.shader = null
        paint.color = rgb(c)
        paint.alpha = alpha
    }
    fun rect(x: Float, y: Float, w: Float, h: Float) = canvas.drawRect(x, y, x + w, y + h, paint)
    val glow = if (sea) 0xcaffff else 0xffedb6
    val sunX = if (dusk) 1238f else 821f
    val sunY = if (sea) 396f else 433f
    paint.shader = LinearGradient(0f, 0f, 0f, 1024f, IntArray(6) { rgb(tones[it]) },
        floatArrayOf(0f, .285f, .415f, .52f, .68f, 1f), Shader.TileMode.CLAMP)
    canvas.drawPaint(paint)
    paint.shader = RadialGradient(sunX, sunY, 184f, intArrayOf(rgb(glow), glow or (75 shl 24), glow),
        floatArrayOf(0f, .29f, 1f), Shader.TileMode.CLAMP)
    canvas.drawPaint(paint)
    ink(glow)
    canvas.drawCircle(sunX, sunY, if (sea) 33f else 42f, paint)
    if (sea) {
        ink(0x4a70a2)
        canvas.drawCircle(sunX + 13f, sunY - 9f, 29f, paint)
    }
    repeat(if (sea) 440 else 96) { i ->
        val x = random.nextFloat() * 2040 + 4f
        val y = random.nextFloat() * 280 + 160f
        ink(glow, random.nextInt(80, 235))
        canvas.drawCircle(x, y, random.nextFloat() * 1.25f + .36f, paint)
        if (i % 13 == 0) {
            rect(x - 3f, y - .48f, 6f, .96f)
            rect(x - .48f, y - 4f, .96f, 8f)
        }
    }
    repeat(3) { layer ->
        val path = Path()
        path.moveTo(0f, 690f)
        for (i in 0..64) {
            val a = (i % 64) * .09817477f
            val ridge = 505f + layer * 30f - 31f * sin(5f * a + layer) - 19f * cos(13f * a + layer) - 12f * sin(23f * a)
            path.lineTo(i * 32f, ridge)
        }
        path.lineTo(2048f, 690f)
        path.close()
        ink(if (sea) 0x223e67 else if (dusk) 0x783e67 else 0x789eaf, 58 + layer * 35)
        canvas.drawPath(path, paint)
    }
    val walls = if (sea) 0x223960 else if (dusk) 0x794364 else 0xa48f9e
    for (x in listOf(112f, 337f, 581f, 743f, 1301f, 1502f, 1768f, 1980f)) {
        val y = 444f + random.nextFloat() * 91f
        ink(walls, 210)
        if (sea) {
            rect(x - 4f, y, 8f, 575f - y)
            rect(x - 14f, y + 15f, 28f, 5f)
            ink(glow)
            rect(x - 6f, y, 12f, 14f)
            ink(walls)
            rect(x - 10f, y - 4f, 20f, 4f)
        } else if (dusk) {
            repeat(3) { n ->
                val w = 16f + n * 6f
                val top = y + n * 21f
                ink(walls)
                rect(x - w / 2, top, w, 23f)
                rect(x - w, top, 2f * w, 4f)
                ink(glow)
                for (i in -1..1) rect(x + i * 5f - 1, top + 7, 2f, 7f)
            }
            ink(walls)
            rect(x - 11f, y + 63f, 22f, 70f)
        } else {
            rect(x - 14f, y, 28f, 620f - y)
            canvas.drawCircle(x, y, 14f, paint)
            rect(x - 1f, y - 26f, 2f, 22f)
            rect(x - 75f, y + 34f, 150f, 8f)
            for (i in -3..3) rect(x + 23f * i - 3f, y + 40f, 6f, 112f)
            ink(glow)
            rect(x - 3f, y + 6f, 6f, 15f)
        }
    }
    ink(tones[4])
    if (sea) {
        // 海雾逐渐遮住山脚与灯塔底部，近海再过渡到深蓝。
        paint.shader = LinearGradient(0f, 488f, 0f, 1024f,
            intArrayOf(tones[3], tones[3] or (42 shl 24), tones[2] or (178 shl 24),
                rgb(tones[2]), rgb(tones[4]), rgb(tones[5])),
            floatArrayOf(0f, .06f, .12f, .16f, .315f, 1f), Shader.TileMode.CLAMP)
        rect(0f, 488f, 2048f, 536f)
    } else {
        paint.shader = LinearGradient(0f, 528f, 0f, 1024f,
            intArrayOf(tones[3], rgb(tones[4]), rgb(tones[5])), floatArrayOf(0f, .26f, 1f), Shader.TileMode.CLAMP)
        rect(0f, 528f, 2048f, 496f)
    }
    if (sea) repeat(370) {
        val y = 530f + random.nextFloat() * 272f
        val x = if (it % 4 == 0) sunX + (random.nextFloat() - .5f) * (y - 460f) else random.nextFloat() * 1960f
        val strength = ((y - 530f) / 64f).coerceIn(0f, 1f)
        ink(glow, (random.nextInt(26, 142) * strength).toInt())
        rect(x, y, 6f + random.nextFloat() * 68f, 1.4f)
    } else repeat(95) { i ->
        val x = random.nextFloat() * 2048f
        val y = 539f + random.nextFloat() * 230f
        val r = 27f + random.nextFloat() * 100f
        ink(if (dusk) 0xffb493 else 0xfff1dd, 50 + i % 7 * 9)
        for (shift in listOf(-2048f, 0f, 2048f)) {
            val cx = x + shift
            canvas.drawOval(cx - r, y, cx + r, y + 15f, paint)
            canvas.drawOval(cx - r * .51f, y - 12f, cx + r * .6f, y + 9f, paint)
        }
    }
    if (dusk) repeat(36) {
        val x = random.nextFloat() * 2010f + 19f
        val y = 340f + random.nextFloat() * 205f
        if (x !in 886f..1162f) {
            ink(0xff9560)
            canvas.drawRoundRect(x - 4f, y - 6f, x + 4f, y + 6f, 2f, 2f, paint)
            ink(glow)
            rect(x - 2f, y - 4f, 4f, 8f)
        }
    }
    return bitmap
}
