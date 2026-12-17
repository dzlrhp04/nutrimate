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
import com.example.nutrimate.activities.ChooseRoleActivity
import com.example.nutrimate.activities.NotificationsActivity
import com.example.nutrimate.data.SessionManager
import com.example.nutrimate.data.entity.UserEntity
import com.example.nutrimate.fragments.CalorieFragment
import com.example.nutrimate.fragments.ExploreFragment
import com.example.nutrimate.fragments.HomeFragment
import com.example.nutrimate.fragments.MealScheduleFragment
import com.example.nutrimate.fragments.ProfileFragment
import com.example.nutrimate.fragments.WaterFragment
import com.example.nutrimate.util.ImageUtils
import com.example.nutrimate.util.TopAppBar
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.navigation.NavigationView
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

/**
 * Activity utama NutriMate untuk mahasiswa.
 * Navigasi antarhalaman memakai Navigation Drawer dan tombol kembali;
 * tidak ada bottom navigation bar.
 */
class MainActivity : AppCompatActivity() {

    private lateinit var drawerLayout: DrawerLayout
    private lateinit var navigationView: NavigationView
    private lateinit var toolbar: MaterialToolbar
    private lateinit var session: SessionManager
    private lateinit var app: NutriMateApp

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        session = SessionManager(this)
        app = application as NutriMateApp

        if (!session.isLoggedIn()) {
            goToLogin()
            return
        }

        setContentView(R.layout.activity_main)
        drawerLayout = findViewById(R.id.drawerLayout)
        navigationView = findViewById(R.id.navigationView)
        toolbar = TopAppBar.menu(this, R.id.topAppBar, "Beranda") { openDrawer() }

        if (savedInstanceState == null) {
            showFragment(HomeFragment(), "home", addToBackStack = false)
        }
        supportFragmentManager.addOnBackStackChangedListener { updateToolbarTitle() }
        setupDrawer()
    }

    private fun setupDrawer() {
        lifecycleScope.launch {
            val user = app.repository.users.getById(session.getUserId())
            bindDrawerHeader(user)
        }

        navigationView.setNavigationItemSelectedListener { item ->
            drawerLayout.closeDrawer(GravityCompat.START)
            when (item.itemId) {
                R.id.drawer_home -> openHome()
                R.id.drawer_explore -> openExplore()
                R.id.drawer_calorie -> openCalorie()
                R.id.drawer_water -> openWater()
                R.id.drawer_schedule -> openMealSchedule()
                R.id.drawer_profile -> openProfile()
                R.id.drawer_logout -> showLogoutDialog()
            }
            true
        }

        navigationView.getHeaderView(0).setOnClickListener {
            drawerLayout.closeDrawer(GravityCompat.START)
            openProfile()
        }
    }

    private fun bindDrawerHeader(user: UserEntity?) {
        val header = navigationView.getHeaderView(0)
        val avatar = header.findViewById<ImageView>(R.id.ivNavAvatar)
        val initial = header.findViewById<TextView>(R.id.tvNavInitial)
        val name = header.findViewById<TextView>(R.id.tvNavName)
        val email = header.findViewById<TextView>(R.id.tvNavEmail)

        ImageUtils.bindAvatar(avatar, initial, user)
        name.text = user?.fullName ?: "Mahasiswa"
        email.text = user?.email ?: ""
    }

    private fun showFragment(
        fragment: androidx.fragment.app.Fragment,
        tag: String,
        addToBackStack: Boolean = true
    ) {
        val transaction = supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, fragment, tag)
        if (addToBackStack) transaction.addToBackStack(tag)
        transaction.commit()
        toolbar.title = titleForTag(tag)
    }

    private fun titleForTag(tag: String): String = when (tag) {
        "explore" -> "List Menu"
        "calorie" -> "Pelacak Kalori"
        "water" -> "Air Minum"
        "schedule" -> "Jadwal Makan"
        "profile" -> "Profil Saya"
        else -> "Beranda"
    }

    private fun updateToolbarTitle() {
        val currentTag = listOf("home", "explore", "calorie", "water", "schedule", "profile")
            .firstOrNull { tag ->
                supportFragmentManager.findFragmentByTag(tag)?.isVisible == true
            }
        toolbar.title = titleForTag(currentTag ?: "home")
    }

    fun openHome() {
        showFragment(HomeFragment(), "home")
    }

    fun openExplore() {
        showFragment(ExploreFragment(), "explore")
    }

    fun openCalorie() {
        showFragment(CalorieFragment(), "calorie")
    }

    fun openWater() {
        showFragment(WaterFragment(), "water")
    }

    fun openProfile() {
        showFragment(ProfileFragment(), "profile")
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
        val intent = Intent(this, ChooseRoleActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }

    override fun onBackPressed() {
        when {
            drawerLayout.isDrawerOpen(GravityCompat.START) ->
                drawerLayout.closeDrawer(GravityCompat.START)
            supportFragmentManager.backStackEntryCount > 0 ->
                supportFragmentManager.popBackStack()
            else -> super.onBackPressed()
        }
    }
}
