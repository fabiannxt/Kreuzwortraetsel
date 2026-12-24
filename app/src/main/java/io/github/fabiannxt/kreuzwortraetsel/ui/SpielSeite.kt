package io.github.fabiannxt.kreuzwortraetsel.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import io.github.fabiannxt.kreuzwortraetsel.AppCore
import io.github.fabiannxt.kreuzwortraetsel.R
import io.github.fabiannxt.kreuzwortraetsel.kern.Art
import io.github.fabiannxt.kreuzwortraetsel.kern.Raetsel
import io.github.fabiannxt.kreuzwortraetsel.kern.Richtung
import io.github.fabiannxt.kreuzwortraetsel.kern.Spiel
import io.github.fabiannxt.kreuzwortraetsel.kern.Spielstand
import io.github.fabiannxt.kreuzwortraetsel.kern.sorte
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun SpielSeite(core: AppCore) {
    val spiel = core.spiel ?: return
    val stand = core.stand ?: return
    val r = spiel.raetsel
    var info by remember { mutableStateOf(false) }
    var menue by remember { mutableStateOf(false) }
    var liste by remember { mutableStateOf(false) }
    var neuFragen by remember { mutableStateOf(false) }
    val falsch = remember(stand, core.einstellungen.sofortPruefen) {
        if (core.einstellungen.sofortPruefen) spiel.falscheFelder(stand) else stand.falsch
    }

    Column(Modifier.fillMaxSize().safeDrawingPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
        Kopf("${r.art.text} ${r.nr}", core::zurueck) {
            Bildknopf(R.drawable.ic_info, "Anleitung") { info = true }
            Box {
                Bildknopf(R.drawable.ic_menue, "Menü") { menue = true }
                DropdownMenu(menue, { menue = false }, containerColor = Farben.karte) {
                    @Composable
                    fun punkt(text: String, an: Boolean = true, aktion: () -> Unit) =
                        DropdownMenuItem(text = { Text(text) }, onClick = { menue = false; aktion() }, enabled = an)
                    punkt("Buchstabe aufdecken", !stand.geloest) { core.deckeAuf() }
                    punkt("Fehler prüfen", !stand.geloest) { core.pruefe() }
                    punkt("Alle Fragen") { liste = true }
                    punkt(if (core.istAusgeblendet()) "Frage wieder zeigen" else "Frage nicht mehr zeigen") { core.frageUmschalten() }
                    punkt("Neu beginnen") { neuFragen = true }
                }
            }
        }
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            val quer = maxWidth > maxHeight * 1.15f
            // Bei wenig Platz schrumpfen die Tasten, damit das Gitter groß bleibt.
            val taste = (maxHeight * if (quer) 0.15f else 0.082f).coerceIn(38.dp, 60.dp)
            if (quer) Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                Spielfeld(core, r, stand, falsch, Modifier.weight(1f).fillMaxHeight())
                Column(Modifier.weight(1.1f), horizontalAlignment = Alignment.CenterHorizontally) { Bedienung(core, r, stand, taste) }
            } else Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                Spielfeld(core, r, stand, falsch, Modifier.weight(1f).fillMaxWidth())
                Bedienung(core, r, stand, taste)
            }
        }
    }

    if (info) InfoFenster("So geht’s", Texte.SPIEL) { info = false }
    if (liste) FragenListe(spiel, stand, { liste = false }) { core.waehle(it); liste = false }
    if (neuFragen) AlertDialog(
        onDismissRequest = { neuFragen = false },
        title = { Text("Neu beginnen?") },
        text = { Text("Alle Buchstaben in diesem Rätsel werden gelöscht.") },
        confirmButton = { TextButton(onClick = { neuFragen = false; core.neuBeginnen() }) { Text("Löschen") } },
        dismissButton = { TextButton(onClick = { neuFragen = false }) { Text("Abbrechen") } },
    )
}

@Composable
private fun Spielfeld(core: AppCore, r: Raetsel, stand: Spielstand, falsch: Set<Int>, modifier: Modifier) {
    Box(modifier.padding(horizontal = 6.dp, vertical = 4.dp)) {
        Gitter(r, stand, falsch, core::tippe, Modifier.fillMaxSize())
        val meldung = core.meldung
        LaunchedEffect(meldung) { if (meldung != null) { delay(4500); core.meldungWeg() } }
        AnimatedVisibility(meldung != null, Modifier.align(Alignment.BottomCenter), enter = fadeIn(), exit = fadeOut()) {
            // Beim Ausblenden bleibt der letzte Text stehen.
            var text by remember { mutableStateOf("") }
            if (meldung != null) text = meldung
            Text(
                text,
                Modifier.padding(8.dp).clip(RoundedCornerShape(10.dp)).background(Farben.tinte)
                    .semantics { liveRegion = LiveRegionMode.Polite }.padding(horizontal = 14.dp, vertical = 10.dp),
                color = Farben.papier, fontSize = 14.sp,
            )
        }
    }
}

@Composable
private fun Bedienung(core: AppCore, r: Raetsel, stand: Spielstand, taste: androidx.compose.ui.unit.Dp) {
    if (stand.geloest) {
        Geschafft(core, stand)
        return
    }
    FragenZeile(core, r, stand)
    Tastatur(taste, core.einstellungen.vibrieren, core::schreibe, core::loesche, Modifier.padding(bottom = 4.dp))
}

@Composable
private fun FragenZeile(core: AppCore, r: Raetsel, stand: Spielstand) {
    val farben = Farben
    Row(
        Modifier.widthIn(max = 640.dp).fillMaxWidth().padding(horizontal = 6.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(10.dp)).background(farben.marker)
            .pointerInput(Unit) {
                var weg = 0f
                detectHorizontalDragGestures(
                    onDragStart = { weg = 0f },
                    onDragEnd = { if (abs(weg) > 40.dp.toPx()) core.blaettere(if (weg < 0) 1 else -1) },
                ) { aenderung, dx -> aenderung.consume(); weg += dx }
            },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Bildknopf(R.drawable.ic_links, "Vorige Frage") { core.blaettere(-1) }
        Box(
            Modifier.weight(1f).clickable(onClickLabel = "Richtung wechseln") { core.wechsleRichtung() }
                .heightIn(min = 64.dp).padding(vertical = 6.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            AnimatedContent(
                stand.wort, label = "Frage",
                transitionSpec = { (fadeIn(tween(130)) + slideInVertically(tween(130)) { it / 6 }) togetherWith fadeOut(tween(70)) },
            ) { nummer ->
                val w = r.woerter[nummer]
                Column(Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }) {
                    val vorn = if (r.art == Art.KLASSISCH) "${w.nummer} ${w.richtung.text}" else w.richtung.text.replaceFirstChar(Char::uppercase)
                    Text("$vorn · ${w.laenge} Buchstaben", color = farben.leise, fontSize = 12.sp, maxLines = 1)
                    Text(
                        w.frage, color = farben.tinte, fontSize = 18.sp, lineHeight = 22.sp, fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        Bildknopf(R.drawable.ic_rechts, "Nächste Frage") { core.blaettere(1) }
    }
}

@Composable
private fun Geschafft(core: AppCore, stand: Spielstand) {
    Column(
        Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("Geschafft!", color = Farben.tinte, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 30.sp)
        val hilfen = stand.aufgedeckt.size
        Text(
            when (hilfen) { 0 -> "Ganz ohne Aufdecken gelöst."; 1 -> "Mit einem aufgedeckten Buchstaben."; else -> "Mit $hilfen aufgedeckten Buchstaben." },
            color = Farben.leise, fontSize = 15.sp,
        )
        val naechstes = remember(core.staende) { core.naechstesRaetsel() }
        val wartet = core.wartetAuf != null
        val sorte = core.spiel?.raetsel?.sorte
        Button(
            onClick = { if (naechstes != null) core.oeffne(naechstes) else if (sorte != null) core.neuesRaetsel(sorte) },
            Modifier.height(50.dp), enabled = !wartet,
        ) {
            val text = when {
                wartet -> "Wird gebaut … ${(core.bauFortschritt * 100).roundToInt()} %"
                naechstes != null -> "Nächstes Rätsel"
                else -> "Neues Rätsel"
            }
            Text(text, fontSize = 16.sp)
        }
        TextButton(onClick = core::zurueck) { Text("Zur Übersicht") }
    }
}

@Composable
private fun FragenListe(spiel: Spiel, stand: Spielstand, zu: () -> Unit, waehle: (Int) -> Unit) {
    val r = spiel.raetsel
    Dialog(onDismissRequest = zu) {
        Surface(shape = RoundedCornerShape(16.dp), color = Farben.karte) {
            LazyColumn(Modifier.fillMaxWidth().heightIn(max = 560.dp), contentPadding = PaddingValues(vertical = 12.dp)) {
                Richtung.entries.forEach { richtung ->
                    item {
                        Text(
                            richtung.text.replaceFirstChar(Char::uppercase), Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                            color = Farben.tinte, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 19.sp,
                        )
                    }
                    val woerter = r.woerter.indices.filter { r.woerter[it].richtung == richtung }
                    items(woerter.size) { k ->
                        val i = woerter[k]
                        val w = r.woerter[i]
                        val voll = spiel.istVoll(stand, i)
                        Row(
                            Modifier.fillMaxWidth().clickable { waehle(i) }
                                .background(if (i == stand.wort) Farben.marker else Farben.karte)
                                .heightIn(min = 48.dp).padding(horizontal = 20.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (r.art == Art.KLASSISCH) Text("${w.nummer}", Modifier.widthIn(min = 30.dp), color = Farben.leise, fontSize = 15.sp)
                            Text(w.frage, Modifier.weight(1f), color = if (voll) Farben.leise else Farben.tinte, fontSize = 16.sp)
                            Text(if (voll) "✓" else "${w.laenge}", Modifier.padding(start = 12.dp), color = Farben.leise, fontSize = 14.sp)
                        }
                    }
                }
            }
        }
    }
}
