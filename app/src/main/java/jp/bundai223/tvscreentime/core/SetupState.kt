package jp.bundai223.tvscreentime.core

import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import java.util.Base64
import java.security.MessageDigest
import java.time.Instant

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

    fun verify(passcode: String): Boolean {
        if (!passcode.matches(Regex("[0-9]{4,6}"))) return false
        val salt = store.get(SALT_KEY)?.decodeBase64() ?: return false
        val expected = store.get(HASH_KEY)?.decodeBase64() ?: return false
        return MessageDigest.isEqual(expected, derive(passcode, salt))
    }

    private fun derive(passcode: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(passcode.toCharArray(), salt, 120_000, 256)
        return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
    }

    private companion object {
        const val SALT_KEY = "credentials.passcodeSalt"
        const val HASH_KEY = "credentials.passcodeHash"
    }

    private fun String.decodeBase64(): ByteArray? = try {
        Base64.getDecoder().decode(this)
    } catch (_: IllegalArgumentException) {
        null
    }
}

/** Issues one recovery code, reveals it once, and keeps only its salted hash afterward. */
class RecoveryCodeCredential(private val store: KeyValueStore) {
    fun isIssued(): Boolean = store.get(SALT_KEY) != null && store.get(HASH_KEY) != null

    /** Creates a 12-digit code, or returns its pending first display after an interrupted setup. */
    fun issue(): String? {
        pendingCode()?.let { return it }
        if (isIssued()) return null
        val code = buildString(RECOVERY_CODE_LENGTH) {
            repeat(RECOVERY_CODE_LENGTH) { append(SecureRandom().nextInt(10)) }
        }
        val salt = ByteArray(16).also(SecureRandom()::nextBytes)
        store.put(SALT_KEY, Base64.getEncoder().encodeToString(salt))
        store.put(HASH_KEY, Base64.getEncoder().encodeToString(derive(code, salt)))
        store.put(PENDING_KEY, code)
        return code
    }

    fun pendingCode(): String? = store.get(PENDING_KEY)?.takeIf { it.matches(Regex("[0-9]{12}")) }

    /** Call only after the user confirms they saved the displayed code. */
    fun confirmDisplayed() {
        store.put(PENDING_KEY, "")
    }

    fun verify(code: String): Boolean {
        if (!code.matches(Regex("[0-9]{12}"))) return false
        val salt = store.get(SALT_KEY)?.decodeBase64() ?: return false
        val expected = store.get(HASH_KEY)?.decodeBase64() ?: return false
        return MessageDigest.isEqual(expected, derive(code, salt))
    }

    /** Changes only the passcode credential; settings and usage values stay untouched. */
    fun resetPasscode(recoveryCode: String, newPasscode: String): Boolean {
        if (!verify(recoveryCode)) return false
        return PasscodeCredential(store).set(newPasscode)
    }

    private fun derive(value: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(value.toCharArray(), salt, 120_000, 256)
        return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
    }

    private fun String.decodeBase64(): ByteArray? = try {
        Base64.getDecoder().decode(this)
    } catch (_: IllegalArgumentException) {
        null
    }

    private companion object {
        const val RECOVERY_CODE_LENGTH = 12
        const val SALT_KEY = "credentials.recoverySalt"
        const val HASH_KEY = "credentials.recoveryHash"
        const val PENDING_KEY = "credentials.recoveryPendingDisplay"
    }
}

/** Persists consecutive failures and the one-minute lock across activity restarts. */
class PasscodeAttemptLimiter(
    private val store: KeyValueStore,
    private val nowMillis: () -> Long = { Instant.now().toEpochMilli() },
) {
    fun remainingMillis(): Long {
        val lockUntil = store.get(LOCK_UNTIL_KEY)?.toLongOrNull() ?: 0L
        if (lockUntil == 0L) return 0L
        val remaining = lockUntil - nowMillis()
        if (remaining <= 0L) {
            store.put(LOCK_UNTIL_KEY, "0")
            store.put(FAILURES_KEY, "0")
            return 0L
        }
        return remaining
    }

    fun recordFailure(): Long {
        if (remainingMillis() > 0L) return remainingMillis()
        val failures = (store.get(FAILURES_KEY)?.toIntOrNull() ?: 0) + 1
        return if (failures >= MAX_FAILURES) {
            store.put(FAILURES_KEY, "0")
            val until = nowMillis() + LOCK_MILLIS
            store.put(LOCK_UNTIL_KEY, until.toString())
            LOCK_MILLIS
        } else {
            store.put(FAILURES_KEY, failures.toString())
            0L
        }
    }

    fun recordSuccess() {
        store.put(FAILURES_KEY, "0")
        store.put(LOCK_UNTIL_KEY, "0")
    }

    private companion object {
        const val FAILURES_KEY = "credentials.passcodeFailures"
        const val LOCK_UNTIL_KEY = "credentials.passcodeLockUntil"
        const val MAX_FAILURES = 5
        const val LOCK_MILLIS = 60_000L
    }
}

enum class SetupRequirement {
    PASSCODE_AND_RECOVERY,
    TARGET_APPS,
    VIEWING_SCHEDULE,
    ACCESSIBILITY,
}

/** Package rules shared by app selection and the setup completion check. */
object TargetAppSelection {
    const val TERRESTRIAL_PACKAGE = "jp.co.sharp.av.android.aquostvapp"

    fun selectable(packageName: String, ownPackage: String): Boolean =
        packageName != ownPackage && packageName != TERRESTRIAL_PACKAGE

    fun hasInstalledTarget(selected: Collection<String>, installed: Collection<String>, ownPackage: String): Boolean =
        selected.any { selectable(it, ownPackage) && it in installed }
}

/** Readiness requires this app's monitor component, not any enabled service. */
object AccessibilityMonitorStatus {
    fun isOwnMonitorEnabled(enabledComponents: Collection<String>, ownComponent: String): Boolean =
        enabledComponents.any { it.equals(ownComponent, ignoreCase = true) }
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
