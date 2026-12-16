package com.mani.maniwidget

import android.content.Context

object Prefs {
    private fun sp(c: Context) =
        c.getSharedPreferences("mani_widget", Context.MODE_PRIVATE)

    fun getMinAmount(c: Context): Int = sp(c).getInt("min_amount", 100)
    fun setMinAmount(c: Context, v: Int) = sp(c).edit().putInt("min_amount", v).apply()

    fun isOn(c: Context): Boolean = sp(c).getBoolean("on", false)
    fun setOn(c: Context, v: Boolean) = sp(c).edit().putBoolean("on", v).apply()

    // Package names of the apps to watch, kept as a set.
    fun getApps(c: Context): Set<String> =
        sp(c).getStringSet("apps", setOf("com.rapido.passenger")) ?: emptySet()
    fun setApps(c: Context, v: Set<String>) =
        sp(c).edit().putStringSet("apps", v).apply()

    // Words on the button to tap, comma separated.
    fun getButtonWords(c: Context): List<String> =
        (sp(c).getString("words", "Accept,Accept Ride,Confirm") ?: "")
            .split(",").map { it.trim() }.filter { it.isNotEmpty() }
    fun setButtonWords(c: Context, v: String) =
        sp(c).edit().putString("words", v).apply()
}
