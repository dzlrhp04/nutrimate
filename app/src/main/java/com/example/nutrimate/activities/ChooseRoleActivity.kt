package com.example.nutrimate.activities

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.View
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
 * Halaman pemilihan cara masuk: Mahasiswa, Admin, atau Google.
 * Muncul setelah Splash Screen saat belum ada sesi login.
 */
class ChooseRoleActivity : AppCompatActivity() {

    private lateinit var btnGoogle: MaterialButton
    private var isLoading = false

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

        setContentView(R.layout.activity_choose_role)

        findViewById<View>(R.id.btnRoleStudent).setOnClickListener {
            openLogin(SessionManager.ROLE_STUDENT)
        }
        findViewById<View>(R.id.btnRoleAdmin).setOnClickListener {
            openLogin(SessionManager.ROLE_ADMIN)
        }
        btnGoogle = findViewById(R.id.btnGoogleSignIn)
        btnGoogle.setOnClickListener { signInWithGoogle() }
    }

    private fun openLogin(role: String) {
        startActivity(
            Intent(this, LoginActivity::class.java)
                .putExtra(LoginActivity.EXTRA_ROLE, role)
        )
    }

    private fun signInWithGoogle() {
        if (isLoading) return
        val webClientIdRes = resources.getIdentifier("default_web_client_id", "string", packageName)
        val webClientId = if (webClientIdRes != 0) getString(webClientIdRes) else ""

        if (webClientId.isBlank()) {
            Toast.makeText(
                this,
                "Web Client ID Google belum ditemukan. Pastikan konfigurasi Firebase sudah lengkap.",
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

                val result = credentialManager.getCredential(request = request, context = this@ChooseRoleActivity)
                val credential = result.credential
                if (credential is CustomCredential &&
                    credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
                ) {
                    val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
                    val firebaseCredential = GoogleAuthProvider.getCredential(googleIdTokenCredential.idToken, null)
                    val authResult = auth.signInWithCredential(firebaseCredential).await()
                    val firebaseUser = authResult.user ?: throw IllegalStateException("Gagal mendapatkan akun Google dari Firebase")
                    handleGoogleFirebaseUser(firebaseUser)
                } else {
                    setLoading(false)
                    Toast.makeText(this@ChooseRoleActivity, "Tipe kredensial Google tidak dikenali", Toast.LENGTH_SHORT).show()
                }
            } catch (_: GetCredentialCancellationException) {
                setLoading(false)
            } catch (_: NoCredentialException) {
                setLoading(false)
                Toast.makeText(this@ChooseRoleActivity, "Tidak ada akun Google di perangkat ini. Silakan login akun Google di Pengaturan perangkat terlebih dahulu.", Toast.LENGTH_LONG).show()
            } catch (e: GoogleIdTokenParsingException) {
                setLoading(false)
                Log.e("NutriMateAuth", "Token Google tidak valid", e)
                Toast.makeText(this@ChooseRoleActivity, "Token Google tidak valid: ${e.message}", Toast.LENGTH_LONG).show()
            } catch (e: GetCredentialException) {
                setLoading(false)
                Log.e("NutriMateAuth", "Credential Manager error", e)
                Toast.makeText(this@ChooseRoleActivity, "Gagal memilih akun Google: ${e.localizedMessage ?: e.message}", Toast.LENGTH_LONG).show()
            } catch (e: Exception) {
                setLoading(false)
                Log.e("NutriMateAuth", "Firebase Google Sign-In error", e)
                Toast.makeText(this@ChooseRoleActivity, "Gagal masuk dengan Google: ${e.localizedMessage ?: e.message}", Toast.LENGTH_LONG).show()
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
            val role = normalizeRole(existingUser.role)
            // Google Sign-In default sebagai Mahasiswa; akun admin tetap diarahkan sesuai role tersimpan.
            session.saveSession(existingUser.id, role)
            routeByRole(role)
            return
        }

        createGoogleUserProfile(firebaseUser)
    }

    private suspend fun createGoogleUserProfile(firebaseUser: FirebaseUser) {
        val email = firebaseUser.email?.trim()?.lowercase() ?: "${firebaseUser.uid}@google.user"
        val displayName = firebaseUser.displayName?.trim().takeIf { !it.isNullOrBlank() } ?: email.substringBefore("@")
        val baseUsername = email.substringBefore("@").replace(Regex("[^a-zA-Z0-9._]"), "").lowercase().ifBlank { "user" }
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
                role = SessionManager.ROLE_STUDENT,
                calorieTarget = 2000,
                waterTarget = 2000
            )
        )

        app.repository.createDefaultSchedules(newUserId, 2000)
        session.saveSession(newUserId, SessionManager.ROLE_STUDENT)
        Toast.makeText(this@ChooseRoleActivity, "Selamat datang di NutriMate, $displayName!", Toast.LENGTH_SHORT).show()
        routeByRole(SessionManager.ROLE_STUDENT)
    }

    private fun normalizeRole(role: String?): String {
        return if (role.equals(SessionManager.ROLE_ADMIN, ignoreCase = true)) SessionManager.ROLE_ADMIN else SessionManager.ROLE_STUDENT
    }

    private fun setLoading(loading: Boolean) {
        isLoading = loading
        btnGoogle.isEnabled = !loading
        btnGoogle.text = if (loading) "Memproses..." else "Masuk dengan Google"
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
}
