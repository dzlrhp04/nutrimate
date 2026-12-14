package com.example.nutrimate.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.example.nutrimate.data.entity.FoodEntity

@Dao
interface FoodDao {

    @Insert
    suspend fun insert(food: FoodEntity): Long

    @Update
    suspend fun update(food: FoodEntity)

    @Delete
    suspend fun delete(food: FoodEntity)

    @Query("DELETE FROM foods WHERE id = :foodId AND sellerId = :sellerId")
    suspend fun deleteOwned(foodId: Long, sellerId: Long)

    @Query("SELECT * FROM foods WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): FoodEntity?

    @Query("SELECT * FROM foods WHERE isAvailable = 1 ORDER BY createdAt DESC")
    suspend fun getAvailable(): List<FoodEntity>

    @Query("SELECT * FROM foods ORDER BY createdAt DESC")
    suspend fun getAll(): List<FoodEntity>

    @Query("SELECT * FROM foods WHERE sellerId = :sellerId ORDER BY createdAt DESC")
    suspend fun getBySeller(sellerId: Long): List<FoodEntity>

    @Query("SELECT * FROM foods WHERE isAvailable = 1 ORDER BY calories ASC LIMIT :limit")
    suspend fun getRecommendations(limit: Int): List<FoodEntity>

    @Query("UPDATE foods SET isAvailable = :available WHERE id = :foodId AND sellerId = :sellerId")
    suspend fun setAvailability(foodId: Long, sellerId: Long, available: Boolean)

    @Query("SELECT COUNT(*) FROM foods WHERE sellerId = :sellerId")
    suspend fun countBySeller(sellerId: Long): Int
}
