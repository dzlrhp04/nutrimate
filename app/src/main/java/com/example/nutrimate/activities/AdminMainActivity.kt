package com.example.nutrimate.activities

import android.content.Intent
import android.os.Bundle
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.GravityCompat
import androidx.drawerlayout.widget.DrawerLayout
import androidx.lifecycle.lifecycleScope
import com.example.nutrimate.NutriMateApp
import com.example.nutrimate.R
import com.example.nutrimate.data.SessionManager
import com.example.nutrimate.data.entity.UserEntity
import com.example.nutrimate.fragments.AdminDashboardFragment
import com.example.nutrimate.util.ImageUtils
import com.example.nutrimate.util.TopAppBar
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.navigation.NavigationView
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

class AdminMainActivity : AppCompatActivity() {

    private lateinit var drawerLayout: DrawerLayout
    private lateinit var navigationView: NavigationView
    private lateinit var toolbar: MaterialToolbar
    private lateinit var session: SessionManager
    private lateinit var app: NutriMateApp

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        session = SessionManager(this)
        app = application as NutriMateApp

        if (!session.isLoggedIn() || !session.isAdmin()) {
            goToLogin(); return
        }

        setContentView(R.layout.activity_admin_main)
        drawerLayout = findViewById(R.id.drawerLayout)
        navigationView = findViewById(R.id.navigationView)
        toolbar = TopAppBar.menu(this, R.id.topAppBar, "Dashboard Admin") { openDrawer() }

        if (savedInstanceState == null) showDashboard()
        setupDrawer()
    }

    private fun setupDrawer() {
        lifecycleScope.launch {
            bindDrawerHeader(app.repository.users.getById(session.getUserId()))
        }
        navigationView.setNavigationItemSelectedListener { item ->
            drawerLayout.closeDrawer(GravityCompat.START)
            when (item.itemId) {
                R.id.drawer_admin_dashboard, R.id.drawer_admin_foods -> showDashboard()
                R.id.drawer_logout -> showLogoutDialog()
            }
            true
        }
    }

    private fun bindDrawerHeader(user: UserEntity?) {
        val header = navigationView.getHeaderView(0)
        val avatar = header.findViewById<ImageView>(R.id.ivNavAvatar)
        val initial = header.findViewById<TextView>(R.id.tvNavInitial)
        ImageUtils.bindAvatar(avatar, initial, user)
        header.findViewById<TextView>(R.id.tvNavName).text = user?.fullName ?: "Admin"
        header.findViewById<TextView>(R.id.tvNavEmail).text = user?.email ?: ""
        header.findViewById<TextView>(R.id.tvNavRole).text = "Admin"
        header.findViewById<ImageView>(R.id.ivNavRoleIcon).setImageResource(R.drawable.ic_dashboard)
    }

    private fun showDashboard() {
        toolbar.title = "Dashboard Admin"
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, AdminDashboardFragment(), "admin_dashboard")
            .commit()
    }

    fun openDrawer() { drawerLayout.openDrawer(GravityCompat.START) }

    fun openAddFood() { startActivity(Intent(this, AdminFoodFormActivity::class.java)) }

    fun openEditFood(foodId: Long) {
        startActivity(Intent(this, AdminFoodFormActivity::class.java).putExtra(AdminFoodFormActivity.EXTRA_FOOD_ID, foodId))
    }

    fun openFoodDetail(foodId: Long) {
        startActivity(Intent(this, AdminFoodDetailActivity::class.java).putExtra(AdminFoodDetailActivity.EXTRA_FOOD_ID, foodId))
    }

    private fun showLogoutDialog() {
        MaterialAlertDialogBuilder(this)
            .setTitle("Keluar Akun?")
            .setMessage("Apakah kamu yakin ingin keluar dari akun admin NutriMate?")
            .setNegativeButton("Batal", null)
            .setPositiveButton("Ya, Keluar") { _, _ ->
                FirebaseAuth.getInstance().signOut()
                session.clearSession()
                goToLogin()
            }.show()
    }

    private fun goToLogin() {
        val intent = Intent(this, ChooseRoleActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent); finish()
    }

    override fun onBackPressed() {
        if (drawerLayout.isDrawerOpen(GravityCompat.START)) drawerLayout.closeDrawer(GravityCompat.START)
        else super.onBackPressed()
    }
}

