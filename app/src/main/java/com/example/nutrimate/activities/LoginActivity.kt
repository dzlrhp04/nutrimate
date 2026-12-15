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
 * Alur: pilih peran dulu (Mahasiswa / Penjual / Daftar), lalu isi form login.
 * Autentikasi memakai email atau username + password yang tersimpan di Room.
 */
class LoginActivity : AppCompatActivity() {

    private lateinit var layoutRoleChoice: View
    private lateinit var layoutLoginForm: View
    private lateinit var etEmail: EditText
    private lateinit var etPassword: EditText
    private lateinit var btnTogglePassword: ImageButton
    private lateinit var btnLogin: MaterialButton
    private lateinit var tvLoginRoleTitle: TextView
    private lateinit var tvLoginRoleHint: TextView
    private lateinit var btnSwitchRole: MaterialButton

    private var isPasswordVisible = false
    private var selectedRole: String = UserEntity.ROLE_STUDENT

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

        layoutRoleChoice = findViewById(R.id.layoutRoleChoice)
        layoutLoginForm = findViewById(R.id.layoutLoginForm)
        etEmail = findViewById(R.id.etEmail)
        etPassword = findViewById(R.id.etPassword)
        btnTogglePassword = findViewById(R.id.btnTogglePassword)
        btnLogin = findViewById(R.id.btnLogin)
        tvLoginRoleTitle = findViewById(R.id.tvLoginRoleTitle)
        tvLoginRoleHint = findViewById(R.id.tvLoginRoleHint)
        btnSwitchRole = findViewById(R.id.btnSwitchRole)

        // State awal: pilih peran
        showRoleChoice()

        findViewById<MaterialButton>(R.id.btnChooseStudent).setOnClickListener {
            showLoginForm(UserEntity.ROLE_STUDENT)
        }
        findViewById<MaterialButton>(R.id.btnChooseSeller).setOnClickListener {
            showLoginForm(UserEntity.ROLE_SELLER)
        }
        findViewById<MaterialButton>(R.id.btnGoRegister).setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }

        findViewById<ImageButton>(R.id.btnBackToChoice).setOnClickListener { showRoleChoice() }

        btnTogglePassword.setOnClickListener { togglePasswordVisibility() }
        btnLogin.setOnClickListener {
            attemptLogin(etEmail.text.toString(), etPassword.text.toString())
        }

        btnSwitchRole.setOnClickListener {
            val other = if (selectedRole == UserEntity.ROLE_STUDENT) UserEntity.ROLE_SELLER else UserEntity.ROLE_STUDENT
            showLoginForm(other)
        }
        findViewById<TextView>(R.id.tvRegisterLink).setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }
    }

    private fun showRoleChoice() {
        layoutRoleChoice.visibility = View.VISIBLE
        layoutLoginForm.visibility = View.GONE
        clearErrors()
    }

    private fun showLoginForm(role: String) {
        selectedRole = role
        layoutRoleChoice.visibility = View.GONE
        layoutLoginForm.visibility = View.VISIBLE
        clearErrors()
        etPassword.text?.clear()

        val isStudent = role == UserEntity.ROLE_STUDENT
        tvLoginRoleTitle.text = if (isStudent) "Masuk sebagai Mahasiswa" else "Masuk sebagai Penjual"
        tvLoginRoleHint.text = if (isStudent) {
            "Masukkan email/username dan password akun mahasiswamu."
        } else {
            "Masukkan email/username dan password akun penjualmu."
        }
        btnLogin.text = getString(R.string.login_button)
        btnLogin.backgroundTintList = android.content.res.ColorStateList.valueOf(
            androidx.core.content.ContextCompat.getColor(
                this,
                if (isStudent) R.color.light_primary else R.color.light_tertiary
            )
        )
        btnLogin.setTextColor(
            androidx.core.content.ContextCompat.getColor(this, R.color.light_on_primary)
        )
        // Tombol pindah peran: tampil sebagai lawannya, dengan background + icon
        btnSwitchRole.text = if (isStudent) "Masuk sebagai Penjual" else "Masuk sebagai Mahasiswa"
        btnSwitchRole.setIconResource(if (isStudent) R.drawable.ic_store else R.drawable.ic_person)
        btnSwitchRole.iconTint = android.content.res.ColorStateList.valueOf(
            androidx.core.content.ContextCompat.getColor(this, R.color.light_on_primary)
        )
        btnSwitchRole.backgroundTintList = android.content.res.ColorStateList.valueOf(
            androidx.core.content.ContextCompat.getColor(
                this,
                if (isStudent) R.color.light_tertiary else R.color.light_primary
            )
        )
        btnSwitchRole.setTextColor(
            androidx.core.content.ContextCompat.getColor(this, R.color.light_on_primary)
        )
    }

    private fun clearErrors() {
        etEmail.error = null
        etPassword.error = null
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
     * Melakukan autentikasi ke Room. Akun harus sesuai peran yang dipilih.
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
                // Pastikan akun yang masuk cocok dengan peran yang dipilih
                if (user.role != selectedRole) {
                    setLoading(false)
                    val roleLabel = if (user.role == UserEntity.ROLE_SELLER) "Penjual" else "Mahasiswa"
                    Toast.makeText(
                        this@LoginActivity,
                        "Akun ini terdaftar sebagai $roleLabel. Silakan pilih peran yang sesuai.",
                        Toast.LENGTH_LONG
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
        btnSwitchRole.isEnabled = !loading
        findViewById<View>(R.id.btnBackToChoice).isEnabled = !loading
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
}
