package jp.bundai223.tvscreentime

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.widget.ScrollView
import android.widget.LinearLayout
import android.widget.EditText
import android.widget.TimePicker
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import jp.bundai223.tvscreentime.core.LimitActivation
import jp.bundai223.tvscreentime.core.SetupRequirement
import jp.bundai223.tvscreentime.core.SetupState
import jp.bundai223.tvscreentime.core.PasscodeCredential
import jp.bundai223.tvscreentime.core.RecoveryCodeCredential
import android.text.InputType
import jp.bundai223.tvscreentime.core.PasscodeAttemptLimiter
import jp.bundai223.tvscreentime.core.TargetAppSelection
import jp.bundai223.tvscreentime.core.AccessibilityMonitorStatus
import jp.bundai223.tvscreentime.core.ViewingProgressStore
import jp.bundai223.tvscreentime.core.ViewingRules
import jp.bundai223.tvscreentime.core.HomeUsageSummary
import java.time.Duration
import java.time.Instant
import java.time.ZoneId

class MainActivity : Activity() {
    companion object {
        const val EXTRA_TEMPORARY_OVERRIDE = "jp.bundai223.tvscreentime.TEMPORARY_OVERRIDE"
    }

    private val handler = Handler(Looper.getMainLooper())
    private var returningFromAccessibilitySettings = false
    private var usageSummary: TextView? = null

    override fun onResume() {
        super.onResume()
        if (returningFromAccessibilitySettings) {
            returningFromAccessibilitySettings = false
            recreate()
            return
        }
        usageSummary?.let { renderUsageSummary(it) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val store = AndroidKeyValueStore(this)
        val credential = PasscodeCredential(store)
        val recoveryCode = RecoveryCodeCredential(store)
        fun currentSetupState() = SetupState(
            credentialsReady = credential.isSet() && recoveryCode.isIssued(),
            targetAppsReady = TargetAppSelection.hasInstalledTarget(
                store.get("policy.targetApps").orEmpty().split(',').filter(String::isNotBlank),
                selectableApps().map { it.first }, packageName,
            ),
            scheduleConfirmed = store.get("setup.scheduleConfirmed") == "true",
            accessibilityEnabled = ownMonitoringServiceEnabled(),
        )
        val setup = currentSetupState()
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.TOP
            setPadding(48, 32, 48, 32)
        }
        root.addView(TextView(this).apply {
            text = "スクリーンタイム"
            textSize = 30f
        })
        root.addView(TextView(this).apply {
            text = "今日の使用状況"
            textSize = 24f
            setPadding(0, 18, 0, 4)
        })
        usageSummary = TextView(this).apply { textSize = 20f }
        root.addView(usageSummary)
        renderUsageSummary(usageSummary!!)
        root.addView(TextView(this).apply {
            text = if (ownMonitoringServiceEnabled()) "アクセシビリティ設定を開く" else "監視を再開する（アクセシビリティ設定）"
            textSize = 20f
            isFocusable = true
            isFocusableInTouchMode = true
            setPadding(16, 14, 16, 14)
            setOnClickListener { openAccessibilitySettings() }
        })
        root.addView(TextView(this).apply {
            text = "セットアップと設定"
            textSize = 24f
            setPadding(0, 18, 0, 4)
        })
        val limiter = PasscodeAttemptLimiter(store)
        fun displayRecoveryCode(code: String) {
            showRecoveryCode(code) {
                recoveryCode.confirmDisplayed()
                recreate()
            }
        }
        fun requestRecoveryCode() {
            val pending = recoveryCode.pendingCode()
            if (pending != null) {
                displayRecoveryCode(pending)
            } else if (!recoveryCode.isIssued()) {
                authenticate(credential, limiter) {
                    recoveryCode.issue()?.let(::displayRecoveryCode)
                }
            }
        }
        if (!credential.isSet()) {
            val first = passcodeInput("パスコード（4〜6桁）").apply { tag = "first-passcode" }
            val confirmation = passcodeInput("パスコードを再入力").apply { tag = "confirm-passcode" }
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
                            recoveryCode.issue()?.let(::displayRecoveryCode)
                        }
                    }
                }
            }
            root.addView(savePasscode)
            root.addView(TextView(this).apply {
                tag = "credential-status"
                text = "○ 未完了　パスコードと復旧コード"
                textSize = 22f
            })
        } else {
            root.addView(TextView(this).apply {
                text = if (recoveryCode.isIssued()) "✓ 完了　パスコードと復旧コード" else "○ 未完了　復旧コード"
                textSize = 22f
            })
        }
        root.addView(TextView(this).apply {
            text = if (recoveryCode.isIssued()) "復旧コードは発行済み" else "復旧コードを発行"
            textSize = 20f
            isFocusable = true
            isFocusableInTouchMode = true
            setPadding(16, 14, 16, 14)
            setOnClickListener { requestRecoveryCode() }
        })
        root.addView(TextView(this).apply {
            text = "復旧コードでパスコードを再設定"
            textSize = 20f
            isFocusable = true
            isFocusableInTouchMode = true
            setPadding(16, 14, 16, 14)
            setOnClickListener { showPasscodeReset(recoveryCode, credential, limiter) }
        })
        root.addView(TextView(this).apply {
            text = "パスコードを変更"
            textSize = 20f
            isFocusable = true
            isFocusableInTouchMode = true
            setPadding(16, 14, 16, 14)
            setOnClickListener { authenticate(credential, limiter) { showPasscodeChange(credential) } }
        })
        if (credential.isSet()) {
            root.addView(TextView(this).apply {
                text = "視聴制限を一時解除"
                textSize = 20f
                isFocusable = true
                isFocusableInTouchMode = true
                setPadding(16, 14, 16, 14)
                setOnClickListener { showTemporaryOverride(store, credential, limiter) }
            })
        }
        var scheduleRow: TextView? = null
        var activationSwitch: Switch? = null
        fun markScheduleComplete() {
            scheduleRow?.apply {
                text = "✓ 完了　上限と夜間帯"
                isFocusable = false
                isFocusableInTouchMode = false
            }
            activationSwitch?.text = if (currentSetupState().ready) "視聴制限" else "視聴制限（未完了項目があります）"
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
                        val apply = {
                            store.put("policy.dailyLimitMinutes", minutes.toString())
                            store.put("setup.scheduleConfirmed", "true")
                            markScheduleComplete()
                            error = null
                            setText("$minutes")
                            setSelection(text.length)
                        }
                        if (credential.isSet()) {
                            val previous = store.get("policy.dailyLimitMinutes")?.toIntOrNull()
                                ?.takeIf { it in 1..1440 } ?: 60
                            authenticate(credential, limiter, onCancelled = {
                                setText(previous.toString())
                                setSelection(text.length)
                            }) { apply() }
                        } else apply()
                    } else error = "1〜1440分で入力してください"
                    true
                } else false
            }
        }
        root.addView(dailyLimit)
        val quietStart = makeTimePicker(store, credential, limiter, "policy.quietStart", 21, 0, "夜間制限 開始", ::markScheduleComplete)
        val quietEnd = makeTimePicker(store, credential, limiter, "policy.quietEnd", 7, 0, "夜間制限 終了（翌日）", ::markScheduleComplete)
        root.addView(quietStart)
        root.addView(quietEnd)
        val terrestrialNightOnly = Switch(this).apply {
            text = "地上波にも夜間制限を適用（日次上限の対象外）"
            textSize = 20f
            isFocusable = true
            isFocusableInTouchMode = true
            isChecked = store.get("policy.terrestrialNightOnly") == "true"
            var reverting = false
            setOnCheckedChangeListener { _, checked ->
                if (reverting) return@setOnCheckedChangeListener
                if (credential.isSet()) {
                    reverting = true
                    isChecked = !checked
                    reverting = false
                    authenticate(credential, limiter) {
                        reverting = true
                        isChecked = checked
                        reverting = false
                        store.put("policy.terrestrialNightOnly", checked.toString())
                    }
                } else store.put("policy.terrestrialNightOnly", checked.toString())
            }
        }
        root.addView(terrestrialNightOnly)
        val appSelection = TextView(this).apply {
            val count = store.get("policy.targetApps").orEmpty().split(',').count(String::isNotBlank)
            text = "対象アプリを選択（${count}件）"
            textSize = 22f
            isFocusable = true
            isFocusableInTouchMode = true
            setPadding(16, 14, 16, 14)
            setOnClickListener { showAppSelector(store, credential, limiter) }
        }
        root.addView(appSelection)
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
                if (requirement == SetupRequirement.VIEWING_SCHEDULE) scheduleRow = this
                if (!done) setOnClickListener {
                    when (requirement) {
                        SetupRequirement.PASSCODE_AND_RECOVERY -> {
                            if (credential.isSet()) {
                                requestRecoveryCode()
                            } else {
                                root.findViewWithTag<EditText>("first-passcode")?.requestFocus()
                            }
                        }
                        SetupRequirement.TARGET_APPS -> showAppSelector(store, credential, limiter)
                        SetupRequirement.VIEWING_SCHEDULE -> dailyLimit.requestFocus()
                        SetupRequirement.ACCESSIBILITY -> openAccessibilitySettings()
                    }
                }
            })
        }
        val activation = Switch(this).apply {
            text = if (setup.ready) "視聴制限" else "視聴制限（未完了項目があります）"
            textSize = 22f
            isFocusable = true
            isFocusableInTouchMode = true
            isChecked = LimitActivation(store).isRequested()
            isEnabled = true
            var reverting = false
            setOnCheckedChangeListener { _, checked ->
                if (reverting) return@setOnCheckedChangeListener
                reverting = true
                isChecked = !checked
                reverting = false
                val apply = {
                    if (LimitActivation(store).setRequested(checked, currentSetupState())) {
                        reverting = true
                        isChecked = checked
                        reverting = false
                    }
                }
                if (credential.isSet()) authenticate(credential, limiter) { apply() } else apply()
            }
        }
        activationSwitch = activation
        root.addView(activation)
        val setupInputs = listOfNotNull(
            root.findViewWithTag<EditText>("first-passcode"),
            root.findViewWithTag<EditText>("confirm-passcode"),
        )
        root.addView(createNumericKeypad(setupInputs + dailyLimit))
        setContentView(ScrollView(this).apply { isFillViewport = true; addView(root) },
            ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        dailyLimit.requestFocus()
        recoveryCode.pendingCode()?.let(::displayRecoveryCode)
        if (intent.hasExtra(EXTRA_TEMPORARY_OVERRIDE)) {
            intent.removeExtra(EXTRA_TEMPORARY_OVERRIDE)
            openTemporaryOverride()
        }
    }

    private fun renderUsageSummary(view: TextView) {
        val store = AndroidKeyValueStore(this)
        val now = Instant.now()
        val zone = ZoneId.systemDefault()
        val restored = ViewingProgressStore(store, zone).restore(now)
        val used = restored.ledger.total(now.atZone(zone).toLocalDate())
        val limit = Duration.ofMinutes(store.get("policy.dailyLimitMinutes")?.toLongOrNull()?.coerceIn(1, 1440) ?: 60)
        val monitoringEnabled = ownMonitoringServiceEnabled()
        val setup = SetupState(
            credentialsReady = PasscodeCredential(store).isSet() && RecoveryCodeCredential(store).isIssued(),
            targetAppsReady = TargetAppSelection.hasInstalledTarget(
                store.get("policy.targetApps").orEmpty().split(',').filter(String::isNotBlank),
                selectableApps().map { it.first }, packageName,
            ),
            scheduleConfirmed = store.get("setup.scheduleConfirmed") == "true",
            accessibilityEnabled = monitoringEnabled,
        )
        val summary = HomeUsageSummary(used, limit, monitoringEnabled, LimitActivation(store).isEffective(setup))
        fun minutes(duration: Duration) = "${duration.toMinutes()}分"
        view.text = buildString {
            append("使用時間 ${minutes(summary.used)}\n日次上限 ${minutes(summary.limit)}\n残り ${minutes(summary.remaining)}\n${summary.restrictionStatus}")
            summary.recoveryGuidance?.let { append("\n$it") }
        }
    }

    private fun openAccessibilitySettings() {
        runCatching {
            returningFromAccessibilitySettings = true
            startActivity(Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }.onFailure { returningFromAccessibilitySettings = false }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.hasExtra(EXTRA_TEMPORARY_OVERRIDE)) {
            intent.removeExtra(EXTRA_TEMPORARY_OVERRIDE)
            openTemporaryOverride()
        }
    }

    private fun openTemporaryOverride() {
        val store = AndroidKeyValueStore(this)
        showTemporaryOverride(store, PasscodeCredential(store), PasscodeAttemptLimiter(store)) { finish() }
    }

    private fun passcodeInput(label: String) = EditText(this).apply {
        hint = label
        inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
        isFocusable = true
        isFocusableInTouchMode = true
        setSingleLine(true)
    }

    private fun ownMonitoringServiceEnabled(): Boolean {
        val enabled = android.provider.Settings.Secure.getString(
            contentResolver, android.provider.Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
        ).orEmpty().split(':')
        val expected = android.content.ComponentName(packageName, "$packageName.MonitorService").flattenToString()
        return AccessibilityMonitorStatus.isOwnMonitorEnabled(enabled, expected)
    }

    private fun createNumericKeypad(inputs: List<EditText>): LinearLayout {
        var activeInput = inputs.firstOrNull()
        inputs.forEach { input -> input.setOnFocusChangeListener { _, focused -> if (focused) activeInput = input } }
        val keypad = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(0, 12, 0, 12)
        }
        listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf("消去", "0", "⌫")).forEach { keys ->
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
            keys.forEach { key ->
                val button = TextView(this).apply {
                    text = key
                    textSize = 24f
                    gravity = Gravity.CENTER
                    isFocusable = true
                    isFocusableInTouchMode = true
                    contentDescription = when (key) { "消去" -> "入力を消去"; "⌫" -> "一桁削除"; else -> key }
                    setPadding(24, 18, 24, 18)
                    setOnClickListener {
                        val field = activeInput ?: return@setOnClickListener
                        if (!field.isEnabled) return@setOnClickListener
                        val start = field.selectionStart.coerceAtLeast(0)
                        val end = field.selectionEnd.coerceAtLeast(start)
                        val old = field.text.toString()
                        val updated = when (key) {
                            "消去" -> ""
                            "⌫" -> if (start != end) old.removeRange(start, end) else if (start > 0) old.removeRange(start - 1, start) else old
                            else -> old.replaceRange(start, end, key)
                        }
                        field.setText(updated)
                        val cursor = when (key) {
                            "消去" -> 0
                            "⌫" -> if (start != end) start else (start - 1).coerceAtLeast(0)
                            else -> start + 1
                        }
                        field.setSelection(cursor.coerceIn(0, updated.length))
                        field.requestFocus()
                    }
                }
                row.addView(button, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            }
            keypad.addView(row, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        }
        return keypad
    }

    @Suppress("DEPRECATION")
    private fun selectableApps(): List<Pair<String, String>> {
        val intents = listOf(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER),
        )
        return intents.flatMap { intent -> packageManager.queryIntentActivities(intent, 0) }
            .mapNotNull { info ->
                val appPackage = info.activityInfo?.packageName ?: return@mapNotNull null
                if (!TargetAppSelection.selectable(appPackage, packageName)) return@mapNotNull null
                appPackage to info.loadLabel(packageManager).toString()
            }
            .distinctBy { it.first }
            .sortedBy { it.second.lowercase() }
    }

    @Suppress("DEPRECATION")
    private fun showAppSelector(
        store: AndroidKeyValueStore,
        credential: PasscodeCredential,
        limiter: PasscodeAttemptLimiter,
    ) {
        val apps = selectableApps()
        if (apps.isEmpty()) {
            AlertDialog.Builder(this).setMessage("選択できるアプリがありません").setPositiveButton("閉じる", null).show()
            return
        }
        val availablePackages = apps.map { it.first }.toSet()
        val selected = store.get("policy.targetApps").orEmpty().split(',')
            .filter { it in availablePackages }.toMutableSet()
        val checked = BooleanArray(apps.size) { apps[it].first in selected }
        AlertDialog.Builder(this)
            .setTitle("対象アプリを選択")
            .setMultiChoiceItems(apps.map { it.second }.toTypedArray(), checked) { _, which, isChecked ->
                if (isChecked) selected.add(apps[which].first) else selected.remove(apps[which].first)
            }
            .setPositiveButton("保存", null)
            .setNegativeButton("キャンセル", null)
            .create().also { dialog ->
                dialog.setOnShowListener {
                    dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                        if (selected.isEmpty()) {
                            Toast.makeText(this, "1つ以上のアプリを選んでください", Toast.LENGTH_SHORT).show()
                            return@setOnClickListener
                        }
                        val apply = {
                            store.put("policy.targetApps", selected.sorted().joinToString(","))
                            store.put("setup.targetAppsReady", "true")
                            dialog.dismiss()
                            recreate()
                        }
                        if (credential.isSet()) authenticate(credential, limiter) { apply() } else apply()
                    }
                }
            }.show()
    }

    private fun makeTimePicker(
        store: AndroidKeyValueStore,
        credential: PasscodeCredential,
        limiter: PasscodeAttemptLimiter,
        key: String,
        defaultHour: Int,
        defaultMinute: Int,
        label: String,
        onSaved: () -> Unit,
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
                var reverting = false
                setOnTimeChangedListener { _, h, m ->
                    if (reverting) return@setOnTimeChangedListener
                    val previous = store.get(key)?.split(":")?.mapNotNull(String::toIntOrNull)
                        ?.takeIf { it.size == 2 && it[0] in 0..23 && it[1] in 0..59 }
                        ?: listOf(defaultHour, defaultMinute)
                    val apply = {
                        store.put(key, "%02d:%02d".format(h, m))
                        store.put("setup.scheduleConfirmed", "true")
                        onSaved()
                        reverting = true
                        hour = h
                        minute = m
                        reverting = false
                    }
                    reverting = true
                    hour = previous[0]
                    minute = previous[1]
                    reverting = false
                    if (credential.isSet()) authenticate(credential, limiter) { apply() } else apply()
                }
            })
        }
    }

    private fun authenticate(
        credential: PasscodeCredential,
        limiter: PasscodeAttemptLimiter,
        onCancelled: () -> Unit = {},
        onAuthenticated: () -> Unit,
    ) {
        val input = EditText(this).apply {
            hint = "パスコード（4〜6桁）"
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
            isFocusable = true
            isFocusableInTouchMode = true
            setSingleLine(true)
        }
        val dialog = AlertDialog.Builder(this)
            .setTitle("設定変更の認証")
            .setMessage("パスコードを入力してください")
            .setView(LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(32, 8, 32, 0)
                addView(input)
                addView(createNumericKeypad(listOf(input)))
            })
            .setPositiveButton("認証", null)
            .setNegativeButton("キャンセル", null)
            .create()
        dialog.setOnShowListener {
            val button = dialog.getButton(AlertDialog.BUTTON_POSITIVE)
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setOnClickListener { dialog.cancel() }
            val message = dialog.findViewById<TextView>(android.R.id.message)
            val tick = object : Runnable {
                override fun run() {
                    val remaining = limiter.remainingMillis()
                    if (remaining > 0L && dialog.isShowing) {
                        message?.text = "入力停止中です。再入力まで ${((remaining + 999) / 1000)} 秒"
                        input.isEnabled = false
                        button.isEnabled = false
                        handler.postDelayed(this, 250L)
                    } else if (dialog.isShowing) {
                        message?.text = "パスコードを入力してください"
                        input.isEnabled = true
                        button.isEnabled = true
                        input.requestFocus()
                    }
                }
            }
            button.setOnClickListener {
                if (limiter.remainingMillis() > 0L) {
                    tick.run()
                } else if (credential.verify(input.text.toString())) {
                    limiter.recordSuccess()
                    handler.removeCallbacks(tick)
                    dialog.dismiss()
                    onAuthenticated()
                } else {
                    input.text?.clear()
                    val remaining = limiter.recordFailure()
                    if (remaining > 0L) {
                        tick.run()
                    } else {
                        message?.text = "パスコードが違います。もう一度入力してください"
                        input.error = "不一致"
                        input.requestFocus()
                    }
                }
            }
            tick.run()
            input.requestFocus()
        }
        dialog.setOnDismissListener { handler.removeCallbacksAndMessages(null) }
        dialog.setOnCancelListener { onCancelled() }
        dialog.show()
    }

    private fun showTemporaryOverride(
        store: AndroidKeyValueStore,
        credential: PasscodeCredential,
        limiter: PasscodeAttemptLimiter,
        onFinished: () -> Unit = {},
    ) {
        authenticate(credential, limiter, onCancelled = onFinished) {
            val choices = listOf(
                "15分" to Duration.ofMinutes(15),
                "30分" to Duration.ofMinutes(30),
                "1時間" to Duration.ofHours(1),
                "その日は無制限" to null,
            )
            val dialog = AlertDialog.Builder(this)
                .setTitle("一時解除の時間")
                .setItems(choices.map { it.first }.toTypedArray()) { _, which ->
                    val now = Instant.now()
                    val zone = ZoneId.systemDefault()
                    val progress = ViewingProgressStore(store, zone).restore(now)
                    val until = ViewingRules.overrideUntil(now, choices[which].second, zone)
                    ViewingProgressStore(store, zone).save(now, progress.ledger, until)
                    Toast.makeText(this, "${choices[which].first}解除しました", Toast.LENGTH_SHORT).show()
                    onFinished()
                }
                .setNegativeButton("キャンセル", null)
                .create()
            dialog.setOnCancelListener { onFinished() }
            dialog.setOnShowListener {
                dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setOnClickListener { dialog.cancel() }
            }
            dialog.show()
        }
    }

    private fun showRecoveryCode(code: String, onAcknowledged: () -> Unit) {
        AlertDialog.Builder(this)
            .setTitle("復旧コードを保存してください")
            .setMessage("このコードはこの画面を閉じると再表示できません。安全な場所に保存してください。\n\n$code")
            .setCancelable(false)
            .setPositiveButton("保存しました") { _, _ -> onAcknowledged() }
            .show()
    }

    private fun showPasscodeReset(
        recoveryCode: RecoveryCodeCredential,
        credential: PasscodeCredential,
        limiter: PasscodeAttemptLimiter,
    ) {
        val recoveryInput = passcodeInput("復旧コード（12桁）")
        recoveryInput.inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
        val newPasscode = passcodeInput("新しいパスコード（4〜6桁）")
        val confirmation = passcodeInput("新しいパスコードを再入力")
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 8, 32, 0)
            addView(recoveryInput)
            addView(newPasscode)
            addView(confirmation)
            addView(createNumericKeypad(listOf(recoveryInput, newPasscode, confirmation)))
        }
        val dialog = AlertDialog.Builder(this)
            .setTitle("復旧コードで再設定")
            .setMessage("復旧コードを入力してください")
            .setView(content)
            .setPositiveButton("再設定", null)
            .setNegativeButton("キャンセル", null)
            .create()
        dialog.setOnShowListener {
            val button = dialog.getButton(AlertDialog.BUTTON_POSITIVE)
            val message = dialog.findViewById<TextView>(android.R.id.message)
            val tick = object : Runnable {
                override fun run() {
                    val remaining = limiter.remainingMillis()
                    recoveryInput.isEnabled = remaining <= 0L
                    newPasscode.isEnabled = remaining <= 0L
                    confirmation.isEnabled = remaining <= 0L
                    button.isEnabled = remaining <= 0L
                    message?.text = if (remaining > 0L) {
                        "入力停止中です。再入力まで ${((remaining + 999) / 1000)} 秒"
                    } else "復旧コードを入力してください"
                    if (remaining > 0L && dialog.isShowing) handler.postDelayed(this, 250L)
                }
            }
            button.setOnClickListener {
                if (limiter.remainingMillis() > 0L) {
                    tick.run()
                } else if (!newPasscode.text.toString().matches(Regex("[0-9]{4,6}"))) {
                    newPasscode.error = "4〜6桁の数字を入力してください"
                } else if (newPasscode.text.toString() != confirmation.text.toString()) {
                    confirmation.error = "入力が一致しません"
                } else if (recoveryCode.resetPasscode(recoveryInput.text.toString(), newPasscode.text.toString())) {
                    limiter.recordSuccess()
                    handler.removeCallbacks(tick)
                    dialog.dismiss()
                    AlertDialog.Builder(this)
                        .setMessage("パスコードを再設定しました。設定と視聴時間は保持されています。")
                        .setPositiveButton("OK", null)
                        .show()
                } else {
                    recoveryInput.text?.clear()
                    val remaining = limiter.recordFailure()
                    if (remaining > 0L) tick.run() else {
                        message?.text = "復旧コードが違います。もう一度入力してください"
                        recoveryInput.error = "不一致"
                        recoveryInput.requestFocus()
                    }
                }
            }
            tick.run()
            recoveryInput.requestFocus()
        }
        dialog.setOnDismissListener { handler.removeCallbacksAndMessages(null) }
        dialog.show()
    }

    private fun showPasscodeChange(credential: PasscodeCredential) {
        val newPasscode = passcodeInput("新しいパスコード（4〜6桁）")
        val confirmation = passcodeInput("新しいパスコードを再入力")
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 8, 32, 0)
            addView(newPasscode)
            addView(confirmation)
            addView(createNumericKeypad(listOf(newPasscode, confirmation)))
        }
        val dialog = AlertDialog.Builder(this)
            .setTitle("パスコードを変更")
            .setView(ScrollView(this).apply { addView(content) })
            .setPositiveButton("保存", null)
            .setNegativeButton("キャンセル", null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val code = newPasscode.text.toString()
                when {
                    !code.matches(Regex("[0-9]{4,6}")) -> newPasscode.error = "4〜6桁の数字を入力してください"
                    code != confirmation.text.toString() -> confirmation.error = "入力が一致しません"
                    credential.set(code) -> {
                        newPasscode.text?.clear()
                        confirmation.text?.clear()
                        dialog.dismiss()
                        Toast.makeText(this, "パスコードを変更しました", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            newPasscode.requestFocus()
        }
        dialog.show()
    }
}
