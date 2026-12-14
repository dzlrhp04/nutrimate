package com.example.nutrimate

import android.app.Application
import com.example.nutrimate.data.NutriMateDatabase
import com.example.nutrimate.data.NutriMateRepository

/**
 * Application class sederhana supaya database dan repository
 * bisa dipakai bersama oleh Activity dan Fragment.
 */
class NutriMateApp : Application() {

    val database: NutriMateDatabase by lazy {
        NutriMateDatabase.getInstance(this)
    }

    val repository: NutriMateRepository by lazy {
        NutriMateRepository(database)
    }
}
