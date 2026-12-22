package com.example

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Context
import android.graphics.Path
import android.graphics.Rect
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import java.util.regex.Pattern

class RapidoAutoAcceptService : AccessibilityService() {

    companion object {
        private const val TAG = "RapidoAutoAccept"
        private const val RAPIDO_PACKAGE = "com.rapido.rider"
        var isServiceRunning = true
    }

    private val mainHandler = Handler(Looper.getMainLooper())
    private var lastAcceptedTimestamp = 0L

    override fun onServiceConnected() {
        super.onServiceConnected()
        Log.d(TAG, "Accessibility Service Connected & Ready for Orders")
        WakeLockManager.acquireCpuKeepAwake(this)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (!isServiceRunning || event == null) return

        val packageName = event.packageName?.toString() ?: return
        if (packageName != RAPIDO_PACKAGE) return

        val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
        if (!powerManager.isInteractive) {
            Log.d(TAG, "Phone is in SLEEP MODE! Waking up screen immediately for incoming order...")
            WakeLockManager.wakeUpScreen(this, 15000)
        }

        val rootNode = rootInActiveWindow ?: return

        try {
            inspectAndProcessRidePopup(rootNode)
        } finally {
            rootNode.recycle()
        }
    }

    private fun inspectAndProcessRidePopup(root: AccessibilityNodeInfo) {
        val now = System.currentTimeMillis()
        if (now - lastAcceptedTimestamp < 2000) return

        val acceptNodes = root.findAccessibilityNodeInfosByText("Accept")
        if (acceptNodes.isEmpty()) return

        val acceptButtonNode = acceptNodes[0]

        val prefs = FilterPreferences(this)
        val minFare = prefs.getMinFare()
        val maxPickupKm = prefs.getMaxPickupKm()
        val allowShare = prefs.getAllowShareRide()

        val screenTextList = mutableListOf<String>()
        collectAllText(root, screenTextList)
        val fullContent = screenTextList.joinToString(" ")

        val isShareRide = fullContent.contains("Share", ignoreCase = true) ||
                          fullContent.contains("Pool", ignoreCase = true)

        if (isShareRide && !allowShare) {
            Log.d(TAG, "Order is Share ride, but Share filter is OFF. Ignored.")
            return
        }

        val fare = extractFare(screenTextList)
        if (fare != null && fare < minFare) {
            Log.d(TAG, "Fare ₹$fare is less than minimum threshold ₹$minFare. Ignored.")
            return
        }

        val pickupDistance = extractPickupDistance(screenTextList)
        if (pickupDistance != null && pickupDistance > maxPickupKm) {
            Log.d(TAG, "Pickup $pickupDistance km exceeds maximum $maxPickupKm km. Ignored.")
            return
        }

        val delayMs = prefs.getAutoAcceptDelayMs()
        mainHandler.postDelayed({
            WakeLockManager.wakeUpScreen(this, 8000)
            performAcceptClick(acceptButtonNode)
            lastAcceptedTimestamp = System.currentTimeMillis()
            Log.d(TAG, "SUCCESS: Auto-accepted order! Fare: ₹$fare, Pickup: $pickupDistance km")
        }, delayMs)
    }

    private fun performAcceptClick(node: AccessibilityNodeInfo) {
        if (node.isClickable) {
            val clicked = node.performAction(AccessibilityNodeInfo.ACTION_CLICK)
            if (clicked) {
                Log.d(TAG, "Clicked Accept button via ACTION_CLICK")
                return
            }
        }

        val bounds = Rect()
        node.getBoundsInScreen(bounds)
        val clickX = bounds.exactCenterX()
        val clickY = bounds.exactCenterY()

        val clickPath = Path().apply {
            moveTo(clickX, clickY)
        }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(clickPath, 0, 50))
            .build()

        dispatchGesture(gesture, null, null)
        Log.d(TAG, "Clicked Accept button via dispatchGesture tap at ($clickX, $clickY)")
    }

    private fun extractFare(texts: List<String>): Int? {
        val pattern = Pattern.compile("₹\\s*(\\d+)")
        for (text in texts) {
            val matcher = pattern.matcher(text)
            if (matcher.find()) {
                return matcher.group(1)?.toIntOrNull()
            }
        }
        return null
    }

    private fun extractPickupDistance(texts: List<String>): Double? {
        val pattern = Pattern.compile("(\\d+(?:\\.\\d+)?)\\s*km", Pattern.CASE_INSENSITIVE)
        for (text in texts) {
            val matcher = pattern.matcher(text)
            if (matcher.find()) {
                return matcher.group(1)?.toDoubleOrNull()
            }
        }
        return null
    }

    private fun collectAllText(node: AccessibilityNodeInfo?, outList: MutableList<String>) {
        if (node == null) return
        node.text?.toString()?.takeIf { it.isNotBlank() }?.let { outList.add(it) }
        node.contentDescription?.toString()?.takeIf { it.isNotBlank() }?.let { outList.add(it) }
        for (i in 0 until node.childCount) {
            collectAllText(node.getChild(i), outList)
        }
    }

    override fun onInterrupt() {
        Log.w(TAG, "Accessibility Service Interrupted")
        WakeLockManager.releaseWakeLock()
    }

    override fun onDestroy() {
        super.onDestroy()
        WakeLockManager.releaseWakeLock()
    }
}
