package com.example.nutrimate.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.nutrimate.R
import com.example.nutrimate.data.entity.FoodEntity
import com.example.nutrimate.util.ImageUtils
import com.google.android.material.button.MaterialButton

/**
 * Adapter kartu makanan untuk Beranda dan katalog List Menu.
 * Kartu bersifat read-only: hanya tombol "Lihat Detail" yang tersedia.
 */
class FoodCardAdapter(
    private val onClick: (FoodEntity) -> Unit
) : RecyclerView.Adapter<FoodCardAdapter.FoodViewHolder>() {

    private val items = mutableListOf<FoodEntity>()

    fun submit(list: List<FoodEntity>) {
        items.clear()
        items.addAll(list)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): FoodViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_food_card, parent, false)
        return FoodViewHolder(view)
    }

    override fun onBindViewHolder(holder: FoodViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    inner class FoodViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val image: ImageView = itemView.findViewById(R.id.ivFoodImage)
        private val placeholder: ImageView = itemView.findViewById(R.id.ivFoodPlaceholder)
        private val badge: TextView = itemView.findViewById(R.id.tvFoodBadge)
        private val calories: TextView = itemView.findViewById(R.id.tvFoodCalories)
        private val name: TextView = itemView.findViewById(R.id.tvFoodName)
        private val meta: TextView = itemView.findViewById(R.id.tvFoodMeta)
        private val macros: TextView = itemView.findViewById(R.id.tvFoodMacros)
        private val description: TextView = itemView.findViewById(R.id.tvFoodDescription)
        private val buttonView: MaterialButton = itemView.findViewById(R.id.btnFoodView)

        fun bind(food: FoodEntity) {
            ImageUtils.bindFoodImage(image, placeholder, food)
            name.text = food.name
            calories.text = "${food.calories} kkal"
            meta.text = food.portion.ifBlank { "1 Porsi" }
            macros.text = "Protein ${food.protein} g · Karbo ${food.carbs} g · Lemak ${food.fat} g"
            description.text = food.description.ifBlank { "Belum ada deskripsi singkat untuk menu ini." }

            val category = food.category.ifBlank { food.recommendationLabel }.trim()
            badge.text = when {
                !food.isAvailable -> "Tidak tersedia"
                category.isNotBlank() -> category
                food.protein >= 25 -> "Tinggi Protein"
                food.calories <= 350 -> "Rendah Kalori"
                else -> "Menu Sehat"
            }

            val normalized = badge.text.toString().lowercase()
            val badgeStyle = when {
                !food.isAvailable -> R.drawable.bg_pill_neutral to R.color.light_on_surface_variant
                normalized.contains("protein") -> R.drawable.bg_pill_secondary to R.color.light_on_secondary_container
                normalized.contains("kalori") -> R.drawable.bg_pill_lime to R.color.on_lime_glow
                normalized.contains("buah") || normalized.contains("sayur") -> R.drawable.bg_pill_tertiary to R.color.light_on_tertiary_container
                else -> R.drawable.bg_pill_primary to R.color.light_on_primary
            }
            badge.setBackgroundResource(badgeStyle.first)
            badge.setTextColor(ContextCompat.getColor(itemView.context, badgeStyle.second))

            itemView.setOnClickListener { onClick(food) }
            buttonView.setOnClickListener { onClick(food) }
        }
    }
}
