package com.mani.maniwidget

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class ClickService : AccessibilityService() {

    companion object {
        val log = ArrayList<String>()
        fun note(s: String) {
            // Skip a line that repeats one of the last three lines.
            for (i in 0 until minOf(3, log.size)) {
                if (log[i] == s) return
            }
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

        val button = findButton(root)
        if (button == null) {
            note("$pkg: amount $amount ok but no Accept button found. Saw: $seen")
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
            }
        }
        return null
    }

    override fun onInterrupt() {}
}
