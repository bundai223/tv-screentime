package jp.bundai223.tvscreentime.core

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

data class ViewingPolicy(
    val dailyLimit: Duration,
    val quietStart: LocalTime,
    val quietEnd: LocalTime,
    val zone: ZoneId,
    val terrestrialNightOnly: Boolean = false,
)

data class ViewingState(
    val packageName: String?,
    val dailyEligiblePackages: Set<String>,
    val terrestrialPackage: String? = null,
    val screenOn: Boolean,
    val blocked: Boolean,
    val limitsEnabled: Boolean,
    val overrideUntil: Instant? = null,
)

data class RuleDecision(val reasons: Set<BlockReason>, val releaseAt: Instant?)
enum class BlockReason { DAILY_LIMIT, QUIET_HOURS }

object ViewingRules {
    private fun isDailyTarget(state: ViewingState): Boolean =
        state.packageName != null && state.packageName != state.terrestrialPackage &&
            state.packageName in state.dailyEligiblePackages

    fun shouldCount(state: ViewingState): Boolean =
        state.screenOn && !state.blocked && isDailyTarget(state)

    fun warningDate(
        now: Instant,
        policy: ViewingPolicy,
        state: ViewingState,
        used: Duration,
        lastWarning: LocalDate?,
    ): LocalDate? {
        if (!shouldCount(state) || !state.limitsEnabled || state.overrideUntil?.let { now < it } == true) return null
        val date = now.atZone(policy.zone).toLocalDate()
        val remaining = policy.dailyLimit.minus(used)
        return date.takeIf {
            it != lastWarning && remaining > Duration.ZERO && remaining <= Duration.ofMinutes(5) &&
                decision(now, policy, state, used).reasons.isEmpty()
        }
    }

    fun decision(now: Instant, policy: ViewingPolicy, state: ViewingState, used: Duration): RuleDecision {
        if (!state.limitsEnabled || state.overrideUntil?.let { now < it } == true) {
            return RuleDecision(emptySet(), null)
        }

        val dailyTarget = isDailyTarget(state)
        val quietTarget = dailyTarget || (policy.terrestrialNightOnly &&
            state.packageName != null && state.packageName == state.terrestrialPackage)
        val local = now.atZone(policy.zone)
        val daily = dailyTarget && used >= policy.dailyLimit
        val quiet = quietTarget && isQuiet(local.toLocalTime(), policy)
        val reasons = buildSet {
            if (daily) add(BlockReason.DAILY_LIMIT)
            if (quiet) add(BlockReason.QUIET_HOURS)
        }
        if (reasons.isEmpty()) return RuleDecision(reasons, null)

        val earliest = if (daily) local.toLocalDate().plusDays(1).atStartOfDay(policy.zone) else local
        if (!quietTarget || !isQuiet(earliest.toLocalTime(), policy)) {
            return RuleDecision(reasons, earliest.toInstant())
        }
        val endDate = if (earliest.toLocalTime() >= policy.quietEnd) {
            earliest.toLocalDate().plusDays(1)
        } else {
            earliest.toLocalDate()
        }
        return RuleDecision(reasons, endDate.atTime(policy.quietEnd).atZone(policy.zone).toInstant())
    }

    private fun isQuiet(time: LocalTime, policy: ViewingPolicy): Boolean =
        if (policy.quietStart <= policy.quietEnd) {
            time >= policy.quietStart && time < policy.quietEnd
        } else {
            time >= policy.quietStart || time < policy.quietEnd
        }
}

/** Splits an elapsed interval at local midnights; downtime is never inferred. */
class UsageLedger(private val zone: ZoneId, initial: Map<LocalDate, Duration> = emptyMap()) {
    private val totals = initial.toMutableMap()
    fun total(date: LocalDate): Duration = totals[date] ?: Duration.ZERO
    fun add(from: Instant, to: Instant) {
        require(!to.isBefore(from))
        var cursor = from
        while (cursor < to) {
            val date = cursor.atZone(zone).toLocalDate()
            val boundary = date.plusDays(1).atStartOfDay(zone).toInstant()
            val end = minOf(to, boundary)
            totals[date] = total(date).plus(Duration.between(cursor, end))
            cursor = end
        }
    }
    fun snapshot(): Map<LocalDate, Duration> = totals.toMap()
}
