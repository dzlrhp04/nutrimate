package com.example.nutrimate.activities

import android.net.Uri
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.nutrimate.NutriMateApp
import com.example.nutrimate.R
import com.example.nutrimate.data.entity.FoodEntity
import com.example.nutrimate.util.ImageUtils
import com.example.nutrimate.util.TopAppBar
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.MaterialAutoCompleteTextView
import kotlinx.coroutines.launch

class AdminFoodFormActivity : AppCompatActivity() {

    private val app by lazy { application as NutriMateApp }
    private var foodId: Long = 0L
    private var existing: FoodEntity? = null
    private var selectedImagePath: String = ""

    private lateinit var ivImage: ImageView
    private lateinit var placeholder: LinearLayout
    private lateinit var etName: EditText
    private lateinit var etDescription: EditText
    private lateinit var etCategory: MaterialAutoCompleteTextView
    private lateinit var etCalories: EditText
    private lateinit var etProtein: EditText
    private lateinit var etCarbs: EditText
    private lateinit var etFat: EditText
    private lateinit var etPortion: EditText
    private lateinit var etLabel: MaterialAutoCompleteTextView
    private lateinit var btnSave: MaterialButton

    private val pickImage = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri == null) return@registerForActivityResult
        val copied = ImageUtils.copyToInternalStorage(this, uri)
        if (copied.isNullOrBlank()) {
            Toast.makeText(this, "Gagal memuat foto", Toast.LENGTH_SHORT).show()
            return@registerForActivityResult
        }
        selectedImagePath = copied
        showImagePreview(copied)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_admin_food_form)

        foodId = intent.getLongExtra(EXTRA_FOOD_ID, 0L)
        val isEdit = foodId > 0L
        TopAppBar.back(this, R.id.topAppBar, if (isEdit) "Edit Menu" else "Tambah Menu")

        ivImage = findViewById(R.id.ivFoodFormImage)
        placeholder = findViewById(R.id.layoutFoodFormImagePlaceholder)
        etName = findViewById(R.id.etFoodName)
        etDescription = findViewById(R.id.etFoodDescription)
        etCategory = findViewById(R.id.etFoodCategory)
        etCalories = findViewById(R.id.etFoodCalories)
        etProtein = findViewById(R.id.etFoodProtein)
        etCarbs = findViewById(R.id.etFoodCarbs)
        etFat = findViewById(R.id.etFoodFat)
        etPortion = findViewById(R.id.etFoodPortion)
        etLabel = findViewById(R.id.etFoodLabel)
        btnSave = findViewById(R.id.btnSaveFood)

        val categories = listOf("Menu Seimbang", "Tinggi Protein", "Rendah Kalori", "Buah & Sayur", "Sarapan", "Camilan Sehat")
        val labels = listOf("Menu Seimbang", "Tinggi Protein", "Rendah Kalori")
        etCategory.setAdapter(ArrayAdapter(this, android.R.layout.simple_list_item_1, categories))
        etLabel.setAdapter(ArrayAdapter(this, android.R.layout.simple_list_item_1, labels))
        etCategory.setOnClickListener { etCategory.showDropDown() }
        etLabel.setOnClickListener { etLabel.showDropDown() }

        findViewById<MaterialButton>(R.id.btnPickFoodImage).setOnClickListener { pickImage.launch("image/*") }
        findViewById<MaterialButton>(R.id.btnCancelFood).setOnClickListener { finish() }
        btnSave.text = if (isEdit) "Simpan Perubahan" else "Simpan Menu"
        btnSave.setOnClickListener { save() }

        if (isEdit) loadFood()
    }

    private fun loadFood() {
        lifecycleScope.launch {
            val food = app.repository.foods.getById(foodId)
            if (food == null) {
                Toast.makeText(this@AdminFoodFormActivity, "Menu tidak ditemukan", Toast.LENGTH_SHORT).show()
                finish(); return@launch
            }
            existing = food
            selectedImagePath = food.imagePath
            etName.setText(food.name)
            etDescription.setText(food.description)
            etCategory.setText(food.category.ifBlank { food.recommendationLabel }, false)
            etCalories.setText(food.calories.toString())
            etProtein.setText(food.protein.toString())
            etCarbs.setText(food.carbs.toString())
            etFat.setText(food.fat.toString())
            etPortion.setText(food.portion)
            etLabel.setText(food.recommendationLabel.ifBlank { food.category }, false)
            if (food.imagePath.isNotBlank()) showImagePreview(food.imagePath)
        }
    }

    private fun showImagePreview(path: String) {
        val bitmap = ImageUtils.loadBitmap(path, 1000) ?: ImageUtils.loadDrawableBitmap(applicationContext, path, 1000)
        if (bitmap != null) {
            ivImage.setImageBitmap(bitmap)
            ivImage.visibility = ImageView.VISIBLE
            placeholder.visibility = LinearLayout.GONE
        }
    }

    private fun save() {
        val name = etName.text.toString().trim()
        val description = etDescription.text.toString().trim()
        val category = etCategory.text.toString().trim().ifBlank { "Menu Seimbang" }
        val calories = etCalories.text.toString().trim().toIntOrNull()
        val protein = etProtein.text.toString().trim().toIntOrNull()
        val carbs = etCarbs.text.toString().trim().toIntOrNull()
        val fat = etFat.text.toString().trim().toIntOrNull()
        val portion = etPortion.text.toString().trim().ifBlank { "1 Porsi" }
        val label = etLabel.text.toString().trim().ifBlank { category }

        if (name.length < 3) { etName.error = "Nama makanan minimal 3 karakter"; etName.requestFocus(); return }
        if (description.isBlank()) { etDescription.error = "Deskripsi wajib diisi"; etDescription.requestFocus(); return }
        if (calories == null || calories < 0) { etCalories.error = "Kalori tidak valid"; etCalories.requestFocus(); return }
        if (protein == null || protein < 0) { etProtein.error = "Protein tidak valid"; etProtein.requestFocus(); return }
        if (carbs == null || carbs < 0) { etCarbs.error = "Karbohidrat tidak valid"; etCarbs.requestFocus(); return }
        if (fat == null || fat < 0) { etFat.error = "Lemak tidak valid"; etFat.requestFocus(); return }

        btnSave.isEnabled = false
        lifecycleScope.launch {
            try {
                val current = existing
                val entity = FoodEntity(
                    id = current?.id ?: 0L,
                    name = name,
                    description = description,
                    category = category,
                    portion = portion,
                    imagePath = selectedImagePath,
                    calories = calories,
                    protein = protein,
                    carbs = carbs,
                    fat = fat,
                    composition = description,
                    recommendationLabel = label,
                    isAvailable = current?.isAvailable ?: true,
                    createdAt = current?.createdAt ?: System.currentTimeMillis()
                )
                if (current == null) {
                    app.repository.foods.insert(entity)
                    Toast.makeText(this@AdminFoodFormActivity, "Menu berhasil ditambahkan", Toast.LENGTH_SHORT).show()
                } else {
                    app.repository.foods.update(entity)
                    Toast.makeText(this@AdminFoodFormActivity, "Perubahan menu berhasil disimpan", Toast.LENGTH_SHORT).show()
                }
                finish()
            } catch (e: Exception) {
                btnSave.isEnabled = true
                Toast.makeText(this@AdminFoodFormActivity, "Gagal menyimpan: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    companion object { const val EXTRA_FOOD_ID = "extra_food_id" }
}
