package com.gaaoge.monumentvalleyspace.content

import com.pico.spatial.core.ecs.Entity

/** @author gaoge@corp.netease.com */
internal class StageHost(controls: Entity?) {
    val root = Entity()
    val horizon = Horizon(root, controls)
    var current = Courtyard(Destination(Screen.COVER))
        private set
    private var incoming: Courtyard? = null
    private var retired: Courtyard? = null

    init {
        current.render(0f, 0f, 1f)
        root.addChild(current.root)
    }

    fun prepare(next: Destination): Boolean {
        val scene = incoming ?: Courtyard(next).also {
            it.root.enabled = false
            check(root.addChild(it.root))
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
            root.removeChild(it.root)
            it.root.destroy()
            retired = null
        }
    }
}
