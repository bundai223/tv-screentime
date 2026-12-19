package jp.bundai223.tvscreentime.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SetupStateTest {
    private val store = object : KeyValueStore {
        private val values = mutableMapOf<String, String>()
        override fun get(key: String): String? = values[key]
        override fun put(key: String, value: String) {
            values[key] = value
        }
    }
    private val ready = SetupState(true, true, true, true)

    @Test
    fun everyRequirementMustBeCompleteBeforeExplicitActivation() {
        val activation = LimitActivation(store)
        val incomplete = mapOf(
            SetupRequirement.PASSCODE_AND_RECOVERY to ready.copy(credentialsReady = false),
            SetupRequirement.TARGET_APPS to ready.copy(targetAppsReady = false),
            SetupRequirement.VIEWING_SCHEDULE to ready.copy(scheduleConfirmed = false),
            SetupRequirement.ACCESSIBILITY to ready.copy(accessibilityEnabled = false),
        )
        for ((requirement, state) in incomplete) {
            assertEquals(setOf(requirement), state.completion.filterValues { !it }.keys)
            assertFalse(activation.setRequested(true, state))
        }
        assertFalse(activation.isEffective(ready))
        assertTrue(activation.setRequested(true, ready))
        assertTrue(LimitActivation(store).isEffective(ready))
    }

    @Test
    fun missingAccessibilitySuspendsEnforcementAndAllowsTurningOff() {
        val activation = LimitActivation(store)
        val missing = ready.copy(accessibilityEnabled = false)
        assertTrue(activation.setRequested(true, ready))
        assertFalse(activation.isEffective(missing))
        assertTrue(activation.isRequested())
        assertTrue(activation.setRequested(false, missing))
        assertFalse(LimitActivation(store).isEffective(ready))
    }

    @Test
    fun targetAppSetupRequiresAnInstalledNonSystemTarget() {
        val installed = listOf("video.app", "jp.co.sharp.av.android.aquostvapp", "jp.bundai223.tvscreentime")
        assertTrue(TargetAppSelection.hasInstalledTarget(listOf("video.app"), installed, "jp.bundai223.tvscreentime"))
        assertFalse(TargetAppSelection.hasInstalledTarget(listOf("removed.app"), installed, "jp.bundai223.tvscreentime"))
        assertFalse(TargetAppSelection.hasInstalledTarget(listOf("jp.bundai223.tvscreentime"), installed, "jp.bundai223.tvscreentime"))
        assertFalse(TargetAppSelection.hasInstalledTarget(listOf(TargetAppSelection.TERRESTRIAL_PACKAGE), installed, "jp.bundai223.tvscreentime"))
    }

    @Test
    fun accessibilityReadinessRequiresThisAppsMonitorComponent() {
        val own = "jp.bundai223.tvscreentime/jp.bundai223.tvscreentime.MonitorService"
        assertTrue(AccessibilityMonitorStatus.isOwnMonitorEnabled(listOf(own), own))
        assertFalse(AccessibilityMonitorStatus.isOwnMonitorEnabled(
            listOf("other.app/other.app.AccessibilityService"), own,
        ))
        assertFalse(AccessibilityMonitorStatus.isOwnMonitorEnabled(emptyList(), own))
    }

    @Test
    fun passcodeCanBeVerifiedAfterReloadAndRejectsMismatch() {
        val credential = PasscodeCredential(store)
        assertTrue(credential.set("1234"))
        assertTrue(PasscodeCredential(store).verify("1234"))
        assertFalse(PasscodeCredential(store).verify("9999"))
        assertFalse(PasscodeCredential(store).verify("12"))
    }

    @Test
    fun fifthFailureLocksForOneMinuteAndExpiresAtBoundary() {
        var now = 1_000L
        val limiter = PasscodeAttemptLimiter(store) { now }
        limiter.recordSuccess()
        repeat(4) {
            assertEquals(0L, limiter.recordFailure())
        }
        assertEquals(60_000L, limiter.recordFailure())
        assertEquals(60_000L, PasscodeAttemptLimiter(store) { now }.remainingMillis())
        now += 59_999L
        assertEquals(1L, limiter.remainingMillis())
        now += 1L
        assertEquals(0L, limiter.remainingMillis())
        assertEquals(0L, limiter.recordFailure())
    }

    @Test
    fun successfulAuthenticationResetsConsecutiveFailuresAndLock() {
        var now = 5_000L
        val limiter = PasscodeAttemptLimiter(store) { now }
        limiter.recordSuccess()
        repeat(4) { limiter.recordFailure() }
        limiter.recordSuccess()
        repeat(4) { assertEquals(0L, limiter.recordFailure()) }
        assertEquals(60_000L, limiter.recordFailure())
        now += 60_000L
        assertEquals(0L, limiter.remainingMillis())
    }

    @Test
    fun recoveryCodeResetsPasscodeAndPreservesSettingsAndViewingTime() {
        val credential = PasscodeCredential(store)
        assertTrue(credential.set("1234"))
        val recovery = RecoveryCodeCredential(store)
        val code = recovery.issue()!!
        store.put("policy.targetApps", "youtube,netflix")
        store.put("policy.dailyLimitMinutes", "60")
        store.put("policy.quietStart", "21:00")
        store.put("policy.quietEnd", "07:00")
        store.put("policy.terrestrialNightOnly", "true")
        store.put("usage.2026-12-20.seconds", "1200")
        val unchanged = mapOf(
            "policy.targetApps" to "youtube,netflix",
            "policy.dailyLimitMinutes" to "60",
            "policy.quietStart" to "21:00",
            "policy.quietEnd" to "07:00",
            "policy.terrestrialNightOnly" to "true",
            "usage.2026-12-20.seconds" to "1200",
        )

        assertTrue(recovery.resetPasscode(code, "5678"))
        assertFalse(PasscodeCredential(store).verify("1234"))
        assertTrue(PasscodeCredential(store).verify("5678"))
        unchanged.forEach { (key, value) -> assertEquals(value, store.get(key)) }
    }

    @Test
    fun failedRecoveryDoesNotChangePasscodeSettingsOrViewingTime() {
        val credential = PasscodeCredential(store)
        assertTrue(credential.set("1234"))
        val recovery = RecoveryCodeCredential(store)
        val code = recovery.issue()!!
        store.put("policy.dailyLimitMinutes", "90")
        store.put("policy.targetApps", "video.app")
        store.put("usage.2026-12-20.seconds", "1200")

        assertFalse(recovery.resetPasscode("000000000000", "5678"))
        assertFalse(recovery.resetPasscode(code, "12"))
        assertTrue(PasscodeCredential(store).verify("1234"))
        assertFalse(PasscodeCredential(store).verify("5678"))
        assertEquals("90", store.get("policy.dailyLimitMinutes"))
        assertEquals("video.app", store.get("policy.targetApps"))
        assertEquals("1200", store.get("usage.2026-12-20.seconds"))
    }

    @Test
    fun recoveryCodeIsShownOnceAndPendingDisplaySurvivesInterruption() {
        val recovery = RecoveryCodeCredential(store)
        val issued = recovery.issue()!!
        assertEquals(issued, RecoveryCodeCredential(store).pendingCode())
        assertEquals(issued, RecoveryCodeCredential(store).issue())
        recovery.confirmDisplayed()
        assertEquals(null, RecoveryCodeCredential(store).pendingCode())
        assertEquals(null, RecoveryCodeCredential(store).issue())
        assertTrue(recovery.verify(issued))
    }
}
