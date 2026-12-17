package com.example.nutrimate.activities

import android.net.Uri
import android.os.Bundle
import android.util.Patterns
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
import com.example.nutrimate.data.entity.UserEntity
import com.example.nutrimate.util.ImageUtils
import com.example.nutrimate.util.TopAppBar
import com.google.android.material.button.MaterialButton
import kotlinx.coroutines.launch

/**
 * Halaman Edit Profil mahasiswa.
 * Mengubah data diri, foto, serta target kalori dan air harian.
 */
class EditProfileActivity : AppCompatActivity() {

    private val app by lazy { application as NutriMateApp }
    private val session by lazy { SessionManager(this) }

    private lateinit var ivAvatar: ImageView
    private lateinit var tvInitial: TextView
    private lateinit var etFullName: EditText
    private lateinit var etEmail: EditText
    private lateinit var etUsername: EditText
    private lateinit var etCalorieTarget: EditText
    private lateinit var etWaterTarget: EditText
    private lateinit var btnSave: MaterialButton

    private var currentUser: UserEntity? = null
    private var selectedPhotoPath: String = ""

    private val pickImage = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri == null) return@registerForActivityResult
        lifecycleScope.launch {
            val savedPath = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                ImageUtils.copyToInternalStorage(this@EditProfileActivity, uri)
            }
            if (savedPath == null) {
                Toast.makeText(this@EditProfileActivity, "Foto gagal disimpan, coba foto lain", Toast.LENGTH_SHORT).show()
                return@launch
            }
            selectedPhotoPath = savedPath
            ImageUtils.bindAvatar(ivAvatar, tvInitial, currentUser?.copy(photoPath = selectedPhotoPath))
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_edit_profile)

        TopAppBar.back(this, R.id.topAppBar, "Ubah Profil")

        ivAvatar = findViewById(R.id.ivEditAvatarPhoto)
        tvInitial = findViewById(R.id.tvEditAvatarInitial)
        etFullName = findViewById(R.id.etEditFullName)
        etEmail = findViewById(R.id.etEditEmail)
        etUsername = findViewById(R.id.etEditUsername)
        etCalorieTarget = findViewById(R.id.etEditCalorieTarget)
        etWaterTarget = findViewById(R.id.etEditWaterTarget)
        btnSave = findViewById(R.id.btnSaveProfile)

        findViewById<View>(R.id.btnChangeProfilePhoto).setOnClickListener {
            pickImage.launch("image/*")
        }
        findViewById<View>(R.id.cardEditAvatar).setOnClickListener {
            pickImage.launch("image/*")
        }
        btnSave.setOnClickListener { saveProfile() }

        loadProfile()
    }

    private fun loadProfile() {
        val userId = session.getUserId()
        if (userId <= 0L) {
            finish()
            return
        }

        lifecycleScope.launch {
            val user = app.repository.users.getById(userId)
            if (user == null) {
                Toast.makeText(this@EditProfileActivity, "Akun tidak ditemukan", Toast.LENGTH_SHORT).show()
                finish()
                return@launch
            }

            currentUser = user
            selectedPhotoPath = user.photoPath

            ImageUtils.bindAvatar(ivAvatar, tvInitial, user)
            etFullName.setText(user.fullName)
            etEmail.setText(user.email)
            etUsername.setText(user.username)
            etCalorieTarget.setText(user.calorieTarget.toString())
            etWaterTarget.setText(user.waterTarget.toString())
        }
    }

    private fun saveProfile() {
        val user = currentUser ?: return
        val fullName = etFullName.text.toString().trim()
        val email = etEmail.text.toString().trim().lowercase()
        val username = etUsername.text.toString().trim().lowercase()
        val calorieTarget = etCalorieTarget.text.toString().toIntOrNull()
        val waterTarget = etWaterTarget.text.toString().toIntOrNull()

        if (fullName.length < 3) {
            etFullName.error = "Nama lengkap minimal 3 karakter"
            etFullName.requestFocus()
            return
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etEmail.error = "Format email tidak valid"
            etEmail.requestFocus()
            return
        }
        if (username.length < 3 || username.any { it.isWhitespace() }) {
            etUsername.error = "Username minimal 3 karakter tanpa spasi"
            etUsername.requestFocus()
            return
        }
        if (calorieTarget == null || calorieTarget !in 800..5000) {
            etCalorieTarget.error = "Target kalori antara 800 sampai 5000 kkal"
            etCalorieTarget.requestFocus()
            return
        }
        if (waterTarget == null || waterTarget !in 500..8000) {
            etWaterTarget.error = "Target air antara 500 sampai 8000 ml"
            etWaterTarget.requestFocus()
            return
        }

        btnSave.isEnabled = false
        btnSave.text = "Menyimpan..."

        lifecycleScope.launch {
            try {
                val emailOwner = app.repository.users.findByEmail(email)
                if (emailOwner != null && emailOwner.id != user.id) {
                    btnSave.isEnabled = true
                    btnSave.text = "Simpan Perubahan"
                    etEmail.error = "Email sudah terdaftar"
                    etEmail.requestFocus()
                    return@launch
                }
                val usernameOwner = app.repository.users.findByUsername(username)
                if (usernameOwner != null && usernameOwner.id != user.id) {
                    btnSave.isEnabled = true
                    btnSave.text = "Simpan Perubahan"
                    etUsername.error = "Username sudah dipakai"
                    etUsername.requestFocus()
                    return@launch
                }

                val updated = user.copy(
                    fullName = fullName,
                    email = email,
                    username = username,
                    photoPath = selectedPhotoPath,
                    calorieTarget = calorieTarget,
                    waterTarget = waterTarget
                )
                app.repository.users.update(updated)

                Toast.makeText(
                    this@EditProfileActivity,
                    "Profil berhasil diperbarui",
                    Toast.LENGTH_SHORT
                ).show()
                finish()
            } catch (e: Exception) {
                btnSave.isEnabled = true
                btnSave.text = "Simpan Perubahan"
                Toast.makeText(
                    this@EditProfileActivity,
                    "Gagal menyimpan: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }
}
