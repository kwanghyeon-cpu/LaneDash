package com.khcompany.lanedash.ui.screens

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import com.khcompany.lanedash.game.highway.HW_D0
import com.khcompany.lanedash.game.highway.HW_DRAW_DISTANCE
import com.khcompany.lanedash.game.highway.RoadStrips
import com.khcompany.lanedash.game.highway.fadeForDz
import com.khcompany.lanedash.game.highway.roadHalfWidth
import com.khcompany.lanedash.game.highway.tForDz
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.sin

// Speed-feel effects for the behind-the-car mode. Everything is cheap on purpose: a few dozen
// rectangles in batched paths and a handful of lines per frame, driven only by engine state.

/** Reused every frame, like the road paths. */
internal class RoadsideBatch {
    val path = Path()
}

private const val ROADSIDE_SPACING = 5f

/** Lateral positions (road half-widths): lamps stand on the sidewalk, trees on the grass beyond it. */
private const val LAMP_LATERAL = 1.17f

/** A pair of lamps stands at every this-many roadside slots. */
private const val LAMP_EVERY = 4
private const val TREE_LATERAL = 1.52f
private val POLE_COLOR = Color(0xFF566072)
private val LAMP_LIGHT = Color(0xFFFFF4D6)
private val LAMP_GLOW = Color(0x38FFECB4)
private val TREE_DARK = Color(0xFF2E7D46)
private val TREE_MID = Color(0xFF3FA35A)
private val TREE_LIGHT = Color(0xFF7ACB7E)
private val TRUNK_COLOR = Color(0xFF6B5A4C)
private val GROUND_SHADOW = Color(0x33143C1E)

/**
 * A tidy boulevard: slim lamps in pairs on both sidewalks, round two-tone trees on the grass, all
 * scrolling past at the road's own pace. Drawn far to near so near ones overlap far ones, and faded
 * toward the haze with distance. Mirrors drawHighwayRoadside in web/js/highway-render.js.
 */
internal fun DrawScope.drawRoadside(
    batch: RoadsideBatch,
    strips: RoadStrips,
    cameraZ: Float,
    horizonY: Float,
    rowHeight: Float,
    haze: Color,
) {
    val p = batch.path
    val roadH = size.height - horizonY
    val firstIndex = floor(cameraZ / ROADSIDE_SPACING).toInt() + 1
    val slots = (HW_DRAW_DISTANCE / ROADSIDE_SPACING).toInt() + 1
    fun circle(x: Float, y: Float, r: Float) = p.addOval(Rect(x - r, y - r, x + r, y + r))
    for (n in slots downTo 0) { // far to near
        val index = firstIndex + n
        val dz = index * ROADSIDE_SPACING - cameraZ
        if (dz < HW_D0 || dz > HW_DRAW_DISTANCE) continue
        val t = tForDz(dz)
        val y = horizonY + roadH * t
        val hw = roadHalfWidth(t, size.width)
        val cx = strips.centerXAt(y, size.height, rowHeight)
        val objScale = 0.35f + 0.65f * t // objects shrink with distance faster than the wide far road
        val fog = (1f - t) * 0.3f
        val alpha = fadeForDz(dz)

        // Trees on both sides, every slot, a little in and out so the row does not look stamped.
        val r = hw * 0.3f * objScale
        val dark = lerp(TREE_DARK, haze, fog)
        val mid = lerp(TREE_MID, haze, fog)
        val light = lerp(TREE_LIGHT, haze, fog)
        val trunk = lerp(TRUNK_COLOR, haze, fog)
        for (side in intArrayOf(-1, 1)) {
            val right = if (side > 0) 1 else 0
            val lateral = TREE_LATERAL + ((index + right).mod(2)) * 0.38f
            val tx = cx + side * lateral * hw
            val sz = r * (((index * 7 + right * 3).mod(5)) * 0.06f + 0.88f)
            drawOval(GROUND_SHADOW, topLeft = Offset(tx - sz * 1.15f, y - sz * 0.3f), size = Size(sz * 2.3f, sz * 0.6f), alpha = alpha)
            p.reset()
            p.moveTo(tx - sz * 0.13f, y); p.lineTo(tx - sz * 0.07f, y - sz * 1.3f)
            p.lineTo(tx + sz * 0.07f, y - sz * 1.3f); p.lineTo(tx + sz * 0.13f, y); p.close()
            drawPath(p, trunk, alpha = alpha)
            val cy = y - sz * 1.75f
            p.reset() // the crown: three overlapping puffs, lit from the upper left
            circle(tx - sz * 0.42f, cy + sz * 0.18f, sz * 0.62f)
            circle(tx + sz * 0.42f, cy + sz * 0.18f, sz * 0.62f)
            circle(tx, cy - sz * 0.22f, sz * 0.72f)
            drawPath(p, dark, alpha = alpha)
            p.reset()
            circle(tx - sz * 0.36f, cy + sz * 0.08f, sz * 0.48f)
            circle(tx - sz * 0.04f, cy - sz * 0.3f, sz * 0.56f)
            drawPath(p, mid, alpha = alpha)
            val hx = tx - sz * 0.22f
            val hy = cy - sz * 0.5f
            rotate(degrees = -28.6f, pivot = Offset(hx, hy)) {
                drawOval(light, topLeft = Offset(hx - sz * 0.26f, hy - sz * 0.17f), size = Size(sz * 0.52f, sz * 0.34f), alpha = alpha)
            }
        }

        // Lamps: a pair every LAMP_EVERY slots (sparse, so they mark the pace without crowding), curving over the road.
        if (index.mod(LAMP_EVERY) == 0) {
            val poleH = hw * 1.6f * objScale
            val base = maxOf(1.5f, hw * 0.06f * objScale)
            val top = base * 0.6f
            val pole = lerp(POLE_COLOR, haze, fog)
            for (side in intArrayOf(-1, 1)) {
                val px = cx + side * LAMP_LATERAL * hw
                val reach = -side * hw * 0.3f * objScale
                val topY = y - poleH
                drawOval(GROUND_SHADOW, topLeft = Offset(px - base * 2.2f, y - base * 0.7f), size = Size(base * 4.4f, base * 1.4f), alpha = alpha)
                p.reset() // tapered pole that bends into the arm
                p.moveTo(px - base / 2f, y)
                p.lineTo(px - top / 2f, topY + poleH * 0.1f)
                p.quadraticTo(px - top / 2f, topY - top / 2f, px + reach, topY - top / 2f)
                p.lineTo(px + reach, topY + top / 2f)
                p.quadraticTo(px + top / 2f, topY + top / 2f, px + top / 2f, topY + poleH * 0.1f)
                p.lineTo(px + base / 2f, y)
                p.close()
                drawPath(p, pole, alpha = alpha)
                // Slim LED head with a soft glow beneath it.
                val headW = hw * 0.15f * objScale
                val headH = maxOf(2f, top * 1.5f)
                val hx = px + reach - (if (side < 0) headW * 0.85f else headW * 0.15f)
                drawOval(
                    LAMP_GLOW,
                    topLeft = Offset(hx + headW / 2f - headW * 0.9f, topY + headH * 2f - headH * 2.4f),
                    size = Size(headW * 1.8f, headH * 4.8f),
                    alpha = alpha,
                )
                drawRoundRect(pole, topLeft = Offset(hx, topY - headH * 0.2f), size = Size(headW, headH), cornerRadius = CornerRadius(headH / 2f), alpha = alpha)
                drawRect(LAMP_LIGHT, topLeft = Offset(hx + headW * 0.12f, topY + headH * 0.55f), size = Size(headW * 0.76f, maxOf(1f, headH * 0.3f)), alpha = alpha)
            }
        }
    }
}

private const val SPEED_LINE_COUNT = 14

/**
 * Streaks that rush outward from near the vanishing point, only once you are well past cruising
 * speed ([speedRatio] 0..1 of the top speed), so the top end feels different from the start.
 */
internal fun DrawScope.drawSpeedLines(speedRatio: Float, elapsedSeconds: Float, focalY: Float) {
    val strength = ((speedRatio - 0.6f) / 0.4f).coerceIn(0f, 1f)
    if (strength <= 0.02f) return
    val cx = size.width / 2f
    val maxR = hypot(cx, size.height - focalY)
    val stroke = maxOf(2f, size.width * 0.0035f)
    for (i in 0 until SPEED_LINE_COUNT) {
        val phase = (elapsedSeconds * 1.9f + i * 0.371f) % 1f
        // Spread over the left and right sides, fanning out a little above and below horizontal.
        val side = if (i % 2 == 0) 1f else -1f
        val spread = (((i * 53) % 100) / 100f - 0.5f) * 1.7f // ~ -49..49 degrees in radians
        val dirX = side * cos(spread)
        val dirY = sin(spread)
        val r0 = maxR * (0.28f + 0.62f * phase)
        val r1 = r0 + maxR * (0.04f + 0.14f * phase)
        drawLine(
            color = Color.White.copy(alpha = strength * 0.42f * phase),
            start = Offset(cx + dirX * r0, focalY + dirY * r0),
            end = Offset(cx + dirX * r1, focalY + dirY * r1),
            strokeWidth = stroke * (0.6f + phase),
        )
    }
}
