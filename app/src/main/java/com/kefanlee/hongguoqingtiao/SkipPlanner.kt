package com.kefanlee.hongguoqingtiao

import com.kefanlee.hongguoqingtiao.AdSkipService.ScanResult
import com.kefanlee.hongguoqingtiao.AdSkipService.State

/** All times use elapsedRealtime. A wakeup requests a fresh scan, never a delayed gesture. */
internal class SkipPlanner {
    enum class Action { CLICK, SWIPE }
    data class Decision(
        val state: State,
        val remaining: Int = -1,
        val action: Action? = null,
        val reason: String = "",
        val scanIn: Long = 350L
    )

    private enum class Signal { BUTTON, UNLOCK, LIVE, PLAYABLE, FEED_PLAYABLE, WIDE, EMBEDDED, PROMO, CHIP, MALL }
    private var candidate: Signal? = null
    private var due = 0L
    private var lastSeen = 0L
    private var countdown = false
    private var lockUntil = 0L
    private var estimatedEnd = 0L
    private var quietUntil = 0L
    private var retryAt = 0L
    var attempts = 0
        private set

    fun reset() {
        candidate = null
        countdown = false
        lastSeen = 0
        lockUntil = 0
        estimatedEnd = 0
        retryAt = 0
        attempts = 0
    }

    fun touch(now: Long, fast: Boolean = false) {
        quietUntil = now + if (fast) 120L else 450L
    }

    fun rejected(now: Long, fast: Boolean = false) {
        retryAt = now + if (fast) 80L else 400L
    }

    fun next(
        f: ScanResult,
        now: Long,
        visual: Boolean,
        waitMs: Int,
        delayMs: Int,
        fast: Boolean = false
    ): Decision {
        // 快速跳过模式下直接接管时机参数，忽略手动延迟与等待设置。
        val effectiveDelay = if (fast) 0L else delayMs.toLong()
        val effectiveWait = if (fast) 0L else waitMs.toLong()
        val layout = if (visual) f.visualKind else null
        val button = f.skipNode != null || f.skipBounds != null
        // The corner counter can show total ad length even when a separate prompt allows swiping.
        val timed = f.countdownSec > 0 && !(f.chipTimer && (f.unlocked || button))
        if (timed || (f.countdownUnknown && (f.countdownSec < 0 || f.chipTimer)) || f.lockedToast ||
            (f.visualKind == AdLayout.Kind.WIDE_WAIT && !button && !f.unlocked)) {
            candidate = null
            lastSeen = now
            if (timed) {
                val end = now + f.countdownSec * 1000L
                if (!countdown || estimatedEnd <= now || end < estimatedEnd) estimatedEnd = end
            }
            countdown = true
            if (f.lockedToast) lockUntil = now + if (fast) 600L else 2000L
            val nextScan = when {
                !fast -> 180L
                timed && f.countdownSec <= 1 -> 20L
                else -> 50L
            }
            return if (timed) Decision(State.AD_COUNTDOWN, f.countdownSec, scanIn = nextScan)
            else Decision(State.AD_FALLBACK, scanIn = nextScan)
        }

        val signal = when {
            button -> Signal.BUTTON
            f.unlocked || f.countdownSec == 0 -> Signal.UNLOCK
            f.promoAd -> Signal.PROMO
            f.program -> null
            layout == AdLayout.Kind.WIDE -> Signal.WIDE
            layout == AdLayout.Kind.LIVE -> Signal.LIVE
            layout == AdLayout.Kind.PLAYABLE -> Signal.PLAYABLE
            layout == AdLayout.Kind.FEED_PLAYABLE -> Signal.FEED_PLAYABLE
            layout == AdLayout.Kind.EMBEDDED -> Signal.EMBEDDED
            f.adChip -> Signal.CHIP
            visual && f.mallPromoAd -> Signal.MALL
            else -> null
        }
        if (signal == null) {
            // A rebuilt tree can be blank briefly. Never act while the signal is missing.
            candidate = null
            if (f.program || now - lastSeen > 350L) {
                val keepQuiet = retryAt
                reset()
                quietUntil = maxOf(quietUntil, keepQuiet)
            }
            return Decision(State.MONITORING)
        }

        val released = countdown
        countdown = false
        if (candidate != signal) {
            val confirmation = when {
                signal == Signal.BUTTON -> 0L
                // 明确文字命中的推广/信息流广告（领取福利/了解更多/立即下载/游戏/直播）命中即跳，不额外等待。
                signal == Signal.PROMO -> effectiveDelay
                // 快速模式下倒计时消失即刻上滑，不再多等 estimatedEnd 残余时间。
                released && fast -> 0L
                // A missing frame during a countdown is insufficient evidence of release.
                released && signal != Signal.UNLOCK && signal != Signal.WIDE ->
                    maxOf(effectiveDelay, 220L, estimatedEnd - now + effectiveDelay)
                released -> effectiveDelay
                signal == Signal.UNLOCK && f.adChip -> 0L
                signal == Signal.UNLOCK -> if (fast) 0L else 180L
                signal == Signal.FEED_PLAYABLE -> if (fast) 60L else maxOf(effectiveWait, 1000L)
                signal == Signal.EMBEDDED -> if (fast) 80L else maxOf(effectiveWait, 1500L)
                else -> effectiveWait
            }
            due = now + confirmation
            candidate = signal
        }
        lastSeen = now
        val readyAt = maxOf(due, retryAt, quietUntil,
            if (signal == Signal.BUTTON || signal == Signal.UNLOCK) 0L else lockUntil)
        // A textless ad may keep its arrow visible during an unreported lock.
        // Space out the last two checks, and only retry on a fresh matching layout.
        val strongLayout = signal == Signal.LIVE || signal == Signal.PLAYABLE ||
            signal == Signal.FEED_PLAYABLE || signal == Signal.WIDE
        val limit = when {
            signal == Signal.EMBEDDED -> 2
            strongLayout -> 6
            signal == Signal.BUTTON -> 3
            signal == Signal.UNLOCK -> 7
            else -> 4
        }
        if (attempts >= limit) return Decision(State.AD_FALLBACK)
        if (now < readyAt) {
            val state = if (signal == Signal.UNLOCK && attempts == 0) State.MONITORING else State.AD_FALLBACK
            return Decision(state, scanIn = minOf(readyAt - now, if (fast) 16L else 250L))
        }

        val reason = when (signal) {
            Signal.BUTTON -> "可用跳过按钮"
            Signal.UNLOCK -> "已允许上滑"
            Signal.CHIP -> "广告角标"
            Signal.PROMO -> "直播或游戏推广"
            Signal.MALL -> "商城推广"
            else -> requireNotNull(layout).label
        }
        attempts++
        val action = if (signal == Signal.BUTTON) Action.CLICK else Action.SWIPE
        retryAt = now + when {
            // 留足 100ms 手势 + 翻页动画时间，防止翻页未落地前连滑误跳正片，同时保持极快响应。
            attempts == 1 -> if (fast) 520L else 1100L
            strongLayout && attempts == 4 -> if (fast) 1200L else 3000L
            strongLayout && attempts == 5 -> if (fast) 2000L else 5000L
            else -> if (fast) 750L else 1600L
        }
        return Decision(State.AD_FALLBACK, action = action, reason = reason, scanIn = if (fast) 40L else 250L)
    }
}
