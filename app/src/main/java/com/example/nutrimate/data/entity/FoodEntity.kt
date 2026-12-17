package com.example.nutrimate.data.entity

import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName

/**
 * Model menu rekomendasi makanan sehat di Cloud Firestore (koleksi "foods").
 * Menu dikelola oleh admin dan ditampilkan ke mahasiswa.
 */
@IgnoreExtraProperties
data class FoodEntity(
    val id: Long = 0L,
    val name: String = "",
    val description: String = "",
    val category: String = "Menu Seimbang",
    val portion: String = "1 Porsi",
    val imagePath: String = "",
    val calories: Int = 0,
    val protein: Int = 0,
    val carbs: Int = 0,
    val fat: Int = 0,
    val composition: String = "",
    val recommendationLabel: String = "Menu Seimbang",
    @get:PropertyName("isAvailable")
    @set:PropertyName("isAvailable")
    var isAvailable: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)
