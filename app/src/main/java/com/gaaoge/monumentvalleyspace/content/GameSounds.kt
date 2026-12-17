package com.gaaoge.monumentvalleyspace.content

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import com.gaaoge.monumentvalleyspace.R

/** @author gaoge@corp.netease.com */
internal class GameSounds(context: Context) {
    private val app = context.applicationContext
    private val pool = SoundPool.Builder().setMaxStreams(4).setAudioAttributes(
        AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
    ).build()
    private val ready = mutableSetOf<Int>()
    private var music: MediaPlayer? = null
    private var track: Int? = null

    init {
        pool.setOnLoadCompleteListener { _, id, status -> if (status == 0) ready.add(id) }
    }

    private val click = pool.load(context, R.raw.island_tap, 1)
    private val stone = pool.load(context, R.raw.stone_shift, 1)
    private val water = pool.load(context, R.raw.water_sweep, 1)
    private val spark = pool.load(context, R.raw.lamp_flick, 1)
    private val scatter = pool.load(context, R.raw.spark_scatter, 1)

    private fun play(id: Int, gain: Float) {
        if (id in ready) pool.play(id, gain, gain, 1, 0, 1f)
    }

    /** 长曲循环用 MediaPlayer；压低音量给机关音效留出空间。 */
    fun tune(destination: Destination?) {
        val id = when (destination?.takeIf { it.screen == Screen.PLAY }?.theme) {
            Chapter.COURT -> R.raw.a_new_town
            Chapter.TIDE -> R.raw.crystal_cave
            Chapter.LAMPS -> R.raw.town_theme
            else -> R.raw.sirens_in_darkness
        }
        if (id == track) return

        track = id
        music?.release()
        music = MediaPlayer.create(app, id)?.apply {
            isLooping = true
            setVolume(.34f, .34f)
            start()
        }
    }

    fun tap() = play(click, .42f)

    fun action(kind: Kind?) {
        when (kind) {
            Kind.BRIDGE, Kind.LIFT -> play(stone, .48f)
            Kind.BOAT -> play(water, .55f)
            Kind.LAMP, Kind.STAR, Kind.GATE -> play(spark, .38f)
            else -> tap()
        }
    }

    fun celebrate() = play(scatter, .44f)

    fun release() {
        pool.setOnLoadCompleteListener(null)
        pool.release()
        music?.release()
        music = null
        track = null
    }
}
