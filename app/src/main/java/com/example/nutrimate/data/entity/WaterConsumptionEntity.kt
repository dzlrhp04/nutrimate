package com.example.nutrimate.data.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** Catatan konsumsi air minum mahasiswa. */
@Entity(
    tableName = "water_consumptions",
    indices = [Index(value = ["userId", "date"])]
)
data class WaterConsumptionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val amountMl: Int,
    val date: String,
    val time: String,
    val createdAt: Long = System.currentTimeMillis()
)
