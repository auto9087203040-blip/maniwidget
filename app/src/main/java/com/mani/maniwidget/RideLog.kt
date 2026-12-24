package com.mani.maniwidget

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class RideEntry(
    val date: String,
    val time: String,
    val source: String,
    val fare: Int,
    val pickupKm: String,
    val pickupAddress: String,
    val dropKm: String,
    val dropAddress: String
)

object RideLog {
    private const val PREF_NAME = "ride_logs_pref"
    private const val KEY_RIDES = "rides_json"

    fun addRide(
        context: Context,
        source: String,
        fare: Int,
        pickupKm: String = "-",
        pickupAddress: String = "-",
        dropKm: String = "-",
        dropAddress: String = "-"
    ) {
        val now = Date()
        val dateStr = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(now)
        val timeStr = SimpleDateFormat("hh:mm:ss a", Locale.getDefault()).format(now)

        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_RIDES, "[]") ?: "[]"
        val arr = JSONArray(raw)

        val obj = JSONObject().apply {
            put("date", dateStr)
            put("time", timeStr)
            put("source", source)
            put("fare", fare)
            put("pickupKm", pickupKm)
            put("pickupAddress", pickupAddress)
            put("dropKm", dropKm)
            put("dropAddress", dropAddress)
        }
        arr.put(obj)
        prefs.edit().putString(KEY_RIDES, arr.toString()).apply()
    }

    fun getTodayRides(context: Context): List<RideEntry> {
        val today = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date())
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_RIDES, "[]") ?: "[]"
        val arr = JSONArray(raw)
        val list = mutableListOf<RideEntry>()

        for (i in arr.length() - 1 downTo 0) {
            val o = arr.getJSONObject(i)
            val date = o.optString("date", "")
            if (date == today) {
                list.add(
                    RideEntry(
                        date = date,
                        time = o.optString("time", ""),
                        source = o.optString("source", ""),
                        fare = o.optInt("fare", 0),
                        pickupKm = o.optString("pickupKm", "-"),
                        pickupAddress = o.optString("pickupAddress", "-"),
                        dropKm = o.optString("dropKm", "-"),
                        dropAddress = o.optString("dropAddress", "-")
                    )
                )
            }
        }
        return list
    }

    fun getTodaySummary(context: Context): Pair<Int, Int> {
        val rides = getTodayRides(context)
        val totalRides = rides.size
        val totalEarned = rides.sumOf { it.fare }
        return Pair(totalRides, totalEarned)
    }
}
