package com.example.nutrimate.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.example.nutrimate.data.entity.WaterConsumptionEntity

@Dao
interface WaterConsumptionDao {

    @Insert
    suspend fun insert(item: WaterConsumptionEntity): Long

    @Update
    suspend fun update(item: WaterConsumptionEntity)

    @Query("DELETE FROM water_consumptions WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT * FROM water_consumptions WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): WaterConsumptionEntity?

    @Query(
        "SELECT * FROM water_consumptions WHERE userId = :userId AND date = :date " +
            "ORDER BY time DESC, id DESC"
    )
    suspend fun getByDate(userId: Long, date: String): List<WaterConsumptionEntity>

    @Query(
        "SELECT * FROM water_consumptions WHERE userId = :userId " +
            "AND date BETWEEN :startDate AND :endDate ORDER BY date, time"
    )
    suspend fun getBetween(
        userId: Long,
        startDate: String,
        endDate: String
    ): List<WaterConsumptionEntity>
}
