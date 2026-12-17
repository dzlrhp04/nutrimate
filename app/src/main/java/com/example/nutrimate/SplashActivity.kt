package com.example.nutrimate

import android.content.Intent
import android.os.Bundle
import android.view.animation.AnimationUtils
import android.widget.ImageView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.nutrimate.activities.LoginActivity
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
                    session.saveSession(user.id)
                    openDashboard()
                    return@launch
                }
                session.clearSession()
                auth.signOut()
            } else if (userId > 0L && firebaseUser == null) {
                session.clearSession()
            }
            openLogin()
        }
    }

    private fun openDashboard() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }

    private fun openLogin() {
        startActivity(Intent(this, LoginActivity::class.java))
        finish()
    }
}
