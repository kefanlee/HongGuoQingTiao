package com.kefanlee.hongguoqingtiao

import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdDomainsTest {
    @After fun clearCustom() {
        AdDomains.custom = emptySet()
    }

    @Test fun blocksHongguoVideoAdCdnWithoutBlockingEpisodes() {
        assertTrue(AdDomains.isBlocked("v5-reading-ad.qznovelvod.com"))
        assertTrue(AdDomains.isBlocked("v11-reading-ad.qznovelvod.com"))
        assertTrue(AdDomains.isBlocked("v96-bd-daily-reading-ad.qznovelvod.com"))

        assertFalse(AdDomains.isBlocked("v11-reading-video.qznovelvod.com"))
        assertFalse(AdDomains.isBlocked("qznovelvod.com"))
    }

    @Test fun blocksPangleAndDynamicAdSubdomainsWithoutBlockingCoreApis() {
        assertTrue(AdDomains.isBlocked("pangolin-sdk-toutiao.com"))
        assertTrue(AdDomains.isBlocked("api-access.pangolin-sdk-toutiao.com"))
        assertTrue(AdDomains.isBlocked("pglstatp-toutiao.com"))
        assertTrue(AdDomains.isBlocked("pangolin.snssdk.com"))
        assertTrue(AdDomains.isBlocked("p26-ad-sign.byteimg.com"))
        assertTrue(AdDomains.isBlocked("ads7-normal-lf.zijieapi.com"))

        assertFalse(AdDomains.isBlocked("is.snssdk.com"))
        assertFalse(AdDomains.isBlocked("p3-novel-sign.byteimg.com"))
        assertFalse(AdDomains.isBlocked("byteimg.com"))
        assertFalse(AdDomains.isBlocked("api.zijieapi.com"))
        assertFalse(AdDomains.isBlocked("api.fqnovel.com"))
    }

    @Test fun customWhitelistOverridesBuiltInRules() {
        assertTrue(AdDomains.isBlocked("dig.bdurl.net"))
        assertTrue(AdDomains.isBlocked("api.pglstatp-toutiao.com"))

        AdDomains.custom = setOf("!dig.bdurl.net", "@@pglstatp-toutiao.com", "custom-ad.example.com")
        assertFalse(AdDomains.isBlocked("dig.bdurl.net"))
        assertFalse(AdDomains.isBlocked("api.pglstatp-toutiao.com"))
        assertTrue(AdDomains.isBlocked("sub.custom-ad.example.com"))
    }
}
