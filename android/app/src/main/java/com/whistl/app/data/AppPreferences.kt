package com.whistl.app.data

import android.content.Context
import android.content.SharedPreferences

/**
 * Persists lightweight user preferences in SharedPreferences.
 */
class AppPreferences(context: Context) {
    private val prefs: SharedPreferences = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var hideInternetNotice: Boolean
        get() = prefs.getBoolean(KEY_HIDE_INTERNET_NOTICE, false)
        set(value) {
            prefs.edit().putBoolean(KEY_HIDE_INTERNET_NOTICE, value).apply()
        }

    companion object {
        private const val PREFS_NAME = "whistl_prefs"
        private const val KEY_HIDE_INTERNET_NOTICE = "hide_internet_notice"
    }
}

