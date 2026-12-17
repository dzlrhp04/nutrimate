package com.example.nutrimate

import android.content.Intent
import android.os.Bundle
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.GravityCompat
import androidx.drawerlayout.widget.DrawerLayout
import androidx.lifecycle.lifecycleScope
import com.example.nutrimate.activities.AddConsumptionActivity
import com.example.nutrimate.activities.EditProfileActivity
import com.example.nutrimate.activities.LoginActivity
import com.example.nutrimate.activities.NotificationsActivity
import com.example.nutrimate.activities.SellerMainActivity
import com.example.nutrimate.data.SessionManager
import com.example.nutrimate.data.entity.UserEntity
import com.example.nutrimate.fragments.CalorieFragment
import com.example.nutrimate.fragments.ExploreFragment
import com.example.nutrimate.fragments.HomeFragment
import com.example.nutrimate.fragments.MealScheduleFragment
import com.example.nutrimate.fragments.ProfileFragment
import com.example.nutrimate.fragments.WaterFragment
import com.example.nutrimate.util.ImageUtils
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.navigation.NavigationView
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

/**
 * Activity utama untuk role Mahasiswa.
 * Berisi Bottom Navigation (5 tab) dan Navigation Drawer (menu tambahan + logout).
 */
class MainActivity : AppCompatActivity() {

    private lateinit var drawerLayout: DrawerLayout
    private lateinit var bottomNav: BottomNavigationView
    private lateinit var navigationView: NavigationView
    private lateinit var session: SessionManager
    private lateinit var app: NutriMateApp
    private var currentTab = R.id.nav_home

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        session = SessionManager(this)
        app = application as NutriMateApp

        if (!session.isLoggedIn()) {
            goToLogin()
            return
        }
        if (session.isSeller()) {
            startActivity(Intent(this, SellerMainActivity::class.java))
            finish()
            return
        }

        setContentView(R.layout.activity_main)
        drawerLayout = findViewById(R.id.drawerLayout)
        bottomNav = findViewById(R.id.bottomNav)
        navigationView = findViewById(R.id.navigationView)

        setupBottomNavigation(savedInstanceState)
        setupDrawer()
    }

    private fun setupBottomNavigation(savedInstanceState: Bundle?) {
        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> showFragment(HomeFragment(), "home")
                R.id.nav_explore -> showFragment(ExploreFragment(), "explore")
                R.id.nav_calorie -> showFragment(CalorieFragment(), "calorie")
                R.id.nav_water -> showFragment(WaterFragment(), "water")
                R.id.nav_profile -> showFragment(ProfileFragment(), "profile")
                else -> return@setOnItemSelectedListener false
            }
            currentTab = item.itemId
            true
        }

        if (savedInstanceState == null) {
            bottomNav.selectedItemId = R.id.nav_home
        }
    }

    private fun setupDrawer() {
        lifecycleScope.launch {
            val user = app.repository.users.getById(session.getUserId())
            bindDrawerHeader(user)
        }

        navigationView.setNavigationItemSelectedListener { item ->
            drawerLayout.closeDrawer(GravityCompat.START)
            when (item.itemId) {
                R.id.drawer_home -> selectTab(R.id.nav_home)
                R.id.drawer_explore -> selectTab(R.id.nav_explore)
                R.id.drawer_calorie -> selectTab(R.id.nav_calorie)
                R.id.drawer_water -> selectTab(R.id.nav_water)
                R.id.drawer_schedule -> openMealSchedule()
                R.id.drawer_profile -> selectTab(R.id.nav_profile)
                R.id.drawer_logout -> showLogoutDialog()
            }
            true
        }

        navigationView.getHeaderView(0).setOnClickListener {
            drawerLayout.closeDrawer(GravityCompat.START)
            selectTab(R.id.nav_profile)
        }
    }

    private fun bindDrawerHeader(user: UserEntity?) {
        val header = navigationView.getHeaderView(0)
        val avatar = header.findViewById<ImageView>(R.id.ivNavAvatar)
        val initial = header.findViewById<TextView>(R.id.tvNavInitial)
        val name = header.findViewById<TextView>(R.id.tvNavName)
        val email = header.findViewById<TextView>(R.id.tvNavEmail)
        val roleIcon = header.findViewById<TextView>(R.id.tvNavRoleIcon)
        val role = header.findViewById<TextView>(R.id.tvNavRole)

        ImageUtils.bindAvatar(avatar, initial, user)
        name.text = user?.fullName ?: "Mahasiswa"
        email.text = user?.email ?: ""
        roleIcon.text = "\uD83C\uDF93"
        role.text = "Mahasiswa"
    }

    private fun showFragment(fragment: androidx.fragment.app.Fragment, tag: String) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, fragment, tag)
            .commit()
    }

    fun selectTab(itemId: Int) {
        bottomNav.selectedItemId = itemId
    }

    fun openMealSchedule() {
        showFragment(MealScheduleFragment(), "schedule")
    }

    fun openDrawer() {
        drawerLayout.openDrawer(GravityCompat.START)
    }

    fun openNotifications() {
        startActivity(Intent(this, NotificationsActivity::class.java))
    }

    fun openAddConsumption(date: String) {
        startActivity(
            Intent(this, AddConsumptionActivity::class.java)
                .putExtra(AddConsumptionActivity.EXTRA_DATE, date)
        )
    }

    fun openEditProfile() {
        startActivity(Intent(this, EditProfileActivity::class.java))
    }

    private fun showLogoutDialog() {
        MaterialAlertDialogBuilder(this)
            .setTitle("Keluar Akun?")
            .setMessage("Apakah kamu yakin ingin keluar dari akun NutriMate? Data akun dan catatanmu tetap tersimpan di Cloud Firestore.")
            .setNegativeButton("Batal", null)
            .setPositiveButton("Ya, Keluar") { _, _ ->
                FirebaseAuth.getInstance().signOut()
                session.clearSession()
                goToLogin()
            }
            .show()
    }

    private fun goToLogin() {
        val intent = Intent(this, LoginActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }

    override fun onBackPressed() {
        if (drawerLayout.isDrawerOpen(GravityCompat.START)) {
            drawerLayout.closeDrawer(GravityCompat.START)
        } else if (bottomNav.selectedItemId != currentTab) {
            bottomNav.selectedItemId = currentTab
        } else {
            super.onBackPressed()
        }
    }
}
