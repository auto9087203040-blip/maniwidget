package com.mani.maniwidget

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class ClickService : AccessibilityService() {

    private var lastTap = 0L

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null || !Prefs.isOn(this)) return

        val pkg = event.packageName?.toString() ?: return
        if (pkg !in Prefs.getApps(this)) return

        // Do not tap more than once every 1.5 seconds.
        val now = System.currentTimeMillis()
        if (now - lastTap < 1500) return

        val root = rootInActiveWindow ?: return

        val texts = ArrayList<String>()
        collectTexts(root, texts)

        val amount = findAmount(texts) ?: return
        if (amount < Prefs.getMinAmount(this)) return

        val button = findButton(root) ?: return
        if (button.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
            lastTap = now
        }
    }

    private fun collectTexts(node: AccessibilityNodeInfo?, out: MutableList<String>) {
        if (node == null) return
        node.text?.let { out.add(it.toString()) }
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
