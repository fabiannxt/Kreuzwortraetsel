package io.github.fabiannxt.kreuzwortraetsel.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** Alle Farben der App. Vorbild ist die Rätselseite einer Zeitung mit Textmarker. */
@Immutable
data class Farbsatz(
    val papier: Color,
    val karte: Color,
    val tinte: Color,
    val leise: Color,
    val linie: Color,
    val akzent: Color,
    val aufAkzent: Color,
    val feld: Color,
    val block: Color,
    val frageFeld: Color,
    val marker: Color,
    val markerStark: Color,
    val aufMarkerStark: Color,
    val falsch: Color,
    val aufgedeckt: Color,
    val fertig: Color,
    val taste: Color,
)

private val hell = Farbsatz(
    papier = Color(0xFFF1F2EE), karte = Color(0xFFFFFFFF), tinte = Color(0xFF1C2430), leise = Color(0xFF5B6472),
    linie = Color(0xFF9AA3AE), akzent = Color(0xFF1F5A7A), aufAkzent = Color(0xFFFFFFFF), feld = Color(0xFFFFFFFF),
    block = Color(0xFF2A3442), frageFeld = Color(0xFFDDE5EA), marker = Color(0xFFFFF1B0), markerStark = Color(0xFFFFCB3D),
    aufMarkerStark = Color(0xFF1C2430), falsch = Color(0xFFC0281C), aufgedeckt = Color(0xFF1F6FA3),
    fertig = Color(0xFFBFE3C6), taste = Color(0xFFFFFFFF),
)

private val dunkel = Farbsatz(
    papier = Color(0xFF12161C), karte = Color(0xFF1D232C), tinte = Color(0xFFE9ECF0), leise = Color(0xFFA0AAB6),
    linie = Color(0xFF4A5563), akzent = Color(0xFF8CC7E8), aufAkzent = Color(0xFF0B2230), feld = Color(0xFF262D38),
    block = Color(0xFF0A0D11), frageFeld = Color(0xFF38434F), marker = Color(0xFF4F4724), markerStark = Color(0xFFE5B22E),
    aufMarkerStark = Color(0xFF16130A), falsch = Color(0xFFFF8478), aufgedeckt = Color(0xFF8CC7E8),
    fertig = Color(0xFF2C5538), taste = Color(0xFF2B333F),
)

private val lokaleFarben = staticCompositionLocalOf { hell }

val Farben: Farbsatz
    @Composable @ReadOnlyComposable get() = lokaleFarben.current

@Composable
fun AppDesign(istDunkel: Boolean, inhalt: @Composable () -> Unit) {
    val f = if (istDunkel) dunkel else hell
    val basis = if (istDunkel) darkColorScheme() else lightColorScheme()
    val schema = basis.copy(
        primary = f.akzent, onPrimary = f.aufAkzent, background = f.papier, onBackground = f.tinte,
        surface = f.karte, onSurface = f.tinte, onSurfaceVariant = f.leise, outline = f.linie, outlineVariant = f.linie,
        surfaceContainer = f.karte, surfaceContainerHigh = f.karte, surfaceContainerHighest = f.frageFeld,
        surfaceContainerLow = f.karte, secondaryContainer = f.marker, onSecondaryContainer = f.tinte, error = f.falsch,
    )
    CompositionLocalProvider(lokaleFarben provides f) { MaterialTheme(colorScheme = schema, content = inhalt) }
}
