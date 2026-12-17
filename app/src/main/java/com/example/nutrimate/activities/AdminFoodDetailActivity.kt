package com.example.nutrimate.activities

import android.content.Intent
import android.os.Bundle
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.nutrimate.NutriMateApp
import com.example.nutrimate.R
import com.example.nutrimate.data.entity.FoodEntity
import com.example.nutrimate.util.ImageUtils
import com.example.nutrimate.util.TopAppBar
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch

class AdminFoodDetailActivity : AppCompatActivity() {

    private val app by lazy { application as NutriMateApp }
    private var foodId: Long = 0L
    private var food: FoodEntity? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_admin_food_detail)
        foodId = intent.getLongExtra(EXTRA_FOOD_ID, 0L)
        TopAppBar.back(this, R.id.topAppBar, "Detail Menu")

        findViewById<MaterialButton>(R.id.btnAdminEditFood).setOnClickListener {
            startActivity(Intent(this, AdminFoodFormActivity::class.java).putExtra(AdminFoodFormActivity.EXTRA_FOOD_ID, foodId))
        }
        findViewById<MaterialButton>(R.id.btnAdminDeleteFood).setOnClickListener { confirmDelete() }
    }

    override fun onResume() { super.onResume(); loadFood() }

    private fun loadFood() {
        lifecycleScope.launch {
            val loaded = app.repository.foods.getById(foodId)
            if (loaded == null) {
                Toast.makeText(this@AdminFoodDetailActivity, "Menu tidak ditemukan", Toast.LENGTH_SHORT).show()
                finish(); return@launch
            }
            food = loaded
            bind(loaded)
        }
    }

    private fun bind(food: FoodEntity) {
        ImageUtils.bindFoodImage(findViewById<ImageView>(R.id.ivFoodDetailImage), findViewById<ImageView>(R.id.ivFoodDetailPlaceholder), food)
        findViewById<TextView>(R.id.tvFoodDetailBadge).text = food.recommendationLabel.ifBlank { "Menu Seimbang" }
        findViewById<TextView>(R.id.tvFoodDetailCategory).text = food.category.ifBlank { "Kategori" }
        findViewById<TextView>(R.id.tvFoodDetailName).text = food.name
        findViewById<TextView>(R.id.tvFoodDetailPortion).text = food.portion.ifBlank { "1 Porsi" }
        findViewById<TextView>(R.id.tvFoodDetailCalories).text = food.calories.toString()
        findViewById<TextView>(R.id.tvFoodDetailProtein).text = "${food.protein} g"
        findViewById<TextView>(R.id.tvFoodDetailCarbs).text = "${food.carbs} g"
        findViewById<TextView>(R.id.tvFoodDetailFat).text = "${food.fat} g"
        findViewById<TextView>(R.id.tvFoodDetailDescription).text = food.description.ifBlank { "Belum ada deskripsi." }
    }

    private fun confirmDelete() {
        val name = food?.name ?: "menu ini"
        MaterialAlertDialogBuilder(this)
            .setTitle("Hapus Menu?")
            .setMessage("Yakin ingin menghapus \"$name\"? Menu ini akan hilang dari daftar rekomendasi mahasiswa.")
            .setNegativeButton("Batal", null)
            .setPositiveButton("Hapus") { _, _ -> deleteFood() }
            .show()
    }

    private fun deleteFood() {
        lifecycleScope.launch {
            try {
                app.repository.foods.deleteById(foodId)
                Toast.makeText(this@AdminFoodDetailActivity, "Menu berhasil dihapus", Toast.LENGTH_SHORT).show()
                finish()
            } catch (e: Exception) {
                Toast.makeText(this@AdminFoodDetailActivity, "Gagal menghapus: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    companion object { const val EXTRA_FOOD_ID = "extra_food_id" }
}
