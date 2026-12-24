package io.github.fabiannxt.kreuzwortraetsel.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.fabiannxt.kreuzwortraetsel.AppCore
import io.github.fabiannxt.kreuzwortraetsel.R
import io.github.fabiannxt.kreuzwortraetsel.daten.passtZu
import io.github.fabiannxt.kreuzwortraetsel.kern.Art
import io.github.fabiannxt.kreuzwortraetsel.kern.Einstellungen
import io.github.fabiannxt.kreuzwortraetsel.kern.Groesse
import io.github.fabiannxt.kreuzwortraetsel.kern.Raetsel
import io.github.fabiannxt.kreuzwortraetsel.kern.Spiel
import io.github.fabiannxt.kreuzwortraetsel.kern.Stufe
import kotlin.math.roundToInt

@Composable
fun ListenSeite(core: AppCore) {
    var info by remember { mutableStateOf(false) }
    val e = core.einstellungen
    val auswahl = remember(core.raetsel, e) {
        core.raetsel.filter { it.art == e.art && it.groesse == e.groesse && it.stufe == e.stufe }.sortedBy { it.nr }
    }
    val offen = core.raetsel.firstOrNull { it.id == core.zuletzt }
        ?.takeIf { r -> core.staende[r.id].let { it != null && !it.geloest && it.passtZu(r) } }

    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        Kopf("Kreuzworträtsel", null) {
            Bildknopf(R.drawable.ic_info, "Anleitung") { info = true }
            Bildknopf(R.drawable.ic_einstellungen, "Einstellungen", core::zeigeEinstellungen)
        }
        if (!core.geladen) return@Column
        LazyVerticalGrid(
            GridCells.Adaptive(100.dp), Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (offen != null) item(key = "offen", span = { GridItemSpan(maxLineSpan) }) { Weiterspielen(core, offen) }
            item(key = "wahl", span = { GridItemSpan(maxLineSpan) }) { Raetselwahl(e, core::stelleEin) }
            item(key = "neu") { NeuKachel(core) }
            items(auswahl, key = { it.id }) { Kachel(core, it) }
        }
    }
    if (info) InfoFenster("Rätsel aussuchen", Texte.LISTE) { info = false }
}

@Composable
private fun Weiterspielen(core: AppCore, r: Raetsel) {
    Row(
        Modifier.fillMaxWidth().padding(top = 4.dp).clip(RoundedCornerShape(14.dp)).background(Farben.markerStark)
            .clickable { core.oeffne(r) }.padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text("Weiterspielen", color = Farben.aufMarkerStark, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Text("${r.art.text} ${r.nr} · ${r.groesse.text} · ${r.stufe.text}", color = Farben.aufMarkerStark, fontSize = 14.sp)
        }
        Icon(painterResource(R.drawable.ic_rechts), null, tint = Farben.aufMarkerStark)
    }
}

/** Auswahl von Art, Größe und Schwierigkeit. Steht in der Übersicht und in den Einstellungen. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Raetselwahl(e: Einstellungen, stelleEin: (Einstellungen) -> Unit) {
    @Composable
    fun <T> reihe(alle: List<T>, jetzt: T, text: (T) -> String, waehle: (T) -> Unit) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            alle.forEach { x -> FilterChip(x == jetzt, { waehle(x) }, { Text(text(x), fontSize = 15.sp) }) }
        }
    }
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        reihe(Art.entries, e.art, { it.text }) { stelleEin(e.copy(art = it)) }
        reihe(Groesse.entries, e.groesse, { it.text }) { stelleEin(e.copy(groesse = it)) }
        reihe(Stufe.entries, e.stufe, { it.text }) { stelleEin(e.copy(stufe = it)) }
    }
}

/** Baut ein neues Rätsel der gewählten Sorte. */
@Composable
private fun NeuKachel(core: AppCore) {
    val wartet = core.wartetAuf != null
    val form = RoundedCornerShape(12.dp)
    val text = when {
        wartet -> "Wird gebaut …"
        core.bauFehler -> "Nochmal versuchen"
        else -> "Neues Rätsel"
    }
    Column(
        Modifier.heightIn(min = 104.dp).clip(form).background(Farben.marker)
            .border(1.dp, Farben.markerStark, form)
            .clickable { if (wartet) core.nichtMehrWarten() else core.neuesRaetsel() }
            .clearAndSetSemantics { contentDescription = if (wartet) "$text Zum Abbrechen tippen" else text }
            .padding(12.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Text("+", color = Farben.tinte, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 30.sp)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(text, color = Farben.tinte, fontSize = 13.sp, maxLines = 1)
            Box(Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)).background(if (wartet) Farben.karte else Farben.marker)) {
                if (wartet) Box(Modifier.fillMaxWidth(core.bauFortschritt.coerceIn(0.03f, 1f)).fillMaxHeight().background(Farben.markerStark))
            }
        }
    }
}

@Composable
private fun Kachel(core: AppCore, r: Raetsel) {
    val stand = core.staende[r.id]?.takeIf { it.passtZu(r) }
    val anteil = remember(stand) { if (stand == null) 0f else Spiel(r).fortschritt(stand) }
    val geloest = stand?.geloest == true
    val form = RoundedCornerShape(12.dp)
    Column(
        Modifier.heightIn(min = 104.dp).clip(form).background(if (geloest) Farben.fertig else Farben.karte)
            .border(1.dp, Farben.linie.copy(alpha = 0.5f), form)
            .clickable { core.oeffne(r) }
            .clearAndSetSemantics {
                contentDescription = "Rätsel ${r.nr}, " + when {
                    geloest -> "gelöst"
                    anteil > 0f -> "${(anteil * 100).roundToInt()} Prozent ausgefüllt"
                    else -> "noch nicht begonnen"
                }
            }
            .padding(12.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("${r.nr}", Modifier.weight(1f), color = Farben.tinte, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 30.sp)
            if (geloest) Icon(painterResource(R.drawable.ic_haken), null, tint = Farben.tinte)
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                "${r.woerter.size} Fragen",
                color = if (geloest) Farben.tinte else Farben.leise, fontSize = 13.sp, maxLines = 1,
            )
            Box(Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)).background(Farben.frageFeld)) {
                if (anteil > 0f) Box(Modifier.fillMaxWidth(anteil).fillMaxHeight().background(if (geloest) Farben.tinte else Farben.markerStark))
            }
        }
    }
}
