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

    @Test fun isolatedUnlockHintMustPersistAndRestartAfterGap() {
        val hint = ScanResult().apply { unlocked = true }
        for (t in listOf(60_000L, 60_700L, 62_000L, 62_700L)) {
            service.handleInTarget(hint, t)
            assertEquals(State.MONITORING, AdSkipService.state.value)
        }
        service.handleInTarget(hint, 63_200L)
        assertEquals(State.AD_FALLBACK, AdSkipService.state.value)
        assertEquals(0, AdSkipService.skipCount.value)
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
        assertEquals(6, AdSkipService.countdownRemain.value)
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
}
