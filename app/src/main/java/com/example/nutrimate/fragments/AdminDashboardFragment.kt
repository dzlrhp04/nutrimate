package com.example.nutrimate.fragments

import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.nutrimate.NutriMateApp
import com.example.nutrimate.R
import com.example.nutrimate.activities.AdminMainActivity
import com.example.nutrimate.adapters.AdminFoodAdapter
import com.example.nutrimate.data.entity.FoodEntity
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch

class AdminDashboardFragment : Fragment(R.layout.fragment_admin_dashboard) {

    private val app by lazy { requireActivity().application as NutriMateApp }
    private lateinit var adapter: AdminFoodAdapter
    private lateinit var tvTotalMenu: TextView
    private lateinit var tvTotalCategory: TextView
    private lateinit var tvFoodCount: TextView
    private lateinit var emptyLayout: LinearLayout
    private lateinit var recycler: RecyclerView

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        tvTotalMenu = view.findViewById(R.id.tvAdminTotalMenu)
        tvTotalCategory = view.findViewById(R.id.tvAdminTotalCategory)
        tvFoodCount = view.findViewById(R.id.tvAdminFoodCount)
        emptyLayout = view.findViewById(R.id.layoutAdminEmpty)
        recycler = view.findViewById(R.id.rvAdminFoods)

        adapter = AdminFoodAdapter(
            onClick = { food -> (activity as? AdminMainActivity)?.openFoodDetail(food.id) },
            onEdit = { food -> (activity as? AdminMainActivity)?.openEditFood(food.id) },
            onDelete = { food -> confirmDelete(food) }
        )
        recycler.layoutManager = LinearLayoutManager(requireContext())
        recycler.adapter = adapter
        view.findViewById<View>(R.id.btnAdminAddMenu).setOnClickListener {
            (activity as? AdminMainActivity)?.openAddFood()
        }
    }

    override fun onResume() { super.onResume(); loadFoods() }

    private fun loadFoods() {
        viewLifecycleOwner.lifecycleScope.launch {
            val foods = app.repository.foods.getAll()
            adapter.submit(foods)
            val categories = foods.map { it.category.ifBlank { it.recommendationLabel.ifBlank { "Lainnya" } } }
                .map { it.trim() }.filter { it.isNotBlank() }.distinctBy { it.lowercase() }
            tvTotalMenu.text = foods.size.toString()
            tvTotalCategory.text = categories.size.toString()
            tvFoodCount.text = "${foods.size} menu tersimpan"
            recycler.visibility = if (foods.isEmpty()) View.GONE else View.VISIBLE
            emptyLayout.visibility = if (foods.isEmpty()) View.VISIBLE else View.GONE
        }
    }

    private fun confirmDelete(food: FoodEntity) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Hapus Menu?")
            .setMessage("Yakin ingin menghapus \"${food.name}\"? Menu ini akan hilang dari daftar rekomendasi mahasiswa.")
            .setNegativeButton("Batal", null)
            .setPositiveButton("Hapus") { _, _ -> deleteFood(food) }
            .show()
    }

    private fun deleteFood(food: FoodEntity) {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                app.repository.foods.deleteById(food.id)
                Toast.makeText(requireContext(), "Menu berhasil dihapus", Toast.LENGTH_SHORT).show()
                loadFoods()
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Gagal menghapus: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }
}
