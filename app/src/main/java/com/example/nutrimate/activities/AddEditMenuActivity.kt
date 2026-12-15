package com.example.nutrimate.activities

import android.net.Uri
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.nutrimate.NutriMateApp
import com.example.nutrimate.R
import com.example.nutrimate.data.SessionManager
import com.example.nutrimate.data.entity.FoodEntity
import com.example.nutrimate.data.entity.UserEntity
import com.example.nutrimate.util.ImageUtils
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.materialswitch.MaterialSwitch
import kotlinx.coroutines.launch

/**
 * Form tambah / ubah menu milik penjual.
 * Penjual hanya boleh mengubah menu yang benar-benar miliknya.
 */
class AddEditMenuActivity : AppCompatActivity() {

    private val app by lazy { application as NutriMateApp }
    private val session by lazy { SessionManager(this) }

    private lateinit var tvTitle: TextView
    private lateinit var ivPhoto: ImageView
    private lateinit var layoutPlaceholder: View
    private lateinit var tvPhotoEmoji: TextView
    private lateinit var etName: EditText
    private lateinit var etPrice: EditText
    private lateinit var etPortion: EditText
    private lateinit var etCalories: EditText
    private lateinit var etProtein: EditText
    private lateinit var etCarbs: EditText
    private lateinit var etFat: EditText
    private lateinit var etEmoji: EditText
    private lateinit var etDescription: EditText
    private lateinit var etComposition: EditText
    private lateinit var switchAvailable: MaterialSwitch
    private lateinit var btnSave: MaterialButton
    private lateinit var btnDelete: MaterialButton

    private var sellerId: Long = 0L
    private var storeName: String = ""
    private var existing: FoodEntity? = null
    private var selectedImagePath: String = ""

    private val pickImage = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri == null) return@registerForActivityResult
        lifecycleScope.launch {
            val savedPath = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                ImageUtils.copyToInternalStorage(this@AddEditMenuActivity, uri)
            }
            if (savedPath == null) {
                Toast.makeText(this@AddEditMenuActivity, "Foto gagal disimpan, coba foto lain", Toast.LENGTH_SHORT).show()
                return@launch
            }
            selectedImagePath = savedPath
            showPhoto(selectedImagePath)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_edit_menu)

        sellerId = session.getUserId()
        if (sellerId <= 0L || !session.isSeller()) {
            Toast.makeText(this, "Halaman ini khusus penjual", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        tvTitle = findViewById(R.id.tvMenuFormTitle)
        ivPhoto = findViewById(R.id.ivMenuPhoto)
        layoutPlaceholder = findViewById(R.id.layoutMenuPhotoPlaceholder)
        tvPhotoEmoji = findViewById(R.id.tvMenuPhotoEmoji)
        etName = findViewById(R.id.etMenuName)
        etPrice = findViewById(R.id.etMenuPrice)
        etPortion = findViewById(R.id.etMenuPortion)
        etCalories = findViewById(R.id.etMenuCalories)
        etProtein = findViewById(R.id.etMenuProtein)
        etCarbs = findViewById(R.id.etMenuCarbs)
        etFat = findViewById(R.id.etMenuFat)
        etEmoji = findViewById(R.id.etMenuEmoji)
        etDescription = findViewById(R.id.etMenuDescription)
        etComposition = findViewById(R.id.etMenuComposition)
        switchAvailable = findViewById(R.id.switchMenuAvailable)
        btnSave = findViewById(R.id.btnSaveMenu)
        btnDelete = findViewById(R.id.btnDeleteMenuForm)

        findViewById<View>(R.id.btnMenuBack).setOnClickListener { finish() }
        findViewById<View>(R.id.btnPickMenuPhoto).setOnClickListener {
            pickImage.launch("image/*")
        }
        findViewById<View>(R.id.cardMenuPhoto).setOnClickListener {
            pickImage.launch("image/*")
        }
        btnSave.setOnClickListener { saveMenu() }
        btnDelete.setOnClickListener { confirmDelete() }

        etEmoji.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) {
                if (selectedImagePath.isBlank()) {
                    tvPhotoEmoji.text = s?.toString()?.ifBlank { "🍱" } ?: "🍱"
                }
            }
        })

        loadSeller()
        val foodId = intent.getLongExtra(EXTRA_FOOD_ID, 0L)
        if (foodId > 0L) {
            loadMenu(foodId)
        } else {
            tvTitle.text = "Tambah Menu Baru"
            btnDelete.visibility = View.GONE
        }
    }

    private fun loadSeller() {
        lifecycleScope.launch {
            val user = app.repository.users.getById(sellerId) ?: return@launch
            storeName = user.storeName.ifBlank { "Toko Saya" }
            if (user.storeName.isBlank()) {
                Toast.makeText(
                    this@AddEditMenuActivity,
                    "Lengkapi nama toko di Edit Profil ya",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    private fun loadMenu(foodId: Long) {
        lifecycleScope.launch {
            val food = app.repository.foods.getById(foodId)
            if (food == null) {
                Toast.makeText(this@AddEditMenuActivity, "Menu tidak ditemukan", Toast.LENGTH_SHORT).show()
                finish()
                return@launch
            }
            if (food.sellerId != sellerId) {
                Toast.makeText(
                    this@AddEditMenuActivity,
                    "Menu ini milik penjual lain",
                    Toast.LENGTH_SHORT
                ).show()
                finish()
                return@launch
            }

            existing = food
            storeName = food.storeName.ifBlank { storeName }
            selectedImagePath = food.imagePath

            tvTitle.text = "Ubah Menu"
            etName.setText(food.name)
            etPrice.setText(food.price.toString())
            etPortion.setText(food.portion)
            etCalories.setText(food.calories.toString())
            etProtein.setText(food.protein.toString())
            etCarbs.setText(food.carbs.toString())
            etFat.setText(food.fat.toString())
            etEmoji.setText(food.emoji)
            etDescription.setText(food.description)
            etComposition.setText(food.composition)
            switchAvailable.isChecked = food.isAvailable
            btnDelete.visibility = View.VISIBLE
            btnSave.text = "Simpan Perubahan"

            showPhoto(selectedImagePath)
        }
    }

        private fun showPhoto(path: String) {
        ivPhoto.tag = path
        val appCtx = applicationContext
        lifecycleScope.launch {
            val bitmap = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                // drawable resource name (seed menus) or real file path
                ImageUtils.loadDrawableBitmap(appCtx, path, 900) ?: ImageUtils.loadBitmap(path, 900)
            }
            if (ivPhoto.tag != path) return@launch
            if (bitmap != null) {
                ivPhoto.setImageBitmap(bitmap)
                ivPhoto.visibility = View.VISIBLE
                layoutPlaceholder.visibility = View.GONE
            } else {
                ivPhoto.setImageDrawable(null)
                ivPhoto.visibility = View.GONE
                layoutPlaceholder.visibility = View.VISIBLE
                tvPhotoEmoji.text = etEmoji.text?.toString()?.ifBlank { "🍽️" } ?: "🍽️"
            }
        }
    }

    private fun saveMenu() {
        android.util.Log.d("AddEditMenu", "saveMenu() triggered")
        val name = etName.text.toString().trim()
        val price = etPrice.text.toString().toIntOrNull()
        val portion = etPortion.text.toString().trim().ifBlank { "1 Porsi" }
        val calories = etCalories.text.toString().toIntOrNull()
        val protein = etProtein.text.toString().toIntOrNull() ?: 0
        val carbs = etCarbs.text.toString().toIntOrNull() ?: 0
        val fat = etFat.text.toString().toIntOrNull() ?: 0
        val emoji = etEmoji.text.toString().trim().ifBlank { "🍱" }
        val description = etDescription.text.toString().trim()
        val composition = etComposition.text.toString().trim()

        if (name.length < 3) {
            etName.error = "Nama menu minimal 3 karakter"
            etName.requestFocus()
            return
        }
        if (price == null || price <= 0) {
            etPrice.error = "Harga harus lebih dari 0"
            etPrice.requestFocus()
            return
        }
        if (calories == null || calories <= 0) {
            etCalories.error = "Kalori harus lebih dari 0"
            etCalories.requestFocus()
            return
        }
        if (protein < 0 || carbs < 0 || fat < 0) {
            Toast.makeText(this, "Nilai gizi tidak boleh negatif", Toast.LENGTH_SHORT).show()
            return
        }

        btnSave.isEnabled = false
        btnSave.text = "Menyimpan..."

        lifecycleScope.launch {
            try {
                android.util.Log.d("AddEditMenu", "saving menu for seller=$sellerId store=$storeName")
                val current = existing
                if (current != null) {
                    app.repository.foods.update(
                        current.copy(
                            storeName = storeName,
                            name = name,
                            price = price,
                            description = description,
                            portion = portion,
                            imagePath = selectedImagePath,
                            emoji = emoji,
                            calories = calories,
                            protein = protein,
                            carbs = carbs,
                            fat = fat,
                            composition = composition,
                            isAvailable = switchAvailable.isChecked
                        )
                    )
                } else {
                    app.repository.foods.insert(
                        FoodEntity(
                            sellerId = sellerId,
                            storeName = storeName,
                            name = name,
                            price = price,
                            description = description,
                            portion = portion,
                            imagePath = selectedImagePath,
                            emoji = emoji,
                            calories = calories,
                            protein = protein,
                            carbs = carbs,
                            fat = fat,
                            composition = composition,
                            isAvailable = switchAvailable.isChecked
                        )
                    )
                }
                Toast.makeText(
                    this@AddEditMenuActivity,
                    "Menu berhasil disimpan 🍱",
                    Toast.LENGTH_SHORT
                ).show()
                finish()
            } catch (e: Exception) {
                android.util.Log.e("AddEditMenu", "save failed", e)
                btnSave.isEnabled = true
                btnSave.text = if (existing == null) "Simpan Menu" else "Simpan Perubahan"
                Toast.makeText(
                    this@AddEditMenuActivity,
                    "Gagal menyimpan: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun confirmDelete() {
        val current = existing ?: return
        MaterialAlertDialogBuilder(this)
            .setTitle("Hapus menu?")
            .setMessage("\"${current.name}\" akan dihapus dari daftar menumu. Mahasiswa tidak akan melihat menu ini lagi.")
            .setNegativeButton("Batal", null)
            .setPositiveButton("Hapus") { _, _ ->
                lifecycleScope.launch {
                    app.repository.foods.delete(current)
                    Toast.makeText(
                        this@AddEditMenuActivity,
                        "Menu dihapus",
                        Toast.LENGTH_SHORT
                    ).show()
                    finish()
                }
            }
            .show()
    }

    companion object {
        const val EXTRA_FOOD_ID = "extra_food_id"
    }
}
