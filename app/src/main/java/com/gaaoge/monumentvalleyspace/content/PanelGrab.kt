package com.gaaoge.monumentvalleyspace.content

import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import com.pico.spatial.ui.foundation.gesture.detectSpatialDragGesture
import com.pico.spatial.ui.platform.LengthUnit
import com.pico.spatial.ui.platform.LocalPhysicalLengthConverter

/** @author gaoge */
@Composable
internal fun Modifier.panelGrab(host: StageHost): Modifier {
    val context = LocalContext.current
    val density = LocalDensity.current
    val converter = LocalPhysicalLengthConverter.current
    val unit = with(density) { converter.dpToLength(1f.toDp(), LengthUnit.Meters) }

    return pointerInput(host, context, unit) {
        val planar = Build.DEVICE.startsWith("pico_spaceos_emulator")
        try {
            detectSpatialDragGesture(
                context = context,
                onDragStart = { _, _ -> host.beginDrag() },
                onDragEnd = { host.endDrag() },
                onDragCancel = { host.endDrag() }
            ) { e ->
                val delta = e.dragAmount
                host.dragPanel(delta.x * unit, -delta.y * unit, if (planar) 0f else delta.z * unit)
            }
        } finally {
            host.endDrag()
        }
    }
}

internal fun Modifier.previewOnly(): Modifier = pointerInput(Unit) {
    awaitPointerEventScope {
        while (true) {
            awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
        }
    }
}
