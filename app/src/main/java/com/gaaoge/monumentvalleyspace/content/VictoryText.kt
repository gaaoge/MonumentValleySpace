package com.gaaoge.monumentvalleyspace.content

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.resource.MeshModel
import com.pico.spatial.core.ecs.resource.MeshResource
import com.pico.spatial.core.math.EulerAngles
import com.pico.spatial.core.math.Vector3

/** @author gaoge@corp.netease.com */
internal fun Courtyard.victoryText(): Entity {
    val title = Entity().place(board, 0f, 0f, 0f)
    title.pose.setEulerAngles(EulerAngles(pitch = -21.80141f))
    val text = "恭喜通关"
    val bitmap = Bitmap.createBitmap(320, 80, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val brush = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.DEFAULT_BOLD
        textSize = 68f
        textAlign = Paint.Align.CENTER
        color = android.graphics.Color.WHITE
    }
    val baseline = 40f - (brush.ascent() + brush.descent()) / 2f
    val pixels = IntArray(bitmap.width * bitmap.height)

    // 将每行连续的字形像素挤出为棱柱，同色笔画合并为一个网格。
    fun layer(name: String, color: Int, front: Float, back: Float, stroke: Float) {
        bitmap.eraseColor(0)
        brush.style = if (stroke > 0f) Paint.Style.FILL_AND_STROKE else Paint.Style.FILL
        brush.strokeWidth = stroke
        text.forEachIndexed { i, ch -> canvas.drawText(ch.toString(), 40f + i * 80f, baseline, brush) }
        bitmap.getPixels(pixels, 0, 320, 0, 0, 320, 80)
        val points = ArrayList<Vector3>()
        val faces = ArrayList<Int>()
        val triangles = intArrayOf(0,1,2, 0,2,3, 4,6,5, 4,7,6, 0,4,5, 0,5,1,
            1,5,6, 1,6,2, 2,6,7, 2,7,3, 3,7,4, 3,4,0)
        for (row in 0 until 80) {
            var x = 0
            fun filled() = x < 320 && (pixels[row * 320 + x] ushr 24) >= 128
            while (x < 320) {
                while (x < 320 && !filled()) x++
                val start = x
                while (filled()) x++
                if (x == start) break
                val left = (start - 160) * .007f
                val right = (x - 160) * .007f
                val top = (40 - row) * .007f
                val bottom = top - .007f
                val base = points.size
                for (z in floatArrayOf(front, back)) {
                    points.add(Vector3(left, bottom, z))
                    points.add(Vector3(right, bottom, z))
                    points.add(Vector3(right, top, z))
                    points.add(Vector3(left, top, z))
                }
                triangles.forEach { faces.add(base + it) }
            }
        }
        val model = MeshModel(points, faces)
        MeshModel.validateOrThrow(model)
        title.part(MeshResource.createWithMeshModel(model, name = name), color, 0f, 0f, 0f)
    }

    layer("VictoryOutline", INK, 0f, -.075f, 5f)
    layer("VictoryGold", 0xffdc83, .018f, .001f, 0f)
    bitmap.recycle()
    for (side in listOf(-1, 1)) {
        title.block(side * 1.23f, 0f, 0f, .115f, .115f, .065f, GOLD)
            .pose.setEulerAngles(EulerAngles(roll = 45f))
    }

    return title
}
