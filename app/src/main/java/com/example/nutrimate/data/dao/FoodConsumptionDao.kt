package com.example.nutrimate.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.example.nutrimate.data.entity.FoodConsumptionEntity

@Dao
interface FoodConsumptionDao {

    @Insert
    suspend fun insert(item: FoodConsumptionEntity): Long

    @Update
    suspend fun update(item: FoodConsumptionEntity)

    @Query("DELETE FROM food_consumptions WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT * FROM food_consumptions WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): FoodConsumptionEntity?

    @Query(
        "SELECT * FROM food_consumptions WHERE userId = :userId AND date = :date " +
            "ORDER BY time DESC, id DESC"
    )
    suspend fun getByDate(userId: Long, date: String): List<FoodConsumptionEntity>

    @Query(
        "SELECT * FROM food_consumptions WHERE userId = :userId " +
            "AND date BETWEEN :startDate AND :endDate ORDER BY date, time"
    )
    suspend fun getBetween(
        userId: Long,
        startDate: String,
        endDate: String
    ): List<FoodConsumptionEntity>

    @Query(
        "SELECT COUNT(*) FROM food_consumptions WHERE userId = :userId " +
            "AND foodId = :foodId AND date = :date"
    )
    suspend fun countFoodOnDate(userId: Long, foodId: Long, date: String): Int
}
