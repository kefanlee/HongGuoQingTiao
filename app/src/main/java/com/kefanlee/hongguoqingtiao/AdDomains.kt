package com.kefanlee.hongguoqingtiao

/**
 * 广告请求域名库。
 *
 * 数据来源（2026-11 从红果短剧 7.4.x 官方 APK 反解 + 模拟器抓包）：
 * - 红果/番茄系广告由字节「巨量引擎」自营广告体系下发，App 内 TTNet 配置把
 *   ad.zijieapi.com / ads.zijieapi.com 调度到 ads3/ads5-normal*.zijieapi.com，
 *   并预连接这些域名；广告素材/落地页走 oceanengine.com、splash.click。
 * - 穿山甲（Pangle）SDK 的域名一并列入，覆盖其他同样使用穿山甲的 App。
 * - 其余为常见国内广告联盟，默认一起拦截；如误伤可在「拦截名单」里删改/加白。
 *
 * 只做域名级拦截（本地 DNS 过滤），不破解、不修改任何 App。
 */
object AdDomains {

    /** 字节跳动 / 巨量引擎（红果短剧广告主链路） */
    private val BYTEDANCE = listOf(
        "ad.zijieapi.com",
        "ads.zijieapi.com",
        "ads3-normal.zijieapi.com",
        "ads3-normal-hl.zijieapi.com",
        "ads3-normal-lf.zijieapi.com",
        "ads3-normal-lq.zijieapi.com",
        "ads5-normal.zijieapi.com",
        "ads5-normal-hl.zijieapi.com",
        "ads5-normal-lf.zijieapi.com",
        "ads5-normal-lq.zijieapi.com",
        "ad.oceanengine.com",
        "brand.oceanengine.com",
        "clue.oceanengine.com",
        "leads.oceanengine.com",
        "splash.click",
        // 广告素材签名 CDN（实测抓包出现，内容图片走 p*-novel-sign，不受影响）
        "p3-ad-sign.byteimg.com",
        "p6-ad-sign.byteimg.com",
        "p9-ad-sign.byteimg.com",
        // 第三方广告监测（实测抓包出现）
        "kuiniuca.com",
    )

    /** 穿山甲 / Pangle SDK（含国内与国际，融合社区红果/番茄 DNS 规则） */
    private val PANGLE = listOf(
        "pangle.io",
        "pangle.cn",
        "pangolin-sdk-tos.pangle.io",
        "pangolin-sdk-tos.pangle.cn",
        "pangolin-sdk-tos.com",
        "pangolin-sdk-toutiao.com",
        "pangolin-sdk-toutiao1.com",
        "pangolin-sdk-toutiao-b.com",
        "pglstatp-toutiao.com",
        "pangolin.snssdk.com",
    )

    /**
     * 精准子域模式规则（防误杀正片）：
     * - 红果/番茄视频 CDN（qznovelvod.com）正片走 *-reading-video，广告走 *-reading-ad，
     *   仅拦截 -reading-ad 广告流，绝不封锁主域。
     * - 字节图片 CDN（byteimg.com）仅拦截 p*-ad-sign 广告图，放行封面与剧集图片。
     * - 字节广告调度节点（ads*-normal*.zijieapi.com）动态覆盖多机房后缀。
     */
    val BUILT_IN_PATTERNS: List<Regex> = listOf(
        Regex("""^[a-z0-9-]+-reading-ad\.qznovelvod\.com$"""),
        Regex("""^p\d+-ad-sign\.byteimg\.com$"""),
        Regex("""^ads\d+-normal(?:-[a-z0-9]+)?\.zijieapi\.com$"""),
    )

    /**
     * 字节 HTTP DNS 服务。App 可能用它绕过系统 DNS 直接解析广告域名；
     * 拦掉后 TTNet 会回落到系统 DNS，广告域名就会经过本机过滤。
     * 注：这两个域名本身不是广告，若发现某功能异常可移到自定义名单外。
     */
    private val HTTP_DNS = listOf(
        "dig.bdurl.net",
        "dig.zjurl.cn",
    )

    /** 其他常见广告联盟（避免装别的 App 时广告漏网） */
    private val OTHER = listOf(
        // 优量汇（腾讯广点通）
        "gdt.qq.com",
        "pgdt.gtimg.cn",
        "pgdt.gtimg.com",
        // 快手联盟
        "ad.e.kuaishou.com",
        "open.e.kuaishou.com",
        // 百度联盟
        "mobads.baidu.com",
        "cpro.baidu.com",
        // Sigmob / Mintegral
        "sigmob.com",
        "sigmob.cn",
        "mbridge.com",
        "mintegral.com",
        "mintegral.cn",
        // 海外常见
        "applovin.com",
        "unityads.unity3d.com",
        "ads.unitychina.cn",
        "adcolony.com",
        "vungle.com",
        "inmobi.com",
        "googleads.g.doubleclick.net",
        "pagead2.googlesyndication.com",
        "doubleclick.net",
    )

    val BUILT_IN: List<String> = BYTEDANCE + PANGLE + HTTP_DNS + OTHER

    val BUILT_IN_RULE_COUNT: Int get() = BUILT_IN.size + BUILT_IN_PATTERNS.size

    /** 用户追加的自定义拦截域名（由 MainActivity 写入，服务端热更新；前缀 ! 或 @@ 表示放行白名单） */
    @Volatile
    var custom: Set<String> = emptySet()

    /**
     * 判断 host 是否命中拦截名单。
     * 规则：
     * 1. 若命中用户自定义白名单（!example.com 或 @@example.com），直接放行；
     * 2. 命中内置精确/后缀域名、内置防误杀子域模式、或用户自定义拦截域名则拦截。
     */
    fun isBlocked(host: String): Boolean {
        if (host.isBlank()) return false
        val h = host.trim().trimEnd('.').lowercase()
        if (h.isEmpty()) return false
        for (raw in custom) {
            val trimmed = raw.trim()
            val allow = when {
                trimmed.startsWith("@@") -> trimmed.substring(2)
                trimmed.startsWith("!") -> trimmed.substring(1)
                else -> null
            }
            if (allow != null && matches(h, allow)) return false
        }
        for (raw in BUILT_IN) {
            if (matches(h, raw)) return true
        }
        for (pattern in BUILT_IN_PATTERNS) {
            if (pattern.matches(h)) return true
        }
        for (raw in custom) {
            val trimmed = raw.trim()
            if (trimmed.startsWith("!") || trimmed.startsWith("@@")) continue
            if (matches(h, trimmed)) return true
        }
        return false
    }

    /** 是否为「防绕过」类拦截（HTTP DNS 等），这类不计入广告拦截统计，避免用户误解 */
    fun isBypassHelper(host: String): Boolean {
        val h = host.trim().trimEnd('.').lowercase()
        return HTTP_DNS.any { matches(h, it) }
    }

    private fun matches(host: String, entry: String): Boolean {
        val d = entry.trim().trimStart('.').trimEnd('.').lowercase()
        if (d.isEmpty()) return false
        return host == d || host.endsWith(".$d")
    }
}
