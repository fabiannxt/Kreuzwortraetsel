package io.github.fabiannxt.kreuzwortraetsel

import io.github.fabiannxt.kreuzwortraetsel.daten.*
import io.github.fabiannxt.kreuzwortraetsel.kern.*
import org.junit.Assert.*
import org.junit.Test
import java.io.File

class FormateTest {
    private val alle = leseRaetsel(File("src/main/assets/raetsel.json").readText())

    @Test fun speichern_und_laden_ergibt_dasselbe() {
        val g = Gespeichert(
            Einstellungen(art = Art.SCHWEDEN, sofortPruefen = true, design = Design.DUNKEL),
            mapOf("x" to Spielstand("AB ", 2, 1, setOf(0), setOf(1), geloest = true)), "x", setOf("WORT;erfundene Frage"),
        )
        assertEquals(g, lese(schreibe(g)))
    }

    @Test fun fehlende_und_unbekannte_Angaben_schaden_nicht() {
        assertEquals(Gespeichert(), lese("{}"))
        assertEquals(Art.KLASSISCH, lese("""{"einstellungen":{"art":"GIBTS_NICHT","neu":5}}""").einstellungen.art)
    }

    @Test fun jede_Sorte_hat_Raetsel_und_Kennungen_sind_eindeutig() {
        assertEquals(alle.size, alle.map { it.id }.toSet().size)
        for (a in Art.entries) for (g in Groesse.entries) for (s in Stufe.entries)
            assertTrue("$a $g $s", alle.count { it.art == a && it.groesse == g && it.stufe == s } >= 6)
    }

    @Test fun jedes_Raetsel_ist_schluessig() = alle.forEach(::pruefeSchluessig)

    @Test fun gebaute_Raetsel_lassen_sich_speichern_und_laden() {
        val text = schreibe(Gebaut(alle.take(20), alle.drop(20)))
        val g = leseGebaut(text)
        assertEquals(20, g.raetsel.size)
        assertEquals(alle.map { it.woerter }, (g.raetsel + g.vorrat).map { it.woerter })
        assertEquals(alle.map { it.gitter }, (g.raetsel + g.vorrat).map { it.gitter })
        assertEquals(alle.map { it.id to it.sorte }, (g.raetsel + g.vorrat).map { it.id to it.sorte })
        assertEquals(text, schreibe(g))
    }

    @Test fun jedes_Raetsel_laesst_sich_durchtippen() {
        for (r in alle) {
            val spiel = Spiel(r); var s = spiel.neu(); var n = 0
            while (!s.geloest && n++ < 500) s = spiel.schreibe(s, r.loesung[s.feld])
            assertTrue(r.id, s.geloest)
            assertTrue(r.id, s.passtZu(r))
        }
    }
}

/** Jede Buchstabenfolge ab zwei Feldern hat eine Frage, nichts ist doppelt, jede Frage steht am richtigen Platz. */
fun pruefeSchluessig(r: Raetsel) {
    assertTrue(r.id, r.gitter.all { it.length == r.breite })
    val erwartet = HashSet<Pair<Int, Richtung>>()
    for (f in r.buchstabenFelder) {
        val z = f / r.breite; val s = f % r.breite
        fun b(zz: Int, ss: Int) = zz in 0 until r.hoehe && ss in 0 until r.breite && r.gitter[zz][ss] != '.'
        if (!b(z, s - 1) && b(z, s + 1)) erwartet += f to Richtung.WAAGERECHT
        if (!b(z - 1, s) && b(z + 1, s)) erwartet += f to Richtung.SENKRECHT
        assertTrue("${r.id} Feld $f", r.wortAn(f, Richtung.WAAGERECHT) != null || r.wortAn(f, Richtung.SENKRECHT) != null)
    }
    assertEquals(r.id, erwartet, r.woerter.indices.map { r.felder[it].first() to r.woerter[it].richtung }.toSet())
    val loesungen = r.woerter.indices.map { r.wortText(it) }
    assertEquals(r.id + " doppelt", loesungen.size, loesungen.toSet().size)
    r.woerter.forEach { assertTrue(r.id, it.frage.isNotBlank()) }
    if (r.art == Art.SCHWEDEN) {
        r.woerter.forEachIndexed { i, w ->
            val f = w.frageFeld!!; val start = r.felder[i].first()
            assertTrue(r.id, !r.istBuchstabe(f))
            assertTrue(r.id, f == start - r.breite || (f == start - 1 && start % r.breite > 0))
        }
        assertTrue(r.id, r.woerter.groupBy { it.frageFeld }.values.all { it.size <= 2 })
    }
}
