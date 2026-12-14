package com.example.nutrimate.data.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Semua akun NutriMate disimpan di tabel ini.
 * role hanya berisi "student" atau "seller".
 */
@Entity(
    tableName = "users",
    indices = [
        Index(value = ["email"], unique = true),
        Index(value = ["username"], unique = true)
    ]
)
data class UserEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fullName: String,
    val email: String,
    val username: String,
    val password: String,
    val role: String,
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
