package com.example.nutrimate.activities

import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.nutrimate.NutriMateApp
import com.example.nutrimate.R
import com.example.nutrimate.adapters.NotificationAdapter
import com.example.nutrimate.adapters.NotificationItem
import com.example.nutrimate.data.SessionManager
import kotlinx.coroutines.launch

/**
 * Daftar pengingat sehat yang dibangun dari jadwal makan aktif mahasiswa.
 * Tidak membuat catatan makanan atau air secara otomatis.
 */
class NotificationsActivity : AppCompatActivity() {

    private val app by lazy { application as NutriMateApp }
    private val session by lazy { SessionManager(this) }

    private lateinit var adapter: NotificationAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_notifications)

        adapter = NotificationAdapter()
        findViewById<RecyclerView>(R.id.rvNotifications).apply {
            layoutManager = LinearLayoutManager(this@NotificationsActivity)
            adapter = this@NotificationsActivity.adapter
        }
        findViewById<View>(R.id.btnNotificationsBack).setOnClickListener { finish() }

        loadReminders()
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
                        "Sarapan" -> "🍳"
                        "Makan Siang" -> "🍱"
                        "Makan Malam" -> "🍲"
                        else -> "🍎"
                    },
                    title = "Waktunya ${schedule.mealType}",
                    message = if (schedule.targetCalories > 0) {
                        "Jadwal pukul ${schedule.time} dengan target ${schedule.targetCalories} kkal. " +
                            "Catat makanannya setelah kamu selesai makan ya."
                    } else {
                        "Jadwal pukul ${schedule.time}. Jangan lupa catat makananmu setelah makan ya."
                    },
                    time = schedule.time
                )
            }
            adapter.submit(items)

            findViewById<TextView>(R.id.tvNotificationSubtitle).text =
                if (items.isEmpty()) {
                    "Belum ada pengingat aktif"
                } else {
                    "${items.size} pengingat sehat untuk hari ini"
                }
            findViewById<RecyclerView>(R.id.rvNotifications).visibility =
                if (items.isEmpty()) View.GONE else View.VISIBLE
            findViewById<TextView>(R.id.tvNotificationsEmpty).visibility =
                if (items.isEmpty()) View.VISIBLE else View.GONE
        }
    }
}
