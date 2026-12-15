package com.kubra.basemaster.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.kubra.basemaster.MainActivity
import com.kubra.basemaster.TaskActionReceiver
import com.kubra.basemaster.TaskNotificationHelper
import java.util.Calendar

object TaskReminderScheduler {
    const val CHANNEL_ID = "muhendis_ussu_tasks"
    const val EXTRA_TASK_ID = "extra_task_id"
    const val EXTRA_TASK_TITLE = "extra_task_title"
    const val EXTRA_DATE_LABEL = "extra_date_label"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Görev Hatırlatıcıları",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Seçilen tarih ve saatte öğrenci görev bildirimleri"
            }
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    fun resolveNotificationId(taskId: Long, title: String): Int {
        return if (taskId != 0L) (taskId and 0x7FFFFFFF).toInt() else title.hashCode()
    }

    fun scheduleExactMillisReminder(
        context: Context,
        taskId: Long,
        title: String,
        day: Int,
        month: Int,
        triggerAtMillis: Long,
        dateLabel: String
    ) {
        val appContext = context.applicationContext
        ensureChannel(appContext)

        val intent = Intent(appContext, TaskReminderReceiver::class.java).apply {
            action = TaskActionReceiver.ACTION_SHOW_TASK_ALARM
            putExtra(EXTRA_TASK_ID, taskId)
            putExtra(EXTRA_TASK_TITLE, title)
            putExtra(EXTRA_DATE_LABEL, dateLabel)
            putExtra("task_day", day)
            putExtra("task_month", month)
        }

        val requestCode = resolveNotificationId(taskId, title)
        val pendingIntent = PendingIntent.getBroadcast(
            appContext,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (alarmManager.canScheduleExactAlarms()) {
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerAtMillis,
                        pendingIntent
                    )
                } else {
                    alarmManager.setAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerAtMillis,
                        pendingIntent
                    )
                }
            } else {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        }
    }

    fun scheduleDateTimeReminder(
        context: Context,
        taskId: Long,
        title: String,
        day: Int,
        month: Int,
        hourOfDay: Int,
        minute: Int,
        dateLabel: String
    ) {
        val appContext = context.applicationContext
        ensureChannel(appContext)

        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            set(Calendar.MONTH, (month - 1).coerceIn(0, 11))
            val maxDay = getActualMaximum(Calendar.DAY_OF_MONTH)
            set(Calendar.DAY_OF_MONTH, day.coerceIn(1, maxDay))
            set(Calendar.HOUR_OF_DAY, hourOfDay.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)

            if (before(now)) {
                add(Calendar.YEAR, 1)
            }
        }

        scheduleExactMillisReminder(
            context = appContext,
            taskId = taskId,
            title = title,
            day = day,
            month = month,
            triggerAtMillis = target.timeInMillis,
            dateLabel = dateLabel
        )
    }

    fun scheduleDayMonthReminder(
        context: Context,
        taskId: Long,
        title: String,
        day: Int,
        month: Int,
        dateLabel: String,
        hourOfDay: Int = 9,
        minute: Int = 0
    ) {
        scheduleDateTimeReminder(
            context = context,
            taskId = taskId,
            title = title,
            day = day,
            month = month,
            hourOfDay = hourOfDay,
            minute = minute,
            dateLabel = dateLabel
        )
    }

    fun cancelReminder(context: Context, taskId: Long) {
        val appContext = context.applicationContext
        val intent = Intent(appContext, TaskReminderReceiver::class.java)
        val requestCode = (taskId and 0x7FFFFFFF).toInt()
        val pendingIntent = PendingIntent.getBroadcast(
            appContext,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.cancel(pendingIntent)
    }
}

class TaskReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val appContext = context.applicationContext
        TaskReminderScheduler.ensureChannel(appContext)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val hasPermission = ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!hasPermission) return
        }

        val taskId = intent.getLongExtra(TaskReminderScheduler.EXTRA_TASK_ID, 0L)
            .takeIf { it != 0L }
            ?: intent.getStringExtra(TaskNotificationHelper.EXTRA_TASK_ID)?.toLongOrNull()
            ?: 0L

        val title = intent.getStringExtra(TaskReminderScheduler.EXTRA_TASK_TITLE)
            ?: intent.getStringExtra(TaskNotificationHelper.EXTRA_TASK_TITLE)
            ?: "Öğrenci Görevi"

        val dateLabel = intent.getStringExtra(TaskReminderScheduler.EXTRA_DATE_LABEL) ?: ""
        val notificationId = TaskReminderScheduler.resolveNotificationId(taskId, title)

        val openAppIntent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("open_tasks_tab", true)
        }
        val contentPendingIntent = PendingIntent.getActivity(
            appContext,
            notificationId,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val completeIntent = Intent(appContext, TaskActionReceiver::class.java).apply {
            action = TaskActionReceiver.ACTION_MARK_COMPLETED
            putExtra(TaskNotificationHelper.EXTRA_TASK_ID, taskId.toString())
            putExtra(TaskNotificationHelper.EXTRA_TASK_TITLE, title)
            putExtra(TaskReminderScheduler.EXTRA_TASK_ID, taskId)
            putExtra("notification_id", notificationId)
        }
        val completePendingIntent = PendingIntent.getBroadcast(
            appContext,
            notificationId + 100_000,
            completeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozeIntent = Intent(appContext, TaskActionReceiver::class.java).apply {
            action = TaskActionReceiver.ACTION_SNOOZE_10_MIN
            putExtra(TaskNotificationHelper.EXTRA_TASK_ID, taskId.toString())
            putExtra(TaskNotificationHelper.EXTRA_TASK_TITLE, title)
            putExtra(TaskReminderScheduler.EXTRA_TASK_ID, taskId)
            putExtra("notification_id", notificationId)
        }
        val snoozePendingIntent = PendingIntent.getBroadcast(
            appContext,
            notificationId + 200_000,
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(appContext, TaskReminderScheduler.CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle("Görev Hatırlatıcı: $title")
            .setContentText(if (dateLabel.isNotBlank()) "Zaman: $dateLabel" else "Planlanan görevin var.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(contentPendingIntent)
            .addAction(0, "Tamamlandı", completePendingIntent)
            .addAction(0, "10 dk Ertele", snoozePendingIntent)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(appContext).notify(notificationId, notification)
    }
}