package jp.bundai223.tvscreentime

import android.app.Activity
import android.os.Bundle
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.EditText
import android.widget.TimePicker
import android.widget.Switch
import android.widget.TextView
import jp.bundai223.tvscreentime.core.LimitActivation
import jp.bundai223.tvscreentime.core.SetupRequirement
import jp.bundai223.tvscreentime.core.SetupState
import jp.bundai223.tvscreentime.core.PasscodeCredential
import android.text.InputType

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val store = AndroidKeyValueStore(this)
        val setup = SetupState(
            credentialsReady = PasscodeCredential(store).isSet(),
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
        val credential = PasscodeCredential(store)
        if (!credential.isSet()) {
            val first = passcodeInput("パスコード（4〜6桁）")
            val confirmation = passcodeInput("パスコードを再入力")
            root.addView(first)
            root.addView(confirmation)
            val savePasscode = TextView(this).apply {
                text = "パスコードを設定"
                textSize = 22f
                isFocusable = true
                isFocusableInTouchMode = true
                setOnClickListener {
                    val code = first.text.toString()
                    when {
                        !code.matches(Regex("[0-9]{4,6}")) -> first.error = "4〜6桁の数字を入力してください"
                        code != confirmation.text.toString() -> confirmation.error = "入力が一致しません"
                        credential.set(code) -> {
                            first.text?.clear()
                            confirmation.text?.clear()
                            first.visibility = View.GONE
                            confirmation.visibility = View.GONE
                            visibility = View.GONE
                            root.findViewWithTag<TextView>("credential-status")?.text = "✓ 完了　パスコード"
                        }
                    }
                }
            }
            root.addView(savePasscode)
            root.addView(TextView(this).apply {
                tag = "credential-status"
                text = "○ 未完了　パスコード"
                textSize = 22f
            })
        } else {
            root.addView(TextView(this).apply {
                text = "✓ 完了　パスコード"
                textSize = 22f
            })
        }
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
        val quietStart = makeTimePicker(store, "policy.quietStart", 21, 0, "夜間制限 開始")
        val quietEnd = makeTimePicker(store, "policy.quietEnd", 7, 0, "夜間制限 終了（翌日）")
        root.addView(quietStart)
        root.addView(quietEnd)
        val terrestrialNightOnly = Switch(this).apply {
            text = "地上波にも夜間制限を適用（日次上限の対象外）"
            textSize = 20f
            isFocusable = true
            isFocusableInTouchMode = true
            isChecked = store.get("policy.terrestrialNightOnly") == "true"
            setOnCheckedChangeListener { _, checked ->
                store.put("policy.terrestrialNightOnly", checked.toString())
            }
        }
        root.addView(terrestrialNightOnly)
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

    private fun passcodeInput(label: String) = EditText(this).apply {
        hint = label
        inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
        isFocusable = true
        isFocusableInTouchMode = true
        setSingleLine(true)
    }

    private fun makeTimePicker(
        store: AndroidKeyValueStore,
        key: String,
        defaultHour: Int,
        defaultMinute: Int,
        label: String,
    ): LinearLayout {
        val saved = store.get(key)?.split(":")?.mapNotNull(String::toIntOrNull)
            ?.takeIf { it.size == 2 && it[0] in 0..23 && it[1] in 0..59 }
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            addView(TextView(this@MainActivity).apply { text = label; textSize = 20f })
            addView(TimePicker(this@MainActivity).apply {
                setIs24HourView(true)
                hour = saved?.get(0) ?: defaultHour
                minute = saved?.get(1) ?: defaultMinute
                setOnTimeChangedListener { _, h, m ->
                    store.put(key, "%02d:%02d".format(h, m))
                    store.put("setup.scheduleConfirmed", "true")
                }
            })
        }
    }
}
