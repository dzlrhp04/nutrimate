package com.example.nutrimate.fragments

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.nutrimate.MainActivity
import com.example.nutrimate.NutriMateApp
import com.example.nutrimate.R
import com.example.nutrimate.activities.ChooseRoleActivity
import com.example.nutrimate.activities.NotificationsActivity
import com.example.nutrimate.data.SessionManager
import com.example.nutrimate.util.ImageUtils
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

/**
 * Profil mahasiswa: avatar inisial/nama, edit profil, tautan Google Form, dan logout.
 */
class ProfileFragment : Fragment(R.layout.fragment_profile) {

    private lateinit var session: SessionManager
    private lateinit var app: NutriMateApp
    private lateinit var ivAvatar: ImageView
    private lateinit var tvAvatarInitial: TextView
    private lateinit var tvAvatarName: TextView
    private lateinit var tvName: TextView
    private lateinit var tvEmail: TextView
    private lateinit var btnLogout: MaterialCardView
    private lateinit var btnEdit: MaterialButton

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        session = SessionManager(requireContext())
        app = requireActivity().application as NutriMateApp

        ivAvatar = view.findViewById(R.id.ivProfilePhoto)
        tvAvatarInitial = view.findViewById(R.id.tvProfileInitial)
        tvAvatarName = view.findViewById(R.id.tvProfileName)
        tvName = view.findViewById(R.id.tvProfileName)
        tvEmail = view.findViewById(R.id.tvProfileEmail)
        btnLogout = view.findViewById(R.id.cardProfileLogout)
        btnEdit = view.findViewById(R.id.btnEditProfile)

        btnEdit.setOnClickListener { (requireActivity() as? MainActivity)?.openEditProfile() }
        view.findViewById<MaterialCardView>(R.id.cardProfileNotifications).setOnClickListener {
            startActivity(Intent(requireContext(), NotificationsActivity::class.java))
        }
        view.findViewById<MaterialCardView>(R.id.cardProfileHelp).setOnClickListener { openGoogleFeedback() }
        view.findViewById<MaterialCardView>(R.id.cardProfileAbout).setOnClickListener { showAbout() }
        btnLogout.setOnClickListener { showLogoutDialog() }
    }

    override fun onResume() {
        super.onResume()
        loadProfile()
    }

    private fun loadProfile() {
        viewLifecycleOwner.lifecycleScope.launch {
            val user = app.repository.users.getById(session.getUserId())
            ImageUtils.bindAvatar(ivAvatar, tvAvatarInitial, user)
            tvAvatarName.text = user?.fullName ?: "Mahasiswa"
            tvName.text = user?.fullName ?: "-"
            tvEmail.text = user?.email ?: "-"
        }
    }

    private fun openGoogleFeedback() {
        val formUrl = "https://forms.gle/isi-link-google-form-nutrimate"
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(formUrl))
        try {
            startActivity(intent)
        } catch (_: Exception) {
            MaterialAlertDialogBuilder(requireContext())
                .setTitle("Umpan Balik")
                .setMessage("Silakan ganti URL Google Form di aplikasi dengan link form NutriMate milikmu.")
                .setPositiveButton("OK", null)
                .show()
        }
    }

    private fun showAbout() {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Tentang NutriMate")
            .setMessage("NutriMate adalah teman hidup sehat mahasiswa untuk memantau nutrisi, air minum, dan jadwal makan.")
            .setPositiveButton("OK", null)
            .show()
    }

    private fun showLogoutDialog() {
        val activity = requireActivity()
        val userName = tvName.text.toString().ifBlank { "Mahasiswa" }

        MaterialAlertDialogBuilder(activity)
            .setTitle("Keluar Akun?")
            .setMessage("Halo, $userName.\n\nApakah kamu yakin ingin keluar dari akun NutriMate? Data akun dan catatanmu tetap tersimpan di Cloud Firestore.")
            .setNegativeButton("Batal", null)
            .setPositiveButton("Ya, Keluar") { _, _ ->
                FirebaseAuth.getInstance().signOut()
                session.clearSession()

                val intent = Intent(activity, ChooseRoleActivity::class.java)
                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                activity.startActivity(intent)
                activity.finish()
            }
            .show()
    }
}
