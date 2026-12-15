package com.kefanlee.hongguoqingtiao

import com.kefanlee.hongguoqingtiao.AdSkipService.ScanResult
import com.kefanlee.hongguoqingtiao.AdSkipService.State
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SkipDecisionTest {
    private val controller = Robolectric.buildService(AdSkipService::class.java)
    private val service get() = controller.get()

    @Before fun setUp() {
        controller.create()
        AdSkipService.skipCount.value = 0
        AdSkipService.state.value = State.IDLE
        AdSkipService.countdownRemain.value = -1
    }

    @After fun tearDown() {
        controller.destroy()
        AdSkipService.clearLogs()
    }

    @Test fun isolatedHintNeedsAnotherVisibleFrameAndResetsOnDisappearance() {
        val planner = SkipPlanner()
        val hint = ScanResult().apply { unlocked = true }
        fun scan(t: Long, result: ScanResult) = planner.next(result, t, true, 500, 50).action
        assertEquals(null, scan(60_000, hint))
        assertEquals(null, scan(60_100, ScanResult()))
        assertEquals(null, scan(60_200, hint))
        assertEquals(null, scan(60_350, hint))
        assertEquals(SkipPlanner.Action.SWIPE, scan(60_380, hint))
    }

    @Test fun multiWindowPreservesSplitCountdownUntilNumbersAreReadable() {
        val combined = ScanResult()
        combined.mergeFrom(ScanResult().apply { unlocked = true })
        combined.mergeFrom(ScanResult().apply { countdownUnknown = true })
        assertTrue(combined.countdownUnknown)
        service.handleInTarget(combined, 60_000L)
        combined.mergeFrom(ScanResult().apply { countdownSec = 5 })
        service.handleInTarget(combined, 61_000L)
        assertEquals(State.AD_COUNTDOWN, AdSkipService.state.value)
        assertEquals(5, AdSkipService.countdownRemain.value)
        assertEquals(0, AdSkipService.skipCount.value)
    }

    @Test fun visualFallbackCannotSwipeOnRestoredScreenOrCountdown() {
        for (t in listOf(60_000L, 62_500L, 64_950L)) service.handleInTarget(ScanResult(), t)
        service.handleInTarget(ScanResult().apply { textNodeCount = 4 }, 65_000L)
        assertEquals(State.MONITORING, AdSkipService.state.value)
        service.handleInTarget(ScanResult().apply { mallPromoAd = true; countdownSec = 8 }, 65_350L)
        assertEquals(State.AD_COUNTDOWN, AdSkipService.state.value)
        assertEquals(0, AdSkipService.skipCount.value)
    }

    @Test fun fastSkipUsesTighterPollingAndRetryIntervals() {
        val fastPlanner = SkipPlanner()
        val normalPlanner = SkipPlanner()
        val countdown = ScanResult().apply { countdownSec = 1 }
        assertTrue(
            fastPlanner.next(countdown, 1000L, true, 300, 0, fast = true).scanIn <
                normalPlanner.next(countdown, 1000L, true, 300, 0, fast = false).scanIn
        )

        val chip = ScanResult().apply { adChip = true }
        assertEquals(null, fastPlanner.next(chip, 2000L, true, 300, 0, fast = true).action)
        assertEquals(SkipPlanner.Action.SWIPE, fastPlanner.next(chip, 2300L, true, 300, 0, fast = true).action)
        // Fast retry should trigger before the 1100ms normal retry window.
        assertEquals(null, fastPlanner.next(chip, 2900L, true, 300, 0, fast = true).action)
        assertEquals(SkipPlanner.Action.SWIPE, fastPlanner.next(chip, 2960L, true, 300, 0, fast = true).action)
    }
}
