package com.example.nutrimate.activities

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.example.nutrimate.MainActivity
import com.example.nutrimate.NutriMateApp
import com.example.nutrimate.R
import com.example.nutrimate.data.SessionManager
import com.example.nutrimate.data.entity.UserEntity
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.UserProfileChangeRequest
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

/**
 * Halaman pendaftaran akun dengan pilihan peran Mahasiswa atau Penjual.
 * Akun dibuat di Firebase Authentication dan profilnya disimpan di Cloud Firestore.
 */
class RegisterActivity : AppCompatActivity() {

    private lateinit var cardRoleStudent: MaterialCardView
    private lateinit var cardRoleSeller: MaterialCardView
    private lateinit var tvRoleStudent: TextView
    private lateinit var tvRoleSeller: TextView
    private lateinit var layoutStoreName: LinearLayout
    private lateinit var etFullName: EditText
    private lateinit var etEmail: EditText
    private lateinit var etUsername: EditText
    private lateinit var etStoreName: EditText
    private lateinit var etPassword: EditText
    private lateinit var etConfirmPassword: EditText
    private lateinit var btnRegister: MaterialButton

    private var selectedRole = UserEntity.ROLE_STUDENT
    private val app by lazy { application as NutriMateApp }
    private val session by lazy { SessionManager(this) }
    private val auth by lazy { FirebaseAuth.getInstance() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)

        cardRoleStudent = findViewById(R.id.cardRoleStudent)
        cardRoleSeller = findViewById(R.id.cardRoleSeller)
        tvRoleStudent = findViewById(R.id.tvRoleStudent)
        tvRoleSeller = findViewById(R.id.tvRoleSeller)
        layoutStoreName = findViewById(R.id.layoutStoreName)
        etFullName = findViewById(R.id.etFullName)
        etEmail = findViewById(R.id.etEmail)
        etUsername = findViewById(R.id.etUsername)
        etStoreName = findViewById(R.id.etStoreName)
        etPassword = findViewById(R.id.etPassword)
        etConfirmPassword = findViewById(R.id.etConfirmPassword)
        btnRegister = findViewById(R.id.btnRegister)

        findViewById<View>(R.id.btnBackRegister).setOnClickListener { finish() }
        findViewById<View>(R.id.tvLoginLink).setOnClickListener { finish() }

        cardRoleStudent.setOnClickListener { selectRole(UserEntity.ROLE_STUDENT) }
        cardRoleSeller.setOnClickListener { selectRole(UserEntity.ROLE_SELLER) }

        selectRole(UserEntity.ROLE_STUDENT)
        btnRegister.setOnClickListener { validateAndRegister() }
    }

    private fun selectRole(role: String) {
        selectedRole = role
        val isStudent = role == UserEntity.ROLE_STUDENT

        val activeBackground = ContextCompat.getColor(this, R.color.light_surface_container_low)
        val idleBackground = ContextCompat.getColor(this, R.color.light_surface_container_lowest)
        val activeStroke = ContextCompat.getColor(this, R.color.light_primary)
        val idleStroke = ContextCompat.getColor(this, R.color.light_outline_variant)
        val activeText = ContextCompat.getColor(this, R.color.light_primary)
        val idleText = ContextCompat.getColor(this, R.color.light_on_surface)

        cardRoleStudent.setCardBackgroundColor(
            android.content.res.ColorStateList.valueOf(
                if (isStudent) activeBackground else idleBackground
            )
        )
        cardRoleStudent.setStrokeColor(if (isStudent) activeStroke else idleStroke)
        cardRoleStudent.setStrokeWidth(if (isStudent) dp(2) else dp(1))
        tvRoleStudent.setTextColor(if (isStudent) activeText else idleText)

        cardRoleSeller.setCardBackgroundColor(
            android.content.res.ColorStateList.valueOf(
                if (isStudent) idleBackground else activeBackground
            )
        )
        cardRoleSeller.setStrokeColor(if (isStudent) idleStroke else activeStroke)
        cardRoleSeller.setStrokeWidth(if (isStudent) dp(1) else dp(2))
        tvRoleSeller.setTextColor(if (isStudent) idleText else activeText)

        layoutStoreName.visibility = if (isStudent) View.GONE else View.VISIBLE
    }

    private fun validateAndRegister() {
        val fullName = etFullName.text.toString().trim()
        val email = etEmail.text.toString().trim().lowercase()
        val username = etUsername.text.toString().trim().lowercase()
        val storeName = etStoreName.text.toString().trim()
        val password = etPassword.text.toString()
        val confirm = etConfirmPassword.text.toString()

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
        if (username.length < 3) {
            etUsername.error = "Username minimal 3 karakter"
            etUsername.requestFocus()
            return
        }
        if (selectedRole == UserEntity.ROLE_SELLER && storeName.length < 3) {
            etStoreName.error = "Nama toko/kantin wajib diisi"
            etStoreName.requestFocus()
            return
        }
        if (password.length < 6) {
            etPassword.error = "Password minimal 6 karakter"
            etPassword.requestFocus()
            return
        }
        if (password != confirm) {
            etConfirmPassword.error = "Konfirmasi password belum sama"
            etConfirmPassword.requestFocus()
            return
        }

        setLoading(true)
        lifecycleScope.launch {
            try {
                app.repository.seedIfNeeded()

                val existing = app.repository.users.findExisting(email, username)
                if (existing != null) {
                    setLoading(false)
                    if (existing.email.equals(email, ignoreCase = true)) {
                        etEmail.error = "Email sudah terdaftar"
                        etEmail.requestFocus()
                    } else {
                        etUsername.error = "Username sudah dipakai"
                        etUsername.requestFocus()
                    }
                    return@launch
                }

                // 1. Daftarkan akun ke Firebase Authentication
                val authResult = auth.createUserWithEmailAndPassword(email, password).await()
                val firebaseUser = authResult.user
                    ?: throw IllegalStateException("Gagal membuat akun Firebase Auth")

                runCatching {
                    val profileUpdates = UserProfileChangeRequest.Builder()
                        .setDisplayName(fullName)
                        .build()
                    firebaseUser.updateProfile(profileUpdates).await()
                }

                // 2. Simpan data profil user ke Cloud Firestore
                val userId = app.repository.users.insert(
                    UserEntity(
                        firebaseUid = firebaseUser.uid,
                        fullName = fullName,
                        email = email,
                        username = username,
                        password = "",
                        role = selectedRole,
                        storeName = if (selectedRole == UserEntity.ROLE_SELLER) storeName else "",
                        calorieTarget = 2000,
                        waterTarget = 2000
                    )
                )

                // 3. Buat jadwal makan default untuk mahasiswa di Firestore
                if (selectedRole == UserEntity.ROLE_STUDENT) {
                    app.repository.createDefaultSchedules(userId, 2000)
                }

                session.saveSession(userId, selectedRole)

                val target = if (selectedRole == UserEntity.ROLE_SELLER) {
                    SellerMainActivity::class.java
                } else {
                    MainActivity::class.java
                }
                val intent = Intent(this@RegisterActivity, target)
                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                startActivity(intent)
                finish()
            } catch (e: Exception) {
                setLoading(false)
                Toast.makeText(
                    this@RegisterActivity,
                    "Gagal mendaftar: ${e.localizedMessage ?: e.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun setLoading(loading: Boolean) {
        btnRegister.isEnabled = !loading
        btnRegister.text = if (loading) "Menyimpan..." else "Daftar Akun"
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()
}
