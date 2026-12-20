package jp.bundai223.tvscreentime.core

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import org.junit.Assert.*
import org.junit.Test

class ViewingRulesTest {
    private val zone = ZoneId.of("Asia/Tokyo")
    private val policy = ViewingPolicy(Duration.ofMinutes(60), LocalTime.of(21, 0), LocalTime.of(7, 0), zone)
    private fun state(pkg: String = "youtube", enabled: Boolean = true, override: Instant? = null) = ViewingState(pkg, setOf("youtube", "appB"), "tv", true, false, enabled, override)
    private class MemoryStore : KeyValueStore {
        val values = mutableMapOf<String, String>()
        override fun get(key: String) = values[key]
        override fun put(key: String, value: String) { values[key] = value }
    }

    @Test fun commonDailyLimitAppliesToBothAppsAndReleasesAfterQuietHoursAtMidnight() {
        val now = Instant.parse("2026-12-19T10:00:00Z") // 19:00 JST
        val decision = ViewingRules.decision(now, policy, state("appB"), Duration.ofMinutes(60))
        assertEquals(setOf(BlockReason.DAILY_LIMIT), decision.reasons)
        assertEquals(Instant.parse("2026-12-19T22:00:00Z"), decision.releaseAt)
    }
    @Test fun quietHoursCrossMidnightAndEndAtSeven() {
        val now = Instant.parse("2026-12-19T13:00:00Z")
        val decision = ViewingRules.decision(now, policy, state(), Duration.ZERO)
        assertEquals(setOf(BlockReason.QUIET_HOURS), decision.reasons)
        assertEquals(Instant.parse("2026-12-19T22:00:00Z"), decision.releaseAt)
    }
    @Test fun dailyAndNightReasonsOverlapAndWaitUntilNightEnds() {
        val now = Instant.parse("2026-12-19T13:00:00Z")
        val d = ViewingRules.decision(now, policy, state(), Duration.ofMinutes(60))
        assertEquals(setOf(BlockReason.DAILY_LIMIT, BlockReason.QUIET_HOURS), d.reasons)
        assertEquals(Instant.parse("2026-12-19T22:00:00Z"), d.releaseAt)
    }
    @Test fun terrestrialIgnoresDailyLimitAndUsesOptionalNightRule() {
        val night = Instant.parse("2026-12-19T13:00:00Z")
        assertTrue(ViewingRules.decision(night, policy, state("tv"), Duration.ofHours(2)).reasons.isEmpty())
        val p = policy.copy(terrestrialNightOnly = true)
        assertEquals(setOf(BlockReason.QUIET_HOURS), ViewingRules.decision(night, p, state("tv"), Duration.ofHours(2)).reasons)
    }
    @Test fun countingUsesForegroundScreenAndBlockOnly() {
        assertTrue(ViewingRules.shouldCount(state()))
        assertFalse(ViewingRules.shouldCount(state().copy(screenOn = false)))
        assertFalse(ViewingRules.shouldCount(state().copy(blocked = true)))
        assertTrue(ViewingRules.shouldCount(state().copy(limitsEnabled = false)))
        assertFalse(ViewingRules.shouldCount(state("tv").copy(dailyEligiblePackages = setOf("tv"))))
    }
    @Test fun ledgerSplitsAtMidnightAndKeepsPriorTotals() {
        val ledger = UsageLedger(zone, mapOf(LocalDate.of(2026, 12, 19) to Duration.ofMinutes(20)))
        ledger.add(Instant.parse("2026-12-19T14:58:00Z"), Instant.parse("2026-12-19T15:03:00Z"))
        assertEquals(Duration.ofMinutes(22), ledger.total(LocalDate.of(2026, 12, 19)))
        assertEquals(Duration.ofMinutes(3), ledger.total(LocalDate.of(2026, 12, 20)))
    }
    @Test fun temporaryOverrideExpiresAndDoesNotExtendAcrossRestart() {
        val now = Instant.parse("2026-12-19T13:00:00Z")
        val until = now.plus(Duration.ofMinutes(15))
        assertTrue(ViewingRules.decision(now, policy, state(override = until), Duration.ofHours(1)).reasons.isEmpty())
        assertEquals(setOf(BlockReason.DAILY_LIMIT, BlockReason.QUIET_HOURS), ViewingRules.decision(until, policy, state(override = until), Duration.ofHours(1)).reasons)
    }

    @Test fun temporaryOverrideDeadlinesUseElapsedDurationOrNextLocalMidnight() {
        val now = Instant.parse("2026-12-19T14:55:00Z") // 23:55 JST
        assertEquals(Instant.parse("2026-12-19T15:10:00Z"), ViewingRules.overrideUntil(now, Duration.ofMinutes(15), zone))
        assertEquals(Instant.parse("2026-12-19T15:25:00Z"), ViewingRules.overrideUntil(now, Duration.ofMinutes(30), zone))
        assertEquals(Instant.parse("2026-12-19T15:55:00Z"), ViewingRules.overrideUntil(now, Duration.ofMinutes(60), zone))
        assertEquals(Instant.parse("2026-12-19T15:00:00Z"), ViewingRules.overrideUntil(now, null, zone))
    }

    @Test fun overrideIsActiveImmediatelyBeforeDeadlineAndExpiresAtDeadline() {
        val now = Instant.parse("2026-12-19T14:55:00Z")
        val until = ViewingRules.overrideUntil(now, Duration.ofMinutes(30), zone)
        assertTrue(ViewingRules.decision(until.minusNanos(1), policy, state(override = until), Duration.ZERO).reasons.isEmpty())
        assertEquals(setOf(BlockReason.QUIET_HOURS), ViewingRules.decision(until, policy, state(override = until), Duration.ZERO).reasons)
    }

    @Test fun progressPersistsDailyTotalsAndAbsoluteOverrideAcrossRestartAndMidnight() {
        val store = MemoryStore()
        val progress = ViewingProgressStore(store, zone)
        val ledger = UsageLedger(zone)
        ledger.add(Instant.parse("2026-12-19T14:58:00Z"), Instant.parse("2026-12-19T15:03:00Z"))
        val until = Instant.parse("2026-12-19T15:25:00Z")
        progress.save(Instant.parse("2026-12-19T15:03:00Z"), ledger, until)

        val restored = progress.restore(Instant.parse("2026-12-19T15:10:00Z"))
        assertEquals(LocalDate.of(2026, 12, 20), restored.today)
        assertEquals(Duration.ofMinutes(2), restored.ledger.total(LocalDate.of(2026, 12, 19)))
        assertEquals(Duration.ofMinutes(3), restored.ledger.total(LocalDate.of(2026, 12, 20)))
        assertEquals(until, restored.overrideUntil)

        val expired = progress.restore(until)
        assertNull(expired.overrideUntil)
        assertEquals(Duration.ofMinutes(3), expired.ledger.total(LocalDate.of(2026, 12, 20)))
    }

    @Test fun cancelledOrFailedOverrideKeepsBlockAndSuccessfulChoiceReleasesItUntilDeadline() {
        val store = MemoryStore()
        val progress = ViewingProgressStore(store, zone)
        val now = Instant.parse("2026-12-19T14:55:00Z") // 23:55 JST
        val ledger = UsageLedger(zone, mapOf(LocalDate.of(2026, 12, 19) to Duration.ofHours(1)))
        progress.save(now, ledger, null)

        // Cancellation and failed authentication do not save a new deadline.
        val unchanged = progress.restore(now)
        assertNull(unchanged.overrideUntil)
        assertEquals(setOf(BlockReason.DAILY_LIMIT, BlockReason.QUIET_HOURS),
            ViewingRules.decision(now, policy, state(override = unchanged.overrideUntil), unchanged.ledger.total(LocalDate.of(2026, 12, 19))).reasons)

        val until = ViewingRules.overrideUntil(now, Duration.ofMinutes(30), zone)
        progress.save(now, unchanged.ledger, until)
        val granted = progress.restore(now)
        assertTrue(ViewingRules.decision(now, policy, state(override = granted.overrideUntil), granted.ledger.total(LocalDate.of(2026, 12, 19))).reasons.isEmpty())
        assertEquals(setOf(BlockReason.QUIET_HOURS), ViewingRules.decision(
            until, policy, state(override = progress.restore(until).overrideUntil), granted.ledger.total(LocalDate.of(2026, 12, 20)),
        ).reasons)
    }
    @Test fun ledgerCombinesAppsAndPreservesTotalsAfterRemovingAnApp() {
        val ledger = UsageLedger(zone)
        val start = Instant.parse("2026-12-19T06:00:00Z")
        val date = start.atZone(zone).toLocalDate()
        var time = start
        fun observe(state: ViewingState, minutes: Long) {
            val end = time.plus(Duration.ofMinutes(minutes))
            if (ViewingRules.shouldCount(state)) ledger.add(time, end)
            time = end
        }

        observe(state(override = start.plusSeconds(3600)), 35)
        observe(state("appB"), 25)
        observe(state().copy(dailyEligiblePackages = setOf("appB")), 3)
        assertEquals(Duration.ofHours(1), ledger.total(date))
    }

    @Test fun foregroundTrackerCountsTargetSwitchAndSkipsBlockedInterval() {
        val ledger = UsageLedger(zone)
        val tracker = ForegroundUsageTracker(setOf("appA", "appB"), ledger)
        val start = Instant.parse("2026-12-19T06:00:00Z")
        tracker.transition("appA", start, start.plusSeconds(600))
        tracker.blocked = true
        tracker.transition("appB", start.plusSeconds(600), start.plusSeconds(1200))
        assertEquals(Duration.ofMinutes(10), ledger.total(start.atZone(zone).toLocalDate()))
    }

    @Test fun blockOverlayIsShownOnceUpdatedAndDismissedWhenAllowedOrServiceStops() {
        val overlay = BlockOverlayState()
        assertEquals(BlockOverlayAction.SHOW, overlay.update(true))
        assertEquals(BlockOverlayAction.UPDATE, overlay.update(true))
        assertEquals(BlockOverlayAction.DISMISS, overlay.update(false))
        assertEquals(BlockOverlayAction.NONE, overlay.update(false))
        assertEquals(BlockOverlayAction.SHOW, overlay.update(true))
        assertEquals(BlockOverlayAction.DISMISS, overlay.stop())
    }

    @Test fun screenOffClosesForegroundIntervalAndDarkTimeIsNotAdded() {
        val ledger = UsageLedger(zone)
        val tracker = ForegroundUsageTracker(setOf("appA"), ledger)
        val start = Instant.parse("2026-12-19T06:00:00Z")
        val off = start.plusSeconds(300)
        tracker.transition("appA", start, off)
        assertEquals(Duration.ofMinutes(5), ledger.total(start.atZone(zone).toLocalDate()))
    }

    @Test fun timerReevaluatesQuietBoundariesAndOverrideExpiryWithoutForegroundSwitch() {
        val ledger = UsageLedger(zone)
        val tracker = ForegroundUsageTracker(setOf("youtube"), ledger)
        val day = LocalDate.of(2026, 12, 19)
        val evening = Instant.parse("2026-12-19T11:59:59Z") // 20:59:59 JST
        val state = state()
        assertTrue(tracker.reevaluate("youtube", evening, evening, policy, state).reasons.isEmpty())
        assertEquals(setOf(BlockReason.QUIET_HOURS), tracker.reevaluate(
            "youtube", evening, evening.plusSeconds(1), policy, state,
        ).reasons)
        assertEquals(Duration.ofSeconds(1), ledger.total(day))
        val morning = Instant.parse("2026-12-19T22:00:00Z") // 07:00 JST
        assertTrue(tracker.reevaluate("youtube", evening.plusSeconds(1), morning, policy, state).reasons.isEmpty())

        val expiryTracker = ForegroundUsageTracker(setOf("youtube"), ledger)
        val until = Instant.parse("2026-12-19T15:00:00Z") // midnight JST
        assertTrue(expiryTracker.reevaluate(
            "youtube", until.minusSeconds(1), until.minusSeconds(1), policy, state.copy(overrideUntil = until),
        ).reasons.isEmpty())
        assertEquals(setOf(BlockReason.QUIET_HOURS), expiryTracker.reevaluate(
            "youtube", until.minusSeconds(1), until, policy, state.copy(overrideUntil = until),
        ).reasons)
    }

    @Test fun timerReevaluatesDailyLimitAndMidnightWithoutForegroundSwitch() {
        val ledger = UsageLedger(zone, mapOf(LocalDate.of(2026, 12, 19) to Duration.ofMinutes(59).plusSeconds(59)))
        val tracker = ForegroundUsageTracker(setOf("youtube"), ledger)
        val state = state()
        val lastSecond = Instant.parse("2026-12-19T02:59:59Z") // 11:59:59 JST
        assertEquals(setOf(BlockReason.DAILY_LIMIT), tracker.reevaluate(
            "youtube", lastSecond, lastSecond.plusSeconds(1), policy, state,
        ).reasons)
        val midnight = Instant.parse("2026-12-19T15:00:00Z")
        assertEquals(setOf(BlockReason.QUIET_HOURS), tracker.reevaluate(
            "youtube", midnight, midnight.plusSeconds(1), policy, state,
        ).reasons)
        assertEquals(Duration.ofHours(1), ledger.total(LocalDate.of(2026, 12, 19)))
        assertEquals(Duration.ZERO, ledger.total(LocalDate.of(2026, 12, 20)))
    }

    @Test fun resumeEventMustBeNewerThanScreenOff() {
        val off = Instant.parse("2026-12-19T06:00:00Z")
        assertFalse(isResumeEventAfterScreenOff(off, off.minusSeconds(1)))
        assertFalse(isResumeEventAfterScreenOff(off, off))
        assertTrue(isResumeEventAfterScreenOff(off, off.plusNanos(1)))
    }

    @Test fun atMidnightOnlyTheQuietReasonRemains() {
        val midnight = Instant.parse("2026-12-19T15:00:00Z")
        val decision = ViewingRules.decision(midnight, policy, state(), Duration.ZERO)
        assertEquals(setOf(BlockReason.QUIET_HOURS), decision.reasons)
        assertEquals(Instant.parse("2026-12-19T22:00:00Z"), decision.releaseAt)
    }

    @Test fun warnsAtFiveMinutesOncePerLocalDate() {
        val now = Instant.parse("2026-12-19T06:00:00Z")
        val date = LocalDate.of(2026, 12, 19)
        assertNull(ViewingRules.warningDate(now, policy, state(), Duration.ofMinutes(54), null))
        assertEquals(date, ViewingRules.warningDate(now, policy, state(), Duration.ofMinutes(55), null))
        assertNull(ViewingRules.warningDate(now, policy, state(), Duration.ofMinutes(56), date))
        assertEquals(date.plusDays(1), ViewingRules.warningDate(
            now.plus(Duration.ofDays(1)), policy, state(), Duration.ofMinutes(55), date,
        ))
    }

    @Test fun ignoresUntargetedAppsAtNight() {
        val now = Instant.parse("2026-12-19T12:00:00Z")
        assertTrue(ViewingRules.decision(now, policy, state("home"), Duration.ofHours(2)).reasons.isEmpty())
        assertEquals(setOf(BlockReason.QUIET_HOURS), ViewingRules.decision(now, policy, state(), Duration.ZERO).reasons)
        assertTrue(ViewingRules.decision(now.plus(Duration.ofHours(10)), policy, state(), Duration.ZERO).reasons.isEmpty())
    }
}
