package com.example.nutrimate.activities

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.nutrimate.NutriMateApp
import com.example.nutrimate.R
import com.example.nutrimate.adapters.NotificationAdapter
import com.example.nutrimate.adapters.NotificationItem
import com.example.nutrimate.data.SessionManager
import com.example.nutrimate.notifications.NotificationHelper
import kotlinx.coroutines.launch

/**
 * Daftar pengingat sehat yang dibangun dari jadwal makan aktif mahasiswa.
 * Notifikasi pop-up sistem dijadwalkan oleh MealReminderScheduler.
 */
class NotificationsActivity : AppCompatActivity() {

    private val app by lazy { application as NutriMateApp }
    private val session by lazy { SessionManager(this) }

    private lateinit var adapter: NotificationAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_notifications)

        NotificationHelper.ensureChannel(this)
        requestNotifPermissionIfNeeded()

        adapter = NotificationAdapter()
        findViewById<RecyclerView>(R.id.rvNotifications).apply {
            layoutManager = LinearLayoutManager(this@NotificationsActivity)
            adapter = this@NotificationsActivity.adapter
        }
        findViewById<View>(R.id.btnNotificationsBack).setOnClickListener { finish() }

        loadReminders()
    }

    private fun requestNotifPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                    2002
                )
            }
        }
    }

    private fun loadReminders() {
        val userId = session.getUserId()
        if (userId <= 0L) {
            finish()
            return
        }

        lifecycleScope.launch {
            val schedules = if (session.isStudent()) {
                app.repository.schedules.getEnabledByUser(userId)
            } else {
                emptyList()
            }

            val items = schedules.map { schedule ->
                NotificationItem(
                    emoji = when (schedule.mealType) {
                        "Sarapan" -> "🌅"
                        "Makan Siang" -> "☀️"
                        "Makan Malam" -> "🌙"
                        else -> "🍎"
                    },
                    title = "Waktunya ${schedule.mealType}",
                    message = if (schedule.targetCalories > 0) {
                        "Pengingat popup pukul ${schedule.time} (target ${schedule.targetCalories} kkal). " +
                            "Catat makanannya setelah kamu selesai makan ya."
                    } else {
                        "Pengingat popup pukul ${schedule.time}. Jangan lupa catat makananmu setelah makan ya."
                    },
                    time = schedule.time
                )
            }
            adapter.submit(items)

            val hasPermission = NotificationHelper.canPost(this@NotificationsActivity)
            findViewById<TextView>(R.id.tvNotificationSubtitle).text =
                when {
                    items.isEmpty() -> "Belum ada pengingat aktif"
                    !hasPermission -> "${items.size} jadwal aktif · izin notifikasi belum diberikan"
                    else -> "${items.size} pengingat aktif (akan muncul pop-up di HP)"
                }
            findViewById<RecyclerView>(R.id.rvNotifications).visibility =
                if (items.isEmpty()) View.GONE else View.VISIBLE
            findViewById<TextView>(R.id.tvNotificationsEmpty).visibility =
                if (items.isEmpty()) View.VISIBLE else View.GONE
        }
    }
}
