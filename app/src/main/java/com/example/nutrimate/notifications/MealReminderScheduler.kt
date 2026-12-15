package com.example.nutrimate.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import java.util.Calendar

object MealReminderScheduler {
    const val ACTION_MEAL_REMINDER = "com.example.nutrimate.action.MEAL_REMINDER"
    const val EXTRA_SCHEDULE_ID = "extra_schedule_id"
    const val EXTRA_MEAL_TYPE = "extra_meal_type"
    const val EXTRA_TIME = "extra_time"
    const val EXTRA_TARGET_CALORIES = "extra_target_calories"

    fun schedule(
        context: Context,
        scheduleId: Long,
        mealType: String,
        time: String,
        targetCalories: Int,
        enabled: Boolean
    ) {
        cancel(context, scheduleId)
        if (!enabled) return

        val (hour, minute) = parseTime(time) ?: return
        val triggerAt = nextTriggerMillis(hour, minute)

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pendingIntent = pendingIntent(context, scheduleId, mealType, time, targetCalories)

        // setAlarmClock memberi pengingat tepat waktu dan biasanya muncul sebagai heads-up.
        val info = AlarmManager.AlarmClockInfo(triggerAt, pendingIntent)
        try {
            alarmManager.setAlarmClock(info, pendingIntent)
        } catch (_: SecurityException) {
            // Fallback bila exact alarm dibatasi
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
        }
    }

    fun cancel(context: Context, scheduleId: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pi = pendingIntent(context, scheduleId, "", "00:00", 0)
        alarmManager.cancel(pi)
        pi.cancel()
    }

    fun pendingIntent(
        context: Context,
        scheduleId: Long,
        mealType: String,
        time: String,
        targetCalories: Int
    ): PendingIntent {
        val intent = Intent(context, MealReminderReceiver::class.java).apply {
            action = ACTION_MEAL_REMINDER
            putExtra(EXTRA_SCHEDULE_ID, scheduleId)
            putExtra(EXTRA_MEAL_TYPE, mealType)
            putExtra(EXTRA_TIME, time)
            putExtra(EXTRA_TARGET_CALORIES, targetCalories)
        }
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        return PendingIntent.getBroadcast(context, scheduleId.toInt(), intent, flags)
    }

    fun parseTime(time: String): Pair<Int, Int>? {
        val parts = time.split(":")
        if (parts.size < 2) return null
        val h = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        if (h !in 0..23 || m !in 0..59) return null
        return h to m
    }

    fun nextTriggerMillis(hour: Int, minute: Int, nowMillis: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (cal.timeInMillis <= nowMillis) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return cal.timeInMillis
    }
}
