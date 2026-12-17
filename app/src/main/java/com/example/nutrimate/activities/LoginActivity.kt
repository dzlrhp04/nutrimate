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
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import androidx.lifecycle.lifecycleScope
import com.example.nutrimate.MainActivity
import com.example.nutrimate.NutriMateApp
import com.example.nutrimate.R
import com.example.nutrimate.data.SessionManager
import com.example.nutrimate.data.entity.UserEntity
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

/**
 * Login screen untuk NutriMate dengan Firebase Authentication (Email/Password & Google Sign-In)
 * serta penyimpanan profil dan data aplikasi di Cloud Firestore.
 */
class LoginActivity : AppCompatActivity() {

    private lateinit var layoutRoleChoice: View
    private lateinit var layoutLoginForm: View
    private lateinit var etEmail: EditText
    private lateinit var etPassword: EditText
    private lateinit var btnTogglePassword: ImageButton
    private lateinit var btnLogin: MaterialButton
    private lateinit var btnGoogleSignInChoice: MaterialButton
    private lateinit var btnGoogleSignInForm: MaterialButton
    private lateinit var tvLoginRoleTitle: TextView
    private lateinit var tvLoginRoleHint: TextView
    private lateinit var btnSwitchRole: MaterialButton

    private var isPasswordVisible = false
    private var selectedRole: String = UserEntity.ROLE_STUDENT

    private val session by lazy { SessionManager(this) }
    private val app by lazy { application as NutriMateApp }
    private val auth by lazy { FirebaseAuth.getInstance() }
    private val credentialManager by lazy { CredentialManager.create(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (session.isLoggedIn() && auth.currentUser != null) {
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
        btnGoogleSignInChoice = findViewById(R.id.btnGoogleSignInChoice)
        btnGoogleSignInForm = findViewById(R.id.btnGoogleSignInForm)
        tvLoginRoleTitle = findViewById(R.id.tvLoginRoleTitle)
        tvLoginRoleHint = findViewById(R.id.tvLoginRoleHint)
        btnSwitchRole = findViewById(R.id.btnSwitchRole)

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

        btnGoogleSignInChoice.setOnClickListener {
            signInWithGoogle(fromRoleForm = false)
        }
        btnGoogleSignInForm.setOnClickListener {
            signInWithGoogle(fromRoleForm = true)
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
            ContextCompat.getColor(
                this,
                if (isStudent) R.color.light_primary else R.color.light_tertiary
            )
        )
        btnLogin.setTextColor(
            ContextCompat.getColor(this, R.color.light_on_primary)
        )

        btnSwitchRole.text = if (isStudent) "Masuk sebagai Penjual" else "Masuk sebagai Mahasiswa"
        btnSwitchRole.setIconResource(if (isStudent) R.drawable.ic_store else R.drawable.ic_person)
        btnSwitchRole.iconTint = android.content.res.ColorStateList.valueOf(
            ContextCompat.getColor(this, R.color.light_on_primary)
        )
        btnSwitchRole.backgroundTintList = android.content.res.ColorStateList.valueOf(
            ContextCompat.getColor(
                this,
                if (isStudent) R.color.light_tertiary else R.color.light_primary
            )
        )
        btnSwitchRole.setTextColor(
            ContextCompat.getColor(this, R.color.light_on_primary)
        )
    }

    private fun clearErrors() {
        etEmail.error = null
        etPassword.error = null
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

    /**
     * Autentikasi Email/Username & Password menggunakan Firebase Authentication
     * lalu memuat profil pengguna dari Cloud Firestore.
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

                // Jika input berupa username (bukan email), cari emailnya terlebih dahulu di Firestore
                val firestoreAccount = if (login.contains("@")) {
                    app.repository.users.findByEmail(login)
                } else {
                    app.repository.users.findByUsername(login)
                }

                val emailToSignIn = firestoreAccount?.email ?: login
                if (!emailToSignIn.contains("@")) {
                    setLoading(false)
                    Toast.makeText(
                        this@LoginActivity,
                        "Username tidak ditemukan",
                        Toast.LENGTH_SHORT
                    ).show()
                    return@launch
                }

                // Sign in menggunakan Firebase Authentication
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
                    Toast.makeText(
                        this@LoginActivity,
                        "Data profil akun tidak ditemukan di Firestore",
                        Toast.LENGTH_SHORT
                    ).show()
                    return@launch
                }

                // Tautkan firebaseUid jika belum tersimpan
                if (user.firebaseUid != firebaseUser.uid) {
                    user = user.copy(firebaseUid = firebaseUser.uid)
                    app.repository.users.update(user)
                }

                // Validasi peran akun sesuai pilihan login
                if (user.role != selectedRole) {
                    setLoading(false)
                    auth.signOut()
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
                Log.e("NutriMateAuth", "Login gagal", e)
                Toast.makeText(
                    this@LoginActivity,
                    "Email/username atau password salah: ${e.localizedMessage ?: "Periksa kembali"}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    /**
     * Implementasi Google Sign-In menggunakan Android Credential Manager API
     * dan Firebase Authentication (GoogleAuthProvider).
     */
    private fun signInWithGoogle(fromRoleForm: Boolean) {
        val webClientIdRes = resources.getIdentifier("default_web_client_id", "string", packageName)
        val webClientId = if (webClientIdRes != 0) getString(webClientIdRes) else ""

        if (webClientId.isBlank()) {
            Toast.makeText(
                this,
                "Web Client ID Google belum ditemukan. Pastikan SHA-1 sudah ditambahkan di Firebase Console & google-services.json terbaru dipasang.",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        setLoading(true)
        lifecycleScope.launch {
            try {
                app.repository.seedIfNeeded()

                val googleIdOption = GetGoogleIdOption.Builder()
                    .setFilterByAuthorizedAccounts(false)
                    .setServerClientId(webClientId)
                    .setAutoSelectEnabled(false)
                    .build()

                val request = GetCredentialRequest.Builder()
                    .addCredentialOption(googleIdOption)
                    .build()

                val result = credentialManager.getCredential(
                    request = request,
                    context = this@LoginActivity
                )

                val credential = result.credential
                if (credential is CustomCredential &&
                    credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
                ) {
                    val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
                    val firebaseCredential =
                        GoogleAuthProvider.getCredential(googleIdTokenCredential.idToken, null)

                    val authResult = auth.signInWithCredential(firebaseCredential).await()
                    val firebaseUser = authResult.user
                        ?: throw IllegalStateException("Gagal mendapatkan akun Google dari Firebase")

                    handleGoogleFirebaseUser(firebaseUser, fromRoleForm)
                } else {
                    setLoading(false)
                    Toast.makeText(
                        this@LoginActivity,
                        "Tipe kredensial Google tidak dikenali",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            } catch (_: GetCredentialCancellationException) {
                setLoading(false)
            } catch (_: NoCredentialException) {
                setLoading(false)
                Toast.makeText(
                    this@LoginActivity,
                    "Tidak ada akun Google di perangkat ini. Silakan login akun Google di Pengaturan perangkat terlebih dahulu.",
                    Toast.LENGTH_LONG
                ).show()
            } catch (e: GoogleIdTokenParsingException) {
                setLoading(false)
                Log.e("NutriMateAuth", "Token Google tidak valid", e)
                Toast.makeText(
                    this@LoginActivity,
                    "Token Google tidak valid: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            } catch (e: GetCredentialException) {
                setLoading(false)
                Log.e("NutriMateAuth", "Credential Manager error", e)
                Toast.makeText(
                    this@LoginActivity,
                    "Gagal memilih akun Google: ${e.localizedMessage ?: e.message}",
                    Toast.LENGTH_LONG
                ).show()
            } catch (e: Exception) {
                setLoading(false)
                Log.e("NutriMateAuth", "Firebase Google Sign-In error", e)
                Toast.makeText(
                    this@LoginActivity,
                    "Gagal masuk dengan Google: ${e.localizedMessage ?: e.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private suspend fun handleGoogleFirebaseUser(firebaseUser: FirebaseUser, fromRoleForm: Boolean) {
        val email = firebaseUser.email?.trim()?.lowercase().orEmpty()
        var existingUser = app.repository.users.findByUid(firebaseUser.uid)
            ?: if (email.isNotBlank()) app.repository.users.findByEmail(email) else null

        if (existingUser != null) {
            // Jika masuk dari form peran tertentu, pastikan perannya cocok
            if (fromRoleForm && existingUser.role != selectedRole) {
                setLoading(false)
                auth.signOut()
                val roleLabel = if (existingUser.role == UserEntity.ROLE_SELLER) "Penjual" else "Mahasiswa"
                Toast.makeText(
                    this@LoginActivity,
                    "Akun Google ini terdaftar sebagai $roleLabel. Silakan pilih peran yang sesuai.",
                    Toast.LENGTH_LONG
                ).show()
                return
            }

            if (existingUser.firebaseUid != firebaseUser.uid) {
                existingUser = existingUser.copy(firebaseUid = firebaseUser.uid)
                app.repository.users.update(existingUser)
            }

            session.saveSession(existingUser.id, existingUser.role)
            routeByRole(existingUser.role)
            return
        }

        // Pengguna baru yang pertama kali masuk menggunakan Google Sign-In
        if (fromRoleForm) {
            createGoogleUserProfile(firebaseUser, selectedRole)
        } else {
            setLoading(false)
            showGoogleRoleSelectionDialog(firebaseUser)
        }
    }

    private fun showGoogleRoleSelectionDialog(firebaseUser: FirebaseUser) {
        val roles = arrayOf("🎓 Mahasiswa", "🏪 Penjual")
        MaterialAlertDialogBuilder(this)
            .setTitle("Pilih Peran Akun Google")
            .setItems(roles) { _, which ->
                val chosenRole = if (which == 1) UserEntity.ROLE_SELLER else UserEntity.ROLE_STUDENT
                setLoading(true)
                lifecycleScope.launch {
                    try {
                        createGoogleUserProfile(firebaseUser, chosenRole)
                    } catch (e: Exception) {
                        setLoading(false)
                        Toast.makeText(
                            this@LoginActivity,
                            "Gagal membuat profil Google: ${e.message}",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            }
            .setNegativeButton("Batal") { _, _ ->
                auth.signOut()
            }
            .setCancelable(false)
            .show()
    }

    private suspend fun createGoogleUserProfile(firebaseUser: FirebaseUser, role: String) {
        val email = firebaseUser.email?.trim()?.lowercase()
            ?: "${firebaseUser.uid}@google.user"
        val displayName = firebaseUser.displayName?.trim().takeIf { !it.isNullOrBlank() }
            ?: email.substringBefore("@")

        val baseUsername = email.substringBefore("@")
            .replace(Regex("[^a-zA-Z0-9._]"), "")
            .lowercase()
            .ifBlank { "user" }

        val uniqueUsername = if (app.repository.users.findByUsername(baseUsername) == null) {
            baseUsername
        } else {
            "${baseUsername}_${(1000..9999).random()}"
        }

        val storeName = if (role == UserEntity.ROLE_SELLER) "Kantin $displayName" else ""

        val newUserId = app.repository.users.insert(
            UserEntity(
                firebaseUid = firebaseUser.uid,
                fullName = displayName,
                email = email,
                username = uniqueUsername,
                password = "",
                role = role,
                storeName = storeName,
                calorieTarget = 2000,
                waterTarget = 2000
            )
        )

        if (role == UserEntity.ROLE_STUDENT) {
            app.repository.createDefaultSchedules(newUserId, 2000)
        }

        session.saveSession(newUserId, role)
        Toast.makeText(
            this@LoginActivity,
            "Selamat datang di NutriMate, $displayName!",
            Toast.LENGTH_SHORT
        ).show()
        routeByRole(role)
    }

    private fun setLoading(loading: Boolean) {
        btnLogin.isEnabled = !loading
        btnLogin.text = if (loading) "Memeriksa..." else getString(R.string.login_button)
        btnGoogleSignInChoice.isEnabled = !loading
        btnGoogleSignInForm.isEnabled = !loading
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
