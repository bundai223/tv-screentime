package jp.bundai223.tvscreentime.core

enum class SetupRequirement {
    PASSCODE_AND_RECOVERY,
    TARGET_APPS,
    VIEWING_SCHEDULE,
    ACCESSIBILITY,
}

data class SetupState(
    val credentialsReady: Boolean,
    val targetAppsReady: Boolean,
    val scheduleConfirmed: Boolean,
    val accessibilityEnabled: Boolean,
) {
    val completion: Map<SetupRequirement, Boolean>
        get() = mapOf(
            SetupRequirement.PASSCODE_AND_RECOVERY to credentialsReady,
            SetupRequirement.TARGET_APPS to targetAppsReady,
            SetupRequirement.VIEWING_SCHEDULE to scheduleConfirmed,
            SetupRequirement.ACCESSIBILITY to accessibilityEnabled,
        )

    val ready: Boolean
        get() = completion.values.all { it }
}

/** Persists the user's choice; effective enforcement also requires live setup readiness. */
class LimitActivation(private val store: KeyValueStore) {
    fun isRequested(): Boolean = store.get(KEY) == "true"

    fun isEffective(setup: SetupState): Boolean = isRequested() && setup.ready

    fun setRequested(enabled: Boolean, setup: SetupState): Boolean {
        if (enabled && !setup.ready) return false
        store.put(KEY, enabled.toString())
        return true
    }

    private companion object {
        const val KEY = "limits.requested"
    }
}
