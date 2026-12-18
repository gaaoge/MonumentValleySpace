package com.gaaoge.monumentvalleyspace.content

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pico.spatial.ui.design.Text

/** @author gaoge */
private val ink = Color(0xFF243E5B)
private val gold = Color(0xFFF9C878)
private val ivory = Color(0xFFFFFEF7)

private val Chapter.tint: Color
    get() = when (this) {
        Chapter.COURT -> Color(0xFF216D72)
        Chapter.TIDE -> Color(0xFF37548C)
        Chapter.LAMPS -> Color(0xFF924A60)
        Chapter.GALLERY -> Color(0xFF26697F)
    }

private fun slab(w: Float, h: Float, cut: Float, y: Float, inset: Float = 0f) = Path().apply {
    moveTo(inset + cut, y)
    lineTo(w - inset - cut, y)
    lineTo(w - inset, y + cut)
    lineTo(w - inset, y + h - cut)
    lineTo(w - inset - cut, y + h)
    lineTo(inset + cut, y + h)
    lineTo(inset, y + h - cut)
    lineTo(inset, y + cut)
    close()
}

internal fun Modifier.islandPanel(page: Destination): Modifier = drawWithCache {
    val w = size.width
    val h = size.height - 18.dp.toPx()
    val cut = 30.dp.toPx()
    val base = slab(w, h, cut, 18.dp.toPx(), 14.dp.toPx())
    val band = slab(w, h, cut, 13.dp.toPx(), 10.dp.toPx())
    val rim = slab(w, h, cut, 9.dp.toPx())
    val face = slab(w, h, cut, 0f)
    val trim = slab(w, h - 14.dp.toPx(), 26.dp.toPx(), 7.dp.toPx(), 7.dp.toPx())
    val chapter = if (page.screen == Screen.PLAY || page.screen == Screen.LEVELS) page.theme else Chapter.GALLERY
    val stone = Brush.verticalGradient(listOf(ivory, Color(0xFFFFF6E2), Color(0xFFF3DFD1)))
    val shadow = Brush.horizontalGradient(listOf(ink, chapter.tint, ink))
    val bevel = Brush.horizontalGradient(listOf(Color(0xFFD6B0AE), Color(0xFFF7E2C7), Color(0xFFB89AB1)))

    onDrawBehind {
        drawPath(base, shadow)
        drawPath(band, gold)
        drawPath(rim, bevel)
        drawPath(face, stone)
        drawPath(trim, Color(0xFFD6A668), style = Stroke(1.3.dp.toPx()))
        if (page.screen == Screen.COVER) {
            val unit = 1.dp.toPx()
            for (side in listOf(1f, -1f)) {
                translate(if (side > 0) 0f else w, h / 2) {
                    scale(side * unit, unit, Offset.Zero) { gate() }
                }
            }
        }
    }
}.padding(start = 26.dp, end = 26.dp, top = 18.dp, bottom = 36.dp)

private fun DrawScope.gate() {
    drawCircle(Color(0xFFFFEAB0), 32f, Offset(90f, -14f))
    drawCircle(gold, 36f, Offset(90f, -14f), style = Stroke(1.5f))
    drawArc(Chapter.COURT.tint, 180f, 180f, false, Offset(68f, -36f), Size(44f, 44f), style = Stroke(9f))
    for (x in listOf(68f, 112f)) {
        drawLine(Chapter.COURT.tint, Offset(x, -14f), Offset(x, 16f), 9f)
        drawLine(gold, Offset(x, -14f), Offset(x, -10f), 11f)
    }
    drawPath(Path().apply {
        moveTo(90f, -21f); lineTo(98f, -6f); lineTo(90f, 9f); lineTo(82f, -6f); close()
    }, Color(0xFF49BFB9))
    drawLine(ivory, Offset(90f, -17f), Offset(90f, 5f), 2f)
    repeat(6) { i ->
        val p = Offset(54f + i * 11f, 15f + i * 6f)
        drawRect(Color(0xFF978BB2), p, Size(72f, 7f))
        drawRect(Color(0xFFC8E7DF), p, Size(72f, 3f))
    }
}

internal val LocalButtonSources = staticCompositionLocalOf<MutableMap<String, MutableInteractionSource>> { mutableMapOf() }

@Composable
internal fun StoneKey(
    modifier: Modifier = Modifier,
    tint: Color? = null,
    enabled: Boolean = true,
    label: String,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    val source = LocalButtonSources.current.getOrPut(label) { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val drop = if (pressed) 4.dp else 0.dp

    Box(
        modifier.defaultMinSize(minWidth = 62.dp, minHeight = 56.dp)
            .clickable(source, null, enabled, label, Role.Button, onClick)
            .drawWithCache {
                val depth = 6.dp.toPx()
                val cut = 13.dp.toPx()
                val base = slab(size.width, size.height - depth, cut, depth)
                val face = slab(size.width, size.height - depth, cut, drop.toPx())
                val top = tint?.let { androidx.compose.ui.graphics.lerp(it, Color.White, .12f) } ?: ivory
                val surface = Brush.verticalGradient(listOf(top, tint ?: Color(0xFFDAEAE8)))
                onDrawBehind {
                    drawPath(base, if (tint == null) Color(0xFF92A8B7) else ink)
                    drawPath(face, surface)
                    drawPath(face, if (tint == null) Color(0xFFB0C6C8) else gold, style = Stroke(1.dp.toPx()))
                }
            }.padding(bottom = 6.dp).offset(y = drop),
        contentAlignment = Alignment.Center
    ) { content() }
}

@Composable
internal fun Control(label: String, accent: Boolean = false, onClick: () -> Unit) {
    StoneKey(tint = if (accent) Chapter.COURT.tint else null, label = label, onClick = onClick) {
        Text(text = label, color = if (accent) ivory else ink, fontSize = 20.sp, modifier = Modifier.padding(horizontal = 16.dp))
    }
}

@Composable
internal fun ChapterSeal(chapter: Chapter) {
    Canvas(Modifier.size(38.dp)) {
        val r = size.width / 2
        drawCircle(chapter.tint)
        drawCircle(gold, r * .9f, style = Stroke(1.dp.toPx()))
        when (chapter) {
            Chapter.COURT -> {
                drawCircle(gold, r * .47f)
                drawRect(chapter.tint, Offset(r * .32f, r), Size(r * 1.36f, r * .5f))
                repeat(3) { i ->
                    val y = r * (1.03f + i * .2f)
                    drawLine(ivory, Offset(r * (.39f + i * .14f), y), Offset(r * (1.61f - i * .14f), y), r * .09f)
                }
            }
            Chapter.TIDE -> {
                drawCircle(ivory, r * .56f)
                drawCircle(chapter.tint, r * .48f, center + Offset(r * .23f, -r * .16f))
                drawCircle(gold, r * .1f, center + Offset(r * .31f, -r * .24f))
            }
            Chapter.LAMPS -> {
                drawLine(gold, Offset(r, r * .32f), Offset(r, r * 1.68f), r * .11f)
                drawOval(gold, Offset(r * .51f, r * .54f), Size(r * .98f, r * .88f))
                drawOval(ivory, Offset(r * .8f, r * .54f), Size(r * .4f, r * .88f))
            }
            Chapter.GALLERY -> Unit
        }
    }
}
