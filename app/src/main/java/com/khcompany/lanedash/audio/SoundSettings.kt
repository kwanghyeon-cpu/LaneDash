package com.khcompany.lanedash.audio

import android.content.Context

/**
 * Music and effect volumes (0..1), kept across launches. The defaults are the levels the game always
 * played at (music 85%, effects 100%), the same as the web build's sliders (web/js/audio.js).
 * 0 is off: the music track isn't even started and effects aren't played.
 */
object SoundSettings {
    private const val PREFS_NAME = "lane_dash_prefs"
    private const val KEY_BGM = "bgm_volume"
    private const val KEY_SFX = "sfx_volume"
    const val DEFAULT_BGM = 0.85f
    const val DEFAULT_SFX = 1f

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun bgmVolume(context: Context): Float = prefs(context).getFloat(KEY_BGM, DEFAULT_BGM).coerceIn(0f, 1f)

    fun sfxVolume(context: Context): Float = prefs(context).getFloat(KEY_SFX, DEFAULT_SFX).coerceIn(0f, 1f)

    fun setBgmVolume(context: Context, volume: Float) {
        prefs(context).edit().putFloat(KEY_BGM, volume.coerceIn(0f, 1f)).apply()
    }

    fun setSfxVolume(context: Context, volume: Float) {
        prefs(context).edit().putFloat(KEY_SFX, volume.coerceIn(0f, 1f)).apply()
    }
}
