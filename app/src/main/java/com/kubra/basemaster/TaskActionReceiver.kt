package com.kubra.basemaster

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import com.kubra.basemaster.notifications.TaskReminderScheduler
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import java.util.Calendar
import java.util.Locale

data class SnoozedTaskEvent(
    val taskId: String,
    val taskTitle: String,
    val day: Int,
    val month: Int,
    val hour: Int,
    val minute: Int,
    val year: Int
)

object TaskNotificationEvents {
    private val _completedTaskIds = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val completedTaskIds = _completedTaskIds.asSharedFlow()

    private val _snoozedTaskEvents = MutableSharedFlow<SnoozedTaskEvent>(extraBufferCapacity = 16)
    val snoozedTaskEvents = _snoozedTaskEvents.asSharedFlow()

    fun notifyTaskCompleted(taskId: String) {
        _completedTaskIds.tryEmit(taskId)
    }

    fun notifyTaskSnoozed(event: SnoozedTaskEvent) {
        _snoozedTaskEvents.tryEmit(event)
    }
}

class TaskActionReceiver : BroadcastReceiver() {

    companion object {
        const val ACTION_SHOW_TASK_ALARM = "com.kubra.basemaster.ACTION_SHOW_TASK_ALARM"
        const val ACTION_MARK_COMPLETED = "com.kubra.basemaster.ACTION_MARK_COMPLETED"
        const val ACTION_SNOOZE_10_MIN = "com.kubra.basemaster.ACTION_SNOOZE_10_MIN"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val appContext = context.applicationContext
        val rawTaskIdStr = intent.getStringExtra(TaskNotificationHelper.EXTRA_TASK_ID)
        val taskIdLong = intent.getLongExtra(TaskReminderScheduler.EXTRA_TASK_ID, 0L)
            .takeIf { it != 0L }
            ?: rawTaskIdStr?.toLongOrNull()
            ?: 0L

        val taskId = if (taskIdLong != 0L) taskIdLong.toString() else (rawTaskIdStr ?: return)
        val taskTitle = intent.getStringExtra(TaskNotificationHelper.EXTRA_TASK_TITLE)
            ?: intent.getStringExtra(TaskReminderScheduler.EXTRA_TASK_TITLE)
            ?: "Görev"

        val explicitNotifId = intent.getIntExtra("notification_id", 0)
        val notificationId = if (explicitNotifId != 0) {
            explicitNotifId
        } else {
            TaskReminderScheduler.resolveNotificationId(taskIdLong, taskTitle)
        }

        fun dismissNotification() {
            NotificationManagerCompat.from(appContext).cancel(notificationId)
            val systemManager = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            systemManager?.cancel(notificationId)
        }

        when (intent.action) {
            ACTION_SHOW_TASK_ALARM -> {
                TaskNotificationHelper.showTaskNotification(appContext, taskId, taskTitle)
            }

            ACTION_MARK_COMPLETED -> {
                dismissNotification()
                markTaskCompletedInStorage(appContext, taskId)
                clearSnoozedTaskInStorage(appContext, taskId)
                TaskNotificationEvents.notifyTaskCompleted(taskId)
            }

            ACTION_SNOOZE_10_MIN -> {
                dismissNotification()

                val tenMinutesLaterMillis = System.currentTimeMillis() + (10 * 60 * 1000L)
                val cal = Calendar.getInstance().apply {
                    timeInMillis = tenMinutesLaterMillis
                }
                val newDay = cal.get(Calendar.DAY_OF_MONTH)
                val newMonth = cal.get(Calendar.MONTH) + 1
                val newHour = cal.get(Calendar.HOUR_OF_DAY)
                val newMinute = cal.get(Calendar.MINUTE)
                val newYear = cal.get(Calendar.YEAR)

                saveSnoozedTaskInStorage(
                    context = appContext,
                    taskId = taskId,
                    taskTitle = taskTitle,
                    day = newDay,
                    month = newMonth,
                    hour = newHour,
                    minute = newMinute,
                    year = newYear
                )

                TaskNotificationEvents.notifyTaskSnoozed(
                    SnoozedTaskEvent(
                        taskId = taskId,
                        taskTitle = taskTitle,
                        day = newDay,
                        month = newMonth,
                        hour = newHour,
                        minute = newMinute,
                        year = newYear
                    )
                )

                val months = listOf(
                    "Ocak", "Şubat", "Mart", "Nisan", "Mayıs", "Haziran",
                    "Temmuz", "Ağustos", "Eylül", "Ekim", "Kasım", "Aralık"
                )
                val mText = months.getOrElse(newMonth - 1) { "$newMonth. Ay" }
                val timeDot = String.format(Locale.getDefault(), "%02d.%02d", newHour, newMinute)

                if (taskIdLong != 0L) {
                    TaskReminderScheduler.scheduleExactMillisReminder(
                        context = appContext,
                        taskId = taskIdLong,
                        title = taskTitle,
                        day = newDay,
                        month = newMonth,
                        triggerAtMillis = tenMinutesLaterMillis,
                        dateLabel = "$newDay $mText  $timeDot"
                    )
                } else {
                    TaskNotificationHelper.scheduleTaskAlarm(
                        context = appContext,
                        taskId = taskId,
                        taskTitle = taskTitle,
                        triggerAtMillis = tenMinutesLaterMillis
                    )
                }
            }
        }
    }

    private fun markTaskCompletedInStorage(context: Context, taskId: String) {
        val prefs = context.getSharedPreferences("completed_tasks_prefs", Context.MODE_PRIVATE)
        val existing = prefs.getStringSet("completed_ids", emptySet())?.toMutableSet() ?: mutableSetOf()
        existing.add(taskId)
        prefs.edit().putStringSet("completed_ids", existing).apply()
    }

    private fun saveSnoozedTaskInStorage(
        context: Context,
        taskId: String,
        taskTitle: String,
        day: Int,
        month: Int,
        hour: Int,
        minute: Int,
        year: Int
    ) {
        val prefs = context.getSharedPreferences("snoozed_tasks_prefs", Context.MODE_PRIVATE)
        val ids = prefs.getStringSet("snoozed_ids", emptySet())?.toMutableSet() ?: mutableSetOf()
        ids.add(taskId)
        prefs.edit()
            .putStringSet("snoozed_ids", ids)
            .putString("snooze_$taskId", "$day|$month|$hour|$minute|$year|$taskTitle")
            .apply()
    }

    private fun clearSnoozedTaskInStorage(context: Context, taskId: String) {
        val prefs = context.getSharedPreferences("snoozed_tasks_prefs", Context.MODE_PRIVATE)
        val ids = prefs.getStringSet("snoozed_ids", emptySet())?.toMutableSet() ?: mutableSetOf()
        ids.remove(taskId)
        prefs.edit()
            .putStringSet("snoozed_ids", ids)
            .remove("snooze_$taskId")
            .apply()
    }
}