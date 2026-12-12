package com.kefanlee.hongguoqingtiao

/** 只在当前帧仍有信号时检查，超过允许间隔的两次出现不能合并计时。 */
internal class SignalWindow(private val requiredMs: Long, private val maxGapMs: Long) {
    private var first = 0L
    private var last: Long? = null

    fun observe(now: Long): Boolean {
        val previous = last
        if (previous == null || now - previous > maxGapMs) first = now
        last = now
        return now - first >= requiredMs
    }

    fun reset() {
        last = null
    }
}
