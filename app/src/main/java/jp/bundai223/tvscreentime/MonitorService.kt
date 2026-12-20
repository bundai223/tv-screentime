package jp.bundai223.tvscreentime

import android.accessibilityservice.AccessibilityService
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.graphics.PixelFormat
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.view.accessibility.AccessibilityEvent
import jp.bundai223.tvscreentime.core.BlockOverlayAction
import jp.bundai223.tvscreentime.core.BlockOverlayState
import jp.bundai223.tvscreentime.core.RuleDecision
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
import java.time.format.DateTimeFormatter

class MonitorService : AccessibilityService() {
    private lateinit var progress: ViewingProgressStore
    private lateinit var ledger: jp.bundai223.tvscreentime.core.UsageLedger
    private var current: String? = null
    private var since: Instant? = null
    private var screenOn = true
    private var screenOffAt: Instant? = null
    private var overrideUntil: Instant? = null
    private val blockOverlayState = BlockOverlayState()
    private var blockOverlay: View? = null
    private var blockMessage: TextView? = null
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
                val decision = tracker.reevaluate(packageName, start, now, policy, ViewingState(
                    packageName, targetPackages(), TERRESTRIAL_PACKAGE, screenOn = true,
                    blocked = tracker.blocked, limitsEnabled = LimitActivation(store).isRequested(),
                    overrideUntil = overrideUntil,
                ))
                updateBlockOverlay(decision)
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
        if (packageName == this.packageName && blockOverlay != null) return
        overrideUntil = progress.restore(now).overrideUntil
        since?.let { start -> tracker.transition(current, start, now) }
        current = packageName
        since = now
        tracker.blocked = packageName == this.packageName
        progress.save(now, ledger, overrideUntil)
        Log.i(TAG, "window package=$packageName eventUptimeMs=${event.eventTime}")
    }

    private fun targetPackages() = AndroidKeyValueStore(this).get("policy.targetApps").orEmpty().split(',').filter(String::isNotBlank).toSet()

    private fun updateBlockOverlay(decision: RuleDecision) {
        when (blockOverlayState.update(decision.reasons.isNotEmpty())) {
            BlockOverlayAction.SHOW -> showBlockOverlay(decision)
            BlockOverlayAction.UPDATE -> blockMessage?.text = blockText(decision)
            BlockOverlayAction.DISMISS -> removeBlockOverlay()
            BlockOverlayAction.NONE -> Unit
        }
    }

    private fun showBlockOverlay(decision: RuleDecision) {
        val message = TextView(this).apply {
            text = blockText(decision)
            textSize = 24f
            setTextColor(android.graphics.Color.WHITE)
            gravity = Gravity.CENTER
        }
        val home = Button(this).apply {
            text = "ホームへ戻る"
            isFocusable = true
            isFocusableInTouchMode = true
            setOnClickListener { goHome() }
            setOnKeyListener { _, keyCode, event ->
                if (keyCode == KeyEvent.KEYCODE_BACK && event.action == KeyEvent.ACTION_UP) {
                    goHome()
                    true
                } else false
            }
        }
        val temporaryOverride = Button(this).apply {
            text = "一時解除"
            isFocusable = true
            isFocusableInTouchMode = true
            setOnClickListener { openTemporaryOverride() }
        }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(48, 32, 48, 32)
            setBackgroundColor(android.graphics.Color.rgb(18, 24, 32))
            addView(message, LinearLayout.LayoutParams(-1, 0, 1f))
            addView(temporaryOverride, LinearLayout.LayoutParams(-2, -2))
            addView(home, LinearLayout.LayoutParams(-2, -2))
            isFocusable = true
            setOnKeyListener { _, keyCode, event ->
                if (keyCode == KeyEvent.KEYCODE_BACK && event.action == KeyEvent.ACTION_UP) {
                    goHome()
                    true
                } else false
            }
        }
        val window = getSystemService(WINDOW_SERVICE) as WindowManager
        window.addView(content, WindowManager.LayoutParams(
            -1, -1, WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply { gravity = Gravity.CENTER })
        blockOverlay = content
        blockMessage = message
        temporaryOverride.requestFocus()
    }

    private fun openTemporaryOverride() {
        val now = Instant.now()
        since?.let { tracker.transition(current, it, now) }
        current = packageName
        since = now
        tracker.blocked = false
        updateBlockOverlay(RuleDecision(emptySet(), null))
        startActivity(Intent(this, MainActivity::class.java)
            .putExtra(MainActivity.EXTRA_TEMPORARY_OVERRIDE, true)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP))
    }

    private fun blockText(decision: RuleDecision): String {
        val reasons = decision.reasons.map {
            when (it) {
                jp.bundai223.tvscreentime.core.BlockReason.DAILY_LIMIT -> "1日の上限に達しました"
                jp.bundai223.tvscreentime.core.BlockReason.QUIET_HOURS -> "夜間の視聴時間です"
            }
        }.joinToString("\n")
        val release = decision.releaseAt?.atZone(ZoneId.systemDefault())
            ?.format(DateTimeFormatter.ofPattern("yyyy/MM/dd HH:mm")) ?: ""
        return "$reasons\n\n視聴可能になる時刻: $release"
    }

    private fun removeBlockOverlay() {
        blockOverlay?.let { (getSystemService(WINDOW_SERVICE) as WindowManager).removeView(it) }
        blockOverlay = null
        blockMessage = null
    }

    private fun goHome() {
        startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    private val tracker by lazy { ForegroundUsageTracker(targetPackages(), ledger) }

    override fun onDestroy() {
        if (::ledger.isInitialized) {
            if (screenOn) since?.let { tracker.transition(current, it, Instant.now()) }
            progress.save(Instant.now(), ledger, overrideUntil)
        }
        handler.removeCallbacks(reevaluate)
        if (blockOverlayState.stop() == BlockOverlayAction.DISMISS) removeBlockOverlay()
        runCatching { unregisterReceiver(screenState) }
        super.onDestroy()
    }

    override fun onInterrupt() = Unit

    private companion object {
        const val TAG = "TVScreenTime"
        const val TERRESTRIAL_PACKAGE = "jp.co.sharp.av.android.aquostvapp"
    }
}
