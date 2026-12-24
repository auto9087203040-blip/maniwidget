package com.mani.maniwidget

import android.content.Context
import android.content.SharedPreferences

class Prefs(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("mani_widget_prefs", Context.MODE_PRIVATE)

    var isAutoAcceptOn: Boolean
        get() = prefs.getBoolean("auto_accept", false)
        set(value) = prefs.edit().putBoolean("auto_accept", value).apply()

    var isNightModeOn: Boolean
        get() = prefs.getBoolean("night_mode", false)
        set(value) = prefs.edit().putBoolean("night_mode", value).apply()

    var minFare: Int
        get() = prefs.getInt("min_fare", 150)
        set(value) = prefs.edit().putInt("min_fare", value).apply()

    var maxFare: Int
        get() = prefs.getInt("max_fare", 1000)
        set(value) = prefs.edit().putInt("max_fare", value).apply()

    var isDistanceFilterOn: Boolean
        get() = prefs.getBoolean("distance_filter", false)
        set(value) = prefs.edit().putBoolean("distance_filter", value).apply()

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
}
