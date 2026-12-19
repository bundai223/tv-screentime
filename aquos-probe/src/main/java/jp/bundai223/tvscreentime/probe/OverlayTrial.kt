package jp.bundai223.tvscreentime.probe

internal class OverlayTrial {
    companion object {
        const val ARM_DURATION_MS = 300_000L
    }

    private var deadlineMs = 0L
    private var armedAtUptimeMs = 0L

    fun arm(elapsedMs: Long, uptimeMs: Long) {
        deadlineMs = elapsedMs + ARM_DURATION_MS
        armedAtUptimeMs = uptimeMs
    }

    fun consume(elapsedMs: Long, eventUptimeMs: Long): Long? {
        val remainingMs = deadlineMs - elapsedMs
        if (remainingMs <= 0 || eventUptimeMs < armedAtUptimeMs) return null
        // Dismissal can generate another YouTube event even when the user never left.
        cancel()
        return remainingMs
    }

    fun cancel() {
        deadlineMs = 0L
    }
}
