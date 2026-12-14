package com.example.nutrimate.fragments

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.nutrimate.MainActivity
import com.example.nutrimate.NutriMateApp
import com.example.nutrimate.R
import com.example.nutrimate.activities.FoodDetailActivity
import com.example.nutrimate.adapters.FoodCardAdapter
import com.example.nutrimate.data.SessionManager
import com.example.nutrimate.data.entity.UserEntity
import com.example.nutrimate.data.entity.WaterConsumptionEntity
import com.example.nutrimate.util.DateUtils
import com.example.nutrimate.util.ImageUtils
import com.example.nutrimate.views.CalorieRingView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch

/**
 * Beranda mahasiswa: sapaan, ringkasan kalori & air hari ini,
 * aksi cepat, dan rekomendasi menu sehat.
 */
class HomeFragment : Fragment(R.layout.fragment_home) {

    private val app by lazy { requireActivity().application as NutriMateApp }
    private val session by lazy { SessionManager(requireContext()) }

    private lateinit var adapter: FoodCardAdapter
    private var currentUser: UserEntity? = null

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        adapter = FoodCardAdapter { food ->
            startActivity(
                Intent(requireContext(), FoodDetailActivity::class.java)
                    .putExtra(FoodDetailActivity.EXTRA_FOOD_ID, food.id)
            )
        }
        view.findViewById<RecyclerView>(R.id.rvHomeRecommendations).apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = this@HomeFragment.adapter
        }

        view.findViewById<View>(R.id.btnHomeNotifications).setOnClickListener {
            (activity as? MainActivity)?.openNotifications()
        }
        view.findViewById<View>(R.id.btnHomeGoCalorie).setOnClickListener {
            (activity as? MainActivity)?.selectTab(R.id.nav_calorie)
        }
        view.findViewById<View>(R.id.tvHomeSeeCalorie).setOnClickListener {
            (activity as? MainActivity)?.selectTab(R.id.nav_calorie)
        }
        view.findViewById<View>(R.id.tvHomeSeeAllFoods).setOnClickListener {
            (activity as? MainActivity)?.selectTab(R.id.nav_explore)
        }
        view.findViewById<View>(R.id.cardQuickExplore).setOnClickListener {
            (activity as? MainActivity)?.selectTab(R.id.nav_explore)
        }
        view.findViewById<View>(R.id.cardQuickSchedule).setOnClickListener {
            (activity as? MainActivity)?.openMealSchedule()
        }
        view.findViewById<View>(R.id.cardQuickWater).setOnClickListener {
            (activity as? MainActivity)?.selectTab(R.id.nav_water)
        }
        view.findViewById<View>(R.id.btnHomeQuickWater).setOnClickListener {
            confirmQuickWater(250)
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
            currentUser = user
            bindUser(user)

            val today = DateUtils.todayIso()
            val consumptions = app.repository.consumptions.getByDate(userId, today)
            val waters = app.repository.waters.getByDate(userId, today)
            val recommendations = app.repository.foods.getRecommendations(6)

            bindCalories(
                consumed = consumptions.sumOf { it.calories },
                target = user.calorieTarget
            )
            bindWater(
                consumed = waters.sumOf { it.amountMl },
                target = user.waterTarget
            )
            adapter.submit(recommendations)
        }
    }

    private fun bindUser(user: UserEntity) {
        val root = view ?: return
        root.findViewById<TextView>(R.id.tvHomeGreeting).text = DateUtils.greeting()
        root.findViewById<TextView>(R.id.tvHomeName).text = user.fullName
        ImageUtils.bindAvatar(
            root.findViewById<ImageView>(R.id.ivHomeAvatar),
            root.findViewById<TextView>(R.id.tvHomeAvatarInitial),
            user
        )
    }

    private fun bindCalories(consumed: Int, target: Int) {
        val root = view ?: return
        val safeTarget = target.coerceAtLeast(1)
        val remaining = (safeTarget - consumed).coerceAtLeast(0)
        val percent = (consumed * 100 / safeTarget).coerceIn(0, 100)

        root.findViewById<CalorieRingView>(R.id.homeCalorieRing)
            .setProgress(consumed, safeTarget)
        root.findViewById<TextView>(R.id.tvHomeCalorieConsumed).text = DateUtils.thousand(consumed)
        root.findViewById<TextView>(R.id.tvHomeCalorieTarget).text = "/ ${DateUtils.thousand(safeTarget)}"
        root.findViewById<TextView>(R.id.tvHomeCaloriePercent).text = "$percent% tercapai (kkal)"
        root.findViewById<TextView>(R.id.tvHomeMotivation).text = if (remaining > 0) {
            "Sisa ${DateUtils.thousand(remaining)} kkal lagi untuk menjaga energi kuliahmu!"
        } else {
            "Target kalori hari ini tercapai. Jaga hidrasi dan istirahat ya!"
        }
    }

    private fun bindWater(consumed: Int, target: Int) {
        val root = view ?: return
        val safeTarget = target.coerceAtLeast(1)
        val remaining = (safeTarget - consumed).coerceAtLeast(0)
        val percent = (consumed * 100 / safeTarget).coerceIn(0, 100)

        root.findViewById<TextView>(R.id.tvHomeWaterValue).text = DateUtils.thousand(consumed)
        root.findViewById<TextView>(R.id.tvHomeWaterTarget).text =
            "/ ${DateUtils.thousand(safeTarget)} ml"
        root.findViewById<TextView>(R.id.tvHomeWaterRemaining).text =
            "Sisa ${DateUtils.thousand(remaining)} ml"
        root.findViewById<android.widget.ProgressBar>(R.id.homeWaterProgress).progress = percent
    }

    private fun confirmQuickWater(amount: Int) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Catat $amount ml air?")
            .setMessage("Total air minum hari ini baru bertambah setelah kamu konfirmasi.")
            .setNegativeButton("Batal", null)
            .setPositiveButton("Ya, Catat") { _, _ -> saveQuickWater(amount) }
            .show()
    }

    private fun saveQuickWater(amount: Int) {
        val userId = session.getUserId()
        if (userId <= 0L) return

        viewLifecycleOwner.lifecycleScope.launch {
            app.repository.waters.insert(
                WaterConsumptionEntity(
                    userId = userId,
                    amountMl = amount,
                    date = DateUtils.todayIso(),
                    time = DateUtils.nowTime()
                )
            )
            loadData()
            android.widget.Toast.makeText(
                requireContext(),
                "+$amount ml berhasil dicatat",
                android.widget.Toast.LENGTH_SHORT
            ).show()
        }
    }
}
