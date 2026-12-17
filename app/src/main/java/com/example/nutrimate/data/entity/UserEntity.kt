package com.example.nutrimate.data.entity

import com.google.firebase.firestore.IgnoreExtraProperties

/**
 * Model akun mahasiswa NutriMate yang disimpan di Cloud Firestore (koleksi "users").
 * NutriMate hanya dipakai oleh mahasiswa.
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
    val calorieTarget: Int = 2000,
    val waterTarget: Int = 2000,
    val createdAt: Long = System.currentTimeMillis()
)
