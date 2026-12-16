package com.mani.maniwidget

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class ClickService : AccessibilityService() {

    companion object {
        val log = ArrayList<String>()
        fun note(s: String) {
            log.add(0, s)
            while (log.size > 40) log.removeAt(log.size - 1)
        }
    }

    private var lastTap = 0L

    override fun onServiceConnected() {
        super.onServiceConnected()
        note("Service connected")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (!Prefs.isOn(this)) return

        val now = System.currentTimeMillis()
        if (now - lastTap < 1500) return

        val apps = Prefs.getApps(this)

        // Look at every window on screen, not only the active one.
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

        val texts = ArrayList<String>()
        collectTexts(root, texts)
        if (texts.isEmpty()) {
            note("$pkg: window has no readable text")
            return false
        }

        val amount = findAmount(texts)
        if (amount == null) {
            note("$pkg: no amount found. Saw: " + texts.take(8).joinToString(" | "))
            return false
        }
        if (amount < Prefs.getMinAmount(this)) {
            note("$pkg: amount $amount is below minimum")
            return false
        }

        val button = findButton(root)
        if (button == null) {
            note("$pkg: amount $amount ok but no Accept button found")
            return false
        }
        val done = button.performAction(AccessibilityNodeInfo.ACTION_CLICK)
        note("$pkg: amount $amount, tapped Accept, result $done")
        if (done) lastTap = now
        return done
    }

    private fun collectTexts(node: AccessibilityNodeInfo?, out: MutableList<String>) {
        if (node == null) return
        node.text?.let { out.add(it.toString()) }
        node.contentDescription?.let { out.add(it.toString()) }
        for (i in 0 until node.childCount) collectTexts(node.getChild(i), out)
    }

    // Finds amounts like ₹120, Rs 120 or 120.50 and returns the biggest.
    private fun findAmount(texts: List<String>): Int? {
        val rx = Regex("(?:₹|Rs\\.?|INR)\\s*([0-9]+(?:\\.[0-9]+)?)")
        var best: Int? = null
        for (t in texts) {
            for (m in rx.findAll(t)) {
                val v = m.groupValues[1].toDouble().toInt()
                if (best == null || v > best) best = v
            }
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
            }
        }
        return null
    }

    override fun onInterrupt() {}
}
