package com.mani.maniwidget

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.graphics.Rect
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class ClickService : AccessibilityService() {

    private lateinit var filterPrefs: RideFilterPrefs
    private lateinit var appPrefs: Prefs
    private var lastClickTimeMs = 0L

    // Package name -> app name used in the Apps tab
    private val targetApps = mapOf(
        "com.rapido.rider" to "Rapido Captain",
        "com.olacabs.oladriver" to "Ola Driver",
        "com.ind.redtaxi.driverapp" to "Red Taxi",
        "com.vaigaimeter.vaigaimeterauto" to "Vaigai Rider"
    )

    private val vaigaiPackage = "com.vaigaimeter.vaigaimeterauto"

    // Matches "accept", "ACCEPT" and "Accept" because text is lowercased first
    private val englishAccept = Regex("^accept\\b")
    private val tamilAccept = "ஏற்றுக்கொள்"

    override fun onServiceConnected() {
        super.onServiceConnected()
        filterPrefs = RideFilterPrefs(this)
        appPrefs = Prefs(this)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        if (!::filterPrefs.isInitialized) filterPrefs = RideFilterPrefs(this)
        if (!::appPrefs.isInitialized) appPrefs = Prefs(this)
        if (!filterPrefs.autoAcceptEnabled) return

        // Work only in the listed ride apps
        val pkg = event.packageName?.toString() ?: return
        val appName = targetApps[pkg] ?: return
        if (pkg == vaigaiPackage) {
            if (!filterPrefs.vaigaiRiderEnabled) return
        } else if (!appPrefs.isAppEnabled(appName)) {
            return
        }

        val now = System.currentTimeMillis()
        if (now - lastClickTimeMs < filterPrefs.acceptCooldownMs) return

        val root = rootInActiveWindow ?: return
        // The window on screen must belong to the same ride app
        if (root.packageName?.toString() != pkg) return

        val fullText = collectAllText(root)
        if (fullText.isBlank()) return

        val fare = extractFare(fullText)
        val dropKm = extractDropKm(fullText)

        // Filter 1: Minimum Fare check
        if (fare != null && fare < filterPrefs.minFare) return

        // Filter 2: Minimum Drop KM check
        if (dropKm != null && dropKm < filterPrefs.minDropKm) return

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

    private fun isAcceptText(raw: CharSequence?): Boolean {
        val t = raw?.toString()?.trim()?.lowercase() ?: return false
        if (t.isEmpty()) return false
        return englishAccept.containsMatchIn(t) || t.contains(tamilAccept)
    }

    private fun findAcceptButton(root: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        fun search(node: AccessibilityNodeInfo?): AccessibilityNodeInfo? {
            if (node == null) return null
            if (node.isVisibleToUser &&
                (isAcceptText(node.text) || isAcceptText(node.contentDescription))
            ) {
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

        val path = Path().apply { moveTo(rect.exactCenterX(), rect.exactCenterY()) }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0L, 60L))
            .build()
        return dispatchGesture(gesture, null, null)
    }
}
