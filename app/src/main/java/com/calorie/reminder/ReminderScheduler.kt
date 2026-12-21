package com.calorie.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.calorie.data.ReminderSettings
import java.util.Calendar

/** 用餐与喝水提醒的本地闹钟调度（单次闹钟 + 触发后重排，兼容 Doze） */
object ReminderScheduler {

    private const val ACTION_REMIND = "com.calorie.action.REMIND"
    const val ACTION_FASTING_DONE = "com.calorie.action.FASTING_DONE"
    private const val REQ_BREAKFAST = 0
    private const val REQ_LUNCH = 1
    private const val REQ_DINNER = 2
    private const val REQ_WATER_BASE = 10
    private const val MAX_WATER_ALARMS = 10
    private const val REQ_FASTING = 100

    /** 喝水提醒最晚时间（分钟，21:00） */
    private const val WATER_END_MINUTES = 21 * 60

    /** 按当前设置重排全部提醒；未开启任何提醒时清空已有闹钟 */
    fun apply(context: Context, settings: ReminderSettings) {
        val app = context.applicationContext
        cancelAll(app)
        if (!settings.mealEnabled && !settings.waterEnabled) return
        val alarmManager = app.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        if (settings.mealEnabled) {
            scheduleDaily(
                app, alarmManager, REQ_BREAKFAST, settings.breakfastTime,
                title = "早餐时间到 🌅", body = "该吃早餐啦，点击记录今天的早餐"
            )
            scheduleDaily(
                app, alarmManager, REQ_LUNCH, settings.lunchTime,
                title = "午餐时间到 ☀️", body = "该吃午餐啦，点击记录今天的午餐"
            )
            scheduleDaily(
                app, alarmManager, REQ_DINNER, settings.dinnerTime,
                title = "晚餐时间到 🌙", body = "该吃晚餐啦，点击记录今天的晚餐"
            )
        }
        if (settings.waterEnabled) {
            waterSlots(settings).forEachIndexed { index, minutes ->
                scheduleDaily(
                    app, alarmManager, REQ_WATER_BASE + index, minutesToTime(minutes),
                    title = "喝水时间到 💧", body = "起来喝杯水，保持水分充足"
                )
            }
        }
    }

    /** 安排或取消轻断食结束提醒：进行中时在计划结束时间通知一次 */
    fun applyFasting(context: Context, startAt: Long?, planHours: Int) {
        val app = context.applicationContext
        cancelFasting(app)
        if (startAt == null) return
        val triggerAt = startAt + planHours * 60L * 60L * 1000L
        if (triggerAt <= System.currentTimeMillis()) return
        val alarmManager = app.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(app, ReminderReceiver::class.java).apply {
            action = ACTION_FASTING_DONE
            putExtra(ReminderReceiver.EXTRA_ID, REQ_FASTING)
            putExtra(ReminderReceiver.EXTRA_TITLE, "轻断食目标已达成 🎉")
            putExtra(
                ReminderReceiver.EXTRA_BODY,
                "已断食 ${planHours} 小时（${planHours}:${24 - planHours}），点击结束断食并记录"
            )
        }
        val pending = PendingIntent.getBroadcast(
            app,
            REQ_FASTING,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
    }

    /** 取消断食结束提醒（结束断食或更换方案后调用） */
    fun cancelFasting(context: Context) {
        val app = context.applicationContext
        val alarmManager = app.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(app, ReminderReceiver::class.java).setAction(ACTION_FASTING_DONE)
        val pending = PendingIntent.getBroadcast(
            app,
            REQ_FASTING,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        ) ?: return
        alarmManager.cancel(pending)
        pending.cancel()
    }

    /** 喝水提醒时段（分钟），从开始时间起按间隔排列，最晚到 21:00 */
    private fun waterSlots(settings: ReminderSettings): List<Int> {
        val start = parseMinutes(settings.waterStartTime) ?: (9 * 60)
        val step = settings.waterIntervalHours.coerceIn(1, 3) * 60
        val slots = mutableListOf<Int>()
        var current = start
        while (current <= WATER_END_MINUTES && slots.size < MAX_WATER_ALARMS) {
            slots += current
            current += step
        }
        if (slots.isEmpty()) slots += start
        return slots
    }

    private fun scheduleDaily(
        context: Context,
        alarmManager: AlarmManager,
        requestCode: Int,
        time: String,
        title: String,
        body: String
    ) {
        val minutes = parseMinutes(time) ?: return
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ACTION_REMIND
            putExtra(ReminderReceiver.EXTRA_TITLE, title)
            putExtra(ReminderReceiver.EXTRA_BODY, body)
            putExtra(ReminderReceiver.EXTRA_ID, requestCode)
        }
        val pending = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        // 使用单次 setAndAllowWhileIdle，触发后由 Receiver 重新调度，无需精确闹钟权限
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextTrigger(minutes), pending)
    }

    private fun cancelAll(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        for (requestCode in 0..(REQ_WATER_BASE + MAX_WATER_ALARMS)) {
            val intent = Intent(context, ReminderReceiver::class.java).setAction(ACTION_REMIND)
            val pending = PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            ) ?: continue
            alarmManager.cancel(pending)
            pending.cancel()
        }
    }

    /** 计算下一次触发时间：今天还没到就是今天，否则明天 */
    private fun nextTrigger(minutesOfDay: Int): Long {
        val now = Calendar.getInstance()
        val target = (now.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, minutesOfDay / 60)
            set(Calendar.MINUTE, minutesOfDay % 60)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (target.timeInMillis <= now.timeInMillis) target.add(Calendar.DAY_OF_YEAR, 1)
        return target.timeInMillis
    }

    private fun parseMinutes(time: String): Int? {
        val parts = time.split(":")
        val hour = parts.getOrNull(0)?.toIntOrNull() ?: return null
        val minute = parts.getOrNull(1)?.toIntOrNull() ?: 0
        if (hour !in 0..23 || minute !in 0..59) return null
        return hour * 60 + minute
    }

    private fun minutesToTime(minutes: Int): String = "%02d:%02d".format(minutes / 60, minutes % 60)
}
