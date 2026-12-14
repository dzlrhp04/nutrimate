package com.example.nutrimate.fragments

import android.content.Intent
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.nutrimate.MainActivity
import com.example.nutrimate.NutriMateApp
import com.example.nutrimate.R
import com.example.nutrimate.activities.AddConsumptionActivity
import com.example.nutrimate.adapters.ConsumptionAdapter
import com.example.nutrimate.data.SessionManager
import com.example.nutrimate.data.entity.FoodConsumptionEntity
import com.example.nutrimate.data.entity.UserEntity
import com.example.nutrimate.util.DateUtils
import com.example.nutrimate.views.CalorieRingView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch
import java.time.LocalDate

/**
 * Pelacak Kalori: ringkasan harian, tren mingguan,
 * dan daftar catatan makanan yang bisa diubah/dihapus.
 */
class CalorieFragment : Fragment(R.layout.fragment_calorie) {

    private val app by lazy { requireActivity().application as NutriMateApp }
    private val session by lazy { SessionManager(requireContext()) }

    private lateinit var adapter: ConsumptionAdapter
    private var selectedDate: String = DateUtils.todayIso()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        adapter = ConsumptionAdapter(
            onEdit = { item ->
                startActivity(
                    Intent(requireContext(), AddConsumptionActivity::class.java)
                        .putExtra(AddConsumptionActivity.EXTRA_CONSUMPTION_ID, item.id)
                )
            },
            onDelete = { item -> confirmDelete(item) }
        )
        view.findViewById<RecyclerView>(R.id.rvConsumptions).apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = this@CalorieFragment.adapter
        }

        view.findViewById<View>(R.id.btnCalorieMenu).setOnClickListener {
            (activity as? MainActivity)?.openDrawer()
        }
        view.findViewById<View>(R.id.btnAddConsumption).setOnClickListener {
            startActivity(
                Intent(requireContext(), AddConsumptionActivity::class.java)
                    .putExtra(AddConsumptionActivity.EXTRA_DATE, selectedDate)
            )
        }
        view.findViewById<View>(R.id.tvCalorieToday).setOnClickListener {
            selectedDate = DateUtils.todayIso()
            loadData()
        }
    }

    override fun onResume() {
        super.onResume()
        loadData()
    }

    private fun loadData() {
        val userId = session.getUserId()
        if (userId <= 0L) return

        viewLifecycleOwner.lifecycleScope.launch {
            val user = app.repository.users.getById(userId) ?: return@launch
            val todayItems = app.repository.consumptions.getByDate(userId, selectedDate)
            val (start, end) = DateUtils.weekRange()
            val weekItems = app.repository.consumptions.getBetween(userId, start, end)

            bindWeekChips()
            bindSummary(user, todayItems)
            bindWeeklyChart(weekItems, user.calorieTarget)

            adapter.submit(todayItems)
            view?.findViewById<TextView>(R.id.tvCalorieEmpty)?.visibility =
                if (todayItems.isEmpty()) View.VISIBLE else View.GONE
            view?.findViewById<RecyclerView>(R.id.rvConsumptions)?.visibility =
                if (todayItems.isEmpty()) View.GONE else View.VISIBLE
        }
    }

    private fun bindWeekChips() {
        val container = view?.findViewById<LinearLayout>(R.id.layoutCalorieWeek) ?: return
        container.removeAllViews()
        val week: List<LocalDate> = DateUtils.currentWeek()
        val today = DateUtils.todayIso()

        week.forEach { date ->
            val chip = layoutInflater.inflate(R.layout.item_day_chip, container, false)
            val name = chip.findViewById<TextView>(R.id.tvDayName)
            val number = chip.findViewById<TextView>(R.id.tvDayNumber)
            val iso = date.toString()
            val selected = iso == selectedDate

            name.text = DateUtils.dayNameShort(date)
            number.text = date.dayOfMonth.toString()
            chip.setBackgroundResource(
                if (selected) R.drawable.bg_day_selected else R.drawable.bg_day_normal
            )
            val textColor = ContextCompat.getColor(
                requireContext(),
                when {
                    selected -> R.color.light_on_primary
                    iso == today -> R.color.light_primary
                    else -> R.color.light_on_surface_variant
                }
            )
            name.setTextColor(textColor)
            number.setTextColor(textColor)

            chip.setOnClickListener {
                selectedDate = iso
                loadData()
            }
            container.addView(chip)
        }
    }

    private fun bindSummary(user: UserEntity, items: List<FoodConsumptionEntity>) {
        val root = view ?: return
        val target = user.calorieTarget.coerceAtLeast(1)
        val consumed = items.sumOf { it.calories }
        val remaining = (target - consumed).coerceAtLeast(0)
        val percent = (consumed * 100 / target).coerceIn(0, 100)

        root.findViewById<TextView>(R.id.tvCalorieDate).text =
            DateUtils.formatDateLong(selectedDate)
        root.findViewById<CalorieRingView>(R.id.calorieRing).setProgress(consumed, target)
        root.findViewById<TextView>(R.id.tvCalorieConsumed).text = DateUtils.thousand(consumed)
        root.findViewById<TextView>(R.id.tvCalorieTarget).text =
            "/ ${DateUtils.thousand(target)} kkal"

        root.findViewById<TextView>(R.id.tvCalorieRemaining).text = when {
            consumed == 0 -> "Belum ada kalori tercatat hari ini"
            remaining > 0 -> "Sisa ${DateUtils.thousand(remaining)} kkal untuk hari ini"
            else -> "Target kalori hari ini sudah terpenuhi 🎉"
        }
        root.findViewById<TextView>(R.id.tvCalorieStatus).text = when {
            consumed == 0 -> "Belum Catat"
            consumed < target * 0.7 -> "Ayo Penuhi"
            consumed <= target * 1.1 -> "Sesuai Target"
            else -> "Melebihi Target"
        }
        root.findViewById<TextView>(R.id.tvCalorieProtein).text =
            "${items.sumOf { it.protein }} g"
        root.findViewById<TextView>(R.id.tvCalorieCarbs).text =
            "${items.sumOf { it.carbs }} g"
        root.findViewById<TextView>(R.id.tvCalorieFat).text =
            "${items.sumOf { it.fat }} g"

        root.findViewById<View>(R.id.tvCalorieToday).visibility =
            if (selectedDate == DateUtils.todayIso()) View.GONE else View.VISIBLE
    }

    private fun bindWeeklyChart(items: List<FoodConsumptionEntity>, target: Int) {
        val container = view?.findViewById<LinearLayout>(R.id.layoutWeeklyChart) ?: return
        container.removeAllViews()

        val week = DateUtils.currentWeek()
        val byDate = items.groupBy { it.date }
        val totals = week.map { date ->
            date to (byDate[date.toString()]?.sumOf { it.calories } ?: 0)
        }
        val maxValue = maxOf(target, totals.maxOfOrNull { it.second } ?: 0, 1)
        val maxBarPx = (78 * resources.displayMetrics.density).toInt()
        val today = DateUtils.todayIso()

        totals.forEach { (date, total) ->
            val column = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    0,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    1f
                )
            }

            val valueLabel = TextView(requireContext()).apply {
                text = if (total > 0) DateUtils.thousand(total) else "-"
                textSize = 8f
                gravity = Gravity.CENTER
                setTextColor(ContextCompat.getColor(requireContext(), R.color.light_on_surface_variant))
            }
            column.addView(valueLabel)

            val barHeight = ((total.toFloat() / maxValue) * maxBarPx).toInt().coerceAtLeast(5)
            val bar = View(requireContext()).apply {
                background = GradientDrawable().apply {
                    cornerRadius = 8 * resources.displayMetrics.density
                    setColor(
                        ContextCompat.getColor(
                            requireContext(),
                            if (date.toString() == today) R.color.light_primary
                            else R.color.light_primary_container
                        )
                    )
                }
            }
            val barParams = LinearLayout.LayoutParams(
                (16 * resources.displayMetrics.density).toInt(),
                barHeight
            ).apply { topMargin = (3 * resources.displayMetrics.density).toInt() }
            column.addView(bar, barParams)

            val dayLabel = TextView(requireContext()).apply {
                text = DateUtils.dayNameShort(date)
                textSize = 10f
                gravity = Gravity.CENTER
                setTextColor(ContextCompat.getColor(requireContext(), R.color.light_on_surface_variant))
            }
            column.addView(dayLabel)

            container.addView(column)
        }

        val average = totals.sumOf { it.second } / 7
        view?.findViewById<TextView>(R.id.tvWeeklyAverage)?.text =
            "Rata-rata ${DateUtils.thousand(average)} kkal"
    }

    private fun confirmDelete(item: FoodConsumptionEntity) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Hapus catatan?")
            .setMessage("\"${item.foodName}\" akan dihapus dari catatan ${item.date}.")
            .setNegativeButton("Batal", null)
            .setPositiveButton("Hapus") { _, _ ->
                viewLifecycleOwner.lifecycleScope.launch {
                    app.repository.consumptions.deleteById(item.id)
                    loadData()
                }
            }
            .show()
    }
}
