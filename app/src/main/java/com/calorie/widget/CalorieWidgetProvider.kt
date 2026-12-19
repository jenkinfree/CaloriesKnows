package com.calorie.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.view.View
import android.widget.RemoteViews
import com.calorie.MainActivity
import com.calorie.R
import com.calorie.data.CalorieRepository
import com.calorie.util.CalorieCalculator
import java.util.Calendar

/**
 * 桌面「今日热量」小组件：展示今日已摄入热量、每日目标、还可摄入（或超出）与运动抵扣。
 * 点击打开应用；数据变化时刷新，并每日零点自动刷新以切换到新的一天。
 */
class CalorieWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val views = buildViews(context.applicationContext)
        appWidgetIds.forEach { id -> appWidgetManager.updateAppWidget(id, views) }
        scheduleMidnightRefresh(context.applicationContext)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH) {
            refresh(context.applicationContext)
        }
    }

    override fun onEnabled(context: Context) {
        scheduleMidnightRefresh(context.applicationContext)
    }

    override fun onDisabled(context: Context) {
        cancelMidnightRefresh(context.applicationContext)
    }

    companion object {
        private const val ACTION_REFRESH = "com.calorie.action.REFRESH_WIDGET"
        private const val REQUEST_MIDNIGHT = 100
        private const val OVER_COLOR = 0xFFFFD180.toInt()

        /** 按最新本地数据刷新全部已添加的小组件 */
        fun refresh(context: Context) {
            val app = context.applicationContext
            val manager = AppWidgetManager.getInstance(app)
            val ids = manager.getAppWidgetIds(ComponentName(app, CalorieWidgetProvider::class.java))
            if (ids.isEmpty()) return
            val views = buildViews(app)
            ids.forEach { id -> manager.updateAppWidget(id, views) }
            scheduleMidnightRefresh(app)
        }

        private fun buildViews(context: Context): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_calorie)
            val repository = CalorieRepository(context)
            val profile = repository.loadProfile()
            val today = CalorieCalculator.todayDate()
            val intake = repository.loadEntries().filter { it.date == today }.sumOf { it.kcal }
            val burned = repository.loadExercises().filter { it.date == today }.sumOf { it.kcal }
            val net = (intake - burned).coerceAtLeast(0)
            val target = CalorieCalculator.dailyTarget(profile)
            val remaining = target - intake + burned

            views.setTextViewText(R.id.widget_date, CalorieCalculator.dateTitle(today))
            views.setTextViewText(R.id.widget_kcal, intake.toString())
            views.setTextViewText(R.id.widget_target, "目标 $target 千卡")
            val remainingText = when {
                remaining > 0 -> "还可摄入 $remaining 千卡"
                remaining == 0 -> "已达成今日目标"
                else -> "已超出 ${-remaining} 千卡"
            }
            views.setTextViewText(R.id.widget_remaining, remainingText)
            views.setTextColor(
                R.id.widget_remaining,
                if (remaining < 0) OVER_COLOR else Color.WHITE
            )
            if (burned > 0) {
                views.setViewVisibility(R.id.widget_exercise, View.VISIBLE)
                views.setTextViewText(R.id.widget_exercise, "运动抵扣 $burned 千卡")
            } else {
                views.setViewVisibility(R.id.widget_exercise, View.GONE)
            }
            val percent = if (target <= 0) 0 else (net * 100L / target).coerceIn(0L, 100L).toInt()
            views.setProgressBar(R.id.widget_progress, 100, percent, false)

            // 点击任意区域打开应用（默认进入今日页）
            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pending = PendingIntent.getActivity(
                context,
                0,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, pending)
            views.setContentDescription(
                R.id.widget_root,
                "今日已摄入 $intake 千卡，$remainingText"
            )
            return views
        }

        /** 安排下一个零点稍后刷新，保证跨天后组件显示新一天的数据 */
        private fun scheduleMidnightRefresh(context: Context) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val intent = Intent(context, CalorieWidgetProvider::class.java).setAction(ACTION_REFRESH)
            val pending = PendingIntent.getBroadcast(
                context,
                REQUEST_MIDNIGHT,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val triggerAt = Calendar.getInstance().apply {
                add(Calendar.DAY_OF_YEAR, 1)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 5)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
        }

        private fun cancelMidnightRefresh(context: Context) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val intent = Intent(context, CalorieWidgetProvider::class.java).setAction(ACTION_REFRESH)
            val pending = PendingIntent.getBroadcast(
                context,
                REQUEST_MIDNIGHT,
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            ) ?: return
            alarmManager.cancel(pending)
            pending.cancel()
        }
    }
}
