package app.punktgenau.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Surface
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.punktgenau.data.OwnProfile

sealed interface StartUi {
    data object Loading : StartUi
    data object LoggedOut : StartUi
    data class Shown(val profile: OwnProfile) : StartUi
    data class Error(val message: String) : StartUi
}

/** Startbildschirm. Zum Aktualisieren nach unten ziehen. */
/** Ein Wert im Statusstreifen: klein beschriftet, groß dargestellt. */
@Composable
private fun StatCell(label: String, value: String, color: Color) {
    Column {
        Text(label.uppercase(), style = MaterialTheme.typography.labelMedium, color = color.copy(alpha = 0.8f))
        Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = color)
    }
}

/** Kachel für die Sprünge vom Startbildschirm; Pfeil und Text stehen links, nie gequetscht. */
@Composable
private fun NavTile(text: String, onClick: () -> Unit, modifier: Modifier) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("→", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleLarge)
            Text(text, style = MaterialTheme.typography.titleMedium, maxLines = 1)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StartScreen(
    ui: StartUi,
    themeMode: ThemeMode,
    onThemeChange: (ThemeMode) -> Unit,
    onLogin: () -> Unit,
    onRefresh: () -> Unit,
    onLogout: () -> Unit,
    onOpenClub: () -> Unit,
    onOpenSpieltag: () -> Unit,
    onOpenFavorites: () -> Unit,
    alertsOn: Boolean,
    onAlertsChange: (Boolean) -> Unit,
    update: app.punktgenau.data.update.UpdateUi = app.punktgenau.data.update.UpdateUi.Idle,
    installedName: String = "",
    canInstall: Boolean = false,
    onUpdateCheck: () -> Unit = {},
    onUpdateDownload: (app.punktgenau.data.update.UpdateUi.Available) -> Unit = {},
    onUpdateInstall: (app.punktgenau.data.update.UpdateUi.Ready) -> Unit = {},
    onAllowInstall: () -> Unit = {},
) {
    PullToRefreshBox(isRefreshing = ui == StartUi.Loading, onRefresh = onRefresh, modifier = Modifier.fillMaxSize()) {
    Column(
        Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        when (ui) {
            StartUi.Loading -> {
                ScreenTitle("punktgenau")
                LoadingBox()
            }
            StartUi.LoggedOut -> {
                ScreenTitle("punktgenau")
                AppCard {
                    Text("Anmeldung nötig", style = MaterialTheme.typography.titleLarge)
                    InfoText("Du meldest dich auf der Website von mytischtennis.de an. Dein Passwort bleibt dort und wird nicht in der App gespeichert.")
                    Spacer(Modifier.height(8.dp))
                    Button(onLogin, Modifier.fillMaxWidth()) { Text("Bei mytischtennis.de anmelden") }
                }
            }
            is StartUi.Error -> {
                ScreenTitle("punktgenau")
                AppCard {
                    Text(ui.message, style = MaterialTheme.typography.bodyLarge)
                    Spacer(Modifier.height(8.dp))
                    Button(onRefresh, Modifier.fillMaxWidth()) { Text("Erneut versuchen") }
                    OutlinedButton(onLogin, Modifier.fillMaxWidth()) { Text("Neu anmelden") }
                }
            }
            is StartUi.Shown -> {
                val p = ui.profile
                ScreenTitle(if (p.name != null) "Hallo, ${p.name}" else "Hallo")
                val main = p.ttr ?: p.qttr
                val on = Color.White
                HeroCard {
                    Text(
                        if (p.ttr != null) "DEIN TTR" else "DEIN Q-TTR",
                        style = MaterialTheme.typography.labelMedium,
                        color = on.copy(alpha = 0.85f),
                    )
                    Text(main?.toString() ?: "–", fontSize = 88.sp, fontWeight = FontWeight.Bold, letterSpacing = (-2).sp, color = on)
                    val last = p.events.lastOrNull { it.type == "meeting" }
                    // Statusstreifen: drei Werte nebeneinander in einer hellen Leiste im Hero.
                    // Ohne TTR zeigt das Q-TTR-Feld den Stand des Werts an.
                    val qttrLabel = if (p.ttr == null && p.qttrDate != null) "Q-TTR · Stand ${p.qttrDate}" else "Q-TTR"
                    Row(
                        Modifier.fillMaxWidth().padding(top = 14.dp).clip(MaterialTheme.shapes.medium).background(Color.White.copy(alpha = 0.16f)).padding(vertical = 12.dp, horizontal = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        StatCell(qttrLabel, p.qttr?.toString() ?: "–", on)
                        StatCell("Zuletzt", last?.let { deltaText(it.delta).first } ?: "–", on)
                        StatCell("Einträge", p.events.size.toString(), on)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NavTile("Favoriten", onOpenFavorites, Modifier.weight(1f))
                    NavTile("Verein", onOpenClub, Modifier.weight(1f))
                    NavTile("Spieltag", onOpenSpieltag, Modifier.weight(1f))
                }
            }
        }
        SectionLabel("Benachrichtigungen")
        AppCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Spiele melden", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
                    Text(
                        "Kommende Spiele (3 Stunden vorher) und neue Ergebnisse deiner Mannschaften. Die Prüfung läuft alle drei Stunden im Hintergrund.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(checked = alertsOn, onCheckedChange = onAlertsChange)
            }
        }
        SectionLabel("Darstellung")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ThemeMode.entries.forEach { m -> FilterChip(themeMode == m, { onThemeChange(m) }, { Text(m.label) }) }
        }
        UpdateCard(update, installedName, canInstall, onUpdateCheck, onUpdateDownload, onUpdateInstall, onAllowInstall)
        if (ui is StartUi.Shown) {
            SectionLabel("Konto")
            OutlinedButton(onLogout, Modifier.fillMaxWidth()) { Text("Abmelden und Daten löschen") }
        }
        Spacer(Modifier.height(24.dp))
    }
    }
}
