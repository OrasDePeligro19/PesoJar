package com.example

import com.example.update.AppUpdateChecker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdateCheckerTest {

    @Test
    fun `version comparison detects newer github releases accurately`() {
        assertTrue(AppUpdateChecker.isNewerVersion("v1.0.4", "1.0.3", 3))
        assertTrue(AppUpdateChecker.isNewerVersion("v1.0.10", "1.0.2", 2))
        assertTrue(AppUpdateChecker.isNewerVersion("v1.1.0", "1.0.9", 9))
        assertTrue(AppUpdateChecker.isNewerVersion("v1.0.1", "1.0", 1))
        assertFalse(AppUpdateChecker.isNewerVersion("v1.0.3", "1.0.3", 3))
        assertFalse(AppUpdateChecker.isNewerVersion("v1.0.2", "1.0.5", 5))
        assertFalse(AppUpdateChecker.isNewerVersion("invalid-tag", "1.0", 1))
    }

    @Test
    fun `build code parser extracts trailing integer`() {
        assertEquals(7, AppUpdateChecker.parseBuildCodeFromTag("v1.0.7"))
        assertEquals(42, AppUpdateChecker.parseBuildCodeFromTag("v2.3.42"))
        assertEquals(0, AppUpdateChecker.parseBuildCodeFromTag("release"))
    }

    @Test
    fun `trusted download url allows only pesojar github https links`() {
        assertTrue(
            AppUpdateChecker.isTrustedDownloadUrl(
                "https://github.com/OrasDePeligro19/PesoJar/releases/download/v1.0.4/PesoJar-v1.0.4.apk"
            )
        )
        assertTrue(
            AppUpdateChecker.isTrustedDownloadUrl(
                "https://objects.githubusercontent.com/github-production-release-asset-123/PesoJar.apk"
            )
        )
        assertFalse(
            AppUpdateChecker.isTrustedDownloadUrl(
                "http://github.com/OrasDePeligro19/PesoJar/releases/download/v1.0.4/PesoJar.apk"
            )
        )
        assertFalse(
            AppUpdateChecker.isTrustedDownloadUrl(
                "https://evil.example.com/OrasDePeligro19/PesoJar/fake.apk"
            )
        )
    }
}
