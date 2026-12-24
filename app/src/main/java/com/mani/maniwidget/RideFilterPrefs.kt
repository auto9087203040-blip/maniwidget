package com.mani.maniwidget

import android.content.Context
import android.content.SharedPreferences

class RideFilterPrefs(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("mani_widget_ride_prefs", Context.MODE_PRIVATE)

    var autoAcceptEnabled: Boolean
        get() = prefs.getBoolean("auto_accept_enabled", false)
        set(value) = prefs.edit().putBoolean("auto_accept_enabled", value).apply()

    var minFare: Float
        get() = prefs.getFloat("min_fare", 100f)
        set(value) = prefs.edit().putFloat("min_fare", value).apply()

    var minDropKm: Float
        get() = prefs.getFloat("min_drop_km", 5.0f)
        set(value) = prefs.edit().putFloat("min_drop_km", value).apply()

    var acceptCooldownMs: Long
        get() = prefs.getLong("accept_cooldown_ms", 2500L)
        set(value) = prefs.edit().putLong("accept_cooldown_ms", value).apply()

    var vaigaiRiderEnabled: Boolean
        get() = prefs.getBoolean("vaigai_rider_enabled", true)
        set(value) = prefs.edit().putBoolean("vaigai_rider_enabled", value).apply()
}
