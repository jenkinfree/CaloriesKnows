package com.calorie.reminder

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.calorie.MainActivity
import com.calorie.R
import com.calorie.data.CalorieRepository
import com.calorie.widget.CalorieWidgetProvider

/** 接收提醒闹钟，弹出通知并重新安排后续提醒 */
class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext
        showNotification(
            context = app,
            id = intent.getIntExtra(EXTRA_ID, 0),
            title = intent.getStringExtra(EXTRA_TITLE) ?: "饮食提醒",
            body = intent.getStringExtra(EXTRA_BODY) ?: "记得记录今天的饮食哦"
        )
        // 断食结束提醒只触发一次，不参与每日提醒重排
        if (intent.action == ReminderScheduler.ACTION_FASTING_DONE) return
        // 单次闹钟触发后重新排期，保证当天剩余时段与之后每天继续提醒
        ReminderScheduler.apply(app, CalorieRepository(app).loadReminderSettings())
    }

    private fun showNotification(context: Context, id: Int, title: String, body: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            "饮食与喝水提醒",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "早餐、午餐、晚餐与喝水提醒"
        }
        manager.createNotificationChannel(channel)

        val contentIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pending = PendingIntent.getActivity(
            context,
            id,
            contentIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setContentIntent(pending)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        manager.notify(id, notification)
    }

    companion object {
        const val CHANNEL_ID = "calorie_reminder"
        const val EXTRA_TITLE = "title"
        const val EXTRA_BODY = "body"
        const val EXTRA_ID = "id"
    }
}

/** 开机后恢复已开启的提醒（系统重启会清空所有闹钟） */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val app = context.applicationContext
        val repository = CalorieRepository(app)
        ReminderScheduler.apply(app, repository.loadReminderSettings())
        // 重启后恢复进行中的轻断食结束提醒
        val fasting = repository.loadFasting()
        ReminderScheduler.applyFasting(app, fasting.activeStartAt, fasting.planHours)
        // 重启后立即按最新数据刷新桌面小组件
        CalorieWidgetProvider.refresh(app)
    }
}
