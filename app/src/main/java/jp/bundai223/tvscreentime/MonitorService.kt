package jp.bundai223.tvscreentime

import android.accessibilityservice.AccessibilityService
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import jp.bundai223.tvscreentime.core.ViewingProgressStore
import jp.bundai223.tvscreentime.core.ViewingState
import jp.bundai223.tvscreentime.core.ViewingRules
import jp.bundai223.tvscreentime.core.ForegroundUsageTracker
import java.time.Instant
import java.time.ZoneId

class MonitorService : AccessibilityService() {
    private lateinit var progress: ViewingProgressStore
    private lateinit var ledger: jp.bundai223.tvscreentime.core.UsageLedger
    private var current: String? = null
    private var since: Instant? = null

    override fun onServiceConnected() {
        progress = ViewingProgressStore(AndroidKeyValueStore(this), ZoneId.systemDefault())
        ledger = progress.restore(Instant.now()).ledger
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val packageName = event.packageName?.toString() ?: return
        val now = Instant.now()
        since?.let { start -> tracker.transition(current, start, now) }
        current = packageName
        since = now
        tracker.blocked = packageName == this.packageName
        progress.save(now, ledger, null)
        Log.i(TAG, "window package=$packageName eventUptimeMs=${event.eventTime}")
    }

    private fun targetPackages() = AndroidKeyValueStore(this).get("policy.targetApps").orEmpty().split(',').filter(String::isNotBlank).toSet()

    private val tracker by lazy { ForegroundUsageTracker(targetPackages(), ledger) }

    override fun onDestroy() {
        if (::ledger.isInitialized) {
            since?.let { tracker.transition(current, it, Instant.now()) }
            progress.save(Instant.now(), ledger, null)
        }
        super.onDestroy()
    }

    override fun onInterrupt() = Unit

    private companion object {
        const val TAG = "TVScreenTime"
    }
}
