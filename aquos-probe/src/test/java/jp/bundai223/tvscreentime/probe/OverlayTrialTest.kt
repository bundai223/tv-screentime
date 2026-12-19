package jp.bundai223.tvscreentime.probe

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class OverlayTrialTest {
    @Test
    fun duplicateYouTubeEventsCannotShowAgainAfterDismissal() {
        val trial = OverlayTrial()
        assertNull(trial.consume(100, 90))
        trial.arm(100, 90)
        assertEquals(299_990L, trial.consume(110, 100))
        assertNull(trial.consume(120, 110))
    }

    @Test
    fun rearmingAllowsYouTubeToShowAgainWithoutAHomeWindowEvent() {
        val trial = OverlayTrial()
        trial.arm(100, 90)
        assertEquals(299_990L, trial.consume(110, 100))
        trial.arm(200, 190)
        assertNull(trial.consume(205, 189))
        assertEquals(299_990L, trial.consume(210, 200))
        assertNull(trial.consume(220, 210))
    }

    @Test
    fun anExpiredOrCancelledTrialCannotShow() {
        val trial = OverlayTrial()
        trial.arm(100, 90)
        assertNull(trial.consume(300_100, 300_090))
        trial.arm(300_200, 300_190)
        trial.cancel()
        assertNull(trial.consume(300_210, 300_200))
    }
}
