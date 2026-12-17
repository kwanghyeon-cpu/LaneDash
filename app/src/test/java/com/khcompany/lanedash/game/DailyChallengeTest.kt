package com.khcompany.lanedash.game

import com.khcompany.lanedash.game.highway.HW_PLAYER_DZ
import com.khcompany.lanedash.game.highway.HighwayEngine
import com.khcompany.lanedash.game.highway.HighwayItem
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.roundToInt
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Mirrors the daily-challenge tests in web/test/highway.test.mjs; the pinned values must match there. */
class DailyChallengeTest {
    private fun utc(year: Int, month: Int, day: Int, hour: Int = 0, minute: Int = 0): Long =
        Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(year, month - 1, day, hour, minute)
        }.timeInMillis

    @Test
    fun dayAndWeekKeys_areUtcDays_weeksKeyedByMonday() {
        assertEquals("20261215", ChallengeCalendar.dayKey(utc(2026, 12, 15, 23, 59)))
        assertEquals("20261214", ChallengeCalendar.weekKey(utc(2026, 12, 15, 10)))
        assertEquals("20261214", ChallengeCalendar.weekKey(utc(2026, 12, 14)))
        assertEquals("20261207", ChallengeCalendar.weekKey(utc(2026, 12, 13, 10)))
        assertEquals("20261228", ChallengeCalendar.weekKey(utc(2027, 1, 1)))
    }

    @Test
    fun dailyPickAndSeededDice_matchTheWebBuild() {
        assertEquals(2136891270, DailyChallenge.fnv1a("20261215"))
        assertEquals(-1951959464, DailyChallenge.fnv1a("20270101"))
        val pick = DailyChallenge.forDay("20261215")
        assertEquals("newyork", pick.cityId)
        assertEquals("van", pick.carId)
        assertEquals(2136891270, pick.seed)
        val next = DailyChallenge.forDay("20270101")
        assertEquals("seoul", next.cityId)
        assertEquals("sedan", next.carId)
        val r = SeededRandom(12345)
        assertEquals(0.9797282677609473, (r.nextRaw().toLong() and 0xFFFFFFFFL) / 4294967296.0, 1e-9)
        assertEquals(0.3067522644996643, (r.nextRaw().toLong() and 0xFFFFFFFFL) / 4294967296.0, 1e-9)
        assertEquals(0.484205421525985, r.nextFloat().toDouble(), 1e-6)
    }

    /** Plays 40 s with a fixed input pattern, kept alive (shield and fuel handed over), and lists the obstacles. */
    private fun seededLayout(seed: Int, base: Random = Random.Default): String {
        val e = HighwayEngine(random = base)
        e.start(seed)
        val seen = LinkedHashMap<Long, String>()
        var i = 0
        while (i < 40 * 60 && e.status == GameStatus.RUNNING) {
            if (i % 90 == 0) e.moveLane(if (i % 180 == 0) 1 else -1)
            if (e.shieldTimeLeft < 1f) e.items.add(HighwayItem(1_000_000L + i, e.playerX, e.z + HW_PLAYER_DZ + e.speed / 60f, ItemType.SHIELD))
            if (e.fuel < 50f) e.items.add(HighwayItem(2_000_000L + i, e.playerX, e.z + HW_PLAYER_DZ + e.speed / 60f, ItemType.FUEL))
            e.tick(1f / 60f)
            for (c in e.traffic) seen.getOrPut(c.id) { "${c.kind}@${"%.3f".format(c.lx)}:${(c.z * 100).roundToInt()}" }
            i++
        }
        return seen.values.joinToString(" ")
    }

    @Test
    fun dailySeed_givesTheSameRoadEveryTime_andAnotherDayAnotherRoad() {
        val a = seededLayout(2136891270)
        assertTrue(a.split(" ").size > 30)
        assertEquals(a, seededLayout(2136891270, Random(5)))
        assertNotEquals(a, seededLayout(-1951959464))
    }

    @Test
    fun normalRunAfterDaily_usesTheEnginesOwnDice() {
        var calls = 0
        val base = object : Random() {
            override fun nextBits(bitCount: Int): Int {
                calls++
                return 1 shl (bitCount - 1).coerceAtLeast(0)
            }
        }
        val e = HighwayEngine(random = base)
        e.start(99)
        repeat(120) { e.tick(1f / 60f) }
        assertEquals(0, calls)
        e.start()
        repeat(120) { e.tick(1f / 60f) }
        assertTrue(calls > 0)
    }
}
