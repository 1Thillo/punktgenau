package app.punktgenau.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdateTest {
    private val sha = "a".repeat(64)

    private fun release(tag: String, withSha: Boolean = true, apkUrl: String = "https://github.com/1Thillo/punktgenau/releases/download/$tag/punktgenau-$tag.apk"): String {
        val assets = buildList {
            add("""{"name":"punktgenau-$tag.apk","browser_download_url":"$apkUrl"}""")
            if (withSha) add("""{"name":"punktgenau-$tag.apk.sha256","browser_download_url":"https://github.com/1Thillo/punktgenau/releases/download/$tag/punktgenau-$tag.apk.sha256"}""")
        }
        return """{"tag_name":"$tag","assets":[${assets.joinToString(",")}]}"""
    }

    @Test fun versionCodeMatchesGradleFormula() {
        assertEquals(1300, AppUpdate.versionCodeOf("0.13.0"))
        assertEquals(1300, AppUpdate.versionCodeOf("v0.13.0"))
        assertEquals(10203, AppUpdate.versionCodeOf("1.2.3"))
        assertNull(AppUpdate.versionCodeOf("0.13"))
        assertNull(AppUpdate.versionCodeOf("latest"))
    }

    @Test fun newerOnlyWhenCodeIsHigher() {
        val r = AppUpdate.parseLatest(release("v0.14.0"))!!
        assertTrue(AppUpdate.isNewer(r, 1300))
        assertFalse(AppUpdate.isNewer(r, 1400))
        assertFalse(AppUpdate.isNewer(r, 1500))
    }

    @Test fun parsesLatestRelease() {
        val r = AppUpdate.parseLatest(release("v0.13.0"))!!
        assertEquals("v0.13.0", r.tag)
        assertEquals("0.13.0", r.versionName)
        assertEquals(1300, r.versionCode)
        assertEquals("punktgenau-v0.13.0.apk", r.apkName)
        assertTrue(r.sha256Url.endsWith("punktgenau-v0.13.0.apk.sha256"))
    }

    @Test fun rejectsReleaseWithoutChecksum() {
        assertNull(AppUpdate.parseLatest(release("v0.13.0", withSha = false)))
    }

    @Test fun rejectsDownloadFromForeignHost() {
        assertNull(AppUpdate.parseLatest(release("v0.13.0", apkUrl = "https://evil.example/punktgenau.apk")))
    }

    @Test fun parsesSha256SumsLine() {
        val file = "${"b".repeat(64)}  other.apk\n$sha  punktgenau-v0.13.0.apk\n"
        assertEquals(sha, AppUpdate.parseSha256(file, "punktgenau-v0.13.0.apk"))
    }

    @Test fun acceptsBinaryMarkerAndUppercaseHash() {
        val file = "${sha.uppercase()} *punktgenau-v0.13.0.apk"
        assertEquals(sha, AppUpdate.parseSha256(file, "punktgenau-v0.13.0.apk"))
    }

    @Test fun rejectsMalformedChecksum() {
        assertNull(AppUpdate.parseSha256("xyz  punktgenau-v0.13.0.apk", "punktgenau-v0.13.0.apk"))
        assertNull(AppUpdate.parseSha256("$sha  anderes.apk", "punktgenau-v0.13.0.apk"))
    }
}
