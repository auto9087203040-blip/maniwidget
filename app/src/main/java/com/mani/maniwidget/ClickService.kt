package com.mani.maniwidget
import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.graphics.Rect
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class ClickService : AccessibilityService() {
private fun shouldAcceptRide(fare: Int, pickupKm: Double, dropKm: Double, prefs: Prefs): Boolean {
    // Night Mode ON-ஆக இருந்தால் எல்லா ஃபில்டர்களையும் தவிர்த்து உடனே ஏற்கவும்
    if (prefs.isNightModeOn) return true

    // Min / Max Fare சரிபார்ப்பு
    if (fare < prefs.minFare || fare > prefs.maxFare) return false

    // Distance Filter சரிபார்ப்பு
    if (prefs.isDistanceFilterOn) {
        if (pickupKm > prefs.maxPickupKm || dropKm > prefs.maxDropKm) return false
    }
    return true
}

    companion object {
        val log = ArrayList<String>()
        fun note(s: String) {
            for (i in 0 until minOf(3, log.size)) {
                if (log[i] == s) return
            }
            log.add(0, s)
            while (log.size > 40) log.removeAt(log.size - 1)
        }
    }

    private var lastTap = 0L
    private var isPendingTap = false
    private val handler = Handler(Looper.getMainLooper())

    override fun onServiceConnected() {
        super.onServiceConnected()
        note("Service connected")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (!Prefs.isOn(this) || isPendingTap) return

        val now = System.currentTimeMillis()
        if (now - lastTap < 1500) return

        val apps = Prefs.getApps(this)

        val list = windows
        if (list.isNullOrEmpty()) {
            val r = rootInActiveWindow
            if (r != null) handle(r, apps, now)
            return
        }
        for (w in list) {
            val root = w.root ?: continue
            if (handle(root, apps, now)) return
        }
    }

    private fun handle(root: AccessibilityNodeInfo, apps: Set<String>, now: Long): Boolean {
        val pkg = root.packageName?.toString() ?: return false
   if (pkg !in apps) return false
        
        // முதற்கண் Accept பட்டன் உள்ளதா என்று பார்த்தால் மட்டுமே தொடரவும்
        val button = findButton(root) ?: return false

        val texts = ArrayList<String>()
        collectTexts(root, texts)
        if (texts.isEmpty()) {
            note("$pkg: window has no readable text")
            return false
        }

        val seen = texts.take(30).joinToString(" | ")
        val amount = findAmount(texts)
        if (amount == null) {
            note("$pkg: no amount found. Saw: $seen")
            return false
        }
        if (amount < Prefs.getMinAmount(this)) {
            note("$pkg: amount $amount below minimum. Saw: $seen")
            return false
        }

        val rect = Rect()
        button.getBoundsInScreen(rect)
        if (rect.isEmpty) {
            note("$pkg: amount $amount, button bounds empty")
            return false
        }

        isPendingTap = true
        val cx = rect.exactCenterX()
        val cy = rect.exactCenterY()

        // 300ms காத்திருந்து Ola மற்றும் பிற Overlay-க்களுக்கு Gesture கிளிக் செய்யவும்
        handler.postDelayed({
            tapWithGesture(cx, cy, pkg, amount, button, retry = true)
        }, 300)

        return true
    }

    private fun tapWithGesture(
        x: Float,
        y: Float,
        pkg: String,
        amount: Int,
        fallbackButton: AccessibilityNodeInfo,
        retry: Boolean
    ) {
        val path = Path().apply { moveTo(x, y) }
        val stroke = GestureDescription.StrokeDescription(path, 0, 120)
        val gesture = GestureDescription.Builder().addStroke(stroke).build()

        val dispatched = dispatchGesture(gesture, object : GestureResultCallback() {
            override fun onCompleted(gestureDescription: GestureDescription?) {
                lastTap = System.currentTimeMillis()
                isPendingTap = false
                note("$pkg: amount $amount, tap OK at (${x.toInt()}, ${y.toInt()})")
            }

            override fun onCancelled(gestureDescription: GestureDescription?) {
                if (retry) {
                    val clicked = fallbackButton.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                    if (clicked) {
                        lastTap = System.currentTimeMillis()
                        isPendingTap = false
                        note("$pkg: amount $amount, gesture cancelled, fallback click true")
                    } else {
                        handler.postDelayed({
                            tapWithGesture(x, y, pkg, amount, fallbackButton, retry = false)
                        }, 200)
                    }
                } else {
                    isPendingTap = false
                    note("$pkg: amount $amount, gesture tap cancelled")
                }
            }
        }, null)

        if (!dispatched) {
            val clicked = fallbackButton.performAction(AccessibilityNodeInfo.ACTION_CLICK)
            if (clicked) lastTap = System.currentTimeMillis()
            isPendingTap = false
            note("$pkg: amount $amount, gesture dispatch false, fallback click $clicked")
        }
    }

    private fun collectTexts(node: AccessibilityNodeInfo?, out: MutableList<String>) {
        if (node == null) return
        node.text?.let { out.add(it.toString()) }
        node.contentDescription?.let { out.add(it.toString()) }
        for (i in 0 until node.childCount) collectTexts(node.getChild(i), out)
    }

    // Joins all the text, then finds amounts like ₹120, Rs 120, ₹ 1,250 or 120.50.
    // Returns the biggest one.
    private fun findAmount(texts: List<String>): Int? {
        val joined = texts.joinToString(" ")
        val rx = Regex("(?:₹|Rs\\.?|INR)\\s*([0-9][0-9,]*(?:\\.[0-9]+)?)")
        var best: Int? = null
        for (m in rx.findAll(joined)) {
            val v = m.groupValues[1].replace(",", "").toDouble().toInt()
            if (best == null || v > best) best = v
        }
        return best
    }

    private fun findButton(root: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        for (word in Prefs.getButtonWords(this)) {
            val list = root.findAccessibilityNodeInfosByText(word)
            for (n in list) {
                var cur: AccessibilityNodeInfo? = n
                while (cur != null && !cur.isClickable) cur = cur.parent
                if (cur != null) return cur
                return n
            }
        }
        return null
    }

    override fun onInterrupt() {}
}
