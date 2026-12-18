package com.khcompany.lanedash.game

data class LeaderboardEntry(
    val name: String,
    val score: Int,
)

/**
 * Which ranking: all time, this week (keyed by its Monday), today (every normal run of the day) or
 * the daily challenge (keyed by its day). Weeks and days are UTC, see [ChallengeCalendar].
 */
enum class BoardKind { ALL_TIME, WEEKLY, TODAY, CHALLENGE }

data class Board(val kind: BoardKind, val key: String = "") {
    /** Identifies the board for "my best on it" (local bests are kept per board and key). */
    val id: String get() = if (key.isEmpty()) kind.name else "${kind.name}:$key"

    companion object {
        val ALL_TIME = Board(BoardKind.ALL_TIME)
        fun weekly(nowMillis: Long = System.currentTimeMillis()) = Board(BoardKind.WEEKLY, ChallengeCalendar.weekKey(nowMillis))
        fun today(nowMillis: Long = System.currentTimeMillis()) = Board(BoardKind.TODAY, ChallengeCalendar.dayKey(nowMillis))
        fun challenge(dayKey: String) = Board(BoardKind.CHALLENGE, dayKey)

        /** The boards a normal run counts on, at [nowMillis]. */
        fun forNormalRun(nowMillis: Long = System.currentTimeMillis()) = listOf(ALL_TIME, weekly(nowMillis), today(nowMillis))

        /** The boards a run counts on: the challenge's own board, or all time + this week + today. */
        fun forRun(challenge: DailyChallenge?, nowMillis: Long = System.currentTimeMillis()) =
            if (challenge != null) listOf(challenge(challenge.dayKey)) else forNormalRun(nowMillis)

        /** The four tabs of the leaderboard screen, in order. */
        fun tabs(nowMillis: Long = System.currentTimeMillis()) =
            forNormalRun(nowMillis) + challenge(ChallengeCalendar.dayKey(nowMillis))
    }
}

/** Where a score stands on a board: [rank] 1 = first. [capped] when more than RANK_COUNT_CAP scores are above. */
data class BoardRank(val rank: Int, val total: Int, val capped: Boolean)

interface LeaderboardRepository {
    suspend fun fetchTopScores(board: Board, limit: Int = LeaderboardRules.TOP): List<LeaderboardEntry>

    /** Adds the score to each of [boards]. Throws only when it landed on none of them. */
    suspend fun submitScore(name: String, score: Int, boards: List<Board>)

    /** Where [score] would rank on [board] (count of higher scores + 1) and how many scores the board has. */
    suspend fun rankOf(board: Board, score: Int): BoardRank
}

object LeaderboardRules {
    const val TOP = 10

    /**
     * Rank counts stop at this many entries (firestore.rules rankCap(), web/js/leaderboard.js): past it the
     * screen says "outside the top 1,000". Counting is cheap (one read per 1,000 entries) but stays bounded.
     */
    const val RANK_COUNT_CAP = 1_000

    /** The name as it is stored: trimmed, at most 12 characters, "PLAYER" when blank. */
    fun cleanName(name: String): String = name.trim().take(12).ifBlank { "PLAYER" }

    /** True if [score] would land inside a board whose current top entries are [top]. */
    fun qualifies(top: List<LeaderboardEntry>, score: Int, limit: Int = TOP): Boolean =
        score > 0 && (top.size < limit || score > top.last().score)

    /** Points still missing to enter a full top [limit], or null when it already qualifies or the board isn't full. */
    fun pointsToTop(top: List<LeaderboardEntry>, score: Int, limit: Int = TOP): Int? =
        if (top.size >= limit && score <= top.last().score) top.last().score - score + 1 else null

    /** Rank from the count of strictly higher scores and the board size (the player's own entry may not be on it yet). */
    fun rankFrom(above: Int, total: Int): BoardRank {
        val capped = above >= RANK_COUNT_CAP
        val rank = above + 1
        return BoardRank(rank = rank, total = maxOf(total, rank), capped = capped)
    }

    /**
     * "Top x%": the rank as a share of the board, rounded up, at least 1. Null when the board size reached
     * RANK_COUNT_CAP: the count stopped there, so the real board may be far bigger and the share would be inflated.
     */
    fun topPercent(rank: BoardRank): Int? =
        if (rank.total >= RANK_COUNT_CAP) null
        else ((rank.rank.toLong() * 100 + rank.total - 1) / rank.total).toInt().coerceIn(1, 100)

    /** True when the screen should show the "my rank" line: the player has a score there that the top list doesn't show. */
    fun showsMyRank(top: List<LeaderboardEntry>, myBest: Int, limit: Int = TOP): Boolean =
        myBest > 0 && top.size >= limit && myBest < top.last().score
}
