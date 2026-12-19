package jp.bundai223.tvscreentime.core

import java.time.Instant

/** Injectable wall clock for deterministic domain tests. */
fun interface Clock {
    fun now(): Instant
}

/** Storage boundary keeps rule logic independent of Android and persistence choice. */
interface KeyValueStore {
    fun get(key: String): String?
    fun put(key: String, value: String)
}
