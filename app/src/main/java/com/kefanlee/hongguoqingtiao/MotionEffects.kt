package com.kefanlee.hongguoqingtiao

import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.animation.AccelerateDecelerateInterpolator
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator
import android.widget.TextView

/**
 * 轻量动效工具：统一页面转场、卡片入场、按钮按压回弹、数字滚动与插画悬浮。
 * 自动遵循系统动画开关，避免在关闭动画或测试环境中卡顿。
 */
internal object MotionEffects {

    private fun enabled(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.O || ValueAnimator.areAnimatorsEnabled()

    fun animatePageEnter(view: View) {
        if (!enabled()) {
            view.alpha = 1f
            view.translationY = 0f
            return
        }
        val offset = 14f * view.resources.displayMetrics.density
        view.animate().cancel()
        view.alpha = 0f
        view.translationY = offset
        view.animate()
            .alpha(1f)
            .translationY(0f)
            .setDuration(210L)
            .setInterpolator(DecelerateInterpolator(1.6f))
            .start()
    }

    fun animateTitleSwap(title: TextView, textRes: Int) {
        val next = title.context.getString(textRes)
        if (title.text.toString() == next) return
        title.text = next
        if (!enabled()) return
        val offset = 8f * title.resources.displayMetrics.density
        title.animate().cancel()
        title.alpha = 0.35f
        title.translationX = offset
        title.animate()
            .alpha(1f)
            .translationX(0f)
            .setDuration(170L)
            .setInterpolator(DecelerateInterpolator())
            .start()
    }

    fun animateStaggerEntrance(views: List<View>) {
        if (!enabled()) return
        views.forEachIndexed { index, view ->
            val offset = 18f * view.resources.displayMetrics.density
            view.animate().cancel()
            view.alpha = 0f
            view.translationY = offset
            view.animate()
                .alpha(1f)
                .translationY(0f)
                .setStartDelay(index * 55L)
                .setDuration(250L)
                .setInterpolator(DecelerateInterpolator(1.6f))
                .start()
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    fun attachPressBounce(vararg views: View) {
        for (view in views) {
            view.setOnTouchListener { v, event ->
                if (!enabled() || !v.isEnabled) return@setOnTouchListener false
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        v.animate().cancel()
                        v.animate()
                            .scaleX(0.965f)
                            .scaleY(0.965f)
                            .setDuration(90L)
                            .setInterpolator(DecelerateInterpolator())
                            .start()
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        v.animate().cancel()
                        v.animate()
                            .scaleX(1f)
                            .scaleY(1f)
                            .setDuration(180L)
                            .setInterpolator(OvershootInterpolator(2.2f))
                            .start()
                    }
                }
                false
            }
        }
    }

    fun pulseView(view: View) {
        if (!enabled()) return
        view.animate().cancel()
        view.scaleX = 0.94f
        view.scaleY = 0.94f
        view.animate()
            .scaleX(1f)
            .scaleY(1f)
            .setDuration(220L)
            .setInterpolator(OvershootInterpolator(2.4f))
            .start()
    }

    fun hapticTick(view: View) {
        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
    }

    fun animateCount(
        textView: TextView,
        from: Int,
        to: Int,
        formatter: (Int) -> String
    ): ValueAnimator? {
        if (!enabled() || from == to || from < 0) {
            textView.text = formatter(to)
            return null
        }
        return ValueAnimator.ofInt(from, to).apply {
            duration = 340L
            interpolator = DecelerateInterpolator(1.5f)
            addUpdateListener { anim ->
                textView.text = formatter(anim.animatedValue as Int)
            }
            start()
        }.also {
            if (to > from) pulseView(textView)
        }
    }

    class FloatController(private val target: View) {
        private var animator: AnimatorSet? = null

        fun start() {
            if (!enabled() || animator?.isRunning == true) return
            val density = target.resources.displayMetrics.density
            val lift = ObjectAnimator.ofFloat(target, View.TRANSLATION_Y, -5f * density, 4f * density).apply {
                duration = 2500L
                repeatCount = ValueAnimator.INFINITE
                repeatMode = ValueAnimator.REVERSE
                interpolator = AccelerateDecelerateInterpolator()
            }
            val tilt = ObjectAnimator.ofFloat(target, View.ROTATION, -1.8f, 1.8f).apply {
                duration = 3100L
                repeatCount = ValueAnimator.INFINITE
                repeatMode = ValueAnimator.REVERSE
                interpolator = AccelerateDecelerateInterpolator()
            }
            animator = AnimatorSet().apply {
                playTogether(lift, tilt)
                start()
            }
        }

        fun stop() {
            animator?.cancel()
            animator = null
            target.translationY = 0f
            target.rotation = 0f
        }
    }
}
