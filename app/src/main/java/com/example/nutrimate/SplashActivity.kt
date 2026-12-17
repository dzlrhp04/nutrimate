package com.example.nutrimate

import android.content.Intent
import android.os.Bundle
import android.view.animation.AnimationUtils
import android.widget.ImageView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.nutrimate.activities.AdminMainActivity
import com.example.nutrimate.activities.ChooseRoleActivity
import com.example.nutrimate.data.SessionManager
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Splash screen: menampilkan logo, menyiapkan data awal Cloud Firestore (seed),
 * lalu mengarahkan mahasiswa ke login atau beranda sesuai sesi Firebase Auth.
 */
class SplashActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)

        findViewById<ImageView>(R.id.iv_splash_logo).startAnimation(
            AnimationUtils.loadAnimation(this, R.anim.gentle_float)
        )

        val app = application as NutriMateApp
        val session = SessionManager(this)
        val auth = FirebaseAuth.getInstance()

        lifecycleScope.launch {
            runCatching { app.repository.seedIfNeeded() }

            delay(1500)

            val userId = session.getUserId()
            val firebaseUser = auth.currentUser

            if (userId > 0L && firebaseUser != null) {
                val user = runCatching {
                    app.repository.users.getById(userId)
                        ?: app.repository.users.findByUid(firebaseUser.uid)
                }.getOrNull()

                if (user != null) {
                    val role = if (user.role.equals(SessionManager.ROLE_ADMIN, ignoreCase = true)) {
                        SessionManager.ROLE_ADMIN
                    } else {
                        SessionManager.ROLE_STUDENT
                    }
                    session.saveSession(user.id, role)
                    openDashboard(role)
                    return@launch
                }
                session.clearSession()
                auth.signOut()
            } else if (userId > 0L && firebaseUser == null) {
                session.clearSession()
            }
            openChooseRole()
        }
    }

    private fun openDashboard(role: String) {
        val target = if (role == SessionManager.ROLE_ADMIN) {
            AdminMainActivity::class.java
        } else {
            MainActivity::class.java
        }
        startActivity(Intent(this, target))
        finish()
    }

    private fun openChooseRole() {
        startActivity(Intent(this, ChooseRoleActivity::class.java))
        finish()
    }
}

