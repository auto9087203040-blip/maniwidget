package com.mani.maniwidget

import android.content.Context
import android.content.SharedPreferences

class Prefs(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    // --- புதிய Driver Hero Pro அம்சங்கள் ---
    var isAutoAcceptOn: Boolean
        get() = prefs.getBoolean("auto_accept", false)
        set(value) = prefs.edit().putBoolean("auto_accept", value).apply()

    var isNightModeOn: Boolean
        get() = prefs.getBoolean("night_mode", false)
        set(value) = prefs.edit().putBoolean("night_mode", value).apply()

    var minFare: Int
        get() = prefs.getInt("min_amount", 150)
        set(value) = prefs.edit().putInt("min_amount", value).apply()

    var maxFare: Int
        get() = prefs.getInt("max_fare", 1000)
        set(value) = prefs.edit().putInt("max_fare", value).apply()

    var isDistanceFilterOn: Boolean
        get() = prefs.getBoolean("distance_filter", false)
        set(value) = prefs.edit().putBoolean("distance_filter", value).apply()

    var maxPickupKm: Float
        get() = prefs.getFloat("max_pickup_km", 1.0f)
        set(value) = prefs.edit().putFloat("max_pickup_km", value).apply()

        var maxPickupKm: Float
        get() = prefs.getFloat("max_pickup_km", 1.0f)
        set(value) = prefs.edit().putFloat("max_pickup_km", value).apply()

    var maxDropKm: Float
        get() = prefs.getFloat("max_drop_km", 50.0f)
        set(value) = prefs.edit().putFloat("max_drop_km", value).apply()
        

    // Driver Safety (Natural Touch Delay)
    var minAcceptDelayMs: Long
        get() = prefs.getLong("min_delay_ms", 250L)
        set(value) = prefs.edit().putLong("min_delay_ms", value).apply()

    var maxAcceptDelayMs: Long
        get() = prefs.getLong("max_delay_ms", 600L)
        set(value) = prefs.edit().putLong("max_delay_ms", value).apply()

    // Disable System Animations
    var disableAnimations: Boolean
        get() = prefs.getBoolean("disable_animations", true)
        set(value) = prefs.edit().putBoolean("disable_animations", value).apply()

    // --- பழைய கோப்புகளுக்காக (ClickService, FloatService, MainActivity) ---
    companion object {
        private const val PREFS_NAME = "mani_widget_prefs"

        private fun sp(context: Context): SharedPreferences =
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        fun isOn(context: Context): Boolean =
            sp(context).getBoolean("auto_accept", false)

        fun setOn(context: Context, on: Boolean) {
            sp(context).edit().putBoolean("auto_accept", on).apply()
        }

        fun getMinAmount(context: Context): Int =
            sp(context).getInt("min_amount", 150)

        fun setMinAmount(context: Context, amount: Int) {
            sp(context).edit().putInt("min_amount", amount).apply()
        }

        fun getApps(context: Context): Set<String> =
            sp(context).getStringSet(
                "apps",
                setOf(
                    "com.olacabs.oladriver",
                    "com.ubercab.driver",
                    "com.rapido.rider",
                    "com.redtaxi.driver",
                    "com.theporter.android.driverapp"
                )
            ) ?: emptySet()

        fun setApps(context: Context, apps: Set<String>) {
            sp(context).edit().putStringSet("apps", apps).apply()
        }

        fun getButtonWords(context: Context): List<String> {
            val saved = sp(context).getString("button_words", "Accept,Confirm,OK,Take") ?: "Accept"
            return saved.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        }

        fun setButtonWords(context: Context, words: String) {
            sp(context).edit().putString("button_words", words).apply()
        }
    }
}
