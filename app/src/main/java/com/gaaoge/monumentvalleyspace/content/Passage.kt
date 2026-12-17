package com.gaaoge.monumentvalleyspace.content

/** @author gaoge@corp.netease.com */
internal enum class Screen { COVER, CHAPTERS, LEVELS, PLAY }

internal data class Destination(val screen: Screen, val theme: Chapter = Chapter.COURT, val index: Int = 0) {
    fun choose(i: Int): Destination? = when (screen) {
        Screen.CHAPTERS -> chapters.getOrNull(i)?.let { Destination(Screen.LEVELS, it) }
        Screen.LEVELS -> if (i in theme.levels.indices) Destination(Screen.PLAY, theme, i) else null
        else -> null
    }

    fun back() = when (screen) {
        Screen.PLAY -> Destination(Screen.LEVELS, theme)
        Screen.LEVELS -> Destination(Screen.CHAPTERS, theme)
        else -> Destination(Screen.COVER)
    }

    fun afterWin(): Destination {
        val next = chapters.getOrNull(chapters.indexOf(theme) + 1)

        return when {
            index < theme.levels.lastIndex -> copy(index = index + 1)
            next != null -> Destination(Screen.LEVELS, next)
            else -> Destination(Screen.CHAPTERS, theme)
        }
    }
}

internal class Passage {
    private var phase = 1f
    private var elapsed = .66f
    val skyProgress: Float
        get() {
            val t = elapsed / .66f

            return t * t * (3f - 2f * t)
        }

    fun advance(dt: Float, leaving: Boolean): Float {
        if (leaving && phase == 1f) elapsed = 0f
        elapsed = (elapsed + dt).coerceAtMost(.66f)
        phase = if (leaving) (phase - dt / .28f).coerceAtLeast(0f) else (phase + dt / .38f).coerceAtMost(1f)

        return phase * phase * (3f - 2f * phase)
    }
}
