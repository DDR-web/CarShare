package com.example.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdateManagerTest {

    @Test
    fun semVerComparatorHandlesStandardAndMultiDigitVersions() {
        assertTrue(SemVerComparator.isNewer("v2.1.0", "2.0.0"))
        assertTrue(SemVerComparator.isNewer("2.10.0", "2.2.0"))
        assertTrue(SemVerComparator.isNewer("3.0.0", "2.9.9"))
        assertTrue(SemVerComparator.isNewer("2.1.0", "2.1.0-beta.1"))

        assertFalse(SemVerComparator.isNewer("v2.1.0", "2.1.0"))
        assertFalse(SemVerComparator.isNewer("2.0.0", "2.1.0"))
        assertFalse(SemVerComparator.isNewer("2.1.0-beta.1", "2.1.0"))
    }

    @Test
    fun parsesGitHubLatestReleaseWithApkAsset() {
        val sample = """
            {
              "tag_name": "v2.1.0",
              "name": "CarShare v2.1.0",
              "body": "## What's New\n- Auto-update from GitHub\n- Usage stats screen",
              "assets": [
                {
                  "name": "checksums.txt",
                  "size": 128,
                  "browser_download_url": "https://github.com/DDR-web/CarShare/releases/download/v2.1.0/checksums.txt"
                },
                {
                  "name": "CarShare-v2.1.0-universal.apk",
                  "size": 20480000,
                  "browser_download_url": "https://github.com/DDR-web/CarShare/releases/download/v2.1.0/CarShare-v2.1.0-universal.apk"
                }
              ]
            }
        """.trimIndent()

        val info = GitHubReleaseParser.parseLatestRelease(sample)
        assertNotNull(info)
        assertEquals("2.1.0", info?.versionName)
        assertEquals("v2.1.0", info?.tagName)
        assertEquals("CarShare-v2.1.0-universal.apk", info?.apkFileName)
        assertEquals(20480000L, info?.apkSizeBytes)
        assertEquals(
            "https://github.com/DDR-web/CarShare/releases/download/v2.1.0/CarShare-v2.1.0-universal.apk",
            info?.apkUrl
        )
        assertTrue(info?.releaseNotes?.contains("Usage stats screen") == true)
    }

    @Test
    fun returnsNullWhenReleaseHasNoApkAsset() {
        val noApk = """{"tag_name":"v2.1.0","body":"Source only","assets":[]}"""
        assertNull(GitHubReleaseParser.parseLatestRelease(noApk))
    }
}
