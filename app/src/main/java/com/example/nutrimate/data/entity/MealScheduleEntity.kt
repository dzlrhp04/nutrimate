package com.example.nutrimate.data.entity

import com.google.firebase.firestore.PropertyName

/**
 * Model jadwal makan harian milik mahasiswa di Cloud Firestore (koleksi "meal_schedules").
 */
data class MealScheduleEntity(
    val id: Long = 0L,
    val userId: Long = 0L,
    val mealType: String = "",
    val time: String = "",
    val targetCalories: Int = 0,
    @get:PropertyName("isEnabled")
    @set:PropertyName("isEnabled")
    var isEnabled: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)
