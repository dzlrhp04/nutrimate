package com.example.nutrimate.util

import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.appbar.MaterialToolbar

/**
 * Pembantu untuk Top App Bar NutriMate yang konsisten di seluruh halaman.
 * Halaman utama memakai ikon menu (drawer), halaman lain memakai tombol kembali.
 */
object TopAppBar {

    fun back(
        activity: AppCompatActivity,
        toolbarId: Int,
        title: String,
        onBack: (() -> Unit)? = null
    ): MaterialToolbar {
        return activity.findViewById<MaterialToolbar>(toolbarId).apply {
            this.title = title
            setNavigationIcon(com.example.nutrimate.R.drawable.ic_arrow_back)
            setNavigationOnClickListener {
                if (onBack != null) onBack() else activity.finish()
            }
        }
    }

    fun menu(
        activity: AppCompatActivity,
        toolbarId: Int,
        title: String,
        openDrawer: () -> Unit
    ): MaterialToolbar {
        return activity.findViewById<MaterialToolbar>(toolbarId).apply {
            this.title = title
            setNavigationIcon(com.example.nutrimate.R.drawable.ic_menu)
            setNavigationOnClickListener { openDrawer() }
        }
    }
}
