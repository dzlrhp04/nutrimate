package com.example.nutrimate.activities

import android.Manifest
import android.app.TimePickerDialog
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.example.nutrimate.NutriMateApp
import com.example.nutrimate.R
import com.example.nutrimate.data.SessionManager
import com.example.nutrimate.data.entity.MealScheduleEntity
import com.example.nutrimate.notifications.MealReminderScheduler
import com.example.nutrimate.notifications.NotificationHelper
import com.example.nutrimate.util.TopAppBar
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.materialswitch.MaterialSwitch
import com.google.android.material.textfield.MaterialAutoCompleteTextView
import kotlinx.coroutines.launch
import java.time.LocalTime
import java.util.Locale

/**
 * Form tambah / ubah jadwal makan mahasiswa.
 */
class ScheduleEditActivity : AppCompatActivity() {

    private val app by lazy { application as NutriMateApp }
    private val session by lazy { SessionManager(this) }

    private lateinit var topBar: MaterialToolbar
    private lateinit var etMealType: MaterialAutoCompleteTextView
    private lateinit var tvTime: TextView
    private lateinit var etTarget: EditText
    private lateinit var switchEnabled: MaterialSwitch
    private lateinit var btnSave: MaterialButton
    private lateinit var btnDelete: MaterialButton

    private var userId: Long = 0L
    private var existing: MealScheduleEntity? = null
    private var time: String = "07:00"
    private var userCalorieTarget: Int = 2000

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_schedule_edit)

        userId = session.getUserId()
        if (userId <= 0L) {
            Toast.makeText(this, "Sesi tidak valid, silakan masuk lagi", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        NotificationHelper.ensureChannel(this)

        topBar = TopAppBar.back(this, R.id.topAppBar, "Tambah Jadwal")
        etMealType = findViewById(R.id.etScheduleMealType)
        tvTime = findViewById(R.id.tvScheduleTime)
        etTarget = findViewById(R.id.etScheduleTarget)
        switchEnabled = findViewById(R.id.switchScheduleEnabled)
        btnSave = findViewById(R.id.btnSaveSchedule)
        btnDelete = findViewById(R.id.btnDeleteScheduleForm)

        etMealType.setAdapter(
            ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, MEAL_TYPES)
        )
        etMealType.setOnItemClickListener { _, _, position, _ ->
            if (existing == null) {
                val percent = app.repository.mealPercentage(MEAL_TYPES[position])
                etTarget.setText((userCalorieTarget * percent / 100).toString())
            }
        }

        tvTime.text = time
        tvTime.setOnClickListener { showTimePicker() }
        btnSave.setOnClickListener { saveSchedule() }
        btnDelete.setOnClickListener { confirmDelete() }

        loadUserTarget()
        val scheduleId = intent.getLongExtra(EXTRA_SCHEDULE_ID, 0L)
        if (scheduleId > 0L) {
            loadSchedule(scheduleId)
        } else {
            topBar.title = "Tambah Jadwal"
            etMealType.setText("Sarapan", false)
            etTarget.setText((userCalorieTarget * 25 / 100).toString())
            btnDelete.visibility = View.GONE
        }
    }

    private fun loadUserTarget() {
        lifecycleScope.launch {
            val user = app.repository.users.getById(userId) ?: return@launch
            userCalorieTarget = user.calorieTarget
            if (existing == null && etTarget.text.isNullOrBlank()) {
                etTarget.setText((userCalorieTarget * 25 / 100).toString())
            }
        }
    }

    private fun showTimePicker() {
        val parts = time.split(":")
        val hour = parts.getOrNull(0)?.toIntOrNull() ?: LocalTime.now().hour
        val minute = parts.getOrNull(1)?.toIntOrNull() ?: LocalTime.now().minute
        TimePickerDialog(
            this,
            { _, selectedHour, selectedMinute ->
                time = String.format(Locale.getDefault(), "%02d:%02d", selectedHour, selectedMinute)
                tvTime.text = time
            },
            hour,
            minute,
            true
        ).show()
    }

    private fun loadSchedule(scheduleId: Long) {
        lifecycleScope.launch {
            val schedule = app.repository.schedules.getById(scheduleId)
            if (schedule == null || schedule.userId != userId) {
                Toast.makeText(
                    this@ScheduleEditActivity,
                    "Jadwal tidak ditemukan",
                    Toast.LENGTH_SHORT
                ).show()
                finish()
                return@launch
            }

            existing = schedule
            time = schedule.time
            topBar.title = "Ubah Jadwal"
            etMealType.setText(schedule.mealType, false)
            tvTime.text = schedule.time
            etTarget.setText(schedule.targetCalories.toString())
            switchEnabled.isChecked = schedule.isEnabled
            btnDelete.visibility = View.VISIBLE
            btnSave.text = "Simpan Perubahan"
        }
    }

    private fun saveSchedule() {
        val mealType = etMealType.text.toString().trim()
        val target = etTarget.text.toString().toIntOrNull()

        if (mealType !in MEAL_TYPES) {
            etMealType.error = "Pilih salah satu waktu makan"
            etMealType.requestFocus()
            return
        }
        if (target == null || target <= 0) {
            etTarget.error = "Target kalori harus lebih dari 0"
            etTarget.requestFocus()
            return
        }

        // Minta izin notifikasi saat user mengaktifkan pengingat (Android 13+).
        if (switchEnabled.isChecked) {
            requestNotifPermissionIfNeeded()
        }

        btnSave.isEnabled = false
        btnSave.text = "Menyimpan..."

        lifecycleScope.launch {
            try {
                val current = existing
                val saved: MealScheduleEntity = if (current != null) {
                    val updated = current.copy(
                        mealType = mealType,
                        time = time,
                        targetCalories = target,
                        isEnabled = switchEnabled.isChecked
                    )
                    app.repository.schedules.update(updated)
                    updated
                } else {
                    val id = app.repository.schedules.insert(
                        MealScheduleEntity(
                            userId = userId,
                            mealType = mealType,
                            time = time,
                            targetCalories = target,
                            isEnabled = switchEnabled.isChecked
                        )
                    )
                    MealScheduleEntity(
                        id = id,
                        userId = userId,
                        mealType = mealType,
                        time = time,
                        targetCalories = target,
                        isEnabled = switchEnabled.isChecked
                    )
                }

                // Jadwalkan / batalkan alarm pengingat
                MealReminderScheduler.schedule(
                    context = this@ScheduleEditActivity,
                    scheduleId = saved.id,
                    mealType = saved.mealType,
                    time = saved.time,
                    targetCalories = saved.targetCalories,
                    enabled = saved.isEnabled
                )

                Toast.makeText(
                    this@ScheduleEditActivity,
                    if (saved.isEnabled) "Jadwal & pengingat disimpan" else "Jadwal disimpan (pengingat nonaktif)",
                    Toast.LENGTH_SHORT
                ).show()
                finish()
            } catch (e: Exception) {
                btnSave.isEnabled = true
                btnSave.text = if (existing == null) "Simpan Jadwal" else "Simpan Perubahan"
                Toast.makeText(
                    this@ScheduleEditActivity,
                    "Gagal menyimpan: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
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
                    REQ_POST_NOTIF
                )
            }
        }
    }

    private fun confirmDelete() {
        val current = existing ?: return
        MaterialAlertDialogBuilder(this)
            .setTitle("Hapus jadwal?")
            .setMessage("Jadwal ${current.mealType} pukul ${current.time} akan dihapus.")
            .setNegativeButton("Batal", null)
            .setPositiveButton("Hapus") { _, _ ->
                lifecycleScope.launch {
                    MealReminderScheduler.cancel(this@ScheduleEditActivity, current.id)
                    app.repository.schedules.deleteById(current.id)
                    Toast.makeText(
                        this@ScheduleEditActivity,
                        "Jadwal dihapus",
                        Toast.LENGTH_SHORT
                    ).show()
                    finish()
                }
            }
            .show()
    }

    companion object {
        const val EXTRA_SCHEDULE_ID = "extra_schedule_id"
        private const val REQ_POST_NOTIF = 2001
        private val MEAL_TYPES = listOf("Sarapan", "Makan Siang", "Makan Malam", "Camilan")
    }
}
