package app.punktgenau.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.punktgenau.data.update.UpdateUi

/** Abschnitt „App-Update“ auf der Startseite. */
@Composable
fun UpdateCard(
    state: UpdateUi,
    installedName: String,
    canInstall: Boolean,
    onCheck: () -> Unit,
    onDownload: (UpdateUi.Available) -> Unit,
    onInstall: (UpdateUi.Ready) -> Unit,
    onAllowInstall: () -> Unit,
) {
    SectionLabel("App-Update")
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        when (state) {
            UpdateUi.Idle, UpdateUi.UpToDate -> {
                Text(
                    if (state == UpdateUi.UpToDate) "punktgenau $installedName ist aktuell." else "Installiert: punktgenau $installedName",
                    style = MaterialTheme.typography.bodyMedium,
                )
                OutlinedButton(onCheck, Modifier.fillMaxWidth()) { Text("Nach Updates suchen") }
            }
            UpdateUi.Checking -> Text("Suche nach Updates …", style = MaterialTheme.typography.bodyMedium)
            is UpdateUi.Available -> {
                Text(
                    "Neue Version ${state.release.versionName} verfügbar (installiert: $installedName).",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Button(onClick = { onDownload(state) }, Modifier.fillMaxWidth()) { Text("Herunterladen") }
            }
            is UpdateUi.Downloading -> Text("Lade ${state.release.versionName} …", style = MaterialTheme.typography.bodyMedium)
            is UpdateUi.Ready -> {
                Text(
                    "Version ${state.release.versionName} ist heruntergeladen und geprüft.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                if (canInstall) {
                    Button(onClick = { onInstall(state) }, Modifier.fillMaxWidth()) { Text("Jetzt installieren") }
                } else {
                    Text(
                        "Damit punktgenau installiert werden kann, erlaube „Unbekannte Apps installieren“ für diese App.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedButton(onAllowInstall, Modifier.fillMaxWidth()) { Text("Einstellung öffnen") }
                }
            }
            is UpdateUi.Failed -> {
                Text(
                    "Update fehlgeschlagen: ${state.message}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
                OutlinedButton(onCheck, Modifier.fillMaxWidth()) { Text("Erneut prüfen") }
            }
        }
    }
}
