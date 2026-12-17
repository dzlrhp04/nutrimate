package com.example.nutrimate.activities

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.view.View
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.nutrimate.MainActivity
import com.example.nutrimate.NutriMateApp
import com.example.nutrimate.R
import com.example.nutrimate.data.SessionManager
import com.example.nutrimate.data.entity.UserEntity
import com.example.nutrimate.util.TopAppBar
import com.google.android.material.button.MaterialButton
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.UserProfileChangeRequest
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

/**
 * Halaman pendaftaran akun NutriMate (Mahasiswa/Admin) berdasarkan role yang dipilih.
 * Akun dibuat di Firebase Authentication dan profilnya disimpan di Cloud Firestore.
 */
class RegisterActivity : AppCompatActivity() {

    private lateinit var etFullName: EditText
    private lateinit var etEmail: EditText
    private lateinit var etUsername: EditText
    private lateinit var etPassword: EditText
    private lateinit var etConfirmPassword: EditText
    private lateinit var etAdminCode: EditText
    private lateinit var layoutAdminCode: View
    private lateinit var btnRegister: MaterialButton

    private var selectedRole: String = SessionManager.ROLE_STUDENT

    private val app by lazy { application as NutriMateApp }
    private val session by lazy { SessionManager(this) }
    private val auth by lazy { FirebaseAuth.getInstance() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        selectedRole = normalizeRole(intent.getStringExtra(EXTRA_ROLE))
        setContentView(R.layout.activity_register)

        val isAdmin = selectedRole == SessionManager.ROLE_ADMIN
        TopAppBar.back(this, R.id.topAppBar, if (isAdmin) "Daftar Admin" else "Daftar Mahasiswa") {
            backToLogin()
        }

        etFullName = findViewById(R.id.etFullName)
        etEmail = findViewById(R.id.etEmail)
        etUsername = findViewById(R.id.etUsername)
        etPassword = findViewById(R.id.etPassword)
        etConfirmPassword = findViewById(R.id.etConfirmPassword)
        etAdminCode = findViewById(R.id.etAdminCode)
        layoutAdminCode = findViewById(R.id.layoutAdminCode)
        btnRegister = findViewById(R.id.btnRegister)

        findViewById<TextView>(R.id.tvRegisterTitle).text = if (isAdmin) "Daftar Akun Admin" else "Daftar Akun Mahasiswa"
        findViewById<TextView>(R.id.tvRegisterSubtitle).text = if (isAdmin) {
            "Buat akun admin NutriMate untuk mengelola menu rekomendasi."
        } else {
            "Buat akun untuk mulai memantau nutrisi harianmu."
        }
        layoutAdminCode.visibility = if (isAdmin) View.VISIBLE else View.GONE

        findViewById<View>(R.id.tvLoginLink).setOnClickListener { backToLogin() }
        btnRegister.setOnClickListener { validateAndRegister() }
    }

    private fun backToLogin() {
        val intent = Intent(this, LoginActivity::class.java)
            .putExtra(LoginActivity.EXTRA_ROLE, selectedRole)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        startActivity(intent)
        finish()
    }

    private fun validateAndRegister() {
        val fullName = etFullName.text.toString().trim()
        val email = etEmail.text.toString().trim().lowercase()
        val username = etUsername.text.toString().trim().lowercase()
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

        val isAdmin = selectedRole == SessionManager.ROLE_ADMIN
        if (isAdmin) {
            val code = etAdminCode.text.toString().trim()
            if (code.isBlank()) {
                etAdminCode.error = "Kode undangan admin wajib diisi"
                etAdminCode.requestFocus()
                return
            }
            if (code != ADMIN_INVITE_CODE) {
                etAdminCode.error = "Kode undangan admin tidak valid"
                etAdminCode.requestFocus()
                return
            }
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

                // 2. Simpan profil pengguna ke Cloud Firestore (role sesuai pilihan)
                val userId = app.repository.users.insert(
                    UserEntity(
                        firebaseUid = firebaseUser.uid,
                        fullName = fullName,
                        email = email,
                        username = username,
                        password = "",
                        role = selectedRole,
                        calorieTarget = 2000,
                        waterTarget = 2000
                    )
                )

                // 3. Buat jadwal makan default di Firestore
                app.repository.createDefaultSchedules(userId, 2000)

                session.saveSession(userId, selectedRole)

                val target = if (isAdmin) AdminMainActivity::class.java else MainActivity::class.java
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

    private fun normalizeRole(role: String?): String {
        return if (role.equals(SessionManager.ROLE_ADMIN, ignoreCase = true)) {
            SessionManager.ROLE_ADMIN
        } else {
            SessionManager.ROLE_STUDENT
        }
    }

    private fun setLoading(loading: Boolean) {
        btnRegister.isEnabled = !loading
        btnRegister.text = if (loading) "Menyimpan..." else "Daftar Akun"
    }

    companion object {
        const val EXTRA_ROLE = "extra_role"
        // Kode undangan admin (mekanisme otorisasi sederhana). Ganti sesuai kebutuhan deployment.
        private const val ADMIN_INVITE_CODE = "NUTRIMATE-ADMIN-2026"
    }
}
