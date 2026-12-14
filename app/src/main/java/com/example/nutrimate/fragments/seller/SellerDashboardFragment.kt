package com.example.nutrimate.fragments.seller

import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.nutrimate.NutriMateApp
import com.example.nutrimate.R
import com.example.nutrimate.activities.SellerMainActivity
import com.example.nutrimate.adapters.SellerMenuAdapter
import com.example.nutrimate.data.SessionManager
import com.example.nutrimate.data.entity.FoodEntity
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch

/**
 * Dasbor penjual: ringkasan menu dan aksi cepat mengelola menu.
 */
class SellerDashboardFragment : Fragment(R.layout.fragment_seller_dashboard) {

    private val app by lazy { requireActivity().application as NutriMateApp }
    private val session by lazy { SessionManager(requireContext()) }

    private lateinit var adapter: SellerMenuAdapter

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        adapter = SellerMenuAdapter(
            onToggle = { food, available -> setAvailability(food, available) },
            onEdit = { food -> host()?.editMenu(food.id) },
            onDelete = { food -> confirmDelete(food) }
        )
        view.findViewById<RecyclerView>(R.id.rvSellerRecentMenus).apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = this@SellerDashboardFragment.adapter
        }

        view.findViewById<View>(R.id.btnSellerMenu).setOnClickListener { host()?.openDrawer() }
        view.findViewById<View>(R.id.btnSellerAddMenu).setOnClickListener { host()?.openAddMenu() }
        view.findViewById<View>(R.id.btnSellerManageMenu).setOnClickListener {
            host()?.selectTab(R.id.nav_seller_menu)
        }
        view.findViewById<View>(R.id.tvSellerRecentSeeAll).setOnClickListener {
            host()?.selectTab(R.id.nav_seller_menu)
        }
        view.findViewById<View>(R.id.btnSellerEditProfile).setOnClickListener {
            host()?.openEditProfile()
        }
    }

    override fun onResume() {
        super.onResume()
        loadData()
    }

    private fun host(): SellerMainActivity? = activity as? SellerMainActivity

    private fun loadData() {
        val userId = session.getUserId()
        if (userId <= 0L) return

        viewLifecycleOwner.lifecycleScope.launch {
            val user = app.repository.users.getById(userId) ?: return@launch
            val foods = app.repository.foods.getBySeller(userId)
            val root = view ?: return@launch

            root.findViewById<TextView>(R.id.tvSellerStore).text =
                user.storeName.ifBlank { "Toko Saya" }
            root.findViewById<TextView>(R.id.tvSellerName).text =
                "Dasbor Penjual · ${user.fullName}"
            root.findViewById<TextView>(R.id.tvSellerMenuTotal).text = foods.size.toString()
            root.findViewById<TextView>(R.id.tvSellerMenuAvailable).text =
                foods.count { it.isAvailable }.toString()
            root.findViewById<TextView>(R.id.tvSellerMenuHidden).text =
                foods.count { !it.isAvailable }.toString()

            val recent = foods.take(4)
            adapter.submit(recent)
            root.findViewById<TextView>(R.id.tvSellerDashboardEmpty).visibility =
                if (foods.isEmpty()) View.VISIBLE else View.GONE
            root.findViewById<RecyclerView>(R.id.rvSellerRecentMenus).visibility =
                if (foods.isEmpty()) View.GONE else View.VISIBLE
        }
    }

    private fun setAvailability(food: FoodEntity, available: Boolean) {
        val userId = session.getUserId()
        viewLifecycleOwner.lifecycleScope.launch {
            app.repository.foods.setAvailability(food.id, userId, available)
            loadData()
        }
    }

    private fun confirmDelete(food: FoodEntity) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Hapus menu?")
            .setMessage("\"${food.name}\" akan dihapus dari daftar menu tokomu.")
            .setNegativeButton("Batal", null)
            .setPositiveButton("Hapus") { _, _ ->
                viewLifecycleOwner.lifecycleScope.launch {
                    app.repository.foods.delete(food)
                    loadData()
                }
            }
            .show()
    }
}
