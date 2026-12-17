package com.example.nutrimate.activities

import android.content.Intent
import android.os.Bundle
import android.text.method.PasswordTransformationMethod
import android.util.Log
import android.view.View
import android.widget.EditText
import android.widget.ImageButton
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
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
import com.example.nutrimate.util.TopAppBar
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.google.android.material.button.MaterialButton
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

/**
 * Login screen NutriMate dengan Firebase Authentication (Email/Password & Google Sign-In)
 * serta penyimpanan profil dan data aplikasi di Cloud Firestore.
 * Seluruh akun NutriMate adalah mahasiswa.
 */
class LoginActivity : AppCompatActivity() {

    private lateinit var etEmail: EditText
    private lateinit var etPassword: EditText
    private lateinit var btnTogglePassword: ImageButton
    private lateinit var btnLogin: MaterialButton
    private lateinit var btnGoogleSignIn: MaterialButton

    private var isPasswordVisible = false

    private val session by lazy { SessionManager(this) }
    private val app by lazy { application as NutriMateApp }
    private val auth by lazy { FirebaseAuth.getInstance() }
    private val credentialManager by lazy { CredentialManager.create(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (session.isLoggedIn() && auth.currentUser != null) {
            openHome()
            return
        }

        setContentView(R.layout.activity_login)

        TopAppBar.back(this, R.id.topAppBar, "Masuk")

        etEmail = findViewById(R.id.etEmail)
        etPassword = findViewById(R.id.etPassword)
        btnTogglePassword = findViewById(R.id.btnTogglePassword)
        btnLogin = findViewById(R.id.btnLogin)
        btnGoogleSignIn = findViewById(R.id.btnGoogleSignInForm)

        btnTogglePassword.setOnClickListener { togglePasswordVisibility() }
        btnLogin.setOnClickListener {
            attemptLogin(etEmail.text.toString(), etPassword.text.toString())
        }
        btnGoogleSignIn.setOnClickListener { signInWithGoogle() }
        findViewById<View>(R.id.tvRegisterLink).setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }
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
     * lalu memuat profil mahasiswa dari Cloud Firestore.
     */
    private fun attemptLogin(loginValue: String, passwordValue: String) {
        val login = loginValue.trim()
        val password = passwordValue

        clearErrors()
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

                if (user.firebaseUid != firebaseUser.uid) {
                    user = user.copy(firebaseUid = firebaseUser.uid)
                    app.repository.users.update(user)
                }

                session.saveSession(user.id)
                openHome()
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
    private fun signInWithGoogle() {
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

                    handleGoogleFirebaseUser(firebaseUser)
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

    private suspend fun handleGoogleFirebaseUser(firebaseUser: FirebaseUser) {
        val email = firebaseUser.email?.trim()?.lowercase().orEmpty()
        var existingUser = app.repository.users.findByUid(firebaseUser.uid)
            ?: if (email.isNotBlank()) app.repository.users.findByEmail(email) else null

        if (existingUser != null) {
            if (existingUser.firebaseUid != firebaseUser.uid) {
                existingUser = existingUser.copy(firebaseUid = firebaseUser.uid)
                app.repository.users.update(existingUser)
            }

            session.saveSession(existingUser.id)
            openHome()
            return
        }

        createGoogleUserProfile(firebaseUser)
    }

    private suspend fun createGoogleUserProfile(firebaseUser: FirebaseUser) {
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

        val newUserId = app.repository.users.insert(
            UserEntity(
                firebaseUid = firebaseUser.uid,
                fullName = displayName,
                email = email,
                username = uniqueUsername,
                password = "",
                calorieTarget = 2000,
                waterTarget = 2000
            )
        )

        app.repository.createDefaultSchedules(newUserId, 2000)

        session.saveSession(newUserId)
        Toast.makeText(
            this@LoginActivity,
            "Selamat datang di NutriMate, $displayName!",
            Toast.LENGTH_SHORT
        ).show()
        openHome()
    }

    private fun setLoading(loading: Boolean) {
        btnLogin.isEnabled = !loading
        btnLogin.text = if (loading) "Memeriksa..." else getString(R.string.login_button)
        btnGoogleSignIn.isEnabled = !loading
        etEmail.isEnabled = !loading
        etPassword.isEnabled = !loading
    }

    private fun openHome() {
        val intent = Intent(this, MainActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }
}
