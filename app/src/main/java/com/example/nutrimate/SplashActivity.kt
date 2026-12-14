package com.example.nutrimate

import android.content.Intent
import android.os.Bundle
import android.view.animation.AnimationUtils
import android.widget.ImageView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.nutrimate.activities.LoginActivity
import com.example.nutrimate.activities.SellerMainActivity
import com.example.nutrimate.data.SessionManager
import com.example.nutrimate.data.entity.UserEntity
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Splash screen: menampilkan logo, menyiapkan data awal (seed),
 * lalu mengarahkan pengguna ke login atau dashboard sesuai sesi.
 */
class SplashActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)

        // Gentle floating logo animation (3s ease-in-out loop, matching the HTML design)
        findViewById<ImageView>(R.id.iv_splash_logo).startAnimation(
            AnimationUtils.loadAnimation(this, R.anim.gentle_float)
        )

        val app = application as NutriMateApp
        val session = SessionManager(this)

        lifecycleScope.launch {
            // Pastikan akun & menu demo tersedia saat pertama kali dibuka.
            runCatching { app.repository.seedIfNeeded() }

            // Biarkan animasi splash terlihat sebentar.
            delay(1500)

            val userId = session.getUserId()
            if (userId > 0L) {
                val user = runCatching { app.repository.users.getById(userId) }.getOrNull()
                if (user != null) {
                    openDashboard(user.role)
                    return@launch
                }
                // Sesi menunjuk akun yang sudah tidak ada -> bersihkan sesi.
                session.clearSession()
            }
            openLogin()
        }
    }

    private fun openDashboard(role: String) {
        val target = if (role == UserEntity.ROLE_SELLER) {
            SellerMainActivity::class.java
        } else {
            MainActivity::class.java
        }
        startActivity(Intent(this, target))
        finish()
    }

    private fun openLogin() {
        startActivity(Intent(this, LoginActivity::class.java))
        finish()
    }
}
