package app.punktgenau.data.update

import app.punktgenau.domain.AppRelease
import app.punktgenau.domain.AppUpdate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.security.MessageDigest

/**
 * Holt das neueste GitHub-Release und lädt die APK. Eigener Client ohne Cookies,
 * damit keine Sitzung von mytischtennis.de an GitHub geht.
 */
class UpdateRepository(
    private val client: OkHttpClient,
    private val updatesDir: File,
    private val latestUrl: String = "https://api.github.com/repos/1Thillo/punktgenau/releases/latest",
) {
    suspend fun latest(): AppRelease? = withContext(Dispatchers.IO) {
        val request = Request.Builder().url(latestUrl)
            .header("Accept", "application/vnd.github+json")
            .build()
        client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) throw UpdateException("GitHub antwortet mit ${resp.code}")
            AppUpdate.parseLatest(resp.body.string())
        }
    }

    /**
     * Lädt die APK in den Update-Ordner und prüft die SHA-256-Summe gegen die
     * `.sha256`-Datei desselben Releases. Bei Abweichung wird nichts zurückgegeben.
     */
    suspend fun download(release: AppRelease): File = withContext(Dispatchers.IO) {
        updatesDir.mkdirs()
        val expected = fetchExpectedHash(release)
        val target = File(updatesDir, release.apkName)
        val partial = File(updatesDir, "${release.apkName}.part")
        partial.delete()
        val request = Request.Builder().url(release.apkUrl).build()
        client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) throw UpdateException("Download fehlgeschlagen (${resp.code})")
            resp.body.byteStream().use { input -> partial.outputStream().use { input.copyTo(it) } }
        }
        val actual = sha256Of(partial)
        if (actual != expected) {
            partial.delete()
            throw UpdateException("Prüfsumme stimmt nicht überein")
        }
        target.delete()
        if (!partial.renameTo(target)) throw UpdateException("Datei konnte nicht gespeichert werden")
        target
    }

    private fun fetchExpectedHash(release: AppRelease): String {
        val request = Request.Builder().url(release.sha256Url).build()
        val text = client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) throw UpdateException("Prüfsumme nicht erreichbar (${resp.code})")
            resp.body.string()
        }
        return AppUpdate.parseSha256(text, release.apkName)
            ?: throw UpdateException("Prüfsumme im Release nicht gefunden")
    }

    private fun sha256Of(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buf = ByteArray(64 * 1024)
            while (true) {
                val n = input.read(buf)
                if (n < 0) break
                digest.update(buf, 0, n)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }
}

class UpdateException(message: String) : Exception(message)
