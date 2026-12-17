package com.khcompany.lanedash.ui.screens

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.util.Log
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.khcompany.lanedash.R
import com.khcompany.lanedash.game.CarOption
import com.khcompany.lanedash.game.CityTheme
import com.khcompany.lanedash.game.DailyChallenge
import com.khcompany.lanedash.game.CarPaint
import com.khcompany.lanedash.game.StreakRewards
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** What the score card shows. [challenge] marks a daily-challenge run. */
data class ShareCardInfo(
    val score: Int,
    val best: Int,
    val city: CityTheme,
    val car: CarOption,
    val challenge: DailyChallenge?,
    val paint: CarPaint = CarPaint.STOCK,
)

private const val CARD_W = 1080
private const val CARD_H = 1350

/**
 * Shares the run as an image card (title, score, the car, the city) plus the usual text with the web
 * and Google Play links; falls back to text only if the image can't be made. Mirrors shareScoreCard in
 * web/js/share-card.js (same 1080x1350 layout).
 */
internal suspend fun shareScoreCard(context: Context, info: ShareCardInfo) {
    val cityName = context.getString(info.city.nameRes)
    val text = if (info.challenge != null) {
        context.getString(R.string.share_text_challenge, info.score, cityName, WEB_PLAY_URL, STORE_URL)
    } else {
        context.getString(R.string.share_text, cityName, info.score, info.best, WEB_PLAY_URL, STORE_URL)
    }
    val file = withContext(Dispatchers.IO) {
        runCatching { writeCard(context, info) }
            .onFailure { Log.e("ShareCard", "card image failed", it) }
            .getOrNull()
    }
    val send = Intent(Intent.ACTION_SEND).apply {
        putExtra(Intent.EXTRA_TEXT, text)
        if (file != null) {
            val uri = FileProvider.getUriForFile(context, context.packageName + ".fileprovider", file)
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newRawUri(null, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        } else {
            type = "text/plain"
        }
    }
    context.startActivity(
        Intent.createChooser(send, context.getString(R.string.share_chooser)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
    )
}

private fun writeCard(context: Context, info: ShareCardInfo): File {
    val bitmap = drawCard(context, info)
    val dir = File(context.cacheDir, "share").apply { mkdirs() }
    val file = File(dir, "lane_dash_score.png")
    file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    bitmap.recycle()
    return file
}

private fun decodeDrawable(context: Context, name: String): Bitmap? {
    val id = context.resources.getIdentifier(name, "drawable", context.packageName)
    if (id == 0) return null
    return runCatching { BitmapFactory.decodeResource(context.resources, id) }.getOrNull()
}

private fun drawCard(context: Context, info: ShareCardInfo): Bitmap {
    val bitmap = Bitmap.createBitmap(CARD_W, CARD_H, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val black = ResourcesCompat.getFont(context, R.font.pretendard_black) ?: Typeface.DEFAULT_BOLD
    val bold = ResourcesCompat.getFont(context, R.font.pretendard_bold) ?: Typeface.DEFAULT_BOLD
    val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

    // Backdrop: the title scene (city road behind the car), darkened so the text reads.
    canvas.drawColor(0xFF120B22.toInt())
    decodeDrawable(context, "home_portrait")?.let { scene ->
        val srcH = scene.width * CARD_H / CARD_W
        val top = ((scene.height - srcH) * 0.2f).toInt().coerceAtLeast(0)
        canvas.drawBitmap(scene, Rect(0, top, scene.width, top + srcH), Rect(0, 0, CARD_W, CARD_H), paint)
        scene.recycle()
    }
    paint.shader = LinearGradient(
        0f, 0f, 0f, CARD_H.toFloat(),
        intArrayOf(0xCC120B22.toInt(), 0x66120B22, 0xCC120B22.toInt(), 0xE6120B22.toInt()),
        floatArrayOf(0f, 0.45f, 0.7f, 1f),
        Shader.TileMode.CLAMP,
    )
    canvas.drawRect(0f, 0f, CARD_W.toFloat(), CARD_H.toFloat(), paint)
    paint.shader = null

    val center = CARD_W / 2f
    paint.textAlign = Paint.Align.CENTER

    // Title, like the home screen's logo.
    paint.typeface = black
    paint.textSize = 150f
    paint.color = 0xFFFFC93C.toInt()
    paint.setShadowLayer(16f, 0f, 6f, 0xAA000000.toInt())
    canvas.drawText("LANE DASH", center, 230f, paint)
    paint.clearShadowLayer()

    // Mode line: the daily challenge, or the city.
    val cityName = context.getString(info.city.nameRes)
    val carName = context.getString(info.car.nameRes)
    paint.typeface = bold
    paint.textSize = 46f
    paint.color = 0xFFFF2E92.toInt()
    val modeLine = if (info.challenge != null) context.getString(R.string.daily_challenge) else cityName
    canvas.drawText(modeLine, center, 400f, paint)

    // The score.
    paint.typeface = black
    paint.textSize = 54f
    paint.color = 0xCCFFFFFF.toInt()
    canvas.drawText("SCORE", center, 500f, paint)
    paint.textSize = 210f
    paint.color = 0xFFFFFFFF.toInt()
    paint.setShadowLayer(18f, 0f, 8f, 0xAA000000.toInt())
    canvas.drawText("%,d".format(info.score), center, 700f, paint)
    paint.clearShadowLayer()

    // The car from behind on a soft glow, with its name and the city.
    decodeDrawable(context, info.car.rearSpriteName)?.let { car ->
        val w = 480f
        val h = w * car.height / car.width
        val bottom = 1170f
        paint.shader = RadialGradient(
            center, bottom - 10f, 260f,
            intArrayOf(0x88FFC93C.toInt(), 0x00FFC93C),
            null, Shader.TileMode.CLAMP,
        )
        canvas.drawOval(RectF(center - 260f, bottom - 60f, center + 260f, bottom + 40f), paint)
        paint.shader = null
        if (info.paint != CarPaint.STOCK) {
            paint.colorFilter = ColorMatrixColorFilter(ColorMatrix(StreakRewards.colorMatrix(info.paint)))
        }
        canvas.drawBitmap(car, null, RectF(center - w / 2f, bottom - h, center + w / 2f, bottom), paint)
        paint.colorFilter = null
        car.recycle()
    }
    paint.typeface = bold
    paint.textSize = 42f
    paint.color = 0xFFFFFFFF.toInt()
    canvas.drawText("$carName · $cityName", center, 1225f, paint)

    // Footer: where to get it (the share text carries the actual links).
    paint.color = 0x99000000.toInt()
    canvas.drawRect(0f, 1262f, CARD_W.toFloat(), CARD_H.toFloat(), paint)
    paint.color = 0xFFFFFFFF.toInt()
    paint.textSize = 34f
    canvas.drawText(context.getString(R.string.share_card_footer), center, 1306f, paint)
    paint.typeface = bold
    paint.textSize = 28f
    paint.color = 0xFFFFC93C.toInt()
    canvas.drawText("khcompany.app/LaneDash/web", center, 1340f, paint)
    return bitmap
}
