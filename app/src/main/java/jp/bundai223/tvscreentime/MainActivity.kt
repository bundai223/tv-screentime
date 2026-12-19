package jp.bundai223.tvscreentime

import android.app.Activity
import android.os.Bundle
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.EditText
import android.widget.TextView
import jp.bundai223.tvscreentime.core.LimitActivation
import jp.bundai223.tvscreentime.core.SetupRequirement
import jp.bundai223.tvscreentime.core.SetupState

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val store = AndroidKeyValueStore(this)
        val setup = SetupState(
            credentialsReady = store.get("setup.credentialsReady") == "true",
            targetAppsReady = store.get("setup.targetAppsReady") == "true",
            scheduleConfirmed = store.get("setup.scheduleConfirmed") == "true",
            accessibilityEnabled = android.provider.Settings.Secure.getInt(
                contentResolver, android.provider.Settings.Secure.ACCESSIBILITY_ENABLED, 0,
            ) == 1,
        )
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(48, 32, 48, 32)
        }
        root.addView(TextView(this).apply {
            text = "初回セットアップ"
            textSize = 30f
        })
        val dailyLimit = EditText(this).apply {
            val saved = store.get("policy.dailyLimitMinutes")?.toIntOrNull()?.takeIf { it in 1..1440 } ?: 60
            setText(saved.toString())
            hint = "日次上限（1〜1440分）"
            textSize = 20f
            isFocusable = true
            isFocusableInTouchMode = true
            setSingleLine(true)
            setOnKeyListener { _, keyCode, event ->
                if (event.action == KeyEvent.ACTION_UP && (keyCode == KeyEvent.KEYCODE_DPAD_CENTER || keyCode == KeyEvent.KEYCODE_ENTER)) {
                    val minutes = text.toString().toIntOrNull()
                    if (minutes != null && minutes in 1..1440) {
                        store.put("policy.dailyLimitMinutes", minutes.toString())
                        store.put("setup.scheduleConfirmed", "true")
                        error = null
                        setText("$minutes")
                        setSelection(text.length)
                    } else error = "1〜1440分で入力してください"
                    true
                } else false
            }
        }
        root.addView(dailyLimit)
        root.addView(TextView(this).apply {
            text = "夜間制限 21:00〜翌07:00"
            textSize = 20f
        })
        val labels = mapOf(
            SetupRequirement.PASSCODE_AND_RECOVERY to "パスコードと復旧コード",
            SetupRequirement.TARGET_APPS to "対象アプリ",
            SetupRequirement.VIEWING_SCHEDULE to "上限と夜間帯",
            SetupRequirement.ACCESSIBILITY to "アクセシビリティ",
        )
        labels.forEach { (requirement, label) ->
            val done = setup.completion.getValue(requirement)
            root.addView(TextView(this).apply {
                text = "${if (done) "✓ 完了" else "○ 未完了"}　$label"
                textSize = 22f
                isFocusable = !done
                isFocusableInTouchMode = !done
                setPadding(16, 14, 16, 14)
                if (!done) setOnClickListener { /* 設定入力は別作業 */ }
            })
        }
        val activation = TextView(this).apply {
            text = if (setup.ready) "制限をオンにする" else "すべての項目を完了してください"
            textSize = 22f
            isFocusable = setup.ready
            isFocusableInTouchMode = setup.ready
            setPadding(16, 18, 16, 18)
            setOnClickListener { LimitActivation(store).setRequested(true, setup) }
        }
        root.addView(activation)
        setContentView(root, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        dailyLimit.requestFocus()
    }
}
