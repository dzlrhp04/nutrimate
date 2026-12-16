package com.example.nutrimate.fragments

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.nutrimate.MainActivity
import com.example.nutrimate.NutriMateApp
import com.example.nutrimate.R
import com.example.nutrimate.activities.LoginActivity
import com.example.nutrimate.activities.NotificationsActivity
import com.example.nutrimate.activities.SellerMainActivity
import com.example.nutrimate.data.SessionManager
import com.example.nutrimate.data.entity.UserEntity
import com.example.nutrimate.util.DateUtils
import com.example.nutrimate.util.ImageUtils
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

/**
 * Halaman Profil untuk mahasiswa maupun penjual.
 * Menampilkan data akun, target harian, dan aksi pengaturan.
 */
class ProfileFragment : Fragment(R.layout.fragment_profile) {

    private val app by lazy { requireActivity().application as NutriMateApp }
    private val session by lazy { SessionManager(requireContext()) }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        view.findViewById<View>(R.id.btnProfileMenu).setOnClickListener {
            when (val host = activity) {
                is MainActivity -> host.openDrawer()
                is SellerMainActivity -> host.openDrawer()
            }
        }
        view.findViewById<View>(R.id.btnEditProfile).setOnClickListener {
            when (val host = activity) {
                is MainActivity -> host.openEditProfile()
                is SellerMainActivity -> host.openEditProfile()
            }
        }
        view.findViewById<View>(R.id.cardProfileNotifications).setOnClickListener {
            startActivity(Intent(requireContext(), NotificationsActivity::class.java))
        }
        view.findViewById<View>(R.id.cardProfileHelp).setOnClickListener { showHelpDialog() }
        view.findViewById<View>(R.id.cardProfileAbout).setOnClickListener { showAboutDialog() }
        view.findViewById<View>(R.id.cardProfileLogout).setOnClickListener { confirmLogout() }
    }

    override fun onResume() {
        super.onResume()
        loadProfile()
    }

    private fun loadProfile() {
        val userId = session.getUserId()
        if (userId <= 0L) return

        viewLifecycleOwner.lifecycleScope.launch {
            val user = app.repository.users.getById(userId) ?: return@launch
            val root = view ?: return@launch
            val isSeller = user.role == UserEntity.ROLE_SELLER

            ImageUtils.bindAvatar(
                root.findViewById<ImageView>(R.id.ivProfilePhoto),
                root.findViewById<TextView>(R.id.tvProfileInitial),
                user
            )
            root.findViewById<TextView>(R.id.tvProfileName).text = user.fullName
            root.findViewById<TextView>(R.id.tvProfileEmail).text = user.email
            root.findViewById<TextView>(R.id.tvProfileRole).text =
                if (isSeller) "🏪 Penjual" else "🎓 Mahasiswa"

            val storeView = root.findViewById<TextView>(R.id.tvProfileStore)
            storeView.visibility = if (isSeller && user.storeName.isNotBlank()) View.VISIBLE else View.GONE
            storeView.text = user.storeName

            root.findViewById<TextView>(R.id.tvProfileCalorieTarget).text =
                DateUtils.thousand(user.calorieTarget)
            root.findViewById<TextView>(R.id.tvProfileCalorieLabel).text =
                "Target Kalori (kkal)"
            root.findViewById<TextView>(R.id.tvProfileWaterTarget).text =
                DateUtils.thousand(user.waterTarget)
            root.findViewById<TextView>(R.id.tvProfileWaterLabel).text =
                "Target Air (ml)"

            val thirdValue = root.findViewById<TextView>(R.id.tvProfileThirdValue)
            val thirdLabel = root.findViewById<TextView>(R.id.tvProfileThirdLabel)
            if (isSeller) {
                thirdValue.text = app.repository.foods.countBySeller(userId).toString()
                thirdLabel.text = "Menu Aktif"
            } else {
                val schedules = app.repository.schedules.getEnabledByUser(userId)
                thirdValue.text = schedules.size.toString()
                thirdLabel.text = "Jadwal Aktif"
            }
        }
    }

    private fun showHelpDialog() {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Tips Sehat NutriMate")
            .setMessage(
                "🥗 Catat makanan setelah benar-benar makan agar kalori akurat." +
                    "💧 Minum air sedikit-sedikit, minimal 8 gelas sehari." +
                    "⏰ Atur jadwal makan supaya pola makan lebih teratur." +
                    "🎯 Sesuaikan target kalori & air di menu Edit Profil." +
                    "🏪 Penjual: menu yang aktif otomatis muncul di halaman Jelajahi."
            )
            .setPositiveButton("Mengerti", null)
            .show()
    }

    private fun showAboutDialog() {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Tentang NutriMate")
            .setMessage(
                "NutriMate adalah aplikasi pendamping hidup sehat untuk mahasiswa. " +
                    "Catat makanan, pantau air minum, atur jadwal makan, dan temukan menu sehat " +
                    "di sekitar kampus." +
                        "Versi 1.0 · Dibuat dengan Kotlin, Firebase (Auth & Cloud Firestore), dan Material Design."
            )
            .setPositiveButton("Tutup", null)
            .show()
    }

    private fun confirmLogout() {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Keluar Akun?")
            .setMessage("Apakah kamu yakin ingin keluar? Data akun dan seluruh catatanmu tetap tersimpan di Cloud Firestore.")
            .setNegativeButton("Batal", null)
            .setPositiveButton("Ya, Keluar") { _, _ ->
                FirebaseAuth.getInstance().signOut()
                session.clearSession()
                val intent = Intent(requireContext(), LoginActivity::class.java)
                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                startActivity(intent)
                requireActivity().finish()
            }
            .show()
    }
}
