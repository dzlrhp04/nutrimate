package com.example.nutrimate.data.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Menu makanan yang ditambahkan oleh penjual.
 * sellerId menunjuk ke UserEntity dengan role seller.
 */
@Entity(
    tableName = "foods",
    indices = [Index(value = ["sellerId"])]
)
data class FoodEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sellerId: Long,
    val storeName: String,
    val name: String,
    val price: Int,
    val description: String = "",
    val portion: String = "1 Porsi",
    val imagePath: String = "",
    val emoji: String = "🍽️",
    val calories: Int = 0,
    val protein: Int = 0,
    val carbs: Int = 0,
    val fat: Int = 0,
    val composition: String = "",
    val isAvailable: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)
