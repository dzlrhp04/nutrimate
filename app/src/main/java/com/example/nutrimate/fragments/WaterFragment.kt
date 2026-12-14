package com.example.nutrimate.fragments

import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.nutrimate.MainActivity
import com.example.nutrimate.NutriMateApp
import com.example.nutrimate.R
import com.example.nutrimate.adapters.WaterAdapter
import com.example.nutrimate.data.SessionManager
import com.example.nutrimate.data.entity.WaterConsumptionEntity
import com.example.nutrimate.util.DateUtils
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch

/**
 * Pelacak Air Minum: total harian, tambah cepat, dan riwayat minum.
 * Semua penambahan harus dikonfirmasi lewat dialog terlebih dahulu.
 */
class WaterFragment : Fragment(R.layout.fragment_water) {

    private val app by lazy { requireActivity().application as NutriMateApp }
    private val session by lazy { SessionManager(requireContext()) }

    private lateinit var adapter: WaterAdapter

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        adapter = WaterAdapter(
            onEdit = { item -> showWaterDialog(item.amountMl, item) },
            onDelete = { item -> confirmDelete(item) }
        )
        view.findViewById<RecyclerView>(R.id.rvWaterHistory).apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = this@WaterFragment.adapter
        }

        view.findViewById<View>(R.id.btnWaterMenu).setOnClickListener {
            (activity as? MainActivity)?.openDrawer()
        }
        view.findViewById<View>(R.id.btnWater250).setOnClickListener {
            showWaterDialog(250, null)
        }
        view.findViewById<View>(R.id.btnWater500).setOnClickListener {
            showWaterDialog(500, null)
        }
        view.findViewById<View>(R.id.btnWater750).setOnClickListener {
            showWaterDialog(750, null)
        }
        view.findViewById<View>(R.id.btnWater1000).setOnClickListener {
            showWaterDialog(1000, null)
        }
        view.findViewById<View>(R.id.btnWaterCustom).setOnClickListener {
            showWaterDialog(250, null)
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
            val today = DateUtils.todayIso()
            val waters = app.repository.waters.getByDate(userId, today)
            val (start, end) = DateUtils.weekRange()
            val weekWaters = app.repository.waters.getBetween(userId, start, end)

            val consumed = waters.sumOf { it.amountMl }
            val target = user.waterTarget.coerceAtLeast(1)
            val remaining = (target - consumed).coerceAtLeast(0)
            val percent = (consumed * 100 / target).coerceIn(0, 100)

            val root = view ?: return@launch
            root.findViewById<TextView>(R.id.tvWaterDate).text = DateUtils.formatDateLong(today)
            root.findViewById<TextView>(R.id.tvWaterTotal).text =
                "${DateUtils.thousand(consumed)} ml"
            root.findViewById<TextView>(R.id.tvWaterTarget).text =
                "dari target ${DateUtils.thousand(target)} ml"
            root.findViewById<TextView>(R.id.tvWaterPercent).text = "$percent%"
            root.findViewById<TextView>(R.id.tvWaterRemaining).text = if (remaining > 0) {
                "Sisa ${DateUtils.thousand(remaining)} ml lagi, semangat hidrasi! 💦"
            } else {
                "Target air hari ini tercapai. Hebat! 🎉"
            }
            root.findViewById<ProgressBar>(R.id.waterProgress).progress = percent
            root.findViewById<TextView>(R.id.tvWaterCount).text =
                "${waters.size} catatan"
            root.findViewById<TextView>(R.id.tvWaterAverage).text =
                "${DateUtils.thousand(weekWaters.sumOf { it.amountMl } / 7)} ml per hari"

            adapter.submit(waters)
            root.findViewById<TextView>(R.id.tvWaterEmpty).visibility =
                if (waters.isEmpty()) View.VISIBLE else View.GONE
            root.findViewById<RecyclerView>(R.id.rvWaterHistory).visibility =
                if (waters.isEmpty()) View.GONE else View.VISIBLE
        }
    }

    private fun showWaterDialog(initialAmount: Int, existing: WaterConsumptionEntity?) {
        val dialogView = layoutInflater.inflate(R.layout.dialog_water_input, null)
        val input = dialogView.findViewById<EditText>(R.id.etWaterAmount)
        input.setText(initialAmount.toString())
        input.setSelection(input.text.length)
        input.hint = "250"

        dialogView.findViewById<View>(R.id.btnPreset250).setOnClickListener {
            input.setText("250")
            input.setSelection(input.text.length)
        }
        dialogView.findViewById<View>(R.id.btnPreset500).setOnClickListener {
            input.setText("500")
            input.setSelection(input.text.length)
        }
        dialogView.findViewById<View>(R.id.btnPreset1000).setOnClickListener {
            input.setText("1000")
            input.setSelection(input.text.length)
        }

        val dialog = MaterialAlertDialogBuilder(requireContext())
            .setTitle(if (existing == null) "Catat Air Minum" else "Ubah Catatan Air")
            .setView(dialogView)
            .setNegativeButton("Batal", null)
            .setPositiveButton("Simpan", null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val amount = input.text.toString().toIntOrNull()
                if (amount == null || amount <= 0 || amount > 5000) {
                    input.error = "Masukkan jumlah 1 - 5000 ml"
                    return@setOnClickListener
                }
                saveWater(amount, existing)
                dialog.dismiss()
            }
        }
        dialog.show()
    }

    private fun saveWater(amount: Int, existing: WaterConsumptionEntity?) {
        val userId = session.getUserId()
        if (userId <= 0L) return

        viewLifecycleOwner.lifecycleScope.launch {
            if (existing == null) {
                app.repository.waters.insert(
                    WaterConsumptionEntity(
                        userId = userId,
                        amountMl = amount,
                        date = DateUtils.todayIso(),
                        time = DateUtils.nowTime()
                    )
                )
            } else {
                app.repository.waters.update(existing.copy(amountMl = amount))
            }
            loadData()
            Toast.makeText(
                requireContext(),
                "Catatan air tersimpan: $amount ml 💧",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun confirmDelete(item: WaterConsumptionEntity) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Hapus catatan air?")
            .setMessage("Catatan ${item.amountMl} ml pukul ${item.time} akan dihapus.")
            .setNegativeButton("Batal", null)
            .setPositiveButton("Hapus") { _, _ ->
                viewLifecycleOwner.lifecycleScope.launch {
                    app.repository.waters.deleteById(item.id)
                    loadData()
                }
            }
            .show()
    }
}
