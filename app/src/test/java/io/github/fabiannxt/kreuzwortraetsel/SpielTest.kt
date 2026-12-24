package io.github.fabiannxt.kreuzwortraetsel

import io.github.fabiannxt.kreuzwortraetsel.kern.*
import org.junit.Assert.*
import org.junit.Test

/**
 * Erfundenes Testgitter:
 *   K A E S E
 *   A . I . I
 *   M A S T .
 */
class SpielTest {
    private val w = Richtung.WAAGERECHT
    private val s = Richtung.SENKRECHT
    private val r = Raetsel(
        "test", Art.SCHWEDEN, Groesse.KLEIN, Stufe.LEICHT, 1,
        listOf("KAESE", "A.I.I", "MAST."),
        listOf(
            Wort(1, 0, 0, w, 5, "Milchprodukt"),
            Wort(4, 2, 0, w, 4, "Schiffsteil"),
            Wort(1, 0, 0, s, 3, "a", frageFeld = 6),
            Wort(2, 0, 2, s, 3, "b", frageFeld = 6),
            Wort(3, 0, 4, s, 2, "c", frageFeld = 14),
        ),
    )
    private val spiel = Spiel(r)
    private fun Spielstand.tippen(text: String, sp: Spiel = spiel) = text.fold(this) { a, c -> sp.schreibe(a, c) }
    private fun Spielstand.zeile(z: Int) = buchstaben.substring(z * 5, z * 5 + 5)

    @Test fun volles_Wort_springt_zur_naechsten_offenen_Frage() {
        val a = spiel.neu().tippen("kaese")
        assertEquals("KAESE", a.zeile(0))
        assertEquals(1, a.wort); assertEquals(10, a.feld)
    }

    @Test fun ohne_Weiterspringen_bleibt_der_Cursor_im_Wort() {
        val sp = Spiel(r, Einstellungen(weiterspringen = false))
        val a = sp.neu().tippen("kaese", sp)
        assertEquals(0, a.wort); assertEquals(4, a.feld)
    }

    @Test fun Umlaut_wird_zu_zwei_Buchstaben() {
        val a = spiel.neu().tippen("k").let { spiel.schreibe(it, 'ä') }
        assertEquals("KAE  ", a.zeile(0)); assertEquals(3, a.feld)
    }

    @Test fun Umlaut_nutzt_ein_schon_vorhandenes_E() {
        var a = spiel.waehle(spiel.neu(), 3).tippen("eis")
        a = spiel.waehle(a, 0).tippen("kä")
        assertEquals("KAE  ", a.zeile(0)); assertEquals(3, a.feld)
    }

    @Test fun Umlaut_am_Wortende_laeuft_nicht_ins_naechste_Wort() {
        var a = spiel.neu().tippen("kaes")
        a = spiel.schreibe(a, 'Ä')
        assertEquals("KAESA", a.zeile(0)); assertEquals("     ", a.zeile(1)); assertEquals("     ", a.zeile(2))
    }

    @Test fun gefuellte_Felder_werden_uebersprungen() {
        var a = spiel.waehle(spiel.neu(), 3).tippen("eis")
        a = spiel.waehle(a, 0).tippen("ka")
        assertEquals(3, a.feld)
    }

    @Test fun nochmal_tippen_wechselt_die_Richtung() {
        val a = spiel.tippe(spiel.neu(), 0)
        assertEquals(2, a.wort)
        assertEquals(0, spiel.tippe(a, 0).wort)
    }

    @Test fun Frage_antippen_wechselt_zwischen_beiden_Fragen() {
        val a = spiel.tippe(spiel.neu(), 6)
        val b = spiel.tippe(a, 6)
        assertEquals(setOf(2, 3), setOf(a.wort, b.wort))
    }

    @Test fun loeschen_verschont_fertige_Kreuzwoerter() {
        var a = spiel.waehle(spiel.neu(), 3).tippen("eis")
        a = spiel.waehle(a, 0).tippen("kas")
        repeat(4) { a = spiel.loesche(a) }
        assertEquals("  E  ", a.zeile(0))
    }

    @Test fun angetipptes_Feld_laesst_sich_immer_loeschen() {
        var a = spiel.waehle(spiel.neu(), 3).tippen("eis")
        a = spiel.loesche(spiel.tippe(a, 2))
        assertEquals(' ', a.buchstaben[2])
    }

    @Test fun loeschen_nach_dem_Sprung_nimmt_den_letzten_Buchstaben_zurueck() {
        val a = spiel.loesche(spiel.neu().tippen("kaesx"))
        assertEquals("KAES ", a.zeile(0)); assertEquals(0, a.wort); assertEquals(4, a.feld)
    }

    @Test fun volles_Wort_ueberschreiben_geht_Feld_fuer_Feld() {
        var a = spiel.neu().tippen("kaesx")
        a = spiel.tippe(a, 3); a = spiel.schreibe(a, 'T')
        assertEquals("KAETX", a.zeile(0)); assertEquals(4, a.feld)
    }

    @Test fun pruefen_markiert_nur_falsche_und_Aendern_loescht_die_Marke() {
        var a = spiel.pruefe(spiel.neu().tippen("kax"))
        assertEquals(setOf(2), a.falsch)
        a = spiel.schreibe(spiel.tippe(a, 2), 'E')
        assertTrue(a.falsch.isEmpty())
    }

    @Test fun aufgedeckte_Buchstaben_bleiben() {
        var a = spiel.deckeAuf(spiel.neu())
        assertEquals('K', a.buchstaben[0])
        a = spiel.schreibe(spiel.tippe(a, 0), 'X')
        assertEquals('K', a.buchstaben[0])
        assertEquals('K', spiel.loesche(spiel.tippe(a, 0)).buchstaben[0])
    }

    @Test fun geloest_erst_wenn_alles_stimmt() {
        var a = spiel.neu().tippen("kaese")
        a = spiel.waehle(a, 1).tippen("mast")
        a = spiel.waehle(a, 2).tippen("a"); a = spiel.waehle(a, 3).tippen("i")
        assertFalse(a.geloest)
        a = spiel.waehle(a, 4).tippen("x")
        assertFalse(a.geloest); assertTrue(spiel.allesVoll(a))
        a = spiel.schreibe(spiel.tippe(a, 9), 'I')
        assertTrue(a.geloest); assertEquals(1f, spiel.fortschritt(a), 0f)
    }

    @Test fun jede_Tastenfolge_laesst_den_Cursor_im_Wort() {
        val z = java.util.Random(7); var a = spiel.neu()
        repeat(20000) {
            a = when (z.nextInt(6)) {
                0 -> spiel.loesche(a); 1 -> spiel.tippe(a, z.nextInt(15)); 2 -> spiel.blaettere(a, if (z.nextBoolean()) 1 else -1)
                3 -> spiel.schreibe(a, "ÄÖÜß"[z.nextInt(4)]); 4 -> if (z.nextInt(50) == 0) spiel.deckeAuf(a) else a
                else -> spiel.schreibe(a, 'A' + z.nextInt(26))
            }
            assertTrue(a.feld in r.felder[a.wort])
            assertTrue(a.buchstaben.indices.all { r.istBuchstabe(it) || a.buchstaben[it] == ' ' })
            if (a.geloest) a = spiel.neu()
        }
    }
}
