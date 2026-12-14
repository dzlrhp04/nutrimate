package com.example.nutrimate.fragments.seller

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.EditText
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
 * Halaman Menu Saya milik penjual: cari, ubah ketersediaan,
 * edit, dan hapus menu.
 */
class SellerMenuFragment : Fragment(R.layout.fragment_seller_menu) {

    private val app by lazy { requireActivity().application as NutriMateApp }
    private val session by lazy { SessionManager(requireContext()) }

    private lateinit var adapter: SellerMenuAdapter
    private lateinit var searchInput: EditText
    private var allFoods: List<FoodEntity> = emptyList()
    private var query: String = ""

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        searchInput = view.findViewById(R.id.etSellerSearch)

        adapter = SellerMenuAdapter(
            onToggle = { food, available -> setAvailability(food, available) },
            onEdit = { food -> host()?.editMenu(food.id) },
            onDelete = { food -> confirmDelete(food) }
        )
        view.findViewById<RecyclerView>(R.id.rvSellerMenus).apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = this@SellerMenuFragment.adapter
        }

        view.findViewById<View>(R.id.btnSellerMenuOpenDrawer).setOnClickListener {
            host()?.openDrawer()
        }
        view.findViewById<View>(R.id.btnSellerAddMenuTop).setOnClickListener {
            host()?.openAddMenu()
        }
        view.findViewById<View>(R.id.btnSellerAddMenuBottom).setOnClickListener {
            host()?.openAddMenu()
        }

        searchInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) {
                query = s?.toString()?.trim().orEmpty()
                applyFilter()
            }
        })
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
            allFoods = app.repository.foods.getBySeller(userId)

            val root = view ?: return@launch
            root.findViewById<TextView>(R.id.tvSellerMenuSubtitle).text =
                if (user.storeName.isBlank()) "Kelola menu sehatmu di sini"
                else user.storeName
            applyFilter()
        }
    }

    private fun applyFilter() {
        val filtered = allFoods.filter { food ->
            query.isBlank() ||
                food.name.contains(query, ignoreCase = true) ||
                food.description.contains(query, ignoreCase = true)
        }
        adapter.submit(filtered)

        val root = view ?: return
        val available = filtered.count { it.isAvailable }
        root.findViewById<TextView>(R.id.tvSellerMenuCount).text =
            "${filtered.size} menu · $available tersedia"
        root.findViewById<TextView>(R.id.tvSellerMenuEmpty).visibility =
            if (filtered.isEmpty()) View.VISIBLE else View.GONE
        root.findViewById<RecyclerView>(R.id.rvSellerMenus).visibility =
            if (filtered.isEmpty()) View.GONE else View.VISIBLE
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
