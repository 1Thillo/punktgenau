package app.punktgenau.domain

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/** Eine GitHub-Release-Version mit den Downloads, die die Pipeline anhängt. */
data class AppRelease(
    val tag: String,
    val versionName: String,
    val versionCode: Int,
    val apkName: String,
    val apkUrl: String,
    val sha256Url: String,
)

/** Reine Logik für die In-App-Aktualisierung: Versionen, Release-JSON, Prüfsumme. */
object AppUpdate {
    /** Dieselbe Formel wie in android/app/build.gradle.kts (Major*10000 + Minor*100 + Patch). */
    private val VERSION = Regex("""v?(\d+)\.(\d+)\.(\d+)""")

    /** Nur Downloads aus dem eigenen Repo; alles andere wird abgelehnt. */
    private const val TRUSTED_PREFIX = "https://github.com/1Thillo/punktgenau/releases/download/"

    fun versionCodeOf(version: String): Int? {
        val m = VERSION.matchEntire(version.trim()) ?: return null
        val (major, minor, patch) = m.destructured
        return major.toInt() * 10000 + minor.toInt() * 100 + patch.toInt()
    }

    fun isNewer(release: AppRelease, installedCode: Int): Boolean = release.versionCode > installedCode

    /** Liest `releases/latest`. Null, wenn Tag oder die erwarteten Dateien fehlen. */
    fun parseLatest(json: String): AppRelease? {
        val root = Json.parseToJsonElement(json).jsonObject
        val tag = root["tag_name"]?.jsonPrimitive?.contentOrNull ?: return null
        val version = tag.removePrefix("v")
        val code = versionCodeOf(version) ?: return null
        val apkName = "punktgenau-$tag.apk"
        val assets: JsonArray = root["assets"]?.jsonArray ?: return null
        val byName = assets.associate { el ->
            val o: JsonObject = el.jsonObject
            (o["name"]?.jsonPrimitive?.contentOrNull ?: "") to (o["browser_download_url"]?.jsonPrimitive?.contentOrNull ?: "")
        }
        val apkUrl = byName[apkName] ?: return null
        val sha = byName["$apkName.sha256"] ?: return null
        if (!isTrusted(apkUrl) || !isTrusted(sha)) return null
        return AppRelease(tag, version, code, apkName, apkUrl, sha)
    }

    /** Eine Zeile im Format von `sha256sum`: "<hex>  <datei>". */
    fun parseSha256(file: String, apkName: String): String? {
        for (line in file.lineSequence()) {
            val parts = line.trim().split(Regex("\\s+"), limit = 2)
            if (parts.size != 2) continue
            val hash = parts[0].lowercase()
            val name = parts[1].trimStart('*')
            if (name == apkName && hash.length == 64 && hash.all { it in '0'..'9' || it in 'a'..'f' }) return hash
        }
        return null
    }

    fun isTrusted(url: String): Boolean = url.startsWith(TRUSTED_PREFIX)
}
