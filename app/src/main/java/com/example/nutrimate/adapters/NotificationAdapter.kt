package com.example.nutrimate.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.nutrimate.R

/** Satu baris pengingat di halaman Notifikasi. */
data class NotificationItem(
    val mealType: String,
    val title: String,
    val message: String,
    val time: String
)

/**
 * Adapter sederhana untuk daftar pengingat.
 */
class NotificationAdapter : RecyclerView.Adapter<NotificationAdapter.NotificationViewHolder>() {

    private val items = mutableListOf<NotificationItem>()

    fun submit(list: List<NotificationItem>) {
        items.clear()
        items.addAll(list)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): NotificationViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_notification, parent, false)
        return NotificationViewHolder(view)
    }

    override fun onBindViewHolder(holder: NotificationViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    class NotificationViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val icon: ImageView = itemView.findViewById(R.id.ivNotificationIcon)
        private val title: TextView = itemView.findViewById(R.id.tvNotificationTitle)
        private val message: TextView = itemView.findViewById(R.id.tvNotificationMessage)
        private val time: TextView = itemView.findViewById(R.id.tvNotificationTime)

        fun bind(item: NotificationItem) {
            icon.setImageResource(mealTypeIcon(item.mealType))
            title.text = item.title
            message.text = item.message
            time.text = item.time
        }
    }
}

/** Ikon vektor material untuk setiap waktu makan. */
fun mealTypeIcon(mealType: String): Int = when (mealType) {
    "Sarapan" -> R.drawable.ic_sun
    "Makan Siang" -> R.drawable.ic_sun
    "Makan Malam" -> R.drawable.ic_moon
    else -> R.drawable.ic_apple
}
