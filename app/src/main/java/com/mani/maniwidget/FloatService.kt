package com.mani.maniwidget

import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowManager
import android.widget.TextView

class FloatService : Service() {

    private lateinit var wm: WindowManager
    private var btn: TextView? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (btn != null) return START_STICKY

        wm = getSystemService(WINDOW_SERVICE) as WindowManager

        val tv = TextView(this).apply {
            textSize = 14f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(30, 30, 30, 30)
        }
        btn = tv
        refresh()

        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        )
        lp.gravity = Gravity.TOP or Gravity.START
        lp.x = 40
        lp.y = 300

        var startX = 0; var startY = 0
        var touchX = 0f; var touchY = 0f
        var moved = false

        tv.setOnTouchListener { _, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> {
                    startX = lp.x; startY = lp.y
                    touchX = e.rawX; touchY = e.rawY
                    moved = false
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (e.rawX - touchX).toInt()
                    val dy = (e.rawY - touchY).toInt()
                    if (Math.abs(dx) > 10 || Math.abs(dy) > 10) moved = true
                    lp.x = startX + dx
                    lp.y = startY + dy
                    wm.updateViewLayout(tv, lp)
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) {
                        Prefs.setOn(this, !Prefs.isOn(this))
                        refresh()
                    }
                }
            }
            true
        }

        wm.addView(tv, lp)
        return START_STICKY
    }

    private fun refresh() {
        val on = Prefs.isOn(this)
        btn?.text = if (on) "ON" else "OFF"
        btn?.setBackgroundColor(if (on) Color.parseColor("#2E7D32") else Color.parseColor("#B71C1C"))
    }

    override fun onDestroy() {
        btn?.let { wm.removeView(it) }
        btn = null
        super.onDestroy()
    }
}
