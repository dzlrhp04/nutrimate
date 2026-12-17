package com.example.nutrimate.data

import com.example.nutrimate.data.entity.FoodConsumptionEntity
import com.example.nutrimate.data.entity.FoodEntity
import com.example.nutrimate.data.entity.MealScheduleEntity
import com.example.nutrimate.data.entity.UserEntity
import com.example.nutrimate.data.entity.WaterConsumptionEntity
import com.example.nutrimate.util.DateUtils
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings
import kotlinx.coroutines.tasks.await
import kotlin.math.abs
import java.util.concurrent.atomic.AtomicLong

/**
 * Repository utama NutriMate menggunakan Firebase Cloud Firestore.
 * Seluruh operasi CRUD (Create, Read, Update, Delete) terhubung langsung ke Cloud Firestore:
 * - users
 * - foods
 * - food_consumptions
 * - water_consumptions
 * - meal_schedules
 */
class NutriMateRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    init {
        runCatching {
            val settings = FirebaseFirestoreSettings.Builder()
                .setLocalCacheSettings(PersistentCacheSettings.newBuilder().build())
                .build()
            firestore.firestoreSettings = settings
        }
    }

    private val idCounter = AtomicLong(System.currentTimeMillis())

    fun nextId(): Long = idCounter.updateAndGet { prev ->
        val now = System.currentTimeMillis()
        if (now > prev) now else prev + 1L
    }

    val users = UserFirestoreRepository(firestore, ::nextId)
    val foods = FoodFirestoreRepository(firestore, ::nextId)
    val consumptions = FoodConsumptionFirestoreRepository(firestore, ::nextId)
    val waters = WaterConsumptionFirestoreRepository(firestore, ::nextId)
    val schedules = MealScheduleFirestoreRepository(firestore, ::nextId)

    /**
     * Mengisi data awal (akun demo, menu, jadwal) ke Cloud Firestore
     * saat koleksi "users" masih kosong.
     */
    suspend fun seedIfNeeded() {
        if (users.count() > 0) return

        val studentId = users.insert(
            UserEntity(
                fullName = "Raka Pratama",
                email = "raka.pratama@mahasiswa.ac.id",
                username = "raka",
                password = "123456",
                calorieTarget = 2000,
                waterTarget = 2000
            )
        )

        val demoFoods = listOf(
            FoodEntity(
                name = "Nasi Ayam Panggang + Sayur",
                description = "Nasi ayam panggang bumbu rempah dengan tumis sayur segar, cocok untuk makan siang setelah kelas.",
                portion = "1 Porsi (380 gram)",
                imagePath = "food_nasi_ayam",
                calories = 520,
                protein = 36,
                carbs = 54,
                fat = 14,
                composition = "Dada ayam panggang 150g, nasi 150g, buncis & wortel 80g, minyak zaitun"
            ),
            FoodEntity(
                name = "Nasi Pecel + Telur",
                description = "Pecel sayur dengan bumbu kacang, telur rebus, dan nasi hangat. Menu hemat favorit mahasiswa.",
                portion = "1 Piring (350 gram)",
                imagePath = "food_nasi_pecel",
                calories = 450,
                protein = 18,
                carbs = 52,
                fat = 15,
                composition = "Nasi 150g, sayuran rebus 100g, telur ayam 1 butir, bumbu kacang"
            ),
            FoodEntity(
                name = "Nasi Ikan + Tumis Kangkung",
                description = "Ikan kembung goreng tanpa minyak berlebih dengan tumis kangkung dan nasi putih.",
                portion = "1 Porsi (400 gram)",
                imagePath = "food_ikan_kangkung",
                calories = 430,
                protein = 32,
                carbs = 48,
                fat = 12,
                composition = "Ikan kembung 150g, nasi 150g, kangkung 100g, bawang putih"
            ),
            FoodEntity(
                name = "Soto Ayam Bening Tanpa Santan",
                description = "Soto ayam kuah bening tanpa santan, hangat dan ringan untuk sarapan atau makan malam.",
                portion = "1 Mangkuk (300 gram)",
                imagePath = "food_soto_ayam",
                calories = 340,
                protein = 26,
                carbs = 30,
                fat = 9,
                composition = "Ayam kampung 100g, bihun 50g, kol, tomat, seledri, kuah kaldu"
            ),
            FoodEntity(
                name = "Gado-Gado Sayur Segar",
                description = "Aneka sayur segar dengan bumbu kacang dan kerupuk, kaya serat dan vitamin.",
                portion = "1 Piring (300 gram)",
                imagePath = "food_gado_gado",
                calories = 310,
                protein = 12,
                carbs = 38,
                fat = 12,
                composition = "Kacang panjang, kentang, tauge, kol, telur, bumbu kacang"
            ),
            FoodEntity(
                name = "Smoothie Bowl Buah Naga",
                description = "Smoothie bowl buah naga dengan granola dan potongan pisang, camilan sehat kaya antioksidan.",
                portion = "1 Mangkuk (250 gram)",
                imagePath = "food_smoothie_bowl",
                calories = 280,
                protein = 8,
                carbs = 45,
                fat = 7,
                composition = "Buah naga 150g, yogurt rendah lemak 80g, granola 30g, pisang"
            ),
            FoodEntity(
                name = "Telur Rebus + Buah Potong",
                description = "Paket sarapan murah berisi dua telur rebus dan potongan buah musiman.",
                portion = "1 Paket (200 gram)",
                imagePath = "food_telur_buah",
                calories = 220,
                protein = 14,
                carbs = 18,
                fat = 9,
                composition = "Telur ayam 2 butir, pepaya 100g, semangka 50g"
            ),
            FoodEntity(
                name = "Nasi Merah + Tempe Orek",
                description = "Nasi merah dengan tempe orek manis pedas dan lalapan, kaya serat dan protein nabati.",
                portion = "1 Porsi (350 gram)",
                imagePath = "food_nasi_merah_tempe",
                calories = 480,
                protein = 22,
                carbs = 60,
                fat = 16,
                composition = "Nasi merah 150g, tempe 100g, kecap manis, cabai, timun"
            )
        )

        val insertedFoodIds = demoFoods.map { foods.insert(it) }

        val today = DateUtils.todayIso()
        consumptions.insert(
            FoodConsumptionEntity(
                userId = studentId,
                foodId = insertedFoodIds.getOrNull(0),
                foodName = "Nasi Ayam Panggang + Sayur",
                mealType = "Makan Siang",
                portion = "1 Porsi",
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
                foodId = insertedFoodIds.getOrNull(3),
                foodName = "Soto Ayam Bening Tanpa Santan",
                mealType = "Sarapan",
                portion = "1 Mangkuk",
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

    // ==================== CRUD USERS (Firestore: "users") ====================
    class UserFirestoreRepository(
        private val db: FirebaseFirestore,
        private val generateId: () -> Long
    ) {
        private val col = db.collection("users")

        suspend fun insert(user: UserEntity): Long {
            val assignedId = if (user.id > 0L) user.id else generateId()
            val entity = user.copy(
                id = assignedId,
                email = user.email.trim().lowercase(),
                username = user.username.trim().lowercase()
            )
            col.document(assignedId.toString()).set(entity).await()
            return assignedId
        }

        suspend fun update(user: UserEntity) {
            if (user.id <= 0L) return
            val normalized = user.copy(
                email = user.email.trim().lowercase(),
                username = user.username.trim().lowercase()
            )
            col.document(user.id.toString()).set(normalized).await()
        }

        suspend fun getById(id: Long): UserEntity? {
            if (id <= 0L) return null
            return col.document(id.toString()).get().await()
                .toObject(UserEntity::class.java)
        }

        suspend fun findByUid(uid: String): UserEntity? {
            if (uid.isBlank()) return null
            return col.whereEqualTo("firebaseUid", uid)
                .limit(1)
                .get()
                .await()
                .documents
                .firstOrNull()
                ?.toObject(UserEntity::class.java)
        }

        suspend fun findByEmail(email: String): UserEntity? {
            val normalized = email.trim().lowercase()
            if (normalized.isBlank()) return null
            return col.whereEqualTo("email", normalized)
                .limit(1)
                .get()
                .await()
                .documents
                .firstOrNull()
                ?.toObject(UserEntity::class.java)
        }

        suspend fun findByUsername(username: String): UserEntity? {
            val normalized = username.trim().lowercase()
            if (normalized.isBlank()) return null
            return col.whereEqualTo("username", normalized)
                .limit(1)
                .get()
                .await()
                .documents
                .firstOrNull()
                ?.toObject(UserEntity::class.java)
        }

        suspend fun findExisting(email: String, username: String): UserEntity? {
            return findByEmail(email) ?: findByUsername(username)
        }

        suspend fun updateTargets(userId: Long, calorie: Int, water: Int) {
            if (userId <= 0L) return
            col.document(userId.toString())
                .update(mapOf("calorieTarget" to calorie, "waterTarget" to water))
                .await()
        }

        suspend fun count(): Int {
            return col.limit(5).get().await().size()
        }
    }

    // ==================== KATALOG FOODS (Firestore: "foods", read-only untuk user) ====================
    class FoodFirestoreRepository(
        private val db: FirebaseFirestore,
        private val generateId: () -> Long
    ) {
        private val col = db.collection("foods")

        suspend fun insert(food: FoodEntity): Long {
            val assignedId = if (food.id > 0L) food.id else generateId()
            val entity = food.copy(id = assignedId)
            col.document(assignedId.toString()).set(entity).await()
            return assignedId
        }

        suspend fun update(food: FoodEntity) {
            if (food.id <= 0L) return
            col.document(food.id.toString()).set(food).await()
        }

        suspend fun deleteById(id: Long) {
            if (id <= 0L) return
            col.document(id.toString()).delete().await()
        }

        suspend fun getById(id: Long): FoodEntity? {
            if (id <= 0L) return null
            return col.document(id.toString()).get().await()
                .toObject(FoodEntity::class.java)
        }

        suspend fun getAvailable(): List<FoodEntity> {
            return col.whereEqualTo("isAvailable", true)
                .get()
                .await()
                .toObjects(FoodEntity::class.java)
                .sortedByDescending { it.createdAt }
        }

        suspend fun getAll(): List<FoodEntity> {
            return col.get()
                .await()
                .toObjects(FoodEntity::class.java)
                .sortedByDescending { it.createdAt }
        }

        /**
         * Rekomendasi menu sehat yang disesuaikan dengan target kalori harian user.
         * Menu diurutkan berdasarkan kesesuaian porsi makan (sekitar 30% target harian)
         * dan kandungan protein.
         */
        suspend fun getRecommendations(
            limit: Int,
            calorieTarget: Int = 2000
        ): List<FoodEntity> {
            val available = col.whereEqualTo("isAvailable", true)
                .get()
                .await()
                .toObjects(FoodEntity::class.java)
            if (available.isEmpty()) return emptyList()

            val perMeal = (calorieTarget.coerceAtLeast(1200) * 0.3).toInt()
            val minCalories = (perMeal * 0.6).toInt()
            val maxCalories = (perMeal * 1.25).toInt()
            val suitable = available.filter { it.calories in minCalories..maxCalories }
            val pool = if (suitable.size >= limit) suitable else available

            return pool.sortedWith(
                compareBy<FoodEntity> { abs(it.calories - perMeal) }
                    .thenByDescending { it.protein }
                    .thenBy { it.calories }
            ).take(limit)
        }

    }

    // ==================== CRUD FOOD CONSUMPTIONS (Firestore: "food_consumptions") ====================
    class FoodConsumptionFirestoreRepository(
        private val db: FirebaseFirestore,
        private val generateId: () -> Long
    ) {
        private val col = db.collection("food_consumptions")

        suspend fun insert(item: FoodConsumptionEntity): Long {
            val assignedId = if (item.id > 0L) item.id else generateId()
            val entity = item.copy(id = assignedId)
            col.document(assignedId.toString()).set(entity).await()
            return assignedId
        }

        suspend fun update(item: FoodConsumptionEntity) {
            if (item.id <= 0L) return
            col.document(item.id.toString()).set(item).await()
        }

        suspend fun deleteById(id: Long) {
            if (id <= 0L) return
            col.document(id.toString()).delete().await()
        }

        suspend fun getById(id: Long): FoodConsumptionEntity? {
            if (id <= 0L) return null
            return col.document(id.toString()).get().await()
                .toObject(FoodConsumptionEntity::class.java)
        }

        suspend fun getByDate(userId: Long, date: String): List<FoodConsumptionEntity> {
            return col.whereEqualTo("userId", userId)
                .get()
                .await()
                .toObjects(FoodConsumptionEntity::class.java)
                .filter { it.date == date }
                .sortedWith(
                    compareByDescending<FoodConsumptionEntity> { it.time }
                        .thenByDescending { it.id }
                )
        }

        suspend fun getBetween(
            userId: Long,
            startDate: String,
            endDate: String
        ): List<FoodConsumptionEntity> {
            return col.whereEqualTo("userId", userId)
                .get()
                .await()
                .toObjects(FoodConsumptionEntity::class.java)
                .filter { it.date in startDate..endDate }
                .sortedWith(
                    compareBy<FoodConsumptionEntity> { it.date }
                        .thenBy { it.time }
                )
        }

        suspend fun countFoodOnDate(userId: Long, foodId: Long, date: String): Int {
            return getByDate(userId, date).count { it.foodId == foodId }
        }
    }

    // ==================== CRUD WATER CONSUMPTIONS (Firestore: "water_consumptions") ====================
    class WaterConsumptionFirestoreRepository(
        private val db: FirebaseFirestore,
        private val generateId: () -> Long
    ) {
        private val col = db.collection("water_consumptions")

        suspend fun insert(item: WaterConsumptionEntity): Long {
            val assignedId = if (item.id > 0L) item.id else generateId()
            val entity = item.copy(id = assignedId)
            col.document(assignedId.toString()).set(entity).await()
            return assignedId
        }

        suspend fun update(item: WaterConsumptionEntity) {
            if (item.id <= 0L) return
            col.document(item.id.toString()).set(item).await()
        }

        suspend fun deleteById(id: Long) {
            if (id <= 0L) return
            col.document(id.toString()).delete().await()
        }

        suspend fun getById(id: Long): WaterConsumptionEntity? {
            if (id <= 0L) return null
            return col.document(id.toString()).get().await()
                .toObject(WaterConsumptionEntity::class.java)
        }

        suspend fun getByDate(userId: Long, date: String): List<WaterConsumptionEntity> {
            return col.whereEqualTo("userId", userId)
                .get()
                .await()
                .toObjects(WaterConsumptionEntity::class.java)
                .filter { it.date == date }
                .sortedWith(
                    compareByDescending<WaterConsumptionEntity> { it.time }
                        .thenByDescending { it.id }
                )
        }

        suspend fun getBetween(
            userId: Long,
            startDate: String,
            endDate: String
        ): List<WaterConsumptionEntity> {
            return col.whereEqualTo("userId", userId)
                .get()
                .await()
                .toObjects(WaterConsumptionEntity::class.java)
                .filter { it.date in startDate..endDate }
                .sortedWith(
                    compareBy<WaterConsumptionEntity> { it.date }
                        .thenBy { it.time }
                )
        }
    }

    // ==================== CRUD MEAL SCHEDULES (Firestore: "meal_schedules") ====================
    class MealScheduleFirestoreRepository(
        private val db: FirebaseFirestore,
        private val generateId: () -> Long
    ) {
        private val col = db.collection("meal_schedules")

        suspend fun insert(schedule: MealScheduleEntity): Long {
            val assignedId = if (schedule.id > 0L) schedule.id else generateId()
            val entity = schedule.copy(id = assignedId)
            col.document(assignedId.toString()).set(entity).await()
            return assignedId
        }

        suspend fun update(schedule: MealScheduleEntity) {
            if (schedule.id <= 0L) return
            col.document(schedule.id.toString()).set(schedule).await()
        }

        suspend fun deleteById(id: Long) {
            if (id <= 0L) return
            col.document(id.toString()).delete().await()
        }

        suspend fun getById(id: Long): MealScheduleEntity? {
            if (id <= 0L) return null
            return col.document(id.toString()).get().await()
                .toObject(MealScheduleEntity::class.java)
        }

        suspend fun getByUser(userId: Long): List<MealScheduleEntity> {
            return col.whereEqualTo("userId", userId)
                .get()
                .await()
                .toObjects(MealScheduleEntity::class.java)
                .sortedBy { it.time }
        }

        suspend fun getEnabledByUser(userId: Long): List<MealScheduleEntity> {
            return col.whereEqualTo("userId", userId)
                .get()
                .await()
                .toObjects(MealScheduleEntity::class.java)
                .filter { it.isEnabled }
                .sortedBy { it.time }
        }

        suspend fun getAllEnabled(): List<MealScheduleEntity> {
            return col.whereEqualTo("isEnabled", true)
                .get()
                .await()
                .toObjects(MealScheduleEntity::class.java)
                .sortedBy { it.time }
        }

        suspend fun setEnabled(id: Long, enabled: Boolean) {
            if (id <= 0L) return
            col.document(id.toString())
                .update("isEnabled", enabled)
                .await()
        }
    }
}
