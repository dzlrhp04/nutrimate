package com.example.nutrimate.fragments

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.nutrimate.NutriMateApp
import com.example.nutrimate.R
import com.example.nutrimate.activities.FoodDetailActivity
import com.example.nutrimate.adapters.FoodCardAdapter
import com.example.nutrimate.data.entity.FoodEntity
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch

/**
 * Halaman List Menu: katalog rekomendasi makanan sehat bersifat read-only.
 * Pengguna dapat mencari, memfilter, dan melihat detail; tidak mengelola data menu.
 */
class ExploreFragment : Fragment(R.layout.fragment_explore) {

    private val app by lazy { requireActivity().application as NutriMateApp }

    private lateinit var adapter: FoodCardAdapter
    private lateinit var searchInput: EditText
    private lateinit var countText: TextView
    private lateinit var emptyLayout: LinearLayout
    private lateinit var recycler: RecyclerView

    private var allFoods: List<FoodEntity> = emptyList()
    private var query: String = ""
    private var filter: Filter = Filter.ALL
    private var sort: Sort = Sort.NEWEST

    private enum class Filter { ALL, PROTEIN, LOW_CAL, BALANCED }
    private enum class Sort { NEWEST, LOWEST_CAL, HIGHEST_PROTEIN }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        searchInput = view.findViewById(R.id.etExploreSearch)
        countText = view.findViewById(R.id.tvExploreCount)
        emptyLayout = view.findViewById(R.id.layoutExploreEmpty)
        recycler = view.findViewById(R.id.rvExploreFoods)

        adapter = FoodCardAdapter(onClick = { food -> openDetail(food) })
        recycler.layoutManager = LinearLayoutManager(requireContext())
        recycler.adapter = adapter

        view.findViewById<View>(R.id.chipAll).setOnClickListener { setFilter(Filter.ALL) }
        view.findViewById<View>(R.id.chipProtein).setOnClickListener { setFilter(Filter.PROTEIN) }
        view.findViewById<View>(R.id.chipLowCal).setOnClickListener { setFilter(Filter.LOW_CAL) }
        view.findViewById<View>(R.id.chipBalanced).setOnClickListener { setFilter(Filter.BALANCED) }
        view.findViewById<View>(R.id.catHealthy).setOnClickListener { setFilter(Filter.ALL) }
        view.findViewById<View>(R.id.catVeg).setOnClickListener { setFilter(Filter.LOW_CAL) }
        view.findViewById<View>(R.id.catBalanced).setOnClickListener { setFilter(Filter.BALANCED) }
        view.findViewById<View>(R.id.btnExploreFilter).setOnClickListener { showSortDialog() }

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
        loadFoods()
    }

    private fun loadFoods() {
        viewLifecycleOwner.lifecycleScope.launch {
            allFoods = app.repository.foods.getAll()
            applyFilter()
        }
    }

    private fun openDetail(food: FoodEntity) {
        startActivity(
            Intent(requireContext(), FoodDetailActivity::class.java)
                .putExtra(FoodDetailActivity.EXTRA_FOOD_ID, food.id)
        )
    }

    private fun setFilter(newFilter: Filter) {
        filter = newFilter
        applyFilter()
    }

    private fun applyFilter() {
        val filtered = allFoods.filter { food ->
            val matchesQuery = query.isBlank() ||
                food.name.contains(query, ignoreCase = true) ||
                food.description.contains(query, ignoreCase = true) ||
                food.composition.contains(query, ignoreCase = true)
            val matchesFilter = when (filter) {
                Filter.ALL -> true
                Filter.PROTEIN -> food.protein >= 20
                Filter.LOW_CAL -> food.calories in 1..350
                Filter.BALANCED -> food.calories in 300..600 && food.protein >= 15
            }
            matchesQuery && matchesFilter
        }

        val sorted = when (sort) {
            Sort.NEWEST -> filtered.sortedByDescending { it.createdAt }
            Sort.LOWEST_CAL -> filtered.sortedBy { it.calories }
            Sort.HIGHEST_PROTEIN -> filtered.sortedByDescending { it.protein }
        }

        adapter.submit(sorted)
        countText.text = "${sorted.size} menu ditemukan"
        recycler.visibility = if (sorted.isEmpty()) View.GONE else View.VISIBLE
        emptyLayout.visibility = if (sorted.isEmpty()) View.VISIBLE else View.GONE

        val root = view ?: return
        updateChip(root.findViewById(R.id.chipAll), filter == Filter.ALL)
        updateChip(root.findViewById(R.id.chipProtein), filter == Filter.PROTEIN)
        updateChip(root.findViewById(R.id.chipLowCal), filter == Filter.LOW_CAL)
        updateChip(root.findViewById(R.id.chipBalanced), filter == Filter.BALANCED)
    }

    private fun updateChip(chip: TextView?, selected: Boolean) {
        if (chip == null) return
        chip.setBackgroundResource(
            if (selected) R.drawable.bg_pill_primary else R.drawable.bg_pill_neutral
        )
        chip.setTextColor(
            ContextCompat.getColor(
                requireContext(),
                if (selected) R.color.light_on_primary else R.color.light_on_surface
            )
        )
    }

    private fun showSortDialog() {
        val options = arrayOf("Menu terbaru", "Kalori terendah", "Protein tertinggi")
        val checked = when (sort) {
            Sort.NEWEST -> 0
            Sort.LOWEST_CAL -> 1
            Sort.HIGHEST_PROTEIN -> 2
        }
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Urutkan menu")
            .setSingleChoiceItems(options, checked) { dialog, which ->
                sort = when (which) {
                    1 -> Sort.LOWEST_CAL
                    2 -> Sort.HIGHEST_PROTEIN
                    else -> Sort.NEWEST
                }
                applyFilter()
                dialog.dismiss()
            }
            .setNegativeButton("Tutup", null)
            .show()
    }
}
