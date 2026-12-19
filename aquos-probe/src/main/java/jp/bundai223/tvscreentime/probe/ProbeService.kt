package jp.bundai223.tvscreentime.probe

import android.accessibilityservice.AccessibilityService
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.util.Log
import android.view.Gravity
import android.view.KeyEvent
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class ProbeService : AccessibilityService() {
    companion object {
        private var connected = false
        private val trial = OverlayTrial()
        private const val TAG = "AquosProbe"
        private const val YOUTUBE = "com.google.android.youtube.tv"
        private const val OVERLAY_DURATION_MS = 15_000L

        internal fun armOverlay(): Boolean {
            if (!connected) return false
            trial.arm(SystemClock.elapsedRealtime(), SystemClock.uptimeMillis())
            Log.i(TAG, "overlay armed for ${OverlayTrial.ARM_DURATION_MS}ms")
            return true
        }
    }

    private val handler = Handler(Looper.getMainLooper())
    private val windows by lazy { getSystemService(WindowManager::class.java) }
    private val power by lazy { getSystemService(PowerManager::class.java) }
    private var overlay: LinearLayout? = null
    private val timeout = Runnable { hideOverlay("timeout") }
    private val screenState = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            Log.i(TAG, "screen action=${intent.action} interactive=${power.isInteractive}")
            if (intent.action == Intent.ACTION_SCREEN_OFF) {
                trial.cancel()
                hideOverlay("screen-off")
            }
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        if (!connected) {
            registerReceiver(screenState, IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_ON)
                addAction(Intent.ACTION_SCREEN_OFF)
            })
            connected = true
        }
        Log.i(TAG, "service connected interactive=${power.isInteractive}")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val source = event.packageName?.toString() ?: return
        val interactive = power.isInteractive
        Log.i(TAG, "window package=$source interactive=$interactive eventUptimeMs=${event.eventTime}")
        if (!interactive || (source == packageName && overlay != null)) return
        if (source != YOUTUBE) {
            hideOverlay("other-window")
        } else if (overlay == null) {
            val remainingMs = trial.consume(SystemClock.elapsedRealtime(), event.eventTime) ?: return
            showOverlay(remainingMs)
        }
    }

    // The probe also runs on API 29, where WindowInsetsController is unavailable.
    @Suppress("DEPRECATION")
    private fun showOverlay(remainingMs: Long) {
        val panel = object : LinearLayout(this) {
            override fun dispatchKeyEvent(event: KeyEvent): Boolean {
                if (event.keyCode == KeyEvent.KEYCODE_BACK) {
                    if (event.action == KeyEvent.ACTION_UP && !event.isCanceled) exitToHome("back")
                    return true
                }
                return super.dispatchKeyEvent(event)
            }
        }.apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.rgb(20, 20, 20))
        }
        panel.addView(TextView(this).apply {
            setText(R.string.overlay_title)
            setTextColor(Color.WHITE)
            textSize = 24f
        })
        val confirm = Button(this).apply {
            id = android.view.View.generateViewId()
            setText(R.string.check_focus)
            setOnClickListener {
                setText(R.string.focus_checked)
                Log.i(TAG, "overlay confirm")
            }
        }
        val home = Button(this).apply {
            id = android.view.View.generateViewId()
            setText(R.string.go_home)
            setOnClickListener { exitToHome("button") }
        }
        confirm.nextFocusDownId = home.id
        home.nextFocusUpId = confirm.id
        panel.addView(confirm)
        panel.addView(home)
        val layout = WindowManager.LayoutParams(
            MATCH_PARENT,
            MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or WindowManager.LayoutParams.FLAG_FULLSCREEN,
            PixelFormat.OPAQUE,
        )
        try {
            windows.addView(panel, layout)
        } catch (failure: WindowManager.BadTokenException) {
            Log.w(TAG, "overlay add rejected", failure)
            return
        }
        overlay = panel
        confirm.requestFocus()
        handler.postDelayed(
            timeout,
            minOf(OVERLAY_DURATION_MS, remainingMs),
        )
        Log.i(TAG, "overlay shown")
    }

    private fun exitToHome(reason: String) {
        hideOverlay(reason)
        Log.i(TAG, "global home dispatched=${performGlobalAction(GLOBAL_ACTION_HOME)}")
    }

    private fun hideOverlay(reason: String) {
        val panel = overlay ?: return
        overlay = null
        handler.removeCallbacks(timeout)
        windows.removeViewImmediate(panel)
        Log.i(TAG, "overlay hidden reason=$reason")
    }

    override fun onInterrupt() {
        trial.cancel()
        hideOverlay("interrupted")
    }

    override fun onDestroy() {
        if (connected) {
            unregisterReceiver(screenState)
            connected = false
            trial.cancel()
        }
        hideOverlay("destroyed")
        Log.i(TAG, "service destroyed")
        super.onDestroy()
    }
}
