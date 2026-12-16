package com.example.nutrimate.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.nutrimate.NutriMateApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Reschedule pengingat setelah reboot / app update menggunakan data Cloud Firestore.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED &&
            action != Intent.ACTION_MY_PACKAGE_REPLACED &&
            action != "android.intent.action.QUICKBOOT_POWERON"
        ) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                val app = context.applicationContext as? NutriMateApp ?: return@launch
                val schedules = app.repository.schedules.getAllEnabled()
                schedules.forEach { s ->
                    MealReminderScheduler.schedule(
                        context.applicationContext,
                        scheduleId = s.id,
                        mealType = s.mealType,
                        time = s.time,
                        targetCalories = s.targetCalories,
                        enabled = s.isEnabled
                    )
                }
            } catch (_: Throwable) {
            } finally {
                pendingResult.finish()
            }
        }
    }
}
