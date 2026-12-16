package com.example.nutrimate.data

import android.content.Context
import com.example.nutrimate.data.entity.UserEntity

/**
 * Menyimpan sesi login lokal di SharedPreferences.
 * Logout menghapus sesi lokal dan keluar dari Firebase Authentication,
 * sementara data akun di Cloud Firestore tetap tersimpan.
 */
class SessionManager(context: Context) {

    private val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    fun saveSession(userId: Long, role: String) {
        prefs.edit()
            .putLong(KEY_USER_ID, userId)
            .putString(KEY_ROLE, role)
            .apply()
    }

    fun getUserId(): Long = prefs.getLong(KEY_USER_ID, 0L)

    fun getRole(): String = prefs.getString(KEY_ROLE, "") ?: ""

    fun isLoggedIn(): Boolean = getUserId() > 0L

    fun isStudent(): Boolean = getRole() == UserEntity.ROLE_STUDENT

    fun isSeller(): Boolean = getRole() == UserEntity.ROLE_SELLER

    fun clearSession() {
        prefs.edit().clear().apply()
    }

    private companion object {
        const val PREF_NAME = "nutrimate_session"
        const val KEY_USER_ID = "user_id"
        const val KEY_ROLE = "role"
    }
}
