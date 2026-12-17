package com.example.nutrimate.data.entity

/**
 * Model catatan konsumsi air minum mahasiswa di Cloud Firestore (koleksi "water_consumptions").
 */
data class WaterConsumptionEntity(
    val id: Long = 0L,
    val userId: Long = 0L,
    val amountMl: Int = 0,
    val date: String = "",
    val time: String = "",
    val createdAt: Long = System.currentTimeMillis()
)
