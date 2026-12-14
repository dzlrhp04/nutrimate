package com.example.nutrimate.activities

import android.content.Intent
import android.os.Bundle
import android.text.method.PasswordTransformationMethod
import android.view.View
import android.widget.EditText
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.nutrimate.MainActivity
import com.example.nutrimate.NutriMateApp
import com.example.nutrimate.R
import com.example.nutrimate.data.SessionManager
import com.example.nutrimate.data.entity.UserEntity
import com.google.android.material.button.MaterialButton
import kotlinx.coroutines.launch

/**
 * Login screen for NutriMate.
 *
 * Memakai email atau username + password yang tersimpan di Room.
 * Setelah berhasil, pengguna diarahkan ke dashboard sesuai role.
 * Tombol "masuk cepat" mengisi akun demo lalu login lewat database.
 */
class LoginActivity : AppCompatActivity() {

    private lateinit var etEmail: EditText
    private lateinit var etPassword: EditText
    private lateinit var btnTogglePassword: ImageButton
    private lateinit var btnLogin: MaterialButton
    private var isPasswordVisible = false

    private val session by lazy { SessionManager(this) }
    private val app by lazy { application as NutriMateApp }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Jika sudah login, langsung ke dashboard yang sesuai.
        if (session.isLoggedIn()) {
            routeByRole(session.getRole())
            return
        }

        setContentView(R.layout.activity_login)

        etEmail = findViewById(R.id.etEmail)
        etPassword = findViewById(R.id.etPassword)
        btnTogglePassword = findViewById(R.id.btnTogglePassword)
        btnLogin = findViewById(R.id.btnLogin)

        btnTogglePassword.setOnClickListener { togglePasswordVisibility() }

        btnLogin.setOnClickListener {
            attemptLogin(etEmail.text.toString(), etPassword.text.toString())
        }

        // Tombol peran dipakai sebagai "masuk cepat" akun demo.
        findViewById<MaterialButton>(R.id.btnRoleStudent).apply {
            text = "🎓 Mahasiswa"
            setOnClickListener { attemptLogin(DEMO_STUDENT, DEMO_PASSWORD) }
        }
        findViewById<MaterialButton>(R.id.btnRoleSeller).apply {
            text = "🏪 Penjual"
            setOnClickListener { attemptLogin(DEMO_SELLER, DEMO_PASSWORD) }
        }

        findViewById<TextView>(R.id.tvRegister).setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }
    }

    /** Shows or hides the password and swaps the eye icon. */
    private fun togglePasswordVisibility() {
        isPasswordVisible = !isPasswordVisible

        if (isPasswordVisible) {
            etPassword.transformationMethod = null
            btnTogglePassword.setImageResource(R.drawable.ic_visibility_off)
            btnTogglePassword.contentDescription = getString(R.string.login_hide_password)
        } else {
            etPassword.transformationMethod = PasswordTransformationMethod.getInstance()
            btnTogglePassword.setImageResource(R.drawable.ic_visibility)
            btnTogglePassword.contentDescription = getString(R.string.login_show_password)
        }
        etPassword.setSelection(etPassword.text.length)
    }

    /**
     * Melakukan autentikasi ke Room. Parameter boleh diisi langsung
     * (tombol demo) atau dari isian form.
     */
    private fun attemptLogin(loginValue: String, passwordValue: String) {
        val login = loginValue.trim()
        val password = passwordValue

        if (login.isBlank()) {
            etEmail.error = "Email atau username wajib diisi"
            etEmail.requestFocus()
            return
        }
        if (password.isBlank()) {
            etPassword.error = "Password wajib diisi"
            etPassword.requestFocus()
            return
        }

        setLoading(true)
        lifecycleScope.launch {
            try {
                app.repository.seedIfNeeded()
                val user = app.repository.users.login(login, password)
                if (user == null) {
                    setLoading(false)
                    Toast.makeText(
                        this@LoginActivity,
                        "Email/username atau password salah",
                        Toast.LENGTH_SHORT
                    ).show()
                    return@launch
                }
                session.saveSession(user.id, user.role)
                routeByRole(user.role)
            } catch (e: Exception) {
                setLoading(false)
                Toast.makeText(
                    this@LoginActivity,
                    "Gagal masuk: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun setLoading(loading: Boolean) {
        btnLogin.isEnabled = !loading
        btnLogin.text = if (loading) "Memeriksa..." else getString(R.string.login_button)
        findViewById<View>(R.id.btnRoleStudent).isEnabled = !loading
        findViewById<View>(R.id.btnRoleSeller).isEnabled = !loading
    }

    private fun routeByRole(role: String) {
        val target = if (role == UserEntity.ROLE_SELLER) {
            SellerMainActivity::class.java
        } else {
            MainActivity::class.java
        }
        val intent = Intent(this, target)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }

    companion object {
        private const val DEMO_STUDENT = "raka"
        private const val DEMO_SELLER = "sari"
        private const val DEMO_PASSWORD = "123456"
    }
}
