package com.example.nutrimate.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.example.nutrimate.data.entity.MealScheduleEntity

@Dao
interface MealScheduleDao {

    @Insert
    suspend fun insert(schedule: MealScheduleEntity): Long

    @Update
    suspend fun update(schedule: MealScheduleEntity)

    @Query("DELETE FROM meal_schedules WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT * FROM meal_schedules WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): MealScheduleEntity?

    @Query("SELECT * FROM meal_schedules WHERE userId = :userId ORDER BY time")
    suspend fun getByUser(userId: Long): List<MealScheduleEntity>

    @Query("SELECT * FROM meal_schedules WHERE userId = :userId AND isEnabled = 1 ORDER BY time")
    suspend fun getEnabledByUser(userId: Long): List<MealScheduleEntity>

    @Query("SELECT * FROM meal_schedules WHERE isEnabled = 1 ORDER BY time")
    suspend fun getAllEnabled(): List<MealScheduleEntity>

    @Query("UPDATE meal_schedules SET isEnabled = :enabled WHERE id = :id")
    suspend fun setEnabled(id: Long, enabled: Boolean)
}
