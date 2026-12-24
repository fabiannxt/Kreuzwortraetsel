package io.github.fabiannxt.kreuzwortraetsel

import io.github.fabiannxt.kreuzwortraetsel.kern.*
import org.junit.Assert.*
import org.junit.Test
import java.io.File
import kotlin.random.Random

class RaetselbauerTest {
    private val buch = Woerterbuch.lese(File("src/main/assets/woerter.txt").readText())
    private val bauer = Raetselbauer(buch)

    @Test fun Sammlung_ist_sauber_und_gross_genug() {
        assertEquals(buch.eintraege.size, buch.eintraege.map { it.wort }.toSet().size)
        for (e in buch.eintraege) {
            assertTrue(e.wort, e.wort.length in 3..12 && e.wort.all { it in 'A'..'Z' })
            assertTrue(e.wort, e.fragen.isNotEmpty() && e.fragen.none { it.isBlank() || ';' in it })
        }
        assertTrue("zu wenige leichte Wörter", buch.eintraege.count { it.leicht } > 5000)
    }

    @Test fun baut_jede_Sorte_und_wiederholt_sich_kaum() {
        val verlauf = ArrayList<Raetsel>()
        var saat = 1
        for (art in Art.entries) for (g in Groesse.entries) for (s in Stufe.entries) {
            val r = bauer.baue("t$saat", saat, art, g, s, verlauf.asReversed(), emptySet(), Random(saat++))
            assertTrue("$art $g $s", r != null)
            pruefeSchluessig(r!!)
            assertEquals(Raetselbauer.masse(art, g), r.breite to r.hoehe)
            verlauf += r
        }
        val fragen = verlauf.flatMap { r -> r.woerter.indices.map { Woerterbuch.schluessel(r.wortText(it), r.woerter[it].frage) } }
        // Acht Rätsel hintereinander: Höchstens jede zehnte Frage darf schon einmal da gewesen sein.
        assertTrue("${fragen.size} Fragen, ${fragen.toSet().size} verschieden", fragen.toSet().size > fragen.size * 0.9)
    }

    @Test fun ausgeblendete_Fragen_kommen_nicht_vor() {
        // Alle Fragen zu Wörtern mit A am Anfang ausblenden.
        val weg = buch.eintraege.filter { it.wort[0] == 'A' }.flatMap { e -> e.fragen.map { Woerterbuch.schluessel(e.wort, it) } }.toSet()
        val r = bauer.baue("t", 1, Art.KLASSISCH, Groesse.KLEIN, Stufe.MITTEL, emptyList(), weg, Random(3))!!
        assertTrue(r.woerter.indices.none { r.wortText(it)[0] == 'A' })
    }

    @Test fun Bau_laesst_sich_abbrechen() {
        var n = 0
        assertNull(bauer.baue("t", 1, Art.SCHWEDEN, Groesse.MITTEL, Stufe.LEICHT, emptyList(), emptySet(), Random(1)) { n++ < 3 })
        assertTrue("$n", n < 8)
    }
}
