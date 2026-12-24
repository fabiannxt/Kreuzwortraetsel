package io.github.fabiannxt.kreuzwortraetsel.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.fabiannxt.kreuzwortraetsel.AppCore
import io.github.fabiannxt.kreuzwortraetsel.BuildConfig
import io.github.fabiannxt.kreuzwortraetsel.R
import io.github.fabiannxt.kreuzwortraetsel.kern.Design

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EinstellungenSeite(core: AppCore) {
    var info by remember { mutableStateOf(false) }
    var wiederZeigen by remember { mutableStateOf(false) }
    val e = core.einstellungen
    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        Kopf("Einstellungen", core::zurueck) { Bildknopf(R.drawable.ic_info, "Anleitung") { info = true } }
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 32.dp)) {
            Abschnitt("Rätsel")
            Raetselwahl(e, core::stelleEin)

            Abschnitt("Schreiben")
            Schalter("Volle Felder überspringen", "Der Cursor geht gleich zum nächsten leeren Feld.", e.ueberspringen) { core.stelleEin(e.copy(ueberspringen = it)) }
            Schalter("Zur nächsten Frage springen", "Sobald ein Wort voll ist, geht es bei der nächsten offenen Frage weiter.", e.weiterspringen) { core.stelleEin(e.copy(weiterspringen = it)) }
            Schalter("Tasten vibrieren", "Klappt nur, wenn die Vibration auch am Handy an ist.", e.vibrieren) { core.stelleEin(e.copy(vibrieren = it)) }

            Abschnitt("Hilfe")
            Schalter("Fehler sofort zeigen", "Falsche Buchstaben werden gleich beim Schreiben rot.", e.sofortPruefen) { core.stelleEin(e.copy(sofortPruefen = it)) }

            if (core.ausgeblendet.isNotEmpty()) {
                val n = core.ausgeblendet.size
                Text(
                    if (n == 1) "Eine Frage ist ausgeblendet." else "$n Fragen sind ausgeblendet.",
                    Modifier.padding(top = 8.dp), color = Farben.tinte, fontSize = 16.sp,
                )
                TextButton(onClick = { wiederZeigen = true }, contentPadding = PaddingValues(0.dp)) { Text("Alle wieder zeigen", fontSize = 15.sp) }
            }

            Abschnitt("Aussehen")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Design.entries.forEach { d -> FilterChip(d == e.design, { core.stelleEin(e.copy(design = d)) }, { Text(d.text, fontSize = 15.sp) }) }
            }

            Abschnitt("Über die App")
            Text(Texte.QUELLEN, color = Farben.leise, fontSize = 14.sp, lineHeight = 20.sp)
            Text("Version ${BuildConfig.VERSION_NAME}", Modifier.padding(top = 12.dp), color = Farben.leise, fontSize = 14.sp)
        }
    }
    if (wiederZeigen) AlertDialog(
        onDismissRequest = { wiederZeigen = false },
        title = { Text("Alle Fragen wieder zeigen?") },
        text = { Text("Ausgeblendete Fragen können dann wieder in neuen Rätseln vorkommen.") },
        confirmButton = { TextButton(onClick = { wiederZeigen = false; core.alleFragenWiederZeigen() }) { Text("Wieder zeigen") } },
        dismissButton = { TextButton(onClick = { wiederZeigen = false }) { Text("Abbrechen") } },
    )
    if (info) InfoFenster("Einstellungen", Texte.EINSTELLUNGEN) { info = false }
}

@Composable
private fun Abschnitt(titel: String) = Text(
    titel, Modifier.padding(top = 22.dp, bottom = 6.dp).semantics { heading() }, color = Farben.tinte,
    fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 19.sp,
)

@Composable
private fun Schalter(titel: String, text: String, an: Boolean, stelle: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().toggleable(an, role = Role.Switch, onValueChange = stelle).heightIn(min = 60.dp).padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = 16.dp)) {
            Text(titel, color = Farben.tinte, fontSize = 16.sp)
            Text(text, color = Farben.leise, fontSize = 13.sp, lineHeight = 18.sp)
        }
        Switch(an, onCheckedChange = null)
    }
}
