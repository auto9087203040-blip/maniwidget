package com.mani.maniwidget

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.graphics.Rect
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import kotlin.random.Random

class ClickService : AccessibilityService() {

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

        // Accept பட்டன் உள்ளதா என முதலில் பார்க்கவும்
        val button = findButton(root) ?: return false

        val texts = ArrayList<String>()
        collectTexts(root, texts)
        if (texts.isEmpty()) {
            note("$pkg: window has no readable text")
            return false
        }

        val seen = texts.take(30).joinToString(" | ")
        val prefs = Prefs(this)

        // 1. Night Mode: ON-ஆக இருந்தால் ஃபில்டர்களைத் தவிர்த்து உடனே ஏற்கவும்
        val amount = findAmount(texts) ?: 0
        if (!prefs.isNightModeOn) {
            if (amount == 0) {
                note("$pkg: no amount found. Saw: $seen")
                return false
            }

            // 2. Min & Max Fare சரிபார்ப்பு
            if (amount < prefs.minFare || amount > prefs.maxFare) {
                note("$pkg: amount $amount out of range (${prefs.minFare}-${prefs.maxFare})")
                return false
            }

            // 3. Distance Filter சரிபார்ப்பு (ON-ஆக இருந்தால் மட்டும்)
            if (prefs.isDistanceFilterOn) {
                val (pickupKm, dropKm) = findDistances(texts)
                if (pickupKm != null && pickupKm > prefs.maxPickupKm) {
                    note("$pkg: pickup ${pickupKm}km > max ${prefs.maxPickupKm}km")
                    return false
                }
                if (dropKm != null && dropKm > prefs.maxDropKm) {
                    note("$pkg: drop ${dropKm}km > max ${prefs.maxDropKm}km")
                    return false
                }
            }
        }

        val rect = Rect()
        button.getBoundsInScreen(rect)
        if (rect.isEmpty) {
            note("$pkg: amount $amount, button bounds empty")
            return false
        }

        isPendingTap = true

        // 4. Natural Touch: சிறிய x, y மாற்றம் (±5 px) மற்றும் random delay
        val jitterX = Random.nextInt(-5, 6)
        val jitterY = Random.nextInt(-5, 6)
        val cx = rect.exactCenterX() + jitterX
        val cy = rect.exactCenterY() + jitterY
        val delayMs = Random.nextLong(prefs.minAcceptDelayMs, prefs.maxAcceptDelayMs + 1)

        handler.postDelayed({
            // முதலில் Helper (Shell input tap) மூலம் முயற்சி செய்யவும்
            Thread {
                val shellOk = HelperUtils.runShellCommand("input tap ${cx.toInt()} ${cy.toInt()}")
                handler.post {
                    if (shellOk) {
                        lastTap = System.currentTimeMillis()
                        isPendingTap = false
                        note("$pkg: amount $amount, Helper Shell tap OK at (${cx.toInt()}, ${cy.toInt()})")
                    } else {
                        // Shell tap வேலை செய்யவில்லை என்றால் Fallback ஆக Gesture கிளிக் செய்யவும்
                        note("$pkg: Helper tap failed, trying Gesture")
                        tapWithGesture(cx, cy, pkg, amount, button, retry = true)
                    }
                }
            }.start()
        }, delayMs)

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
        val stroke = GestureDescription.StrokeDescription(path, 0, Random.nextLong(90, 140))
        val gesture = GestureDescription.Builder().addStroke(stroke).build()

        val dispatched = dispatchGesture(gesture, object : GestureResultCallback() {
            override fun onCompleted(gestureDescription: GestureDescription?) {
                lastTap = System.currentTimeMillis()
                isPendingTap = false
                note("$pkg: amount $amount, Gesture tap OK at (${x.toInt()}, ${y.toInt()})")
            }

            override fun onCancelled(gestureDescription: GestureDescription?) {
                if (retry) {
                    val clicked = fallbackButton.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                    if (clicked) {
                        lastTap = System.currentTimeMillis()
                        isPendingTap = false
                        note("$pkg: amount $amount, gesture cancelled, ACTION_CLICK true")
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

    private fun findDistances(texts: List<String>): Pair<Double?, Double?> {
        val joined = texts.joinToString(" ")
        val rx = Regex("([0-9]+(?:\\.[0-9]+)?)\\s*km", RegexOption.IGNORE_CASE)
        val matches = rx.findAll(joined).mapNotNull { it.groupValues[1].toDoubleOrNull() }.toList()
        return Pair(matches.getOrNull(0), matches.getOrNull(1))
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
