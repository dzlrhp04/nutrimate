package com.example.nutrimate.data.entity

import com.google.firebase.firestore.IgnoreExtraProperties

/**
 * Model akun pengguna NutriMate yang disimpan di Cloud Firestore (koleksi "users").
 * Mendukung dua peran: MAHASISWA dan ADMIN.
 */
@IgnoreExtraProperties
data class UserEntity(
    val id: Long = 0L,
    val firebaseUid: String = "",
    val fullName: String = "",
    val email: String = "",
    val username: String = "",
    val password: String = "",
    val photoPath: String = "",
    val role: String = "mahasiswa",
    val calorieTarget: Int = 2000,
    val waterTarget: Int = 2000,
    val createdAt: Long = System.currentTimeMillis()
)
