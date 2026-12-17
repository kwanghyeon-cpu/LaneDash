package com.khcompany.lanedash.game

import java.util.Calendar
import java.util.TimeZone
import kotlin.random.Random

/**
 * Calendar keys for the boards and the daily challenge. Days are UTC calendar days ("YYYYMMDD"), so every
 * player shares the same day and firestore.rules can check it; a week is keyed by its Monday. Mirrors
 * web/js/daily.js (keep both in step; the tests pin the same sample values).
 */
object ChallengeCalendar {
    private val UTC: TimeZone = TimeZone.getTimeZone("UTC")

    private fun key(calendar: Calendar): String = "%04d%02d%02d".format(
        calendar.get(Calendar.YEAR),
        calendar.get(Calendar.MONTH) + 1,
        calendar.get(Calendar.DAY_OF_MONTH),
    )

    /** The UTC day of [epochMillis] as "YYYYMMDD". */
    fun dayKey(epochMillis: Long): String =
        key(Calendar.getInstance(UTC).apply { timeInMillis = epochMillis })

    /** The Monday (UTC) of the week holding [epochMillis], as "YYYYMMDD". */
    fun weekKey(epochMillis: Long): String {
        val calendar = Calendar.getInstance(UTC).apply { timeInMillis = epochMillis }
        // Calendar.DAY_OF_WEEK: Sunday = 1 … Saturday = 7; days back to Monday:
        val back = (calendar.get(Calendar.DAY_OF_WEEK) + 5) % 7
        calendar.add(Calendar.DAY_OF_MONTH, -back)
        return key(calendar)
    }
}

/**
 * One day's challenge: everybody gets the same city, the same car and the same seed for the obstacle
 * dice, so the same moves meet the same road. Picked from [dayKey] alone. One life: no ad continue.
 */
data class DailyChallenge(val dayKey: String, val cityId: String, val carId: String, val seed: Int) {
    companion object {
        fun forDay(dayKey: String): DailyChallenge {
            val hash = fnv1a(dayKey)
            val cities = GameCatalog.cities.map { it.id }
            val cars = GameCatalog.cars.map { it.id }
            return DailyChallenge(
                dayKey = dayKey,
                cityId = cities[(hash.toUInt() % cities.size.toUInt()).toInt()],
                carId = cars[((hash ushr 8).toUInt() % cars.size.toUInt()).toInt()],
                seed = hash,
            )
        }

        fun today(nowMillis: Long = System.currentTimeMillis()): DailyChallenge =
            forDay(ChallengeCalendar.dayKey(nowMillis))

        /** 32-bit FNV-1a over the key's characters (all ASCII digits), as in web/js/daily.js. */
        fun fnv1a(text: String): Int {
            var hash = 0x811C9DC5.toInt()
            for (c in text) {
                hash = hash xor c.code
                hash *= 0x01000193
            }
            return hash
        }
    }
}

/**
 * Mulberry32: a tiny seeded generator, the same one web/js/highway-engine.js uses (seededRandom).
 * [nextBits] hands out the top bits of each 32-bit output, so nextFloat() matches the web build's
 * random() to float precision.
 */
class SeededRandom(seed: Int) : Random() {
    private var state = seed

    /** The next raw 32-bit output. */
    fun nextRaw(): Int {
        state += 0x6D2B79F5
        var t = state
        t = (t xor (t ushr 15)) * (t or 1)
        t = t xor (t + (t xor (t ushr 7)) * (t or 61))
        return t xor (t ushr 14)
    }

    override fun nextBits(bitCount: Int): Int =
        if (bitCount == 0) 0 else nextRaw() ushr (32 - bitCount)
}
