package jp.bundai223.tvscreentime.core

import java.time.Duration

data class HomeUsageSummary(
    val used: Duration,
    val limit: Duration,
    val monitoringEnabled: Boolean,
    val limitsRequested: Boolean,
) {
    val remaining: Duration get() = limit.minus(used).let { if (it.isNegative) Duration.ZERO else it }

    val recoveryGuidance: String? get() = if (monitoringEnabled) null else
        "監視が停止しています。アクセシビリティ設定で本アプリの MonitorService を有効にしてください。"

    val restrictionStatus: String get() = when {
        !monitoringEnabled -> "制限停止（監視サービスが無効）"
        limitsRequested -> "制限オン"
        else -> "制限オフ"
    }
}
