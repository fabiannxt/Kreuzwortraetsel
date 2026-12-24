package io.github.fabiannxt.kreuzwortraetsel.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.fabiannxt.kreuzwortraetsel.R
import kotlinx.coroutines.delay

private const val LOESCHEN = '<'
private val REIHEN = listOf("QWERTZUIOP", "ASDFGHJKL$LOESCHEN", "YXCVBNMÄÖÜ")

/** Eigene Tastatur: überall gleich große Tasten, keine Autokorrektur, schreibt schon beim Berühren. */
@Composable
fun Tastatur(tastenHoehe: Dp, vibrieren: Boolean, beiZeichen: (Char) -> Unit, beiLoeschen: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.widthIn(max = 640.dp).fillMaxWidth().padding(horizontal = 3.dp)) {
        REIHEN.forEach { reihe ->
            Row(Modifier.fillMaxWidth().height(tastenHoehe), horizontalArrangement = Arrangement.Center) {
                reihe.forEach { z ->
                    if (z == LOESCHEN) Taste("Löschen", null, true, vibrieren, Modifier.weight(1f), beiLoeschen)
                    else Taste(z.toString(), z, false, vibrieren, Modifier.weight(1f)) { beiZeichen(z) }
                }
            }
        }
    }
}

@Composable
private fun Taste(name: String, zeichen: Char?, wiederholen: Boolean, vibrieren: Boolean, modifier: Modifier, aktion: () -> Unit) {
    val ansicht = LocalView.current
    val dichte = LocalDensity.current
    val farben = Farben
    var gedrueckt by remember { mutableStateOf(false) }
    val aktuell by rememberUpdatedState(aktion)
    val mitVibration by rememberUpdatedState(vibrieren)
    fun ausloesen() {
        if (mitVibration) ansicht.performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP)
        aktuell()
    }
    if (wiederholen) LaunchedEffect(gedrueckt) {
        if (gedrueckt) { delay(420); while (true) { ausloesen(); delay(110) } }
    }
    // Die ganze Fläche samt Zwischenraum reagiert, damit kein Tipp danebengeht.
    Box(
        modifier.fillMaxHeight()
            .clearAndSetSemantics {
                contentDescription = name
                role = Role.Button
                onClick { aktuell(); true }
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown().consume()
                    gedrueckt = true
                    ausloesen()
                    waitForUpOrCancellation()
                    gedrueckt = false
                }
            }
            .padding(horizontal = 2.dp, vertical = 3.dp),
    ) {
        Box(
            Modifier.fillMaxWidth().fillMaxHeight().clip(RoundedCornerShape(7.dp))
                .background(if (gedrueckt) farben.markerStark else farben.taste),
            contentAlignment = Alignment.Center,
        ) {
            val farbe = if (gedrueckt) farben.aufMarkerStark else farben.tinte
            if (zeichen == null) Icon(painterResource(R.drawable.ic_loeschen), null, tint = farbe)
            // Die Tasten sind fest groß, deshalb wächst die Schrift hier nicht mit der Systemschrift.
            else Text(name, color = farbe, fontSize = with(dichte) { 20.dp.toSp() }, fontWeight = FontWeight.Medium)
        }
    }
}
