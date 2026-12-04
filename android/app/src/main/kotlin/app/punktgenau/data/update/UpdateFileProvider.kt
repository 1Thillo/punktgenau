package app.punktgenau.data.update

import androidx.core.content.FileProvider

/** Eigene Klasse, damit der Update-Provider nicht mit dem Kalender-Provider im Manifest zusammenfällt. */
class UpdateFileProvider : FileProvider()
