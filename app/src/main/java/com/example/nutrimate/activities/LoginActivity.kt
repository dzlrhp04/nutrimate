package com.example.nutrimate.activities

import android.content.Intent
import android.os.Bundle
import android.text.method.PasswordTransformationMethod
import android.util.Log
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
import com.example.nutrimate.util.TopAppBar
import com.google.android.material.button.MaterialButton
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

/**
 * Halaman login per-role (Mahasiswa/Admin).
 * Pemilihan role dan Google Sign-In ada di ChooseRoleActivity.
 */
class LoginActivity : AppCompatActivity() {

    private lateinit var tvRoleTitle: TextView
    private lateinit var tvRoleHint: TextView
    private lateinit var etEmail: EditText
    private lateinit var etPassword: EditText
    private lateinit var btnTogglePassword: ImageButton
    private lateinit var btnLogin: MaterialButton

    private var isPasswordVisible = false
    private var selectedRole: String = SessionManager.ROLE_STUDENT

    private val session by lazy { SessionManager(this) }
    private val app by lazy { application as NutriMateApp }
    private val auth by lazy { FirebaseAuth.getInstance() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (session.isLoggedIn() && auth.currentUser != null) {
            routeByRole(session.getRole())
            return
        }

        selectedRole = normalizeRole(intent.getStringExtra(EXTRA_ROLE))
        setContentView(R.layout.activity_login)

        val isAdmin = selectedRole == SessionManager.ROLE_ADMIN
        TopAppBar.back(this, R.id.topAppBar, if (isAdmin) "Login Admin" else "Login Mahasiswa") {
            backToChooseRole()
        }

        tvRoleTitle = findViewById(R.id.tvLoginRoleTitle)
        tvRoleHint = findViewById(R.id.tvLoginRoleHint)
        etEmail = findViewById(R.id.etEmail)
        etPassword = findViewById(R.id.etPassword)
        btnTogglePassword = findViewById(R.id.btnTogglePassword)
        btnLogin = findViewById(R.id.btnLogin)

        bindRoleUi()
        btnTogglePassword.setOnClickListener { togglePasswordVisibility() }
        btnLogin.setOnClickListener {
            attemptLogin(etEmail.text.toString(), etPassword.text.toString())
        }
        findViewById<View>(R.id.tvRegisterLink).setOnClickListener {
            startActivity(
                Intent(this, RegisterActivity::class.java)
                    .putExtra(RegisterActivity.EXTRA_ROLE, selectedRole)
            )
        }
    }

    private fun bindRoleUi() {
        val isAdmin = selectedRole == SessionManager.ROLE_ADMIN
        tvRoleTitle.text = if (isAdmin) "Masuk sebagai Admin" else "Masuk sebagai Mahasiswa"
        tvRoleHint.text = if (isAdmin) {
            "Masukkan email/username dan kata sandi akun admin NutriMate."
        } else {
            "Masukkan email/username dan kata sandi akun mahasiswamu."
        }
    }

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

    private fun attemptLogin(loginValue: String, passwordValue: String) {
        val login = loginValue.trim()
        val password = passwordValue

        etEmail.error = null
        etPassword.error = null
        if (login.isBlank()) {
            etEmail.error = "Email atau username wajib diisi"
            etEmail.requestFocus()
            return
        }
        if (password.isBlank()) {
            etPassword.error = "Kata sandi wajib diisi"
            etPassword.requestFocus()
            return
        }

        setLoading(true)
        lifecycleScope.launch {
            try {
                app.repository.seedIfNeeded()

                val firestoreAccount = if (login.contains("@")) {
                    app.repository.users.findByEmail(login)
                } else {
                    app.repository.users.findByUsername(login)
                }

                val emailToSignIn = firestoreAccount?.email ?: login
                if (!emailToSignIn.contains("@")) {
                    setLoading(false)
                    Toast.makeText(this@LoginActivity, "Username tidak ditemukan", Toast.LENGTH_SHORT).show()
                    return@launch
                }

                val authResult = try {
                    auth.signInWithEmailAndPassword(emailToSignIn, password).await()
                } catch (authEx: Exception) {
                    // Fallback untuk akun demo awal yang baru di-seed ke Firestore
                    if (firestoreAccount != null && firestoreAccount.password == password) {
                        auth.createUserWithEmailAndPassword(emailToSignIn, password).await()
                    } else {
                        throw authEx
                    }
                }

                val firebaseUser = authResult.user
                    ?: throw IllegalStateException("Gagal mendapatkan sesi Firebase Auth")

                var user = app.repository.users.findByUid(firebaseUser.uid)
                    ?: app.repository.users.findByEmail(emailToSignIn)

                if (user == null) {
                    setLoading(false)
                    auth.signOut()
                    Toast.makeText(this@LoginActivity, "Data profil akun tidak ditemukan di Firestore", Toast.LENGTH_SHORT).show()
                    return@launch
                }

                if (user.firebaseUid != firebaseUser.uid) {
                    user = user.copy(firebaseUid = firebaseUser.uid)
                    app.repository.users.update(user)
                }

                if (!isRoleAllowed(user.role, selectedRole)) {
                    setLoading(false)
                    auth.signOut()
                    Toast.makeText(
                        this@LoginActivity,
                        if (selectedRole == SessionManager.ROLE_ADMIN)
                            "Akun ini bukan akun admin. Gunakan halaman Login Mahasiswa."
                        else
                            "Akun ini tidak memiliki hak akses Mahasiswa. Gunakan halaman Login Admin.",
                        Toast.LENGTH_LONG
                    ).show()
                    return@launch
                }

                val role = normalizeRole(user.role)
                session.saveSession(user.id, role)
                routeByRole(role)
            } catch (e: Exception) {
                setLoading(false)
                Log.e("NutriMateAuth", "Login gagal", e)
                Toast.makeText(
                    this@LoginActivity,
                    "Email/username atau kata sandi salah: ${e.localizedMessage ?: "Periksa kembali"}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun isRoleAllowed(actualRole: String?, selectedRole: String): Boolean {
        return normalizeRole(actualRole) == selectedRole
    }

    private fun normalizeRole(role: String?): String {
        return if (role.equals(SessionManager.ROLE_ADMIN, ignoreCase = true)) {
            SessionManager.ROLE_ADMIN
        } else {
            SessionManager.ROLE_STUDENT
        }
    }

    private fun setLoading(loading: Boolean) {
        btnLogin.isEnabled = !loading
        btnLogin.text = if (loading) "Memeriksa..." else getString(R.string.login_button)
        etEmail.isEnabled = !loading
        etPassword.isEnabled = !loading
    }

    private fun routeByRole(role: String?) {
        val target = if (normalizeRole(role) == SessionManager.ROLE_ADMIN) {
            AdminMainActivity::class.java
        } else {
            MainActivity::class.java
        }
        val intent = Intent(this, target)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }

    private fun backToChooseRole() {
        val intent = Intent(this, ChooseRoleActivity::class.java)
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        startActivity(intent)
        finish()
    }

    override fun onBackPressed() {
        backToChooseRole()
    }

    companion object {
        const val EXTRA_ROLE = "extra_role"
    }
}
