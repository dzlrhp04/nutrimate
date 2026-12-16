package com.example.nutrimate.data.entity

/**
 * Model akun pengguna NutriMate yang disimpan di Cloud Firestore (koleksi "users").
 * role hanya berisi "student" atau "seller".
 */
data class UserEntity(
    val id: Long = 0L,
    val firebaseUid: String = "",
    val fullName: String = "",
    val email: String = "",
    val username: String = "",
    val password: String = "",
    val role: String = ROLE_STUDENT,
    val storeName: String = "",
    val photoPath: String = "",
    val calorieTarget: Int = 2000,
    val waterTarget: Int = 2000,
    val createdAt: Long = System.currentTimeMillis()
) {
    companion object {
        const val ROLE_STUDENT = "student"
        const val ROLE_SELLER = "seller"
    }
}
