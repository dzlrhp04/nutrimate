package com.example.nutrimate.data.entity

import com.google.firebase.firestore.PropertyName

/**
 * Model menu makanan yang ditambahkan oleh penjual di Cloud Firestore (koleksi "foods").
 * sellerId menunjuk ke UserEntity dengan role seller.
 */
data class FoodEntity(
    val id: Long = 0L,
    val sellerId: Long = 0L,
    val storeName: String = "",
    val name: String = "",
    val price: Int = 0,
    val description: String = "",
    val portion: String = "1 Porsi",
    val imagePath: String = "",
    val emoji: String = "🍽️",
    val calories: Int = 0,
    val protein: Int = 0,
    val carbs: Int = 0,
    val fat: Int = 0,
    val composition: String = "",
    @get:PropertyName("isAvailable")
    @set:PropertyName("isAvailable")
    var isAvailable: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)
