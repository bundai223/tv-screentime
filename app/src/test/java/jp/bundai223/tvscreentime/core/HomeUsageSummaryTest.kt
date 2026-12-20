package jp.bundai223.tvscreentime.core

import java.time.Duration
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HomeUsageSummaryTest {
    @Test
    fun remainingIsClampedAtZeroAndEffectiveRestrictionIsShown() {
        val summary = HomeUsageSummary(Duration.ofMinutes(70), Duration.ofMinutes(60), true, true)

        assertEquals(Duration.ZERO, summary.remaining)
        assertEquals("制限オン", summary.restrictionStatus)
        assertNull(summary.recoveryGuidance)
    }

    @Test
    fun disabledMonitoringSuspendsRestrictionAndExplainsRecovery() {
        val summary = HomeUsageSummary(Duration.ofMinutes(20), Duration.ofMinutes(60), false, false)

        assertEquals(Duration.ofMinutes(40), summary.remaining)
        assertEquals("制限停止（監視サービスが無効）", summary.restrictionStatus)
        assertEquals(
            "監視が停止しています。アクセシビリティ設定で本アプリの MonitorService を有効にしてください。",
            summary.recoveryGuidance,
        )
    }
}
