package com.khcompany.lanedash.game

import android.app.Application
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.launch

private const val TAG = "Leaderboard"

private const val PREFS_NAME = "lane_dash_prefs"
private const val KEY_HIGH_SCORE = "highway_high_score"
private const val KEY_GAMES_PLAYED = "games_played"
private const val KEY_PLAYS_DAY = "plays_day"
private const val KEY_PLAYS_TODAY = "plays_today"
private const val KEY_CITY = "last_city"
private const val KEY_CAR = "last_car"

/** Show the game-over interstitial roughly this often, not on every single run. */
private const val INTERSTITIAL_EVERY_N_GAMES = 10

class GameSessionViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = application.getSharedPreferences(PREFS_NAME, Application.MODE_PRIVATE)

    val leaderboardRepository: LeaderboardRepository = FirestoreLeaderboardRepository()

    // The last city and car are remembered, so after the first run PLAY goes straight to the road.
    var selectedCityId by mutableStateOf(GameCatalog.cityById(prefs.getString(KEY_CITY, null)).id)
        private set
    var selectedCarId by mutableStateOf(GameCatalog.carById(prefs.getString(KEY_CAR, null)).id)
        private set

    /** True once the player has picked a city and car at least once (they're saved from then on). */
    var hasSavedRide by mutableStateOf(prefs.contains(KEY_CITY) && prefs.contains(KEY_CAR))
        private set

    fun selectCity(id: String) {
        selectedCityId = id
    }

    fun selectCar(id: String) {
        selectedCarId = id
    }

    /** Call when a run starts from the car screen: remembers this city and car for next time. */
    fun saveRide() {
        prefs.edit().putString(KEY_CITY, selectedCityId).putString(KEY_CAR, selectedCarId).apply()
        hasSavedRide = true
    }

    var highScore by mutableIntStateOf(prefs.getInt(KEY_HIGH_SCORE, 0))
        private set

    fun reportScore(score: Int) {
        lastRunScore = score
        if (score > highScore) {
            highScore = score
            prefs.edit().putInt(KEY_HIGH_SCORE, score).apply()
        }
    }

    /** Score from the run that just ended, so the leaderboard flow can reference it after nav. */
    var lastRunScore by mutableIntStateOf(0)
        private set

    /** Name just submitted for [lastRunScore], so the leaderboard screen can highlight it. */
    var justSubmittedName by mutableStateOf<String?>(null)
        private set

    /** Completed runs, all time. */
    var gamesPlayed = prefs.getInt(KEY_GAMES_PLAYED, 0)
        private set

    private fun todayKey(): String = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())

    /** Completed runs today (resets at local midnight); shown on the game-over screen. */
    var playsToday by mutableIntStateOf(
        if (prefs.getString(KEY_PLAYS_DAY, null) == todayKey()) prefs.getInt(KEY_PLAYS_TODAY, 0) else 0,
    )
        private set

    /** Call once per completed run. Returns true on every [INTERSTITIAL_EVERY_N_GAMES]th game. */
    fun onGameOverAndShouldShowInterstitial(): Boolean {
        gamesPlayed += 1
        playsToday += 1
        prefs.edit()
            .putInt(KEY_GAMES_PLAYED, gamesPlayed)
            .putString(KEY_PLAYS_DAY, todayKey())
            .putInt(KEY_PLAYS_TODAY, playsToday)
            .apply()
        return gamesPlayed % INTERSTITIAL_EVERY_N_GAMES == 0
    }

    fun submitToLeaderboard(name: String, onDone: () -> Unit) {
        viewModelScope.launch {
            try {
                leaderboardRepository.submitScore(name, lastRunScore)
                justSubmittedName = name.trim().take(12).ifBlank { "PLAYER" }
            } catch (e: Exception) {
                Log.e(TAG, "submitScore failed", e)
            }
            onDone()
        }
    }

    /** Call before navigating to the leaderboard without submitting a new score. */
    fun clearJustSubmitted() {
        justSubmittedName = null
    }
}
