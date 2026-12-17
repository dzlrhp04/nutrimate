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
import com.example.nutrimate.fragments.ProfileFragment
import com.example.nutrimate.fragments.seller.SellerDashboardFragment
import com.example.nutrimate.fragments.seller.SellerMenuFragment
import com.example.nutrimate.util.ImageUtils
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.navigation.NavigationView
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

/**
 * Activity utama untuk role Penjual.
 * Bottom Navigation: Dashboard, Menu Saya, Tambah Menu, Profil.
 */
class SellerMainActivity : AppCompatActivity() {

    private lateinit var drawerLayout: DrawerLayout
    private lateinit var bottomNav: BottomNavigationView
    private lateinit var navigationView: NavigationView
    private lateinit var session: SessionManager
    private lateinit var app: NutriMateApp
    private var currentTab = R.id.nav_seller_dashboard

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        session = SessionManager(this)
        app = application as NutriMateApp

        if (!session.isLoggedIn()) {
            goToLogin()
            return
        }
        if (session.isStudent()) {
            startActivity(Intent(this, com.example.nutrimate.MainActivity::class.java))
            finish()
            return
        }

        setContentView(R.layout.activity_seller_main)
        drawerLayout = findViewById(R.id.drawerLayout)
        bottomNav = findViewById(R.id.bottomNavSeller)
        navigationView = findViewById(R.id.navigationViewSeller)

        setupBottomNavigation(savedInstanceState)
        setupDrawer()
    }

    private fun setupBottomNavigation(savedInstanceState: Bundle?) {
        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_seller_dashboard -> {
                    showFragment(SellerDashboardFragment(), "seller_dashboard")
                    currentTab = item.itemId
                    true
                }
                R.id.nav_seller_menu -> {
                    showFragment(SellerMenuFragment(), "seller_menu")
                    currentTab = item.itemId
                    true
                }
                R.id.nav_seller_add -> {
                    openAddMenu()
                    false
                }
                R.id.nav_seller_profile -> {
                    showFragment(ProfileFragment(), "seller_profile")
                    currentTab = item.itemId
                    true
                }
                else -> false
            }
        }

        if (savedInstanceState == null) {
            bottomNav.selectedItemId = R.id.nav_seller_dashboard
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
                R.id.drawer_seller_dashboard -> selectTab(R.id.nav_seller_dashboard)
                R.id.drawer_seller_menu -> selectTab(R.id.nav_seller_menu)
                R.id.drawer_seller_add -> openAddMenu()
                R.id.drawer_seller_profile -> selectTab(R.id.nav_seller_profile)
                R.id.drawer_seller_logout -> showLogoutDialog()
            }
            true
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
        name.text = user?.fullName ?: "Penjual"
        email.text = user?.email ?: ""
        roleIcon.text = "\uD83C\uDF73"
        role.text = "Penjual"
    }

    private fun showFragment(fragment: androidx.fragment.app.Fragment, tag: String) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, fragment, tag)
            .commit()
    }

    fun selectTab(itemId: Int) {
        bottomNav.selectedItemId = itemId
    }

    fun openAddMenu() {
        startActivity(Intent(this, AddEditMenuActivity::class.java))
    }

    fun openDrawer() {
        drawerLayout.openDrawer(GravityCompat.START)
    }

    fun openEditProfile() {
        startActivity(Intent(this, EditProfileActivity::class.java))
    }

    fun editMenu(foodId: Long) {
        startActivity(
            Intent(this, AddEditMenuActivity::class.java)
                .putExtra(AddEditMenuActivity.EXTRA_FOOD_ID, foodId)
        )
    }

    private fun showLogoutDialog() {
        MaterialAlertDialogBuilder(this)
            .setTitle("Keluar Akun?")
            .setMessage("Apakah kamu yakin ingin keluar dari akun NutriMate? Data akun dan menu tetap tersimpan di Cloud Firestore.")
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
