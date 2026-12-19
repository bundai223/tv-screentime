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
}
