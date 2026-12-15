package com.example.nutrimate.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.nutrimate.R
import com.example.nutrimate.data.entity.MealScheduleEntity
import com.google.android.material.button.MaterialButton
import com.google.android.material.materialswitch.MaterialSwitch

/**
 * Adapter jadwal makan mahasiswa.
 */
class ScheduleAdapter(
    private val onToggle: (MealScheduleEntity, Boolean) -> Unit,
    private val onEdit: (MealScheduleEntity) -> Unit,
    private val onDelete: (MealScheduleEntity) -> Unit
) : RecyclerView.Adapter<ScheduleAdapter.ScheduleViewHolder>() {

    private val items = mutableListOf<MealScheduleEntity>()

    fun submit(list: List<MealScheduleEntity>) {
        items.clear()
        items.addAll(list)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ScheduleViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_schedule, parent, false)
        return ScheduleViewHolder(view)
    }

    override fun onBindViewHolder(holder: ScheduleViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    inner class ScheduleViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val emoji: TextView = itemView.findViewById(R.id.tvScheduleEmoji)
        private val type: TextView = itemView.findViewById(R.id.tvScheduleType)
        private val time: TextView = itemView.findViewById(R.id.tvScheduleTime)
        private val switch: MaterialSwitch = itemView.findViewById(R.id.switchSchedule)
        private val edit: MaterialButton = itemView.findViewById(R.id.btnEditSchedule)
        private val delete: MaterialButton = itemView.findViewById(R.id.btnDeleteSchedule)

        fun bind(item: MealScheduleEntity) {
            emoji.text = when (item.mealType) {
                "Sarapan" -> "🌅"
                "Makan Siang" -> "☀️"
                "Makan Malam" -> "🌙"
                else -> "🍎"
            }
            type.text = item.mealType
            time.text = "${item.time} WIB · Target ${item.targetCalories} kkal"

            switch.setOnCheckedChangeListener(null)
            switch.isChecked = item.isEnabled
            switch.setOnCheckedChangeListener { _, checked -> onToggle(item, checked) }

            edit.setOnClickListener { onEdit(item) }
            delete.setOnClickListener { onDelete(item) }
        }
    }
}
