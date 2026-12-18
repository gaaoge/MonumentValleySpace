package com.gaaoge.monumentvalleyspace.content

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.math.Vector3

/** @author gaoge */
internal class StageHost(
    private val controls: Entity?,
    private val preview: Entity?,
    panelMoved: Boolean,
    private val onFirstPanelMove: () -> Unit
) {
    val root = Entity()
    private val panels = Entity()
    val horizon = Horizon(root, panels)
    private val table = Entity()
    private val panelPosition = Vector3(0f, 1.91f, -1.42f)
    val canDrag = controls != null && preview != null
    var hasMovedPanel by mutableStateOf(panelMoved)
        private set
    private var moving = false
    var current = Courtyard(Destination(Screen.COVER))
        private set
    private var incoming: Courtyard? = null
    private var retired: Courtyard? = null

    init {
        table.pose.setPosition(Vector3(0f, -.30f, 0f))
        check(root.addChild(table))
        check(root.addChild(panels))
        controls?.let { panel ->
            alignPanel(panel)
            check(panels.addChild(panel))
        }
        preview?.let { panel ->
            alignPanel(panel)
            check(panels.addChild(panel))
        }
        current.render(0f, 0f, 1f)
        check(table.addChild(current.root))
    }

    private fun alignPanel(panel: Entity) {
        val position = table.pose.position
        val depth = position.z + panelPosition.z
        panel.pose.setPosition(Vector3(position.x, position.y + panelPosition.y,
            if (panel === controls && canDrag) depth + .001f else depth))
    }

    fun beginDrag() {
        moving = canDrag
    }

    fun endDrag() {
        if (moving) {
            moving = false
            controls?.let(::alignPanel)
        }
    }

    fun dragPanel(dx: Float, dy: Float, dz: Float) {
        if (!moving || !dx.isFinite() || !dy.isFinite() || !dz.isFinite()) return
        val origin = table.pose.position
        val position = Vector3(
            (origin.x + dx).coerceIn(-1.2f, 1.2f),
            (origin.y + dy).coerceIn(-.85f, .45f),
            (origin.z + dz).coerceIn(-1.5f, .50f)
        )
        if (position.x != origin.x || position.y != origin.y || position.z != origin.z) {
            table.pose.setPosition(position)
            preview?.let(::alignPanel)
            if (!hasMovedPanel) {
                hasMovedPanel = true
                onFirstPanelMove()
            }
        }
    }

    fun prepare(next: Destination): Boolean {
        val scene = incoming ?: Courtyard(next).also {
            it.root.enabled = false
            check(table.addChild(it.root))
            incoming = it
        }

        return scene.prepareIsland()
    }

    fun replace(time: Float, completed: Int): Courtyard {
        val scene = checkNotNull(incoming)
        scene.showProgress(completed)
        scene.render(time, 0f, 0f)
        current.root.enabled = false
        retired = current
        current = scene
        incoming = null
        scene.root.enabled = true

        return scene
    }

    fun releaseRetired() {
        retired?.let {
            table.removeChild(it.root)
            it.root.destroy()
            retired = null
        }
    }
}
