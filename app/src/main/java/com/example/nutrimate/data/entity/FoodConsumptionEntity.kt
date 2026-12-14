package com.example.nutrimate.data.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Catatan makanan yang sudah dikonsumsi mahasiswa.
 * date memakai format yyyy-MM-dd agar mudah dihitung per hari.
 */
@Entity(
    tableName = "food_consumptions",
    indices = [Index(value = ["userId", "date"])]
)
data class FoodConsumptionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val foodId: Long? = null,
    val foodName: String,
    val mealType: String,
    val portion: String = "1 Porsi",
    val emoji: String = "🍽️",
    val calories: Int,
    val protein: Int = 0,
    val carbs: Int = 0,
    val fat: Int = 0,
    val date: String,
    val time: String,
    val createdAt: Long = System.currentTimeMillis()
)
