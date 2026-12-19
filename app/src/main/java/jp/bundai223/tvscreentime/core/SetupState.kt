package jp.bundai223.tvscreentime.core

import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import java.util.Base64

class PasscodeCredential(private val store: KeyValueStore) {
    fun isSet(): Boolean = store.get(SALT_KEY) != null && store.get(HASH_KEY) != null

    fun set(passcode: String): Boolean {
        if (!passcode.matches(Regex("[0-9]{4,6}"))) return false
        val salt = ByteArray(16).also(SecureRandom()::nextBytes)
        val hash = derive(passcode, salt)
        store.put(SALT_KEY, Base64.getEncoder().encodeToString(salt))
        store.put(HASH_KEY, Base64.getEncoder().encodeToString(hash))
        return true
    }

    private fun derive(passcode: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(passcode.toCharArray(), salt, 120_000, 256)
        return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
    }

    private companion object {
        const val SALT_KEY = "credentials.passcodeSalt"
        const val HASH_KEY = "credentials.passcodeHash"
    }
}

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
