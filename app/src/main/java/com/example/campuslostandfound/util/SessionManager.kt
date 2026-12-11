package com.example.campuslostandfound.util

import android.content.Context

object SessionManager {
    private const val PREF_NAME = "tarufind_session_pref"
    private const val KEY_LOGGED_IN_ID = "logged_in_student_id"

    fun isLoggedIn(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_LOGGED_IN_ID, null) != null
    }

    fun getLoggedInId(context: Context): String? {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_LOGGED_IN_ID, null)
    }

    fun setLoggedInId(context: Context, studentId: String) {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_LOGGED_IN_ID, studentId).apply()
    }

    fun clearSession(context: Context) {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        prefs.edit().remove(KEY_LOGGED_IN_ID).apply()
    }
}
