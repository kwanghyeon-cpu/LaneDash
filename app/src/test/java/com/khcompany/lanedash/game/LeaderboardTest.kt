package com.khcompany.lanedash.game

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LeaderboardTest {

    private class FakeRepository : LeaderboardRepository {
        val boards = mutableMapOf<Board, MutableList<LeaderboardEntry>>()

        override suspend fun fetchTopScores(board: Board, limit: Int): List<LeaderboardEntry> =
            boards[board].orEmpty().sortedByDescending { it.score }.take(limit)

        override suspend fun submitScore(name: String, score: Int, boards: List<Board>) {
            for (b in boards) this.boards.getOrPut(b) { mutableListOf() }.add(LeaderboardEntry(LeaderboardRules.cleanName(name), score))
        }

        override suspend fun rankOf(board: Board, score: Int): BoardRank {
            val all = boards[board].orEmpty()
            return LeaderboardRules.rankFrom(all.count { it.score > score }, all.size)
        }
    }

    @Test
    fun topScoresComeBackBestFirst_perBoard() = runBlocking {
        val repo = FakeRepository()
        val week = Board.weekly(0L)
        repo.submitScore("A", 90, listOf(Board.ALL_TIME, week))
        repo.submitScore("B", 500, listOf(Board.ALL_TIME))

        assertEquals(listOf("B", "A"), repo.fetchTopScores(Board.ALL_TIME).map { it.name })
        assertEquals(listOf("A"), repo.fetchTopScores(week).map { it.name })
    }

    @Test
    fun qualifyingNeedsARoomySlotOrABetterScore() {
        assertTrue("an empty board always has room", LeaderboardRules.qualifies(emptyList(), 50))
        assertFalse("zero never qualifies", LeaderboardRules.qualifies(emptyList(), 0))
        val full = (0 until 10).map { LeaderboardEntry("P$it", 1000 + it) }.sortedByDescending { it.score }
        assertFalse(LeaderboardRules.qualifies(full, 50))
        assertTrue(LeaderboardRules.qualifies(full, 5000))
        assertEquals(951, LeaderboardRules.pointsToTop(full, 50))
        assertNull(LeaderboardRules.pointsToTop(full, 5000))
    }

    @Test
    fun boardsAreKeyedByUtcDayAndMonday() {
        val t = 1_765_843_140_000L // 2025-12-15 23:59 UTC, a Monday
        assertEquals(Board(BoardKind.WEEKLY, "20251215"), Board.weekly(t))
        assertEquals(Board(BoardKind.TODAY, "20251215"), Board.today(t))
        assertEquals(listOf(BoardKind.ALL_TIME, BoardKind.WEEKLY, BoardKind.TODAY), Board.forNormalRun(t).map { it.kind })
        assertEquals(BoardKind.CHALLENGE, Board.tabs(t).last().kind)
        assertEquals("ALL_TIME", Board.ALL_TIME.id)
        assertEquals("TODAY:20251215", Board.today(t).id)
    }

    @Test
    fun myRank_countsTheScoresAbove_andTheShareOfTheBoard() = runBlocking {
        val repo = FakeRepository()
        repeat(200) { repo.submitScore("P$it", (it + 1) * 10, listOf(Board.ALL_TIME)) } // 10 .. 2000
        val rank = repo.rankOf(Board.ALL_TIME, 1500)
        assertEquals(51, rank.rank) // 1510..2000 are above: 50 scores
        assertEquals(200, rank.total)
        assertEquals(26, LeaderboardRules.topPercent(rank)) // 51/200 = 25.5% -> 26
        assertEquals(1, LeaderboardRules.topPercent(BoardRank(1, 999, false)))
        // The board count stops at the cap: no share then, it would be inflated (500th of 5,000 is not "top 50%").
        assertNull(LeaderboardRules.topPercent(BoardRank(500, 1_000, false)))
        assertNull(LeaderboardRules.topPercent(LeaderboardRules.rankFrom(499, 1_000)))
        assertEquals(100, LeaderboardRules.topPercent(LeaderboardRules.rankFrom(5, 0)))
        assertTrue(LeaderboardRules.rankFrom(LeaderboardRules.RANK_COUNT_CAP, 1_000).capped)
        assertTrue(!LeaderboardRules.rankFrom(LeaderboardRules.RANK_COUNT_CAP - 1, 5_000).capped)
        assertEquals(1_000, LeaderboardRules.RANK_COUNT_CAP)
    }

    @Test
    fun myRankLine_onlyWhenTheTopListDoesNotShowIt() {
        val full = (0 until 10).map { LeaderboardEntry("P$it", 1000 + it) }.sortedByDescending { it.score }
        assertTrue(LeaderboardRules.showsMyRank(full, 500))
        assertFalse(LeaderboardRules.showsMyRank(full, 0))
        assertFalse(LeaderboardRules.showsMyRank(full, 2000))
        assertFalse(LeaderboardRules.showsMyRank(full.take(5), 500))
    }
}
