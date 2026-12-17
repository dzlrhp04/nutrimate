package com.example.nutrimate.data.entity

import com.google.firebase.firestore.IgnoreExtraProperties

/**
 * Model catatan makanan yang dikonsumsi mahasiswa di Cloud Firestore (koleksi "food_consumptions").
 * date memakai format yyyy-MM-dd agar mudah dihitung per hari.
 */
@IgnoreExtraProperties
data class FoodConsumptionEntity(
    val id: Long = 0L,
    val userId: Long = 0L,
    val foodId: Long? = null,
    val foodName: String = "",
    val mealType: String = "",
    val portion: String = "1 Porsi",
    val calories: Int = 0,
    val protein: Int = 0,
    val carbs: Int = 0,
    val fat: Int = 0,
    val date: String = "",
    val time: String = "",
    val createdAt: Long = System.currentTimeMillis()
)
