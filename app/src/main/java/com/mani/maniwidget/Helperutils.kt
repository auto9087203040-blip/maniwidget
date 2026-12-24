package com.mani.maniwidget

import android.content.Context
import android.provider.Settings
import kotlinx.coroutines.delay
import kotlin.random.Random

object HelperUtils {

    /**
     * Auto Accept ON ஆகும்போது சிஸ்டம் அனிமேஷன்களை 0 ஆகவும்,
     * OFF ஆகும்போது 1 ஆகவும் மாற்றும் (WRITE_SECURE_SETTINGS தேவை).
     */
    fun setAnimationsEnabled(context: Context, enable: Boolean) {
        val scale = if (enable) 1.0f else 0.0f
        try {
            val cr = context.contentResolver
            Settings.Global.putFloat(cr, Settings.Global.WINDOW_ANIMATION_SCALE, scale)
            Settings.Global.putFloat(cr, Settings.Global.TRANSITION_ANIMATION_SCALE, scale)
            Settings.Global.putFloat(cr, Settings.Global.ANIMATOR_DURATION_SCALE, scale)
        } catch (e: SecurityException) {
            // WRITE_SECURE_SETTINGS permission இல்லையெனில் Shell வழியாக இயக்கவும்
            val valStr = if (enable) "1" else "0"
            runShellCommand("settings put global window_animation_scale $valStr")
            runShellCommand("settings put global transition_animation_scale $valStr")
            runShellCommand("settings put global animator_duration_scale $valStr")
        }
    }

    /**
     * Helper வழியாக Shell கட்டளையை இயக்கும் (Natural Touch Tap-க்கும் பயன்படும்)
     */
    fun runShellCommand(cmd: String): Boolean {
        return try {
            val process = Runtime.getRuntime().exec(arrayOf("sh", "-c", cmd))
            process.waitFor() == 0
        } catch (e: Exception) {
            false
        }
    }

    /**
     * Driver Safety: மனிதன் டேப் செய்வது போல சிறிய கால தாமதம் மற்றும்
     * x, y புள்ளிகளில் ±5 பிக்சல் மாற்றத்துடன் டேப் செய்யும்.
     */
    suspend fun naturalTap(x: Float, y: Float, prefs: Prefs) {
        val delayTime = Random.nextLong(prefs.minAcceptDelayMs, prefs.maxAcceptDelayMs + 1)
        delay(delayTime)
        val jitterX = x + Random.nextInt(-5, 6)
        val jitterY = y + Random.nextInt(-5, 6)
        runShellCommand("input tap $jitterX $jitterY")
    }
}
