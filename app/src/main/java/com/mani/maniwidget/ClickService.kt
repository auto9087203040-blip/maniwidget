package com.mani.maniwidget

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import java.util.regex.Pattern

class ClickService : AccessibilityService() {

    companion object {
        val log = mutableListOf<String>()
        private var lastAcceptedTime = 0L
        private var lastRideSignature = ""
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        if (!Prefs.isOn(this)) return

        val packageName = event.packageName?.toString() ?: return
        val appName = when {
            packageName.contains("rapido", ignoreCase = true) -> "Rapido"
            packageName.contains("ola", ignoreCase = true) -> "Ola"
            packageName.contains("uber", ignoreCase = true) -> "Uber"
            packageName.contains("redtaxi", ignoreCase = true) -> "Red Taxi"
            packageName.contains("porter", ignoreCase = true) -> "Porter"
            else -> return
        }

        val root = rootInActiveWindow ?: return
        val texts = mutableListOf<String>()
        collectTexts(root, texts)
        if (texts.isEmpty()) return

        val fullText = texts.joinToString("\n")
        val prefs = Prefs(this)

        // 1. Accept பட்டனைத் தேடுதல்
        val acceptNode = findAcceptButton(root) ?: return

        // 2. Fare (தொகை) மதிப்பை எடுத்தல்
        val fare = extractFare(fullText) ?: return

        // 3. Pickup & Drop தூரம் (km) மற்றும் முகவரி எடுத்தல்
        val (pickupKm, dropKm) = extractDistances(texts)
        val (pickupAddress, dropAddress) = extractAddresses(texts)

        // 4. Filter சரிபார்த்தல்
        if (fare < prefs.minFare || fare > prefs.maxFare) return

        if (prefs.isDistanceFilterOn) {
            val pVal = parseKmValue(pickupKm)
            val dVal = parseKmValue(dropKm)
            if (pVal != null && pVal > prefs.maxPickupKm) return
            if (dVal != null && dVal > prefs.maxDropKm) return
        }

        // ஒரே ரைடை மீண்டும் மீண்டும் பதிவு செய்யாமல் தடுத்தல் (3 வினாடிகள் இடைவெளி)
        val now = System.currentTimeMillis()
        val signature = "$appName-$fare-$pickupKm-$dropKm"
        if (now - lastAcceptedTime < 3000 && signature == lastRideSignature) return

        // 5. Accept பட்டனை க்ளிக் செய்தல்
        val clicked = acceptNode.performAction(AccessibilityNodeInfo.ACTION_CLICK)
        if (clicked) {
            lastAcceptedTime = now
            lastRideSignature = signature

            log.add(0, "Accepted $appName | ₹$fare | P: $pickupKm | D: $dropKm")
            if (log.size > 50) log.removeAt(log.lastIndex)

            // 6. RideLog-இல் முழு விவரங்களையும் சேமித்தல்
            RideLog.addRide(
                context = this,
                source = appName,
                fare = fare,
                pickupKm = pickupKm,
                pickupAddress = pickupAddress,
                dropKm = dropKm,
                dropAddress = dropAddress
            )
        }
    }

    override fun onInterrupt() {
        // எதுவும் தேவையில்லை
    }

    private fun collectTexts(node: AccessibilityNodeInfo?, out: MutableList<String>) {
        if (node == null) return
        val text = node.text?.toString()?.trim()
        if (!text.isNullOrEmpty()) {
            out.add(text)
        }
        val desc = node.contentDescription?.toString()?.trim()
        if (!desc.isNullOrEmpty() && desc != text) {
            out.add(desc)
        }
        for (i in 0 until node.childCount) {
            collectTexts(node.getChild(i), out)
        }
    }

    private fun findAcceptButton(node: AccessibilityNodeInfo?): AccessibilityNodeInfo? {
        if (node == null) return null
        val text = (node.text?.toString() ?: "").trim()
        val desc = (node.contentDescription?.toString() ?: "").trim()
        val combined = "$text $desc".lowercase()

        val isAcceptWord = combined.contains("accept") ||
                combined.contains("confirm") ||
                combined.contains("take ride") ||
                combined.contains("go online").not() && combined == "ok"

        if (isAcceptWord && node.isClickable) {
            return node
        }

        // பட்டன் நேராக clickable இல்லாமல் அதன் parent clickable ஆக இருந்தால்
        if (isAcceptWord) {
            var parent = node.parent
            while (parent != null) {
                if (parent.isClickable) return parent
                parent = parent.parent
            }
        }

        for (i in 0 until node.childCount) {
            val found = findAcceptButton(node.getChild(i))
            if (found != null) return found
        }
        return null
    }

    private fun extractFare(text: String): Int? {
        val pattern = Pattern.compile("(?:₹|rs\\.?|inr)\\s*([0-9]{2,5})", Pattern.CASE_INSENSITIVE)
        val matcher = pattern.matcher(text)
        if (matcher.find()) {
            return matcher.group(1)?.toIntOrNull()
        }
        return null
    }

    private fun extractDistances(texts: List<String>): Pair<String, String> {
        val kmPattern = Pattern.compile("([0-9]+(?:\\.[0-9]+)?)\\s*km", Pattern.CASE_INSENSITIVE)
        val found = mutableListOf<String>()
        for (t in texts) {
            val m = kmPattern.matcher(t)
            while (m.find()) {
                val valStr = "${m.group(1)} km"
                if (!found.contains(valStr)) {
                    found.add(valStr)
                }
            }
        }
        val pickup = found.getOrNull(0) ?: "-"
        val drop = found.getOrNull(1) ?: "-"
        return Pair(pickup, drop)
    }

    private fun extractAddresses(texts: List<String>): Pair<String, String> {
        // நீளமான முகவரிகளை மட்டும் வடிகட்டி எடுத்தல் (20 எழுத்துகளுக்கு மேல் உள்ளவை)
        val candidates = texts.filter { t ->
            t.length >= 20 &&
                    !t.contains("accept", ignoreCase = true) &&
                    !t.contains("decline", ignoreCase = true) &&
                    !t.contains("reject", ignoreCase = true) &&
                    !t.contains("auto", ignoreCase = true) &&
                    !t.contains("seconds", ignoreCase = true)
        }.distinct()

        val pickupAddr = candidates.getOrNull(0) ?: "-"
        val dropAddr = candidates.getOrNull(1) ?: "-"
        return Pair(pickupAddr, dropAddr)
    }

    private fun parseKmValue(kmStr: String): Float? {
        return kmStr.replace("km", "", ignoreCase = true).trim().toFloatOrNull()
    }
}
