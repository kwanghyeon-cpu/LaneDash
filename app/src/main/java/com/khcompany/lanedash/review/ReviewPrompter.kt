package com.khcompany.lanedash.review

import android.app.Activity
import android.content.Context
import android.util.Log
import com.google.android.play.core.review.ReviewManagerFactory

private const val TAG = "ReviewPrompter"
private const val PREFS_NAME = "lane_dash_prefs"
private const val KEY_LAST_ASKED = "review_last_asked_ms"

/**
 * When to show Google Play's in-app review card: only on a happy moment (a new personal best),
 * only for players who have stuck around, and at most once in [MIN_DAYS_BETWEEN] days. Play also
 * applies its own quota, so the card may not appear even when this says yes.
 */
object ReviewPolicy {
    const val MIN_GAMES = 8
    const val MIN_DAYS_BETWEEN = 60L
    private const val DAY_MS = 24L * 60 * 60 * 1000

    fun shouldAsk(gamesPlayed: Int, newBest: Boolean, lastAskedMs: Long, nowMs: Long): Boolean =
        newBest && gamesPlayed >= MIN_GAMES && (lastAskedMs == 0L || nowMs - lastAskedMs >= MIN_DAYS_BETWEEN * DAY_MS)
}

/** Shows the Play In-App Review card when [ReviewPolicy] allows; failures are silent. */
class ReviewPrompter(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun maybeAsk(activity: Activity, gamesPlayed: Int, newBest: Boolean) {
        val now = System.currentTimeMillis()
        if (!ReviewPolicy.shouldAsk(gamesPlayed, newBest, prefs.getLong(KEY_LAST_ASKED, 0L), now)) return
        prefs.edit().putLong(KEY_LAST_ASKED, now).apply()
        val manager = ReviewManagerFactory.create(appContext)
        manager.requestReviewFlow().addOnCompleteListener { request ->
            if (request.isSuccessful) {
                manager.launchReviewFlow(activity, request.result)
            } else {
                Log.w(TAG, "requestReviewFlow failed", request.exception)
            }
        }
    }
}
