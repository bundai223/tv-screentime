package jp.bundai223.tvscreentime

import android.accessibilityservice.AccessibilityService
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import jp.bundai223.tvscreentime.core.ViewingProgressStore
import jp.bundai223.tvscreentime.core.ViewingState
import jp.bundai223.tvscreentime.core.ViewingRules
import jp.bundai223.tvscreentime.core.ViewingPolicy
import jp.bundai223.tvscreentime.core.ForegroundUsageTracker
import jp.bundai223.tvscreentime.core.LimitActivation
import jp.bundai223.tvscreentime.core.isResumeEventAfterScreenOff
import java.time.Duration
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId

class MonitorService : AccessibilityService() {
    private lateinit var progress: ViewingProgressStore
    private lateinit var ledger: jp.bundai223.tvscreentime.core.UsageLedger
    private var current: String? = null
    private var since: Instant? = null
    private var screenOn = true
    private var screenOffAt: Instant? = null
    private var overrideUntil: Instant? = null
    private val handler = Handler(Looper.getMainLooper())
    private val reevaluate = object : Runnable {
        override fun run() {
            val now = Instant.now()
            if (screenOn) current?.let { packageName ->
                val start = since ?: now
                val store = AndroidKeyValueStore(this@MonitorService)
                val policy = ViewingPolicy(
                    Duration.ofMinutes(store.get("policy.dailyLimitMinutes")?.toLongOrNull()?.coerceIn(1, 1440) ?: 60),
                    store.get("policy.quietStart")?.let { runCatching { LocalTime.parse(it) }.getOrNull() } ?: LocalTime.of(21, 0),
                    store.get("policy.quietEnd")?.let { runCatching { LocalTime.parse(it) }.getOrNull() } ?: LocalTime.of(7, 0),
                    ZoneId.systemDefault(),
                    store.get("policy.terrestrialNightOnly") == "true",
                )
                tracker.reevaluate(packageName, start, now, policy, ViewingState(
                    packageName, targetPackages(), TERRESTRIAL_PACKAGE, screenOn = true,
                    blocked = tracker.blocked, limitsEnabled = LimitActivation(store).isRequested(),
                    overrideUntil = overrideUntil,
                ))
                since = now
                progress.save(now, ledger, overrideUntil)
            }
            handler.postDelayed(this, 1_000)
        }
    }
    private val screenState = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val now = Instant.now()
            if (intent.action == Intent.ACTION_SCREEN_OFF) {
                since?.let { tracker.transition(current, it, now) }
                since = null
                current = null
                screenOn = false
                screenOffAt = now
            } else if (intent.action == Intent.ACTION_SCREEN_ON) {
                screenOn = true
                screenOffAt = null
            }
            progress.save(now, ledger, overrideUntil)
        }
    }

    override fun onServiceConnected() {
        progress = ViewingProgressStore(AndroidKeyValueStore(this), ZoneId.systemDefault())
        val restored = progress.restore(Instant.now())
        ledger = restored.ledger
        overrideUntil = restored.overrideUntil
        registerReceiver(screenState, IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
        })
        handler.postDelayed(reevaluate, 1_000)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val packageName = event.packageName?.toString() ?: return
        val now = Instant.now()
        if (!screenOn && screenOffAt?.let { isResumeEventAfterScreenOff(it, now) } == true) {
            screenOn = true
            screenOffAt = null
        }
        if (!screenOn) return
        since?.let { start -> tracker.transition(current, start, now) }
        current = packageName
        since = now
        tracker.blocked = packageName == this.packageName
        progress.save(now, ledger, overrideUntil)
        Log.i(TAG, "window package=$packageName eventUptimeMs=${event.eventTime}")
    }

    private fun targetPackages() = AndroidKeyValueStore(this).get("policy.targetApps").orEmpty().split(',').filter(String::isNotBlank).toSet()

    private val tracker by lazy { ForegroundUsageTracker(targetPackages(), ledger) }

    override fun onDestroy() {
        if (::ledger.isInitialized) {
            if (screenOn) since?.let { tracker.transition(current, it, Instant.now()) }
            progress.save(Instant.now(), ledger, overrideUntil)
        }
        handler.removeCallbacks(reevaluate)
        runCatching { unregisterReceiver(screenState) }
        super.onDestroy()
    }

    override fun onInterrupt() = Unit

    private companion object {
        const val TAG = "TVScreenTime"
        const val TERRESTRIAL_PACKAGE = "jp.co.sharp.av.android.aquostvapp"
    }
}
