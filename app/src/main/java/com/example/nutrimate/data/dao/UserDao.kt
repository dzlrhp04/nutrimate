package com.example.nutrimate.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.example.nutrimate.data.entity.UserEntity

@Dao
interface UserDao {

    @Insert
    suspend fun insert(user: UserEntity): Long

    @Update
    suspend fun update(user: UserEntity)

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): UserEntity?

    /** Login memakai email ATAU username. */
    @Query(
        "SELECT * FROM users WHERE (email = :login OR username = :login) " +
            "AND password = :password LIMIT 1"
    )
    suspend fun login(login: String, password: String): UserEntity?

    @Query("SELECT * FROM users WHERE email = :email OR username = :username LIMIT 1")
    suspend fun findExisting(email: String, username: String): UserEntity?

    @Query("SELECT * FROM users WHERE username = :username LIMIT 1")
    suspend fun findByUsername(username: String): UserEntity?

    @Query("SELECT * FROM users WHERE email = :email LIMIT 1")
    suspend fun findByEmail(email: String): UserEntity?

    @Query("UPDATE users SET calorieTarget = :calorie, waterTarget = :water WHERE id = :userId")
    suspend fun updateTargets(userId: Long, calorie: Int, water: Int)

    @Query("SELECT COUNT(*) FROM users")
    suspend fun count(): Int
}
