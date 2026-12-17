package com.khcompany.lanedash.game

import android.util.Log
import com.google.android.gms.tasks.Task
import com.google.firebase.firestore.AggregateSource
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine

/** The board's Firestore collection (shared with the web version). */
internal const val LEADERBOARD_COLLECTION = "scores_highway"
internal const val WEEKLY_COLLECTION = "weekly_highway"
internal const val TODAY_COLLECTION = "daily_highway"
internal const val CHALLENGE_COLLECTION = "challenge_highway"

private const val TAG = "Leaderboard"

/**
 * Global leaderboards backed by Firestore, shared with the web build (web/js/leaderboard.js) and guarded by
 * firestore.rules: all time, this week (weekly_highway/{monday}/scores), today (daily_highway/{day}/scores)
 * and the daily challenge (challenge_highway/{day}/scores). Every entry is just {name, score}.
 */
class FirestoreLeaderboardRepository : LeaderboardRepository {
    private val db = FirebaseFirestore.getInstance()

    private fun collectionFor(board: Board): CollectionReference = when (board.kind) {
        BoardKind.ALL_TIME -> db.collection(LEADERBOARD_COLLECTION)
        BoardKind.WEEKLY -> db.collection(WEEKLY_COLLECTION).document(board.key).collection("scores")
        BoardKind.TODAY -> db.collection(TODAY_COLLECTION).document(board.key).collection("scores")
        BoardKind.CHALLENGE -> db.collection(CHALLENGE_COLLECTION).document(board.key).collection("scores")
    }

    override suspend fun fetchTopScores(board: Board, limit: Int): List<LeaderboardEntry> {
        val snapshot = collectionFor(board)
            .orderBy("score", Query.Direction.DESCENDING)
            .limit(limit.toLong())
            .get()
            .await()
        return snapshot.documents.mapNotNull { doc ->
            val name = doc.getString("name") ?: return@mapNotNull null
            val score = doc.getLong("score")?.toInt() ?: return@mapNotNull null
            LeaderboardEntry(name, score)
        }
    }

    override suspend fun submitScore(name: String, score: Int, boards: List<Board>) {
        val data = hashMapOf(
            "name" to LeaderboardRules.cleanName(name),
            "score" to score,
        )
        var firstError: Exception? = null
        var landed = 0
        for (board in boards) {
            try {
                collectionFor(board).add(data).await()
                landed++
            } catch (e: Exception) {
                Log.e(TAG, "submitScore to ${board.kind} failed", e)
                if (firstError == null) firstError = e
            }
        }
        // Only a score that landed nowhere is an error for the player (one board refusing is logged above).
        if (landed == 0) firstError?.let { throw it }
    }

    override suspend fun rankOf(board: Board, score: Int): BoardRank {
        // firestore.rules lets a count through only with the RANK_COUNT_CAP limit.
        val cap = LeaderboardRules.RANK_COUNT_CAP.toLong()
        val coll = collectionFor(board)
        val above = coll.whereGreaterThan("score", score).limit(cap).count().get(AggregateSource.SERVER).await().count
        val total = coll.limit(cap).count().get(AggregateSource.SERVER).await().count
        return LeaderboardRules.rankFrom(above.toInt(), total.toInt())
    }
}

private suspend fun <T> Task<T>.await(): T = suspendCancellableCoroutine { cont ->
    addOnSuccessListener { cont.resume(it) }
    addOnFailureListener { cont.resumeWithException(it) }
}
