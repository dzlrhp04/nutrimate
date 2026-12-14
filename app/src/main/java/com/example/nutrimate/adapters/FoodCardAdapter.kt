package com.example.nutrimate.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.nutrimate.R
import com.example.nutrimate.data.entity.FoodEntity
import com.example.nutrimate.util.DateUtils
import com.example.nutrimate.util.ImageUtils

/**
 * Adapter kartu makanan untuk Beranda dan halaman Jelajahi.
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
        private val emoji: TextView = itemView.findViewById(R.id.tvFoodEmoji)
        private val badge: TextView = itemView.findViewById(R.id.tvFoodBadge)
        private val store: TextView = itemView.findViewById(R.id.tvFoodStore)
        private val calories: TextView = itemView.findViewById(R.id.tvFoodCalories)
        private val name: TextView = itemView.findViewById(R.id.tvFoodName)
        private val price: TextView = itemView.findViewById(R.id.tvFoodPrice)
        private val meta: TextView = itemView.findViewById(R.id.tvFoodMeta)

        fun bind(food: FoodEntity) {
            ImageUtils.bindFoodImage(image, emoji, food)
            store.text = food.storeName
            name.text = food.name
            price.text = DateUtils.rupiah(food.price)
            calories.text = "${food.calories} kkal"
            meta.text = "★ 4.9 · ${food.portion.ifBlank { "1 Porsi" }}"
            badge.text = when {
                food.protein >= 25 -> "Tinggi Protein"
                food.calories <= 350 -> "Rendah Kalori"
                else -> "Menu Sehat"
            }
            itemView.setOnClickListener { onClick(food) }
        }
    }
}
