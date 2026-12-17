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
import java.time.LocalDate
import java.util.Date
import java.util.Locale
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

private const val TAG = "Leaderboard"

private const val PREFS_NAME = "lane_dash_prefs"
private const val KEY_HIGH_SCORE = "highway_high_score"
private const val KEY_GAMES_PLAYED = "games_played"
private const val KEY_PLAYS_DAY = "plays_day"
private const val KEY_PLAYS_TODAY = "plays_today"
private const val KEY_CITY = "last_city"
private const val KEY_CAR = "last_car"
private const val KEY_DAILY_DAY = "daily_day"
private const val KEY_DAILY_BEST = "daily_best"
private const val KEY_STREAK_DAY = "streak_day"
private const val KEY_STREAK = "streak"
private const val KEY_BEST_STREAK = "best_streak"
private const val KEY_PAINT = "car_paint"

/** Prefix of the per-board bests ("best:WEEKLY:20261214" -> score), see [GameSessionViewModel.myBest]. */
private const val KEY_BOARD_BEST_PREFIX = "best:"

/** Show the game-over interstitial roughly this often, not on every single run. */
private const val INTERSTITIAL_EVERY_N_GAMES = 10

/** Give up waiting for a leaderboard send after this long (offline, Firestore just queues it). */
private const val SUBMIT_TIMEOUT_MS = 10_000L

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

    /**
     * The daily challenge being played, or null for a normal run. A challenge run uses the challenge's
     * city, car and road seed, has no ad continue, and its score goes only to the challenge board
     * (not to BEST or the all-time board).
     */
    var activeChallenge by mutableStateOf<DailyChallenge?>(null)
        private set

    /** Today's challenge (UTC day), for the home screen. */
    fun todaysChallenge(): DailyChallenge = DailyChallenge.today()

    fun beginNormalRun() {
        activeChallenge = null
    }

    fun beginChallenge() {
        activeChallenge = DailyChallenge.today()
    }

    /** The city and car of the run about to start: the challenge's, or the player's own. */
    val runCityId: String get() = activeChallenge?.cityId ?: selectedCityId
    val runCarId: String get() = activeChallenge?.carId ?: selectedCarId

    /** BEST shown in the HUD: today's challenge best during a challenge, else the all-time best. */
    val runBest: Int get() = activeChallenge?.let { myBest(Board.challenge(it.dayKey)) } ?: highScore

    /** The boards the run that just ended counts on. */
    var lastRunBoards by mutableStateOf<List<Board>>(emptyList())
        private set

    /** The player's best on [board], kept on this phone (all time = BEST). 0 when none yet. */
    fun myBest(board: Board): Int =
        if (board.kind == BoardKind.ALL_TIME) highScore else prefs.getInt(KEY_BOARD_BEST_PREFIX + board.id, 0)

    fun reportScore(score: Int) {
        lastRunScore = score
        val challenge = activeChallenge
        val boards = Board.forRun(challenge)
        lastRunBoards = boards
        val edit = prefs.edit()
        if (challenge == null && score > highScore) {
            highScore = score
            edit.putInt(KEY_HIGH_SCORE, score)
        }
        for (board in boards) {
            if (board.kind == BoardKind.ALL_TIME) continue
            val key = KEY_BOARD_BEST_PREFIX + board.id
            if (score > prefs.getInt(key, 0)) {
                // Only the current week / day / challenge matters: drop the old ones of the same kind.
                prefs.all.keys
                    .filter { it.startsWith(KEY_BOARD_BEST_PREFIX + board.kind.name + ":") && it != key }
                    .forEach { edit.remove(it) }
                edit.putInt(key, score)
            }
        }
        edit.apply()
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
        // The app can stay open past midnight: start a new day's count then.
        if (prefs.getString(KEY_PLAYS_DAY, null) != todayKey()) playsToday = 0
        playsToday += 1
        prefs.edit()
            .putInt(KEY_GAMES_PLAYED, gamesPlayed)
            .putString(KEY_PLAYS_DAY, todayKey())
            .putInt(KEY_PLAYS_TODAY, playsToday)
            .apply()
        return gamesPlayed % INTERSTITIAL_EVERY_N_GAMES == 0
    }

    private var dailyState = DailyState(
        day = prefs.getLong(KEY_DAILY_DAY, -1L),
        best = prefs.getInt(KEY_DAILY_BEST, 0),
        streakDay = prefs.getLong(KEY_STREAK_DAY, -1L),
        streak = prefs.getInt(KEY_STREAK, 0),
        bestStreak = prefs.getInt(KEY_BEST_STREAK, 0),
    )

    /** Longest play streak ever: unlocks car paints (StreakRewards). */
    var bestStreak by mutableIntStateOf(DailyGoals.bestStreak(dailyState))
        private set

    /** The paint on every car (cosmetic only), one the streak has unlocked. */
    var selectedPaint by mutableStateOf(StreakRewards.usable(prefs.getString(KEY_PAINT, null), DailyGoals.bestStreak(dailyState)))
        private set

    fun selectPaint(paint: CarPaint) {
        if (!StreakRewards.isUnlocked(paint, bestStreak)) return
        selectedPaint = paint
        prefs.edit().putString(KEY_PAINT, paint.id).apply()
    }

    /** The paint the run that just ended unlocked (its streak day reached a reward), for the game-over line. */
    var paintJustUnlocked by mutableStateOf<CarPaint?>(null)
        private set

    /** Today's goal, progress toward it and the play streak (see DailyGoals). */
    var daily by mutableStateOf(DailyGoals.view(dailyState, LocalDate.now().toEpochDay()))
        private set

    /** True right after the run that met today's goal, for the game-over line. */
    var goalJustDone by mutableStateOf(false)
        private set

    /** Re-reads the day (the home screen can stay open past midnight). */
    fun refreshDaily() {
        daily = DailyGoals.view(dailyState, LocalDate.now().toEpochDay())
    }

    /** Call at every game over, after [onGameOverAndShouldShowInterstitial] has counted the run. */
    fun recordRun(score: Int, seconds: Int, nearMisses: Int, fuel: Int) {
        val today = LocalDate.now().toEpochDay()
        val (state, justDone) = DailyGoals.record(dailyState, today, RunStats(score, seconds, nearMisses, fuel, playsToday))
        val bestBefore = bestStreak
        dailyState = state
        bestStreak = DailyGoals.bestStreak(state)
        paintJustUnlocked = StreakRewards.justUnlocked(bestBefore, bestStreak)
        prefs.edit()
            .putLong(KEY_DAILY_DAY, state.day)
            .putInt(KEY_DAILY_BEST, state.best)
            .putLong(KEY_STREAK_DAY, state.streakDay)
            .putInt(KEY_STREAK, state.streak)
            .putInt(KEY_BEST_STREAK, state.bestStreak)
            .apply()
        daily = DailyGoals.view(state, today)
        goalJustDone = justDone
    }

    // A send that timed out is still queued by Firestore and goes through once the phone is back
    // online. A retry of the same score and name waits for that send instead of adding a second row.
    private var pendingSubmit: Deferred<Unit>? = null
    private var pendingKey: Pair<String, Int>? = null

    /**
     * Sends [name] with [lastRunScore]. [onDone] runs after it lands (go to the leaderboard);
     * [onFailed] runs when it didn't, so the game-over screen can say why and offer a retry.
     */
    fun submitToLeaderboard(name: String, boards: List<Board>, onDone: () -> Unit, onFailed: (Throwable) -> Unit) {
        val key = name to lastRunScore
        val send = pendingSubmit?.takeIf { it.isActive && pendingKey == key }
            ?: viewModelScope.async { leaderboardRepository.submitScore(name, key.second, boards) }.also {
                pendingSubmit = it
                pendingKey = key
            }
        viewModelScope.launch {
            try {
                withTimeout(SUBMIT_TIMEOUT_MS) { send.await() }
                pendingSubmit = null
                justSubmittedName = LeaderboardRules.cleanName(name)
                leaderboardTab = boards.firstOrNull()?.kind ?: BoardKind.ALL_TIME
                onDone()
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "submitScore timed out", e)
                onFailed(e)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "submitScore failed", e)
                if (pendingSubmit === send) pendingSubmit = null
                onFailed(e)
            }
        }
    }

    /** Call before navigating to the leaderboard without submitting a new score. */
    fun clearJustSubmitted() {
        justSubmittedName = null
        leaderboardTab = lastRunBoards.firstOrNull()?.kind ?: BoardKind.ALL_TIME
    }

    /** The tab the leaderboard screen opens on (the board the last run or submit was about). */
    var leaderboardTab by mutableStateOf(BoardKind.ALL_TIME)
        private set
}
