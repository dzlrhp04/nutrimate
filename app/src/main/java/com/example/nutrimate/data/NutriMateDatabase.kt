package com.example.nutrimate.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.nutrimate.data.dao.FoodConsumptionDao
import com.example.nutrimate.data.dao.FoodDao
import com.example.nutrimate.data.dao.MealScheduleDao
import com.example.nutrimate.data.dao.UserDao
import com.example.nutrimate.data.dao.WaterConsumptionDao
import com.example.nutrimate.data.entity.FoodConsumptionEntity
import com.example.nutrimate.data.entity.FoodEntity
import com.example.nutrimate.data.entity.MealScheduleEntity
import com.example.nutrimate.data.entity.UserEntity
import com.example.nutrimate.data.entity.WaterConsumptionEntity

@Database(
    entities = [
        UserEntity::class,
        FoodEntity::class,
        FoodConsumptionEntity::class,
        WaterConsumptionEntity::class,
        MealScheduleEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class NutriMateDatabase : RoomDatabase() {

    abstract fun userDao(): UserDao
    abstract fun foodDao(): FoodDao
    abstract fun foodConsumptionDao(): FoodConsumptionDao
    abstract fun waterConsumptionDao(): WaterConsumptionDao
    abstract fun mealScheduleDao(): MealScheduleDao

    companion object {
        @Volatile
        private var INSTANCE: NutriMateDatabase? = null

        fun getInstance(context: Context): NutriMateDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    NutriMateDatabase::class.java,
                    "nutrimate.db"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
