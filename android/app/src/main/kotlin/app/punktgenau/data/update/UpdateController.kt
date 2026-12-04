package app.punktgenau.data.update

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.punktgenau.domain.AppRelease
import app.punktgenau.domain.AppUpdate
import java.io.File

/** Zustand der App-Aktualisierung, von der Startseite gezeigt. */
sealed interface UpdateUi {
    data object Idle : UpdateUi
    data object Checking : UpdateUi
    data object UpToDate : UpdateUi
    data class Available(val release: AppRelease) : UpdateUi
    data class Downloading(val release: AppRelease) : UpdateUi
    data class Ready(val release: AppRelease, val apk: File) : UpdateUi
    data class Failed(val message: String) : UpdateUi
}

/**
 * Prüft das neueste GitHub-Release, lädt die APK und bereitet die Installation vor.
 * [installedCode] liefert den installierten Versionscode.
 */
class UpdateController(
    private val repo: UpdateRepository,
    private val installedCode: () -> Int,
) {
    var state: UpdateUi by mutableStateOf(UpdateUi.Idle)
        private set

    suspend fun check() {
        state = UpdateUi.Checking
        state = try {
            val release = repo.latest()
            when {
                release == null -> UpdateUi.Failed("Kein passendes Release gefunden")
                AppUpdate.isNewer(release, installedCode()) -> UpdateUi.Available(release)
                else -> UpdateUi.UpToDate
            }
        } catch (e: Exception) {
            UpdateUi.Failed(e.message ?: "Prüfung fehlgeschlagen")
        }
    }

    suspend fun download(release: AppRelease) {
        state = UpdateUi.Downloading(release)
        state = try {
            UpdateUi.Ready(release, repo.download(release))
        } catch (e: Exception) {
            UpdateUi.Failed(e.message ?: "Download fehlgeschlagen")
        }
    }
}
