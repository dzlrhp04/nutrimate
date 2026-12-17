package com.example.nutrimate.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.nutrimate.R
import com.example.nutrimate.data.entity.FoodEntity
import com.example.nutrimate.util.ImageUtils
import com.google.android.material.button.MaterialButton

class AdminFoodAdapter(
    private val onClick: (FoodEntity) -> Unit,
    private val onEdit: (FoodEntity) -> Unit,
    private val onDelete: (FoodEntity) -> Unit
) : RecyclerView.Adapter<AdminFoodAdapter.VH>() {

    private val items = mutableListOf<FoodEntity>()

    fun submit(list: List<FoodEntity>) {
        items.clear()
        items.addAll(list)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_admin_food, parent, false)
        return VH(view)
    }

    override fun onBindViewHolder(holder: VH, position: Int) = holder.bind(items[position])

    override fun getItemCount(): Int = items.size

    inner class VH(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val image: ImageView = itemView.findViewById(R.id.ivAdminFoodImage)
        private val placeholder: ImageView = itemView.findViewById(R.id.ivAdminFoodPlaceholder)
        private val category: TextView = itemView.findViewById(R.id.tvAdminFoodCategory)
        private val name: TextView = itemView.findViewById(R.id.tvAdminFoodName)
        private val calories: TextView = itemView.findViewById(R.id.tvAdminFoodCalories)
        private val macros: TextView = itemView.findViewById(R.id.tvAdminFoodMacros)
        private val btnEdit: MaterialButton = itemView.findViewById(R.id.btnAdminEditFood)
        private val btnDelete: MaterialButton = itemView.findViewById(R.id.btnAdminDeleteFood)

        fun bind(food: FoodEntity) {
            ImageUtils.bindFoodImage(image, placeholder, food)
            category.text = food.category.ifBlank { food.recommendationLabel.ifBlank { "Menu Seimbang" } }
            name.text = food.name
            calories.text = "${food.calories} kkal • ${food.portion.ifBlank { "1 Porsi" }}"
            macros.text = "Protein ${food.protein} g | Karbo ${food.carbs} g | Lemak ${food.fat} g"

            itemView.setOnClickListener { onClick(food) }
            btnEdit.setOnClickListener { onEdit(food) }
            btnDelete.setOnClickListener { onDelete(food) }
        }
    }
}
