package com.techdose.nowbar

import android.content.Context
import android.view.View

/** The app's own language choice (Arabic by default), independent of the phone's. */
object Lang {
    private fun prefs(c: Context) = c.getSharedPreferences("settings", Context.MODE_PRIVATE)

    fun arabic(c: Context) = prefs(c).getString("lang", "ar") == "ar"

    fun toggle(c: Context) = prefs(c).edit().putString("lang", if (arabic(c)) "en" else "ar").apply()

    fun tr(c: Context, ar: String, en: String) = if (arabic(c)) ar else en

    fun direction(c: Context) = if (arabic(c)) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
}
