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
import com.google.android.material.button.MaterialButton
import com.google.android.material.materialswitch.MaterialSwitch

/**
 * Adapter daftar menu milik penjual.
 */
class SellerMenuAdapter(
    private val onToggle: (FoodEntity, Boolean) -> Unit,
    private val onEdit: (FoodEntity) -> Unit,
    private val onDelete: (FoodEntity) -> Unit
) : RecyclerView.Adapter<SellerMenuAdapter.SellerMenuViewHolder>() {

    private val items = mutableListOf<FoodEntity>()

    fun submit(list: List<FoodEntity>) {
        items.clear()
        items.addAll(list)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SellerMenuViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_seller_menu, parent, false)
        return SellerMenuViewHolder(view)
    }

    override fun onBindViewHolder(holder: SellerMenuViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    inner class SellerMenuViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val image: ImageView = itemView.findViewById(R.id.ivMenuImage)
        private val emoji: TextView = itemView.findViewById(R.id.tvMenuEmoji)
        private val name: TextView = itemView.findViewById(R.id.tvMenuName)
        private val price: TextView = itemView.findViewById(R.id.tvMenuPrice)
        private val calories: TextView = itemView.findViewById(R.id.tvMenuCalories)
        private val protein: TextView = itemView.findViewById(R.id.tvMenuProtein)
        private val switch: MaterialSwitch = itemView.findViewById(R.id.switchAvailable)
        private val availability: TextView = itemView.findViewById(R.id.tvAvailability)
        private val edit: MaterialButton = itemView.findViewById(R.id.btnEditMenu)
        private val delete: MaterialButton = itemView.findViewById(R.id.btnDeleteMenu)

        fun bind(food: FoodEntity) {
            ImageUtils.bindFoodImage(image, emoji, food)
            name.text = food.name
            price.text = DateUtils.rupiah(food.price)
            calories.text = "🔥 ${food.calories} kkal"
            protein.text = "💪 ${food.protein}g"

            switch.setOnCheckedChangeListener(null)
            switch.isChecked = food.isAvailable
            switch.setOnCheckedChangeListener { _, checked -> onToggle(food, checked) }

            availability.text = if (food.isAvailable) "Tersedia" else "Tidak aktif"
            availability.setTextColor(
                itemView.context.getColor(
                    if (food.isAvailable) R.color.light_primary else R.color.light_on_surface_variant
                )
            )

            edit.setOnClickListener { onEdit(food) }
            delete.setOnClickListener { onDelete(food) }
        }
    }
}
