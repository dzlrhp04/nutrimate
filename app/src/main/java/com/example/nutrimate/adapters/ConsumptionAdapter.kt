package com.example.nutrimate.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.nutrimate.R
import com.example.nutrimate.data.entity.FoodConsumptionEntity

/**
 * Adapter daftar catatan makanan pada Pelacak Kalori.
 */
class ConsumptionAdapter(
    private val onEdit: (FoodConsumptionEntity) -> Unit,
    private val onDelete: (FoodConsumptionEntity) -> Unit
) : RecyclerView.Adapter<ConsumptionAdapter.ConsumptionViewHolder>() {

    private val items = mutableListOf<FoodConsumptionEntity>()

    fun submit(list: List<FoodConsumptionEntity>) {
        items.clear()
        items.addAll(list)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ConsumptionViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_consumption, parent, false)
        return ConsumptionViewHolder(view)
    }

    override fun onBindViewHolder(holder: ConsumptionViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    inner class ConsumptionViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val icon: ImageView = itemView.findViewById(R.id.ivConsumptionIcon)
        private val meta: TextView = itemView.findViewById(R.id.tvConsumptionMeta)
        private val name: TextView = itemView.findViewById(R.id.tvConsumptionName)
        private val calories: TextView = itemView.findViewById(R.id.tvConsumptionCalories)
        private val edit: ImageButton = itemView.findViewById(R.id.btnEditConsumption)
        private val delete: ImageButton = itemView.findViewById(R.id.btnDeleteConsumption)

        fun bind(item: FoodConsumptionEntity) {
            icon.setImageResource(mealTypeIcon(item.mealType))
            meta.text = "${item.mealType} · ${item.time}"
            name.text = item.foodName
            calories.text = "${item.calories} kkal"
            edit.setOnClickListener { onEdit(item) }
            delete.setOnClickListener { onDelete(item) }
        }
    }
}
