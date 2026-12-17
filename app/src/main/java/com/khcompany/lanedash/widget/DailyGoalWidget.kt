package com.khcompany.lanedash.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.khcompany.lanedash.MainActivity
import com.khcompany.lanedash.R
import com.khcompany.lanedash.game.DailyGoals
import com.khcompany.lanedash.game.DailyPrefs
import com.khcompany.lanedash.ui.screens.descriptionRes
import java.time.LocalDate
import java.time.ZoneId

/**
 * Home-screen widget: today's goal (with progress, or "complete") and the play streak; a tap opens the
 * game. Plain RemoteViews, no extra library. It is redrawn after every run ([refresh]) and just after
 * local midnight (an inexact alarm, so no exact-alarm permission), when the goal changes.
 */
class DailyGoalWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        for (id in ids) manager.updateAppWidget(id, views(context))
        scheduleMidnight(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_MIDNIGHT) refresh(context) else super.onReceive(context, intent)
    }

    override fun onDisabled(context: Context) {
        alarmManager(context)?.cancel(midnightIntent(context))
    }

    companion object {
        private const val ACTION_MIDNIGHT = "com.khcompany.lanedash.widget.MIDNIGHT"

        /** Redraws every placed widget (call after a run is recorded). Does nothing when none is placed. */
        fun refresh(context: Context) {
            val manager = AppWidgetManager.getInstance(context) ?: return
            val ids = manager.getAppWidgetIds(ComponentName(context, DailyGoalWidget::class.java))
            if (ids.isEmpty()) return
            val views = views(context)
            for (id in ids) manager.updateAppWidget(id, views)
            scheduleMidnight(context)
        }

        private fun views(context: Context): RemoteViews {
            val today = LocalDate.now().toEpochDay()
            val view = DailyGoals.view(DailyPrefs.read(DailyPrefs.prefs(context)), today)
            val goalText = if (view.done) {
                context.getString(R.string.goal_done)
            } else {
                context.getString(R.string.daily_goal, context.getString(view.goal.kind.descriptionRes(), view.goal.target)) +
                    "  ${minOf(view.progress, view.goal.target)}/${view.goal.target}"
            }
            val streakText = if (view.streak >= 1) {
                context.getString(R.string.streak_days, view.streak)
            } else {
                context.getString(R.string.widget_streak_start)
            }
            val open = PendingIntent.getActivity(
                context,
                0,
                Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            return RemoteViews(context.packageName, R.layout.widget_daily).apply {
                setTextViewText(R.id.widget_goal, goalText)
                setImageViewResource(R.id.widget_goal_icon, if (view.done) R.drawable.ic_widget_check else R.drawable.ic_widget_flag)
                setTextViewText(R.id.widget_streak, streakText)
                setOnClickPendingIntent(R.id.widget_root, open)
            }
        }

        private fun alarmManager(context: Context) = context.getSystemService(AlarmManager::class.java)

        private fun midnightIntent(context: Context): PendingIntent = PendingIntent.getBroadcast(
            context,
            1,
            Intent(context, DailyGoalWidget::class.java).setAction(ACTION_MIDNIGHT),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        /** One inexact wake-up a minute after the next local midnight (replaces the previous one). */
        private fun scheduleMidnight(context: Context) {
            val next = LocalDate.now().plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli() + 60_000L
            alarmManager(context)?.set(AlarmManager.RTC, next, midnightIntent(context))
        }
    }
}
