package com.example.nutrimate.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.nutrimate.R
import com.example.nutrimate.data.entity.WaterConsumptionEntity

/**
 * Adapter riwayat minum air pada Pelacak Air Minum.
 */
class WaterAdapter(
    private val onEdit: (WaterConsumptionEntity) -> Unit,
    private val onDelete: (WaterConsumptionEntity) -> Unit
) : RecyclerView.Adapter<WaterAdapter.WaterViewHolder>() {

    private val items = mutableListOf<WaterConsumptionEntity>()

    fun submit(list: List<WaterConsumptionEntity>) {
        items.clear()
        items.addAll(list)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): WaterViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_water, parent, false)
        return WaterViewHolder(view)
    }

    override fun onBindViewHolder(holder: WaterViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    inner class WaterViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val amount: TextView = itemView.findViewById(R.id.tvWaterAmount)
        private val time: TextView = itemView.findViewById(R.id.tvWaterTime)
        private val edit: ImageButton = itemView.findViewById(R.id.btnEditWater)
        private val delete: ImageButton = itemView.findViewById(R.id.btnDeleteWater)

        fun bind(item: WaterConsumptionEntity) {
            amount.text = "+${item.amountMl} ml"
            time.text = "${item.time} WIB"
            edit.setOnClickListener { onEdit(item) }
            delete.setOnClickListener { onDelete(item) }
        }
    }
}
