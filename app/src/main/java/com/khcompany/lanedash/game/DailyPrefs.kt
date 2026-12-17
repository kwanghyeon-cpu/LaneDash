package com.khcompany.lanedash.game

import android.content.Context
import android.content.SharedPreferences

/**
 * Where the daily goal and streak ([DailyState]) are kept: the game's preferences file. Shared by
 * GameSessionViewModel (writes after each run) and the home-screen widget (reads).
 */
object DailyPrefs {
    const val PREFS_NAME = "lane_dash_prefs"
    private const val KEY_DAILY_DAY = "daily_day"
    private const val KEY_DAILY_BEST = "daily_best"
    private const val KEY_STREAK_DAY = "streak_day"
    private const val KEY_STREAK = "streak"
    private const val KEY_BEST_STREAK = "best_streak"

    fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun read(prefs: SharedPreferences) = DailyState(
        day = prefs.getLong(KEY_DAILY_DAY, -1L),
        best = prefs.getInt(KEY_DAILY_BEST, 0),
        streakDay = prefs.getLong(KEY_STREAK_DAY, -1L),
        streak = prefs.getInt(KEY_STREAK, 0),
        bestStreak = prefs.getInt(KEY_BEST_STREAK, 0),
    )

    fun write(prefs: SharedPreferences, state: DailyState) {
        prefs.edit()
            .putLong(KEY_DAILY_DAY, state.day)
            .putInt(KEY_DAILY_BEST, state.best)
            .putLong(KEY_STREAK_DAY, state.streakDay)
            .putInt(KEY_STREAK, state.streak)
            .putInt(KEY_BEST_STREAK, state.bestStreak)
            .apply()
    }
}
