package com.example.nutrimate.activities

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.nutrimate.NutriMateApp
import com.example.nutrimate.R
import com.example.nutrimate.data.entity.FoodEntity
import com.example.nutrimate.util.DateUtils
import com.example.nutrimate.util.ImageUtils
import kotlinx.coroutines.launch

/**
 * Detail makanan: foto, harga, nilai gizi, deskripsi, dan tombol catat.
 */
class FoodDetailActivity : AppCompatActivity() {

    private val app by lazy { application as NutriMateApp }
    private var foodId: Long = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_food_detail)

        foodId = intent.getLongExtra(EXTRA_FOOD_ID, 0L)

        findViewById<View>(R.id.btnFoodBack).setOnClickListener { finish() }

        lifecycleScope.launch {
            val food = app.repository.foods.getById(foodId)
            if (food == null) {
                finish()
                return@launch
            }
            bind(food)
        }
    }

    private fun bind(food: FoodEntity) {
        ImageUtils.bindFoodImage(
            findViewById<ImageView>(R.id.ivFoodDetailImage),
            findViewById<TextView>(R.id.tvFoodDetailEmoji),
            food
        )
        findViewById<TextView>(R.id.tvFoodDetailStore).text = food.storeName
        findViewById<TextView>(R.id.tvFoodDetailName).text = food.name
        findViewById<TextView>(R.id.tvFoodDetailPrice).text = DateUtils.rupiah(food.price)
        findViewById<TextView>(R.id.tvFoodDetailPortion).text =
            food.portion.ifBlank { "1 Porsi" }
        findViewById<TextView>(R.id.tvFoodDetailCalories).text = food.calories.toString()
        findViewById<TextView>(R.id.tvFoodDetailProtein).text = "${food.protein} g"
        findViewById<TextView>(R.id.tvFoodDetailCarbs).text = "${food.carbs} g"
        findViewById<TextView>(R.id.tvFoodDetailFat).text = "${food.fat} g"
        findViewById<TextView>(R.id.tvFoodDetailDescription).text =
            food.description.ifBlank { "Belum ada deskripsi untuk menu ini." }
        findViewById<TextView>(R.id.tvFoodDetailComposition).text =
            food.composition.ifBlank { "Belum ada informasi komposisi." }

        val badge = findViewById<TextView>(R.id.tvFoodDetailBadge)
        badge.text = if (food.isAvailable) "Tersedia" else "Tidak tersedia"
        badge.setBackgroundResource(
            if (food.isAvailable) R.drawable.bg_pill_primary else R.drawable.bg_pill_tertiary
        )

        val addButton = findViewById<com.google.android.material.button.MaterialButton>(R.id.btnAddToDiary)
        addButton.isEnabled = food.isAvailable
        addButton.text = if (food.isAvailable) "Catat Makanan Ini" else "Menu Tidak Tersedia"
        addButton.setOnClickListener {
            startActivity(
                Intent(this, AddConsumptionActivity::class.java)
                    .putExtra(AddConsumptionActivity.EXTRA_FOOD_ID, food.id)
                    .putExtra(AddConsumptionActivity.EXTRA_DATE, DateUtils.todayIso())
            )
        }
    }

    companion object {
        const val EXTRA_FOOD_ID = "extra_food_id"
    }
}
