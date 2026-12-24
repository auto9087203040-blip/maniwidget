package com.mani.maniwidget

import android.content.Context
import android.content.SharedPreferences

class Prefs(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("mani_widget_prefs", Context.MODE_PRIVATE)

    companion object {
        fun isOn(context: Context): Boolean {
            return context.getSharedPreferences("mani_widget_prefs", Context.MODE_PRIVATE)
                .getBoolean("auto_accept_on", false)
        }

        fun setOn(context: Context, value: Boolean) {
            context.getSharedPreferences("mani_widget_prefs", Context.MODE_PRIVATE)
                .edit().putBoolean("auto_accept_on", value).apply()
        }

        fun setMinAmount(context: Context, amount: Int) {
            context.getSharedPreferences("mani_widget_prefs", Context.MODE_PRIVATE)
                .edit().putInt("min_fare", amount).apply()
        }
    }

    // Home Filters
    var minFare: Int
        get() = prefs.getInt("min_fare", 150)
        set(value) = prefs.edit().putInt("min_fare", value).apply()

    var maxFare: Int
        get() = prefs.getInt("max_fare", 1000)
        set(value) = prefs.edit().putInt("max_fare", value).apply()

    var isDistanceFilterOn: Boolean
        get() = prefs.getBoolean("distance_filter_on", false)
        set(value) = prefs.edit().putBoolean("distance_filter_on", value).apply()

    var maxPickupKm: Float
        get() = prefs.getFloat("max_pickup_km", 2.0f)
        set(value) = prefs.edit().putFloat("max_pickup_km", value).apply()

    var maxDropKm: Float
        get() = prefs.getFloat("max_drop_km", 15.0f)
        set(value) = prefs.edit().putFloat("max_drop_km", value).apply()

    var isNightModeOn: Boolean
        get() = prefs.getBoolean("night_mode_on", false)
        set(value) = prefs.edit().putBoolean("night_mode_on", value).apply()

    var isHomeAreaOn: Boolean
        get() = prefs.getBoolean("home_area_on", false)
        set(value) = prefs.edit().putBoolean("home_area_on", value).apply()

    var isNoGoAreaOn: Boolean
        get() = prefs.getBoolean("no_go_area_on", false)
        set(value) = prefs.edit().putBoolean("no_go_area_on", value).apply()

    // Accept Delay (Long type required)
    var minAcceptDelayMs: Long
        get() = prefs.getLong("min_accept_delay_ms", 100L)
        set(value) = prefs.edit().putLong("min_accept_delay_ms", value).apply()

    var maxAcceptDelayMs: Long
        get() = prefs.getLong("max_accept_delay_ms", 300L)
        set(value) = prefs.edit().putLong("max_accept_delay_ms", value).apply()

    // Target Apps settings
    fun isAppEnabled(appName: String): Boolean {
        return prefs.getBoolean("app_enabled_$appName", true)
    }

    fun setAppEnabled(appName: String, enabled: Boolean) {
        prefs.edit().putBoolean("app_enabled_$appName", enabled).apply()
    }

    fun getAppExtraFare(appName: String): Int {
        return prefs.getInt("app_extra_fare_$appName", 0)
    }

    fun setAppExtraFare(appName: String, amount: Int) {
        prefs.edit().putInt("app_extra_fare_$appName", amount).apply()
    }

    fun isAppOptionOn(appName: String, optionKey: String): Boolean {
        return prefs.getBoolean("app_opt_${appName}_$optionKey", false)
    }

    fun setAppOptionOn(appName: String, optionKey: String, enabled: Boolean) {
        prefs.edit().putBoolean("app_opt_${appName}_$optionKey", enabled).apply()
    }
}
