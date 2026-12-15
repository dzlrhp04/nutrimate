package com.example.nutrimate.fragments

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.nutrimate.MainActivity
import com.example.nutrimate.NutriMateApp
import com.example.nutrimate.R
import com.example.nutrimate.activities.ScheduleEditActivity
import com.example.nutrimate.adapters.ScheduleAdapter
import com.example.nutrimate.data.SessionManager
import com.example.nutrimate.data.entity.MealScheduleEntity
import com.example.nutrimate.notifications.MealReminderScheduler
import com.example.nutrimate.util.DateUtils
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch

/**
 * Halaman Jadwal Makan: daftar jadwal mahasiswa beserta target kalori.
 */
class MealScheduleFragment : Fragment(R.layout.fragment_schedule) {

    private val app by lazy { requireActivity().application as NutriMateApp }
    private val session by lazy { SessionManager(requireContext()) }

    private lateinit var adapter: ScheduleAdapter

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        adapter = ScheduleAdapter(
            onToggle = { schedule, enabled -> toggleSchedule(schedule, enabled) },
            onEdit = { schedule -> openEditor(schedule.id) },
            onDelete = { schedule -> confirmDelete(schedule) }
        )
        view.findViewById<RecyclerView>(R.id.rvSchedules).apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = this@MealScheduleFragment.adapter
        }

        view.findViewById<View>(R.id.btnScheduleMenu).setOnClickListener {
            (activity as? MainActivity)?.openDrawer()
        }
        view.findViewById<View>(R.id.btnAddSchedule).setOnClickListener { openEditor(0L) }
    }

    override fun onResume() {
        super.onResume()
        loadSchedules()
    }

    private fun loadSchedules() {
        val userId = session.getUserId()
        if (userId <= 0L) return

        viewLifecycleOwner.lifecycleScope.launch {
            val schedules = app.repository.schedules.getByUser(userId)
            adapter.submit(schedules)

            // Pastikan alarm pengingat aktif untuk jadwal yang enabled (sinkronisasi).
            schedules.forEach { s ->
                MealReminderScheduler.schedule(
                    requireContext().applicationContext,
                    s.id, s.mealType, s.time, s.targetCalories, s.isEnabled
                )
            }

            val root = view ?: return@launch
            val enabled = schedules.filter { it.isEnabled }
            root.findViewById<TextView>(R.id.tvScheduleSummary).text =
                "${enabled.size} jadwal aktif"
            root.findViewById<TextView>(R.id.tvScheduleCount).text =
                "${schedules.size} jadwal"
            root.findViewById<TextView>(R.id.tvScheduleNext).text = nextMealText(enabled)
            root.findViewById<TextView>(R.id.tvScheduleEmpty).visibility =
                if (schedules.isEmpty()) View.VISIBLE else View.GONE
            root.findViewById<RecyclerView>(R.id.rvSchedules).visibility =
                if (schedules.isEmpty()) View.GONE else View.VISIBLE
        }
    }

    private fun nextMealText(schedules: List<MealScheduleEntity>): String {
        if (schedules.isEmpty()) return "Belum ada jadwal berikutnya"
        val nowMinutes = DateUtils.parseTimeToMinutes(DateUtils.nowTime())
        val next = schedules.firstOrNull {
            DateUtils.parseTimeToMinutes(it.time) >= nowMinutes
        } ?: schedules.first()
        return "Berikutnya: ${next.mealType} · ${next.time} (${next.targetCalories} kkal)"
    }

    private fun toggleSchedule(schedule: MealScheduleEntity, enabled: Boolean) {
        viewLifecycleOwner.lifecycleScope.launch {
            app.repository.schedules.setEnabled(schedule.id, enabled)
            MealReminderScheduler.schedule(
                requireContext().applicationContext,
                schedule.id, schedule.mealType, schedule.time, schedule.targetCalories, enabled
            )
            loadSchedules()
        }
    }

    private fun openEditor(scheduleId: Long) {
        startActivity(
            Intent(requireContext(), ScheduleEditActivity::class.java)
                .putExtra(ScheduleEditActivity.EXTRA_SCHEDULE_ID, scheduleId)
        )
    }

    private fun confirmDelete(schedule: MealScheduleEntity) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Hapus jadwal?")
            .setMessage("Jadwal ${schedule.mealType} pukul ${schedule.time} akan dihapus.")
            .setNegativeButton("Batal", null)
            .setPositiveButton("Hapus") { _, _ ->
                viewLifecycleOwner.lifecycleScope.launch {
                    MealReminderScheduler.cancel(requireContext().applicationContext, schedule.id)
                    app.repository.schedules.deleteById(schedule.id)
                    loadSchedules()
                }
            }
            .show()
    }
}
