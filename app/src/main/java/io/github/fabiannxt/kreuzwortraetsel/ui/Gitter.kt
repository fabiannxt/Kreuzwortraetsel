package io.github.fabiannxt.kreuzwortraetsel.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import io.github.fabiannxt.kreuzwortraetsel.kern.Art
import io.github.fabiannxt.kreuzwortraetsel.kern.Raetsel
import io.github.fabiannxt.kreuzwortraetsel.kern.Richtung
import io.github.fabiannxt.kreuzwortraetsel.kern.Spielstand
import kotlinx.coroutines.launch
import kotlin.math.floor
import kotlin.math.min

private const val MAX_ZOOM = 3.5f

/** Fertig gesetzte Texte, damit beim Zeichnen nichts mehr berechnet werden muss. */
private class Schriftsatz(m: TextMeasurer, private val d: Density, r: Raetsel, val zelle: Float) {
    private fun stil(px: Float, dick: FontWeight) = with(d) { TextStyle(fontSize = px.toSp(), fontWeight = dick) }
    val buchstaben: Map<Char, TextLayoutResult> =
        ('A'..'Z').associateWith { m.measure(it.toString(), stil(zelle * 0.6f, FontWeight.SemiBold)) }
    val nummern: Map<Int, TextLayoutResult> =
        if (r.art != Art.KLASSISCH) emptyMap()
        else r.woerter.indices.associate { i ->
            r.felder[i].first() to m.measure(r.woerter[i].nummer.toString(), stil(zelle * 0.26f, FontWeight.Medium))
        }

    /** Feld -> Fragen von oben nach unten. */
    val fragen: Map<Int, List<TextLayoutResult>> =
        if (r.art != Art.SCHWEDEN) emptyMap()
        else r.woerter.mapNotNull { it.frageFeld }.distinct().associateWith { feld ->
            val liste = r.fragenIn(feld)
            liste.map { frage(m, d, r.woerter[it].frage, zelle * 0.94f, zelle * 0.94f / liste.size) }
        }

    private fun frage(m: TextMeasurer, d: Density, text: String, breite: Float, hoehe: Float): TextLayoutResult {
        var groesse = zelle * 0.2f
        while (true) {
            val stil = with(d) {
                TextStyle(
                    fontSize = groesse.toSp(), lineHeight = (groesse * 1.08f).toSp(), textAlign = TextAlign.Center,
                    hyphens = Hyphens.Auto, lineBreak = LineBreak.Paragraph, localeList = LocaleList("de-DE"),
                    fontWeight = FontWeight.Medium,
                )
            }
            val b = breite.toInt().coerceAtLeast(1)
            val t = m.measure(
                text, stil, overflow = TextOverflow.Clip,
                constraints = Constraints(minWidth = b, maxWidth = b),
            )
            // Lieber etwas kleiner als ein einsamer Rest wie „Buchsta-be“ in der letzten Zeile.
            val rest = t.getLineEnd(t.lineCount - 1) - t.getLineStart(t.lineCount - 1)
            val schoen = t.lineCount == 1 || rest > 3 || groesse < zelle * 0.16f
            if ((t.size.height <= hoehe && schoen) || groesse < zelle * 0.09f) return t
            groesse *= 0.92f
        }
    }
}

@Composable
fun Gitter(
    raetsel: Raetsel,
    stand: Spielstand,
    falsch: Set<Int>,
    beiTipp: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val farben = Farben
    val dichte = LocalDensity.current
    val messer = rememberTextMeasurer(cacheSize = 0)
    val aktuellerTipp by rememberUpdatedState(beiTipp)
    val ablauf = rememberCoroutineScope()

    BoxWithConstraints(modifier.clipToBounds(), contentAlignment = Alignment.TopStart) {
        val platzB = constraints.maxWidth.toFloat()
        val platzH = constraints.maxHeight.toFloat()
        val zelle = floor(min(platzB / raetsel.breite, platzH / raetsel.hoehe)).coerceAtLeast(1f)
        val b = zelle * raetsel.breite
        val h = zelle * raetsel.hoehe
        val satz = remember(raetsel, zelle, dichte) { Schriftsatz(messer, dichte, raetsel, zelle) }

        var zoom by remember(raetsel) { mutableFloatStateOf(1f) }
        val lage = remember(raetsel) { Animatable(Offset.Zero, Offset.VectorConverter) }

        /** Hält das Gitter im Bild: kleiner als der Platz = mittig, sonst ohne Lücke am Rand. */
        fun begrenze(o: Offset, z: Float) = Offset(
            if (b * z <= platzB) (platzB - b * z) / 2 else o.x.coerceIn(platzB - b * z, 0f),
            if (h * z <= platzH) (platzH - h * z) / 2 else o.y.coerceIn(platzH - h * z, 0f),
        )
        LaunchedEffect(b, h, platzB, platzH) { lage.snapTo(begrenze(lage.value, zoom)) }

        // Beim Schreiben im gezoomten Gitter wandert der Ausschnitt mit.
        LaunchedEffect(stand.feld, stand.wort) {
            if (zoom <= 1.01f) return@LaunchedEffect
            val z = zoom * zelle
            val x = lage.value.x + (stand.feld % raetsel.breite) * z
            val y = lage.value.y + (stand.feld / raetsel.breite) * z
            val rand = min(z, min(platzB, platzH) / 4)
            val dx = if (x < rand) rand - x else if (x + z > platzB - rand) platzB - rand - x - z else 0f
            val dy = if (y < rand) rand - y else if (y + z > platzH - rand) platzH - rand - y - z else 0f
            if (dx != 0f || dy != 0f) lage.animateTo(begrenze(lage.value + Offset(dx, dy), zoom), tween(220, easing = FastOutSlowInEasing))
        }

        // Der Cursor gleitet, der neue Buchstabe federt kurz auf.
        val ziel = Offset((stand.feld % raetsel.breite).toFloat(), (stand.feld / raetsel.breite).toFloat())
        val cursor = remember(raetsel) { Animatable(ziel, Offset.VectorConverter) }
        LaunchedEffect(ziel) { cursor.animateTo(ziel, spring(Spring.DampingRatioNoBouncy, Spring.StiffnessMedium)) }
        val huepfer = remember(raetsel) { Animatable(1f) }
        var vorher by remember(raetsel) { mutableStateOf(stand.buchstaben) }
        var neuesFeld by remember(raetsel) { mutableIntStateOf(-1) }
        LaunchedEffect(stand.buchstaben) {
            val alt = vorher
            vorher = stand.buchstaben
            val i = stand.buchstaben.indices.lastOrNull { stand.buchstaben[it] != alt[it] && stand.buchstaben[it] != ' ' } ?: return@LaunchedEffect
            neuesFeld = i
            huepfer.snapTo(0.6f)
            huepfer.animateTo(1f, spring(0.5f, Spring.StiffnessMedium))
        }
        val welle = remember(raetsel) { Animatable(if (stand.geloest) 1f else 0f) }
        LaunchedEffect(stand.geloest) {
            if (stand.geloest) welle.animateTo(1f, tween(1100, easing = LinearEasing)) else welle.snapTo(0f)
        }

        val wortFelder = remember(raetsel, stand.wort) { raetsel.felder[stand.wort].toHashSet() }
        val frageFeld = raetsel.woerter[stand.wort].frageFeld

        Canvas(
            Modifier
                .size(with(dichte) { platzB.toDp() }, with(dichte) { platzH.toDp() })
                .semantics { contentDescription = "Rätselgitter" }
                .pointerInput(raetsel, zelle) {
                    detectTapGestures { p ->
                        val q = (p - lage.value) / (zoom * zelle)
                        val s = floor(q.x).toInt()
                        val z = floor(q.y).toInt()
                        if (s in 0 until raetsel.breite && z in 0 until raetsel.hoehe) aktuellerTipp(z * raetsel.breite + s)
                    }
                }
                .pointerInput(raetsel, zelle, platzB, platzH) {
                    detectTransformGestures { mitte, schub, faktor, _ ->
                        val neu = (zoom * faktor).coerceIn(1f, MAX_ZOOM)
                        val o = mitte - (mitte - lage.value) * (neu / zoom) + schub
                        zoom = neu
                        ablauf.launch { lage.snapTo(begrenze(o, neu)) }
                    }
                }
                .graphicsLayer {
                    transformOrigin = TransformOrigin(0f, 0f)
                    scaleX = zoom
                    scaleY = zoom
                    translationX = lage.value.x
                    translationY = lage.value.y
                },
        ) {
            val strich = (zelle * 0.03f).coerceAtLeast(1f)
            drawRect(farben.linie, size = Size(b, h))
            for (feld in raetsel.loesung.indices) {
                val s = feld % raetsel.breite
                val z = feld / raetsel.breite
                val ecke = Offset(s * zelle, z * zelle)
                if (!raetsel.istBuchstabe(feld)) {
                    fragenFeld(farben, satz, raetsel, feld, ecke, strich, aktiv = feld == frageFeld, stand.wort)
                    continue
                }
                // Welle von links oben nach rechts unten, wenn alles gelöst ist.
                val weg = (s + z).toFloat() / (raetsel.breite + raetsel.hoehe)
                val gruen = ((welle.value * 1.4f - weg) / 0.4f).coerceIn(0f, 1f)
                val grund = if (feld in wortFelder && !stand.geloest) farben.marker else farben.feld
                kachel(lerp(grund, farben.fertig, gruen), ecke, zelle, strich)
            }
            if (!stand.geloest) kachel(farben.markerStark, cursor.value * zelle, zelle, strich)
            for (feld in raetsel.buchstabenFelder) {
                val ecke = Offset((feld % raetsel.breite) * zelle, (feld / raetsel.breite) * zelle)
                val aktiv = feld == stand.feld && !stand.geloest
                satz.nummern[feld]?.let {
                    drawText(it, if (aktiv) farben.aufMarkerStark else farben.leise, ecke + Offset(zelle * 0.08f, zelle * 0.03f))
                }
                val zeichen = stand.buchstaben[feld]
                val t = satz.buchstaben[zeichen] ?: continue
                val farbe = when {
                    feld in falsch -> if (aktiv) Color(0xFF8E130A) else farben.falsch
                    aktiv -> farben.aufMarkerStark
                    feld in stand.aufgedeckt -> farben.aufgedeckt
                    else -> farben.tinte
                }
                val mitte = ecke + Offset(zelle / 2, zelle * if (raetsel.art == Art.KLASSISCH) 0.56f else 0.5f)
                val oben = mitte - Offset(t.size.width / 2f, t.size.height / 2f)
                if (feld == neuesFeld) scale(huepfer.value, mitte) { drawText(t, farbe, oben) } else drawText(t, farbe, oben)
                if (feld in falsch) {
                    drawLine(farbe, ecke + Offset(zelle * 0.15f, zelle * 0.85f), ecke + Offset(zelle * 0.85f, zelle * 0.15f), strich * 1.5f)
                }
            }
            if (raetsel.art == Art.SCHWEDEN) pfeile(raetsel, zelle, farben.leise)
        }
    }
}

private fun DrawScope.kachel(farbe: Color, ecke: Offset, zelle: Float, strich: Float) =
    drawRect(farbe, ecke + Offset(strich / 2, strich / 2), Size(zelle - strich, zelle - strich))

private fun DrawScope.fragenFeld(
    farben: Farbsatz, satz: Schriftsatz, r: Raetsel, feld: Int, ecke: Offset, strich: Float, aktiv: Boolean, wort: Int,
) {
    val zelle = satz.zelle
    val texte = satz.fragen[feld]
    if (texte == null) {
        kachel(if (r.art == Art.KLASSISCH) farben.block else farben.linie, ecke, zelle, if (r.art == Art.KLASSISCH) 0f else strich)
        return
    }
    kachel(farben.frageFeld, ecke, zelle, strich)
    val hoehe = zelle / texte.size
    val nummern = r.fragenIn(feld)
    texte.forEachIndexed { i, t ->
        val oben = ecke + Offset(0f, i * hoehe)
        if (aktiv && nummern[i] == wort) {
            drawRect(farben.marker, oben + Offset(strich / 2, strich / 2), Size(zelle - strich, hoehe - strich))
        }
        clipRect(oben.x, oben.y, oben.x + zelle, oben.y + hoehe) {
            drawText(t, farben.tinte, oben + Offset((zelle - t.size.width) / 2, ((hoehe - t.size.height) / 2).coerceAtLeast(0f)))
        }
        if (i > 0) drawLine(farben.linie, oben, oben + Offset(zelle, 0f), strich)
    }
}

/** Kleine Pfeile im ersten Feld jedes Wortes: Sie zeigen, wohin die Antwort läuft. */
private fun DrawScope.pfeile(r: Raetsel, zelle: Float, farbe: Color) {
    val g = zelle * 0.11f
    val dick = (zelle * 0.03f).coerceAtLeast(1f)
    r.woerter.forEachIndexed { i, w ->
        val start = r.felder[i].first()
        val frage = w.frageFeld ?: return@forEachIndexed
        val x = (start % r.breite) * zelle
        val y = (start / r.breite) * zelle
        val vonLinks = frage == start - 1
        val waagerecht = w.richtung == Richtung.WAAGERECHT
        val spitze: Offset
        if (vonLinks == waagerecht) {
            // Frage steht in Schreibrichtung davor: nur eine Spitze am Rand.
            spitze = if (waagerecht) Offset(x + g * 1.1f, y + zelle / 2) else Offset(x + zelle / 2, y + g * 1.1f)
        } else {
            // Der Pfeil knickt ab.
            val a = if (vonLinks) Offset(x, y + zelle * 0.14f) else Offset(x + zelle * 0.14f, y)
            val knick = Offset(x + zelle * 0.14f, y + zelle * 0.14f)
            spitze = if (waagerecht) knick + Offset(g * 1.5f, 0f) else knick + Offset(0f, g * 1.5f)
            drawLine(farbe, a, knick, dick)
            drawLine(farbe, knick, spitze, dick)
        }
        val pfad = Path().apply {
            moveTo(spitze.x, spitze.y)
            if (waagerecht) { lineTo(spitze.x - g, spitze.y - g * 0.7f); lineTo(spitze.x - g, spitze.y + g * 0.7f) }
            else { lineTo(spitze.x - g * 0.7f, spitze.y - g); lineTo(spitze.x + g * 0.7f, spitze.y - g) }
            close()
        }
        drawPath(pfad, farbe)
    }
}
