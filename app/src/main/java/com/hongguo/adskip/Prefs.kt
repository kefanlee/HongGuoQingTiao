package com.hongguo.adskip

import android.content.Context

/** 轻量配置存储 */
object Prefs {
    private const val FILE = "adskip_prefs"

    /** 红果短剧（红果免费短剧）官方包名 */
    const val DEFAULT_TARGET = "com.phoenix.read"

    /** 红果免费漫剧官方包名（红果系同款应用，广告样式一致） */
    const val TARGET_MANJU = "com.kylin.read"

    /** 默认监测应用：红果短剧 + 红果免费漫剧（两者一起适配） */
    val DEFAULT_TARGETS: Set<String> = setOf(DEFAULT_TARGET, TARGET_MANJU)

    private const val KEY_TARGETS = "target_packages"
    private const val KEY_AUTO = "auto_swipe"
    private const val KEY_OVERLAY = "overlay_status"
    private const val KEY_DELAY = "extra_delay_ms"
    private const val KEY_FALLBACK = "fallback_wait_ms"
    private const val KEY_COUNT = "skip_count"
    private const val KEY_FB_BTN = "feedback_button"
    private const val KEY_AUTH_TOKEN = "auth_token"
    private const val KEY_AUTH_EMAIL = "auth_email"
    private const val KEY_AUTH_ROLE = "auth_role"
    private const val KEY_LAST_NOTIFY_VER = "last_notify_ver"
    private const val KEY_FB_Y = "feedback_btn_y"
    private const val KEY_VISUAL_FALLBACK = "visual_ad_fallback"
    private const val KEY_ADBLOCK = "adblock_enabled"
    private const val KEY_ADBLOCK_COUNT = "adblock_blocked_count"
    private const val KEY_ADBLOCK_CUSTOM = "adblock_custom_domains"

    private fun sp(ctx: Context) = ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun getTargetPackages(ctx: Context): Set<String> =
        sp(ctx).getStringSet(KEY_TARGETS, DEFAULT_TARGETS)?.toSet() ?: DEFAULT_TARGETS

    fun setTargetPackages(ctx: Context, v: Set<String>) =
        sp(ctx).edit().putStringSet(KEY_TARGETS, v).apply()

    fun isAutoSwipeEnabled(ctx: Context) = sp(ctx).getBoolean(KEY_AUTO, true)

    fun setAutoSwipeEnabled(ctx: Context, v: Boolean) =
        sp(ctx).edit().putBoolean(KEY_AUTO, v).apply()

    fun isOverlayEnabled(ctx: Context) = sp(ctx).getBoolean(KEY_OVERLAY, true)

    fun setOverlayEnabled(ctx: Context, v: Boolean) =
        sp(ctx).edit().putBoolean(KEY_OVERLAY, v).apply()

    fun getExtraDelayMs(ctx: Context) = sp(ctx).getInt(KEY_DELAY, 250)

    fun setExtraDelayMs(ctx: Context, v: Int) = sp(ctx).edit().putInt(KEY_DELAY, v).apply()

    /** 无倒计时广告的兜底等待时长（毫秒），到点后开始尝试上滑 */
    fun getFallbackWaitMs(ctx: Context) = sp(ctx).getInt(KEY_FALLBACK, 3000)

    fun setFallbackWaitMs(ctx: Context, v: Int) = sp(ctx).edit().putInt(KEY_FALLBACK, v).apply()

    fun getSkipCount(ctx: Context) = sp(ctx).getInt(KEY_COUNT, 0)

    fun setSkipCount(ctx: Context, v: Int) = sp(ctx).edit().putInt(KEY_COUNT, v).apply()

    /** 一键反馈悬浮按钮开关（仅在红果前台时显示） */
    fun isFeedbackButtonEnabled(ctx: Context) = sp(ctx).getBoolean(KEY_FB_BTN, false)

    fun setFeedbackButtonEnabled(ctx: Context, v: Boolean) =
        sp(ctx).edit().putBoolean(KEY_FB_BTN, v).apply()

    /** 反馈按钮纵向位置（屏高百分比） */
    fun getFeedbackBtnYPercent(ctx: Context) = sp(ctx).getInt(KEY_FB_Y, 42)

    fun setFeedbackBtnYPercent(ctx: Context, v: Int) =
        sp(ctx).edit().putInt(KEY_FB_Y, v.coerceIn(2, 96)).apply()

    /** 画面型广告兜底：屏幕几乎读不到文字时自动尝试上滑（默认开启，可在设置中关闭） */
    fun isVisualAdFallbackEnabled(ctx: Context) =
        sp(ctx).getBoolean(KEY_VISUAL_FALLBACK, true)

    fun setVisualAdFallbackEnabled(ctx: Context, v: Boolean) =
        sp(ctx).edit().putBoolean(KEY_VISUAL_FALLBACK, v).apply()

    /** 广告请求拦截（本地 VPN / DNS 过滤）：默认关闭，需用户手动开启并授权系统 VPN */
    fun isAdBlockEnabled(ctx: Context) = sp(ctx).getBoolean(KEY_ADBLOCK, false)

    fun setAdBlockEnabled(ctx: Context, v: Boolean) =
        sp(ctx).edit().putBoolean(KEY_ADBLOCK, v).apply()

    /** 累计拦截次数（跨进程重启保留） */
    fun getAdBlockBlockedCount(ctx: Context) = sp(ctx).getInt(KEY_ADBLOCK_COUNT, 0)

    fun setAdBlockBlockedCount(ctx: Context, v: Int) =
        sp(ctx).edit().putInt(KEY_ADBLOCK_COUNT, v.coerceAtLeast(0)).apply()

    /** 自定义拦截域名（支持子域名后缀匹配） */
    fun getCustomAdDomains(ctx: Context): Set<String> =
        sp(ctx).getStringSet(KEY_ADBLOCK_CUSTOM, emptySet())?.toSet() ?: emptySet()

    fun setCustomAdDomains(ctx: Context, v: Set<String>) =
        sp(ctx).edit().putStringSet(KEY_ADBLOCK_CUSTOM, v).apply()

    /** 云端账号（可选）：登录后反馈自动关联邮箱；不登录完全不影响使用 */
    fun getAuthToken(ctx: Context): String =
        sp(ctx).getString(KEY_AUTH_TOKEN, null) ?: ""

    fun getAuthEmail(ctx: Context): String =
        sp(ctx).getString(KEY_AUTH_EMAIL, null) ?: ""

    fun setAuth(ctx: Context, email: String, token: String, role: String = "user") =
        sp(ctx).edit()
            .putString(KEY_AUTH_EMAIL, email)
            .putString(KEY_AUTH_TOKEN, token)
            .putString(KEY_AUTH_ROLE, role)
            .apply()

    /** 账号角色：admin=管理员（可见服务器地址设置与运行日志），其余为普通用户 */
    fun getAuthRole(ctx: Context): String =
        sp(ctx).getString(KEY_AUTH_ROLE, null) ?: ""

    fun setAuthRole(ctx: Context, role: String) =
        sp(ctx).edit().putString(KEY_AUTH_ROLE, role).apply()

    fun clearAuth(ctx: Context) =
        sp(ctx).edit()
            .remove(KEY_AUTH_EMAIL)
            .remove(KEY_AUTH_TOKEN)
            .remove(KEY_AUTH_ROLE)
            .apply()

    /** 更新提醒去重：同版本只通知一次 */
    fun getLastNotifyVer(ctx: Context): String =
        sp(ctx).getString(KEY_LAST_NOTIFY_VER, null) ?: ""

    fun setLastNotifyVer(ctx: Context, v: String) =
        sp(ctx).edit().putString(KEY_LAST_NOTIFY_VER, v).apply()
}
