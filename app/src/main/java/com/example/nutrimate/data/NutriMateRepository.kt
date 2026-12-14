package com.example.nutrimate.data

import com.example.nutrimate.data.entity.FoodConsumptionEntity
import com.example.nutrimate.data.entity.FoodEntity
import com.example.nutrimate.data.entity.MealScheduleEntity
import com.example.nutrimate.data.entity.UserEntity
import com.example.nutrimate.data.entity.WaterConsumptionEntity
import com.example.nutrimate.util.DateUtils

/**
 * Repository menjadi jembatan antara UI dan Room.
 * Semua operasi database lewat repository supaya mudah dibaca.
 */
class NutriMateRepository(private val db: NutriMateDatabase) {

    val users = db.userDao()
    val foods = db.foodDao()
    val consumptions = db.foodConsumptionDao()
    val waters = db.waterConsumptionDao()
    val schedules = db.mealScheduleDao()

    /**
     * Mengisi data awal (akun demo, menu, jadwal) saat aplikasi pertama kali dibuka.
     * Data hanya dibuat jika tabel user masih kosong.
     */
    suspend fun seedIfNeeded() {
        if (users.count() > 0) return

        // Tiga akun penjual demo, masing-masing hanya melihat menunya sendiri.
        val sellerSariId = users.insert(
            UserEntity(
                fullName = "Sari Wulandari",
                email = "sari@penjual.ac.id",
                username = "sari",
                password = "123456",
                role = UserEntity.ROLE_SELLER,
                storeName = "Kantin Sehat FKM"
            )
        )
        val sellerBudiId = users.insert(
            UserEntity(
                fullName = "Budi Santoso",
                email = "budi@penjual.ac.id",
                username = "budi",
                password = "123456",
                role = UserEntity.ROLE_SELLER,
                storeName = "Dapur Kampus Sejahtera"
            )
        )
        val sellerTonoId = users.insert(
            UserEntity(
                fullName = "Tono Hidayat",
                email = "tono@penjual.ac.id",
                username = "tono",
                password = "123456",
                role = UserEntity.ROLE_SELLER,
                storeName = "Kantin Teknik"
            )
        )

        val studentId = users.insert(
            UserEntity(
                fullName = "Raka Pratama",
                email = "raka.pratama@mahasiswa.ac.id",
                username = "raka",
                password = "123456",
                role = UserEntity.ROLE_STUDENT,
                calorieTarget = 2000,
                waterTarget = 2000
            )
        )

        val demoFoods = listOf(
            FoodEntity(
                sellerId = sellerSariId,
                storeName = "Kantin Sehat FKM",
                name = "Nasi Ayam Panggang + Sayur",
                price = 15000,
                description = "Nasi ayam panggang bumbu rempah dengan tumis sayur segar, cocok untuk makan siang setelah kelas.",
                portion = "1 Porsi (380 gram)",
                imagePath = "food_nasi_ayam",
                emoji = "🍗",
                calories = 520,
                protein = 36,
                carbs = 54,
                fat = 14,
                composition = "Dada ayam panggang 150g, nasi 150g, buncis & wortel 80g, minyak zaitun"
            ),
            FoodEntity(
                sellerId = sellerSariId,
                storeName = "Kantin Sehat FKM",
                name = "Nasi Pecel + Telur",
                price = 12000,
                description = "Pecel sayur dengan bumbu kacang, telur rebus, dan nasi hangat. Menu hemat favorit mahasiswa.",
                portion = "1 Piring (350 gram)",
                imagePath = "food_nasi_pecel",
                emoji = "🥗",
                calories = 450,
                protein = 18,
                carbs = 52,
                fat = 15,
                composition = "Nasi 150g, sayuran rebus 100g, telur ayam 1 butir, bumbu kacang"
            ),
            FoodEntity(
                sellerId = sellerBudiId,
                storeName = "Dapur Kampus Sejahtera",
                name = "Nasi Ikan + Tumis Kangkung",
                price = 17000,
                description = "Ikan kembung goreng tanpa minyak berlebih dengan tumis kangkung dan nasi putih.",
                portion = "1 Porsi (400 gram)",
                imagePath = "food_ikan_kangkung",
                emoji = "🐟",
                calories = 430,
                protein = 32,
                carbs = 48,
                fat = 12,
                composition = "Ikan kembung 150g, nasi 150g, kangkung 100g, bawang putih"
            ),
            FoodEntity(
                sellerId = sellerTonoId,
                storeName = "Kantin Teknik",
                name = "Soto Ayam Bening Tanpa Santan",
                price = 13000,
                description = "Soto ayam kuah bening tanpa santan, hangat dan ringan untuk sarapan atau makan malam.",
                portion = "1 Mangkuk (300 gram)",
                imagePath = "food_soto_ayam",
                emoji = "🍲",
                calories = 340,
                protein = 26,
                carbs = 30,
                fat = 9,
                composition = "Ayam kampung 100g, bihun 50g, kol, tomat, seledri, kuah kaldu"
            ),
            FoodEntity(
                sellerId = sellerSariId,
                storeName = "Kantin Sehat FKM",
                name = "Gado-Gado Sayur Segar",
                price = 11000,
                description = "Aneka sayur segar dengan bumbu kacang dan kerupuk, kaya serat dan vitamin.",
                portion = "1 Piring (300 gram)",
                imagePath = "food_gado_gado",
                emoji = "🥙",
                calories = 310,
                protein = 12,
                carbs = 38,
                fat = 12,
                composition = "Kacang panjang, kentang, tauge, kol, telur, bumbu kacang"
            ),
            FoodEntity(
                sellerId = sellerSariId,
                storeName = "Kantin Sehat FKM",
                name = "Smoothie Bowl Buah Naga",
                price = 18000,
                description = "Smoothie bowl buah naga dengan granola dan potongan pisang, camilan sehat kaya antioksidan.",
                portion = "1 Mangkuk (250 gram)",
                imagePath = "food_smoothie_bowl",
                emoji = "🍓",
                calories = 280,
                protein = 8,
                carbs = 45,
                fat = 7,
                composition = "Buah naga 150g, yogurt rendah lemak 80g, granola 30g, pisang"
            ),
            FoodEntity(
                sellerId = sellerTonoId,
                storeName = "Kantin Teknik",
                name = "Telur Rebus + Buah Potong",
                price = 8000,
                description = "Paket sarapan murah berisi dua telur rebus dan potongan buah musiman.",
                portion = "1 Paket (200 gram)",
                imagePath = "food_telur_buah",
                emoji = "🥚",
                calories = 220,
                protein = 14,
                carbs = 18,
                fat = 9,
                composition = "Telur ayam 2 butir, pepaya 100g, semangka 50g"
            ),
            FoodEntity(
                sellerId = sellerBudiId,
                storeName = "Dapur Kampus Sejahtera",
                name = "Nasi Merah + Tempe Orek",
                price = 14000,
                description = "Nasi merah dengan tempe orek manis pedas dan lalapan, kaya serat dan protein nabati.",
                portion = "1 Porsi (350 gram)",
                imagePath = "food_nasi_merah_tempe",
                emoji = "🍛",
                calories = 480,
                protein = 22,
                carbs = 60,
                fat = 16,
                composition = "Nasi merah 150g, tempe 100g, kecap manis, cabai, timun"
            )
        )

        demoFoods.forEach { foods.insert(it) }

        val today = DateUtils.todayIso()
        consumptions.insert(
            FoodConsumptionEntity(
                userId = studentId,
                foodId = 1,
                foodName = "Nasi Ayam Panggang + Sayur",
                mealType = "Makan Siang",
                portion = "1 Porsi",
                emoji = "🍗",
                calories = 520,
                protein = 36,
                carbs = 54,
                fat = 14,
                date = today,
                time = "12:30"
            )
        )
        consumptions.insert(
            FoodConsumptionEntity(
                userId = studentId,
                foodId = 4,
                foodName = "Soto Ayam Bening Tanpa Santan",
                mealType = "Sarapan",
                portion = "1 Mangkuk",
                emoji = "🍲",
                calories = 300,
                protein = 24,
                carbs = 27,
                fat = 8,
                date = today,
                time = "07:15"
            )
        )
        waters.insert(
            WaterConsumptionEntity(
                userId = studentId,
                amountMl = 1000,
                date = today,
                time = "09:30"
            )
        )

        createDefaultSchedules(studentId, 2000)
    }

    suspend fun createDefaultSchedules(userId: Long, calorieTarget: Int) {
        val defaults = listOf(
            "Sarapan" to ("07:00" to 25),
            "Makan Siang" to ("12:00" to 35),
            "Makan Malam" to ("18:30" to 30),
            "Camilan" to ("15:30" to 10)
        )
        defaults.forEach { (type, detail) ->
            val (time, percent) = detail
            schedules.insert(
                MealScheduleEntity(
                    userId = userId,
                    mealType = type,
                    time = time,
                    targetCalories = calorieTarget * percent / 100,
                    isEnabled = true
                )
            )
        }
    }

    /** Persentase target kalori untuk tiap waktu makan. */
    fun mealPercentage(mealType: String): Int = when (mealType) {
        "Sarapan" -> 25
        "Makan Siang" -> 35
        "Makan Malam" -> 30
        else -> 10
    }

    fun mealEmoji(mealType: String): String = when (mealType) {
        "Sarapan" -> "🌅"
        "Makan Siang" -> "☀️"
        "Makan Malam" -> "🌙"
        else -> "🍎"
    }
}
