package com.example.nutrimate.activities

import android.app.TimePickerDialog
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.nutrimate.NutriMateApp
import com.example.nutrimate.R
import com.example.nutrimate.data.SessionManager
import com.example.nutrimate.data.entity.FoodConsumptionEntity
import com.example.nutrimate.data.entity.FoodEntity
import com.example.nutrimate.util.DateUtils
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.textfield.MaterialAutoCompleteTextView
import kotlinx.coroutines.launch
import java.time.LocalTime
import java.util.Locale

/**
 * Form tambah/ubah catatan makanan.
 * Bisa diisi manual atau mengambil detail dari menu penjual.
 */
class AddConsumptionActivity : AppCompatActivity() {

    private val app by lazy { application as NutriMateApp }
    private val session by lazy { SessionManager(this) }

    private lateinit var tvTitle: TextView
    private lateinit var tvDate: TextView
    private lateinit var tvTime: TextView
    private lateinit var etFoodName: EditText
    private lateinit var etMealType: MaterialAutoCompleteTextView
    private lateinit var etPortion: EditText
    private lateinit var etCalories: EditText
    private lateinit var etProtein: EditText
    private lateinit var etCarbs: EditText
    private lateinit var etFat: EditText
    private lateinit var btnSave: MaterialButton
    private lateinit var btnDelete: MaterialButton

    private var editing: FoodConsumptionEntity? = null
    private var date: String = DateUtils.todayIso()
    private var time: String = DateUtils.nowTime()
    private var selectedFoodId: Long? = null
    private var selectedEmoji: String = "🍽️"
    private var foodOptions: List<FoodEntity> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_consumption)

        tvTitle = findViewById(R.id.tvConsumptionTitle)
        tvDate = findViewById(R.id.tvConsumptionDate)
        tvTime = findViewById(R.id.tvConsumptionTime)
        etFoodName = findViewById(R.id.etFoodName)
        etMealType = findViewById(R.id.etMealType)
        etPortion = findViewById(R.id.etPortion)
        etCalories = findViewById(R.id.etCalories)
        etProtein = findViewById(R.id.etProtein)
        etCarbs = findViewById(R.id.etCarbs)
        etFat = findViewById(R.id.etFat)
        btnSave = findViewById(R.id.btnSaveConsumption)
        btnDelete = findViewById(R.id.btnDeleteConsumptionRecord)

        date = intent.getStringExtra(EXTRA_DATE) ?: DateUtils.todayIso()
        tvDate.text = DateUtils.formatDateLong(date)
        tvTime.text = time

        etMealType.setAdapter(
            ArrayAdapter(
                this,
                android.R.layout.simple_dropdown_item_1line,
                MEAL_TYPES
            )
        )

        findViewById<View>(R.id.btnConsumptionBack).setOnClickListener { finish() }
        findViewById<View>(R.id.btnPickFood).setOnClickListener { showFoodPicker() }
        tvTime.setOnClickListener { showTimePicker() }
        btnSave.setOnClickListener { saveConsumption() }
        btnDelete.setOnClickListener { confirmDeleteRecord() }

        val consumptionId = intent.getLongExtra(EXTRA_CONSUMPTION_ID, 0L)
        val foodId = intent.getLongExtra(EXTRA_FOOD_ID, 0L)
        when {
            consumptionId > 0L -> loadConsumption(consumptionId)
            foodId > 0L -> loadFood(foodId)
            else -> {
                etMealType.setText(guessMealType(), false)
                tvTitle.text = "Catat Makanan"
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

    private fun loadConsumption(id: Long) {
        lifecycleScope.launch {
            val item = app.repository.consumptions.getById(id)
            if (item == null) {
                finish()
                return@launch
            }
            editing = item
            date = item.date
            time = item.time
            selectedFoodId = item.foodId
            selectedEmoji = item.emoji

            tvTitle.text = "Ubah Catatan Makanan"
            tvDate.text = DateUtils.formatDateLong(date)
            tvTime.text = time
            etFoodName.setText(item.foodName)
            etMealType.setText(item.mealType, false)
            etPortion.setText(item.portion)
            etCalories.setText(item.calories.toString())
            etProtein.setText(item.protein.toString())
            etCarbs.setText(item.carbs.toString())
            etFat.setText(item.fat.toString())
            btnDelete.visibility = View.VISIBLE
        }
    }

    private fun loadFood(id: Long) {
        lifecycleScope.launch {
            val food = app.repository.foods.getById(id) ?: return@launch
            applyFood(food)
            tvTitle.text = "Catat Makanan"
            if (etMealType.text.isNullOrBlank()) {
                etMealType.setText(guessMealType(), false)
            }
        }
    }

    private fun showFoodPicker() {
        lifecycleScope.launch {
            foodOptions = app.repository.foods.getAvailable()
            if (foodOptions.isEmpty()) {
                Toast.makeText(
                    this@AddConsumptionActivity,
                    "Belum ada menu tersedia",
                    Toast.LENGTH_SHORT
                ).show()
                return@launch
            }
            val labels = foodOptions.map { "${it.name} · ${it.storeName}" }.toTypedArray()
            MaterialAlertDialogBuilder(this@AddConsumptionActivity)
                .setTitle("Pilih menu sehat")
                .setItems(labels) { _, which -> applyFood(foodOptions[which]) }
                .setNegativeButton("Batal", null)
                .show()
        }
    }

    private fun applyFood(food: FoodEntity) {
        selectedFoodId = food.id
        selectedEmoji = food.emoji
        etFoodName.setText(food.name)
        etPortion.setText(food.portion.ifBlank { "1 Porsi" })
        etCalories.setText(food.calories.toString())
        etProtein.setText(food.protein.toString())
        etCarbs.setText(food.carbs.toString())
        etFat.setText(food.fat.toString())
        if (etMealType.text.isNullOrBlank()) {
            etMealType.setText(guessMealType(), false)
        }
    }

    private fun saveConsumption() {
        val userId = session.getUserId()
        if (userId <= 0L) {
            Toast.makeText(this, "Sesi tidak valid, silakan masuk lagi", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        val name = etFoodName.text.toString().trim()
        val mealType = etMealType.text.toString().trim()
        val portion = etPortion.text.toString().trim().ifBlank { "1 Porsi" }
        val calories = etCalories.text.toString().toIntOrNull()
        val protein = etProtein.text.toString().toIntOrNull() ?: 0
        val carbs = etCarbs.text.toString().toIntOrNull() ?: 0
        val fat = etFat.text.toString().toIntOrNull() ?: 0

        if (name.length < 2) {
            etFoodName.error = "Nama makanan wajib diisi"
            etFoodName.requestFocus()
            return
        }
        if (mealType !in MEAL_TYPES) {
            etMealType.error = "Pilih salah satu waktu makan"
            etMealType.requestFocus()
            return
        }
        if (calories == null || calories <= 0) {
            etCalories.error = "Kalori harus lebih dari 0"
            etCalories.requestFocus()
            return
        }
        if (protein < 0 || carbs < 0 || fat < 0) {
            Toast.makeText(this, "Nilai gizi tidak boleh negatif", Toast.LENGTH_SHORT).show()
            return
        }

        val emoji = selectedEmoji.ifBlank { emojiFor(mealType) }
        btnSave.isEnabled = false
        btnSave.text = "Menyimpan..."

        lifecycleScope.launch {
            try {
                val current = editing
                if (current != null) {
                    app.repository.consumptions.update(
                        current.copy(
                            foodId = selectedFoodId,
                            foodName = name,
                            mealType = mealType,
                            portion = portion,
                            emoji = emoji,
                            calories = calories,
                            protein = protein,
                            carbs = carbs,
                            fat = fat,
                            date = date,
                            time = time
                        )
                    )
                } else {
                    app.repository.consumptions.insert(
                        FoodConsumptionEntity(
                            userId = userId,
                            foodId = selectedFoodId,
                            foodName = name,
                            mealType = mealType,
                            portion = portion,
                            emoji = emoji,
                            calories = calories,
                            protein = protein,
                            carbs = carbs,
                            fat = fat,
                            date = date,
                            time = time
                        )
                    )
                }
                Toast.makeText(
                    this@AddConsumptionActivity,
                    "Catatan makanan tersimpan 🍱",
                    Toast.LENGTH_SHORT
                ).show()
                finish()
            } catch (e: Exception) {
                btnSave.isEnabled = true
                btnSave.text = "Simpan Catatan"
                Toast.makeText(
                    this@AddConsumptionActivity,
                    "Gagal menyimpan: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun confirmDeleteRecord() {
        val current = editing ?: return
        MaterialAlertDialogBuilder(this)
            .setTitle("Hapus catatan?")
            .setMessage("\"${current.foodName}\" akan dihapus dari catatan makananmu.")
            .setNegativeButton("Batal", null)
            .setPositiveButton("Hapus") { _, _ ->
                lifecycleScope.launch {
                    app.repository.consumptions.deleteById(current.id)
                    Toast.makeText(
                        this@AddConsumptionActivity,
                        "Catatan dihapus",
                        Toast.LENGTH_SHORT
                    ).show()
                    finish()
                }
            }
            .show()
    }

    private fun guessMealType(): String {
        val hour = LocalTime.now().hour
        return when {
            hour < 11 -> "Sarapan"
            hour < 15 -> "Makan Siang"
            hour < 18 -> "Camilan"
            else -> "Makan Malam"
        }
    }

    private fun emojiFor(mealType: String): String = when (mealType) {
        "Sarapan" -> "🍳"
        "Makan Siang" -> "🍱"
        "Makan Malam" -> "🍲"
        else -> "🍎"
    }

    companion object {
        const val EXTRA_DATE = "extra_date"
        const val EXTRA_CONSUMPTION_ID = "extra_consumption_id"
        const val EXTRA_FOOD_ID = "extra_food_id"

        private val MEAL_TYPES = listOf("Sarapan", "Makan Siang", "Makan Malam", "Camilan")
    }
}
