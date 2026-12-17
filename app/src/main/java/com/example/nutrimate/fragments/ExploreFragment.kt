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
import androidx.core.content.res.ResourcesCompat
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
 * Pengguna dapat mencari, memfilter, mengurutkan, dan melihat detail;
 * tidak mengelola data menu.
 */
class ExploreFragment : Fragment(R.layout.fragment_explore) {

    private val app by lazy { requireActivity().application as NutriMateApp }

    private lateinit var adapter: FoodCardAdapter
    private lateinit var searchInput: EditText
    private lateinit var countText: TextView
    private lateinit var emptyLayout: LinearLayout
    private lateinit var recycler: RecyclerView
    private lateinit var filterRow: LinearLayout

    private var allFoods: List<FoodEntity> = emptyList()
    private var query: String = ""
    private var filter: Filter = Filter.ALL
    private var sort: Sort = Sort.NEWEST

    private val dynamicChips = mutableListOf<TextView>()
    private var categoryOptions: List<String> = emptyList()

    private enum class FilterType { ALL, PROTEIN, LOW_CAL, BALANCED, CATEGORY }

    private data class Filter(val type: FilterType, val value: String = "") {
        companion object {
            val ALL = Filter(FilterType.ALL)
            val PROTEIN = Filter(FilterType.PROTEIN)
            val LOW_CAL = Filter(FilterType.LOW_CAL)
            val BALANCED = Filter(FilterType.BALANCED)
            val FRUIT_VEG = Filter(FilterType.CATEGORY, "Buah & Sayur")
        }
    }

    private enum class Sort { NEWEST, LOWEST_CAL, HIGHEST_PROTEIN }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        searchInput = view.findViewById(R.id.etExploreSearch)
        countText = view.findViewById(R.id.tvExploreCount)
        emptyLayout = view.findViewById(R.id.layoutExploreEmpty)
        recycler = view.findViewById(R.id.rvExploreFoods)
        filterRow = view.findViewById(R.id.llExploreFilters)

        adapter = FoodCardAdapter(onClick = { food -> openDetail(food) })
        recycler.layoutManager = LinearLayoutManager(requireContext())
        recycler.adapter = adapter

        view.findViewById<View>(R.id.chipAll).setOnClickListener { setFilter(Filter.ALL) }
        view.findViewById<View>(R.id.chipProtein).setOnClickListener { setFilter(Filter.PROTEIN) }
        view.findViewById<View>(R.id.chipLowCal).setOnClickListener { setFilter(Filter.LOW_CAL) }
        view.findViewById<View>(R.id.chipBalanced).setOnClickListener { setFilter(Filter.BALANCED) }
        view.findViewById<View>(R.id.chipFruitVeg).setOnClickListener { setFilter(Filter.FRUIT_VEG) }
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
            buildDynamicCategoryChips()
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
            val matchesFilter = when (filter.type) {
                FilterType.ALL -> true
                FilterType.PROTEIN -> food.protein >= 20 || hasCategoryLabel(food, "protein")
                FilterType.LOW_CAL -> food.calories in 1..350 || hasCategoryLabel(food, "rendah kalori")
                FilterType.BALANCED ->
                    hasCategoryLabel(food, "menu seimbang") ||
                        (food.calories in 300..600 && food.protein >= 15)
                FilterType.CATEGORY -> matchesCategory(food, filter.value)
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
        updateChip(root.findViewById(R.id.chipAll), filter.type == FilterType.ALL)
        updateChip(root.findViewById(R.id.chipProtein), filter.type == FilterType.PROTEIN)
        updateChip(root.findViewById(R.id.chipLowCal), filter.type == FilterType.LOW_CAL)
        updateChip(root.findViewById(R.id.chipBalanced), filter.type == FilterType.BALANCED)
        updateChip(
            root.findViewById(R.id.chipFruitVeg),
            filter.type == FilterType.CATEGORY && filter.value.equals("Buah & Sayur", ignoreCase = true)
        )
        dynamicChips.forEach { chip ->
            updateChip(
                chip,
                filter.type == FilterType.CATEGORY &&
                    chip.text.toString().equals(filter.value, ignoreCase = true)
            )
        }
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

    private fun hasCategoryLabel(food: FoodEntity, keyword: String): Boolean {
        return food.category.contains(keyword, ignoreCase = true) ||
            food.recommendationLabel.contains(keyword, ignoreCase = true)
    }

    /** Filter kategori: memakai category/recommendationLabel, dengan fallback kata kunci untuk data lama. */
    private fun matchesCategory(food: FoodEntity, category: String): Boolean {
        val wanted = category.trim().lowercase()
        if (wanted.isBlank()) return true

        val labels = "${food.category} ${food.recommendationLabel}".lowercase()
        if (labels.contains(wanted)) return true

        val content = "${food.name} ${food.description} ${food.composition}".lowercase()
        return when {
            wanted.contains("buah") || wanted.contains("sayur") ->
                content.contains("buah") || content.contains("sayur") ||
                    content.contains("kangkung") || content.contains("pecel") ||
                    content.contains("gado") || content.contains("smoothie")
            else -> false
        }
    }

    /** Kategori selain filter tetap dibuatkan chip agar filter tidak hanya mengubah warna tombol. */
    private fun buildDynamicCategoryChips() {
        dynamicChips.forEach { filterRow.removeView(it) }
        dynamicChips.clear()

        val reserved = setOf(
            "semua", "tinggi protein", "rendah kalori", "menu seimbang",
            "buah & sayur", "buah dan sayur"
        )
        categoryOptions = allFoods
            .asSequence()
            .flatMap { sequenceOf(it.category, it.recommendationLabel) }
            .map { it.trim() }
            .filter { it.isNotEmpty() && it.lowercase() !in reserved }
            .distinctBy { it.lowercase() }
            .sortedBy { it.lowercase() }
            .toList()

        val density = resources.displayMetrics.density
        val typeface = ResourcesCompat.getFont(requireContext(), R.font.plus_jakarta_sans_semibold)

        categoryOptions.forEach { category ->
            val chip = TextView(requireContext()).apply {
                id = View.generateViewId()
                text = category
                this.typeface = typeface
                textSize = 12f
                setTextColor(ContextCompat.getColor(context, R.color.light_on_surface))
                background = ContextCompat.getDrawable(context, R.drawable.bg_pill_neutral)
                setPadding((16 * density).toInt(), (8 * density).toInt(), (16 * density).toInt(), (8 * density).toInt())
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { marginStart = (8 * density).toInt() }
                setOnClickListener { setFilter(Filter(FilterType.CATEGORY, category)) }
            }
            filterRow.addView(chip)
            dynamicChips.add(chip)
        }
    }

    private fun showSortDialog() {
        val options = arrayOf("Menu terbaru", "Kalori terendah", "Protein tertinggi")
        val checked = when (sort) {
            Sort.NEWEST -> 0
            Sort.LOWEST_CAL -> 1
            Sort.HIGHEST_PROTEIN -> 2
        }
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Filter & Urutkan Menu")
            .setSingleChoiceItems(options, checked) { dialog, which ->
                sort = when (which) {
                    1 -> Sort.LOWEST_CAL
                    2 -> Sort.HIGHEST_PROTEIN
                    else -> Sort.NEWEST
                }
                applyFilter()
                dialog.dismiss()
            }
            .setNeutralButton("Filter kategori") { _, _ -> showCategoryDialog() }
            .setNegativeButton("Tutup", null)
            .show()
    }

    private fun showCategoryDialog() {
        val fixed = listOf("Semua", "Tinggi Protein", "Rendah Kalori", "Menu Seimbang", "Buah & Sayur")
        val options = (fixed + categoryOptions).toTypedArray()

        val current = when {
            filter.type == FilterType.ALL -> 0
            filter.type == FilterType.PROTEIN -> 1
            filter.type == FilterType.LOW_CAL -> 2
            filter.type == FilterType.BALANCED -> 3
            filter.type == FilterType.CATEGORY && filter.value.equals("Buah & Sayur", true) -> 4
            filter.type == FilterType.CATEGORY -> fixed.size + categoryOptions.indexOfFirst {
                it.equals(filter.value, ignoreCase = true)
            }.coerceAtLeast(0)
            else -> 0
        }

        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Pilih Kategori Menu")
            .setSingleChoiceItems(options, current) { dialog, which ->
                setFilter(
                    when (which) {
                        0 -> Filter.ALL
                        1 -> Filter.PROTEIN
                        2 -> Filter.LOW_CAL
                        3 -> Filter.BALANCED
                        4 -> Filter.FRUIT_VEG
                        else -> Filter(FilterType.CATEGORY, categoryOptions.getOrNull(which - fixed.size).orEmpty())
                    }
                )
                dialog.dismiss()
            }
            .setNegativeButton("Tutup", null)
            .show()
    }
}
