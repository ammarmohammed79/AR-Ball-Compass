package com.arballcompass

import com.arballcompass.data.AppUpdateChecker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdateCheckerTest {

    @Test
    fun isRemoteNewer_comparesSemanticVersionsAccurately() {
        assertFalse(AppUpdateChecker.isRemoteNewer("1.5.1", "v1.5.1"))
        assertFalse(AppUpdateChecker.isRemoteNewer("1.5.1", "v1.5.0"))
        assertFalse(AppUpdateChecker.isRemoteNewer("1.5.1", "1.4.9"))
        assertTrue(AppUpdateChecker.isRemoteNewer("1.5.1", "v1.5.2"))
        assertTrue(AppUpdateChecker.isRemoteNewer("1.5.1", "v1.6.0"))
        assertTrue(AppUpdateChecker.isRemoteNewer("1.5.1", "v2.0.0"))
        assertTrue(AppUpdateChecker.isRemoteNewer("1.9.0", "v1.10.0"))
    }

    @Test
    fun parseLatestReleaseJson_extractsTagNameAndHtmlUrl() {
        val sampleJson = """
            {
              "url": "https://api.github.com/repos/ammarmohammed79/AR-Ball-Compass/releases/123",
              "html_url": "https://github.com/ammarmohammed79/AR-Ball-Compass/releases/tag/v1.6.0",
              "tag_name": "v1.6.0",
              "name": "AR Ball Compass v1.6.0"
            }
        """.trimIndent()

        val info = AppUpdateChecker.parseLatestReleaseJson(sampleJson)
        assertNotNull(info)
        assertEquals("v1.6.0", info!!.tagName)
        assertEquals("https://github.com/ammarmohammed79/AR-Ball-Compass/releases/tag/v1.6.0", info.htmlUrl)
        assertEquals("v1.5.1", AppUpdateChecker.normalizeTag("1.5.1"))
        assertEquals("v1.5.1", AppUpdateChecker.normalizeTag("v1.5.1"))
    }
}
