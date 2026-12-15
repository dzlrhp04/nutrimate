package com.example.nutrimate.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MealReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != MealReminderScheduler.ACTION_MEAL_REMINDER) return

        val scheduleId = intent.getLongExtra(MealReminderScheduler.EXTRA_SCHEDULE_ID, -1L)
        val mealType = intent.getStringExtra(MealReminderScheduler.EXTRA_MEAL_TYPE).orEmpty()
        val time = intent.getStringExtra(MealReminderScheduler.EXTRA_TIME).orEmpty()
        val targetCalories = intent.getIntExtra(MealReminderScheduler.EXTRA_TARGET_CALORIES, 0)

        if (scheduleId <= 0L || mealType.isBlank()) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                NotificationHelper.showMealReminder(
                    context.applicationContext,
                    scheduleId,
                    mealType,
                    time,
                    targetCalories
                )

                // Jadwalkan ulang untuk hari berikutnya.
                MealReminderScheduler.schedule(
                    context.applicationContext,
                    scheduleId = scheduleId,
                    mealType = mealType,
                    time = time,
                    targetCalories = targetCalories,
                    enabled = true
                )
            } finally {
                pendingResult.finish()
            }
        }
    }
}
