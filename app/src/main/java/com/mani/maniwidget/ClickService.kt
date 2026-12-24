package com.mani.maniwidget

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.graphics.Rect
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class ClickService : AccessibilityService() {

    private lateinit var filterPrefs: RideFilterPrefs
    private var lastClickTimeMs = 0L

    private val vaigaiPackage = "com.vaigaimeter.vaigaimeterauto"

    private val acceptKeywords = listOf(
        "accept",
        "ஏற்றுக்கொள்",
        "confirm",
        "take"
    )

    override fun onServiceConnected() {
        super.onServiceConnected()
        filterPrefs = RideFilterPrefs(this)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        if (!::filterPrefs.isInitialized) filterPrefs = RideFilterPrefs(this)
        if (!filterPrefs.autoAcceptEnabled) return

        val pkg = event.packageName?.toString() ?: ""
        if (pkg == vaigaiPackage && !filterPrefs.vaigaiRiderEnabled) return

        val now = System.currentTimeMillis()
        if (now - lastClickTimeMs < filterPrefs.acceptCooldownMs) return

        val root = rootInActiveWindow ?: return
        val fullText = collectAllText(root)
        if (fullText.isBlank()) return

        val fare = extractFare(fullText)
        val dropKm = extractDropKm(fullText)

        // Filter 1: Minimum Fare check
        if (fare != null && fare < filterPrefs.minFare) return

        // Filter 2: Minimum Drop KM check (strictly >= minDropKm)
        if (dropKm != null && dropKm < filterPrefs.minDropKm) return

        // Both filters matched -> find & click Accept button
        val acceptNode = findAcceptButton(root) ?: return
        if (clickNodeOrGesture(acceptNode)) {
            lastClickTimeMs = now
        }
    }

    override fun onInterrupt() {
        // No-op
    }

    private fun collectAllText(node: AccessibilityNodeInfo): String {
        val sb = StringBuilder()
        fun traverse(n: AccessibilityNodeInfo?) {
            if (n == null) return
            n.text?.let { if (it.isNotBlank()) sb.append(it).append(" ") }
            n.contentDescription?.let { if (it.isNotBlank()) sb.append(it).append(" ") }
            for (i in 0 until n.childCount) {
                traverse(n.getChild(i))
            }
        }
        traverse(node)
        return sb.toString()
    }

    private fun extractFare(text: String): Float? {
        val regex = Regex("""(?:₹|Rs\.?|INR)\s*([0-9]+(?:\.[0-9]+)?)""", RegexOption.IGNORE_CASE)
        val matches = regex.findAll(text).mapNotNull { it.groupValues[1].toFloatOrNull() }.toList()
        return matches.maxOrNull()
    }

    private fun extractDropKm(text: String): Float? {
        val regex = Regex("""([0-9]+(?:\.[0-9]+)?)\s*(?:km|kms|கிலோமீட்டர்|கி\.மீ)""", RegexOption.IGNORE_CASE)
        val matches = regex.findAll(text).mapNotNull { it.groupValues[1].toFloatOrNull() }.toList()
        return matches.maxOrNull()
    }

    private fun findAcceptButton(root: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        fun search(node: AccessibilityNodeInfo?): AccessibilityNodeInfo? {
            if (node == null) return null
            val txt = (node.text?.toString() ?: "").lowercase()
            val desc = (node.contentDescription?.toString() ?: "").lowercase()
            if (acceptKeywords.any { txt.contains(it) || desc.contains(it) }) {
                return node
            }
            for (i in 0 until node.childCount) {
                val found = search(node.getChild(i))
                if (found != null) return found
            }
            return null
        }
        return search(root)
    }

    private fun clickNodeOrGesture(node: AccessibilityNodeInfo): Boolean {
        var current: AccessibilityNodeInfo? = node
        while (current != null) {
            if (current.isClickable && current.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
                return true
            }
            current = current.parent
        }

        val rect = Rect()
        node.getBoundsInScreen(rect)
        if (rect.isEmpty) return false

        val x = rect.exactCenterX()
        val y = rect.exactCenterY()
        val path = Path().apply { moveTo(x, y) }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0L, 60L))
            .build()
        return dispatchGesture(gesture, null, null)
    }
}
