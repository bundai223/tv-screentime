package jp.bundai223.tvscreentime

import android.accessibilityservice.AccessibilityService
import android.util.Log
import android.view.accessibility.AccessibilityEvent

class MonitorService : AccessibilityService() {
    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val packageName = event.packageName?.toString() ?: return
        Log.i(TAG, "window package=$packageName eventUptimeMs=${event.eventTime}")
    }

    override fun onInterrupt() = Unit

    private companion object {
        const val TAG = "TVScreenTime"
    }
}
