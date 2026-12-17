package com.khcompany.lanedash.game

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Paint jobs earned with the play streak: playing [days] days in a row (the best streak ever counts, so a
 * broken streak keeps what it earned) unlocks a recolor of every car. Purely cosmetic: the car's size,
 * handling and the road stay the same, so the leaderboards stay fair. Mirrors CAR_PAINTS in web/js/daily.js.
 *
 * A paint is a color matrix on the car sprite: a hue turn of [hue] degrees, then [saturation]
 * (1 = unchanged) and [brightness] (1 = unchanged).
 */
enum class CarPaint(val id: String, val days: Int, val hue: Float, val saturation: Float = 1f, val brightness: Float = 1f) {
    STOCK("stock", 0, 0f),
    SHIFT("shift", 3, 90f),
    FLIP("flip", 7, 180f),
    TWIST("twist", 14, 270f),
    CHROME("chrome", 30, 0f, saturation = 0.12f, brightness = 1.12f),
}

object StreakRewards {
    fun paintById(id: String?): CarPaint = CarPaint.entries.firstOrNull { it.id == id } ?: CarPaint.STOCK

    fun isUnlocked(paint: CarPaint, bestStreak: Int): Boolean = bestStreak >= paint.days

    /** The next paint still locked at [bestStreak], or null when all are earned. */
    fun nextReward(bestStreak: Int): CarPaint? = CarPaint.entries.firstOrNull { !isUnlocked(it, bestStreak) }

    /** The paint a streak going from [before] to [after] just unlocked, if any (the highest one). */
    fun justUnlocked(before: Int, after: Int): CarPaint? =
        CarPaint.entries.lastOrNull { it.days in (before + 1)..after }

    /** A saved paint the player may use: falls back to STOCK if it isn't (or no longer seems) unlocked. */
    fun usable(id: String?, bestStreak: Int): CarPaint = paintById(id).takeIf { isUnlocked(it, bestStreak) } ?: CarPaint.STOCK

    /**
     * The paint as a 4x5 row-major RGBA color matrix (Android ColorMatrix layout, offsets 0), the same
     * numbers web/js/daily.js applies to the sprite pixels. STOCK is the identity.
     */
    fun colorMatrix(paint: CarPaint): FloatArray {
        val rad = paint.hue * PI / 180.0
        val c = cos(rad)
        val s = sin(rad)
        // Hue rotation (the SVG feColorMatrix hueRotate matrix).
        val hue = arrayOf(
            doubleArrayOf(0.213 + c * 0.787 - s * 0.213, 0.715 - c * 0.715 - s * 0.715, 0.072 - c * 0.072 + s * 0.928),
            doubleArrayOf(0.213 - c * 0.213 + s * 0.143, 0.715 + c * 0.285 + s * 0.140, 0.072 - c * 0.072 - s * 0.283),
            doubleArrayOf(0.213 - c * 0.213 - s * 0.787, 0.715 - c * 0.715 + s * 0.715, 0.072 + c * 0.928 + s * 0.072),
        )
        val v = paint.saturation.toDouble()
        val sat = arrayOf(
            doubleArrayOf(0.213 + 0.787 * v, 0.715 - 0.715 * v, 0.072 - 0.072 * v),
            doubleArrayOf(0.213 - 0.213 * v, 0.715 + 0.285 * v, 0.072 - 0.072 * v),
            doubleArrayOf(0.213 - 0.213 * v, 0.715 - 0.715 * v, 0.072 + 0.928 * v),
        )
        val b = paint.brightness.toDouble()
        val out = FloatArray(20)
        for (r in 0 until 3) for (k in 0 until 3) {
            var sum = 0.0
            for (j in 0 until 3) sum += sat[r][j] * hue[j][k]
            out[r * 5 + k] = (sum * b).toFloat()
        }
        out[18] = 1f // alpha stays
        return out
    }
}
