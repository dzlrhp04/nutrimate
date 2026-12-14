package com.example.nutrimate.data.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** Jadwal makan harian milik mahasiswa. */
@Entity(
    tableName = "meal_schedules",
    indices = [Index(value = ["userId"])]
)
data class MealScheduleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val mealType: String,
    val time: String,
    val targetCalories: Int,
    val isEnabled: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)
