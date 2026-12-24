package io.github.fabiannxt.kreuzwortraetsel.kern

import kotlin.random.Random

/** Macht aus der Fragensammlung ein fertiges Rätsel: Wörter wählen, Gitter bauen, Fragen verteilen. */
class Raetselbauer(private val buch: Woerterbuch) {

    /**
     * @param verlauf zuletzt gespielte Rätsel, das neueste zuerst. Ihre Wörter und Fragen werden gemieden.
     * @param gesperrt ausgeblendete Fragen, siehe [Woerterbuch.schluessel]
     * @param weiter bekommt den Fortschritt von 0 bis 1, false bricht ab
     */
    fun baue(
        id: String, nr: Int, art: Art, groesse: Groesse, stufe: Stufe,
        verlauf: List<Raetsel>, gesperrt: Set<String>, zufall: Random = Random.Default, weiter: (Float) -> Boolean = { true },
    ): Raetsel? {
        // Je länger ein Wort her ist, desto weniger stört es.
        val wortKosten = HashMap<String, Float>()
        val frageKosten = HashMap<String, Float>()
        verlauf.take(VERLAUF).forEachIndexed { alter, r ->
            val gewicht = 1f - alter.toFloat() / VERLAUF
            r.woerter.forEachIndexed { i, w ->
                val wort = r.wortText(i)
                wortKosten.merge(wort, 2.2f * gewicht, Float::plus)
                frageKosten.merge(Woerterbuch.schluessel(wort, w.frage), gewicht, Float::plus)
            }
        }
        val fragen = HashMap<String, List<String>>()
        for (e in buch.eintraege) {
            if (stufe == Stufe.LEICHT && !e.leicht) continue
            val erlaubt = e.fragen.filter {
                (art == Art.KLASSISCH || it.length <= MAX_FRAGE_SCHWEDEN) && Woerterbuch.schluessel(e.wort, it) !in gesperrt
            }
            if (erlaubt.isNotEmpty()) fragen[e.wort] = erlaubt
        }
        val woerter = fragen.keys.sorted()
        val (breite, hoehe) = masse(art, groesse)
        val bauer = Gitterbauer(
            breite, hoehe, art == Art.SCHWEDEN, woerter,
            FloatArray(woerter.size) { min3(wortKosten[woerter[it]] ?: 0f) }, zufall,
        )
        val schritte = if (groesse == Groesse.KLEIN) 1_500_000 else 3_000_000
        var bestes: Raetsel? = null
        var gueltige = 0
        for (anlauf in 0 until ANLAEUFE) {
            val gitter = bauer.baue(schritte) { weiter(((anlauf + it) / 2).coerceAtMost(0.98f)) }
            if (gitter == null) { if (weiter(0.98f)) continue else return null }
            val raetsel = beschrifte(id, nr, art, groesse, stufe, gitter) { wort ->
                fragen.getValue(wort).shuffled(zufall).minBy { frageKosten[Woerterbuch.schluessel(wort, it)] ?: 0f }
            } ?: continue
            if (ungenutzt(raetsel) <= if (groesse == Groesse.KLEIN) 5 else 9) return raetsel
            // Viele Kästchen ohne Frage: noch ein-, zweimal probieren, dann das beste nehmen.
            bestes = bestes?.let { minOf(it, raetsel, compareBy(::ungenutzt)) } ?: raetsel
            if (++gueltige >= 3 || (gueltige == 2 && ungenutzt(bestes) <= 13)) return bestes
        }
        return bestes
    }

    /** Leere Kästchen im Schwedenrätsel, in denen keine Frage steht. */
    private fun ungenutzt(r: Raetsel): Int =
        if (r.art == Art.KLASSISCH) 0 else r.loesung.count { it == Raetsel.LEER } - r.woerter.mapNotNull { it.frageFeld }.toSet().size

    private fun min3(x: Float) = if (x > 3f) 3f else x

    private fun beschrifte(id: String, nr: Int, art: Art, groesse: Groesse, stufe: Stufe, gitter: List<String>, frage: (String) -> String): Raetsel? {
        class Fund(val z: Int, val s: Int, val r: Richtung, val text: String)
        val funde = ArrayList<Fund>()
        val h = gitter.size
        val b = gitter[0].length
        fun voll(z: Int, s: Int) = z in 0 until h && s in 0 until b && gitter[z][s] != Raetsel.LEER
        for (z in 0 until h) for (s in 0 until b) {
            if (!voll(z, s)) continue
            if (!voll(z, s - 1) && voll(z, s + 1)) funde += Fund(z, s, Richtung.WAAGERECHT, gitter[z].substring(s).substringBefore(Raetsel.LEER))
            if (!voll(z - 1, s) && voll(z + 1, s)) funde += Fund(z, s, Richtung.SENKRECHT, (z until h).map { gitter[it][s] }.joinToString("").substringBefore(Raetsel.LEER))
        }
        val nummern = funde.map { it.z * b + it.s }.distinct().sorted().withIndex().associate { (i, f) -> f to i + 1 }
        val sortiert = funde.sortedWith(compareBy({ it.r }, { it.z }, { it.s }))
        val fragefelder = if (art == Art.SCHWEDEN) {
            verteile(sortiert.map { w ->
                val links = if (w.s > 0 && !voll(w.z, w.s - 1)) w.z * b + w.s - 1 else null
                val oben = if (w.z > 0 && !voll(w.z - 1, w.s)) (w.z - 1) * b + w.s else null
                if (w.r == Richtung.WAAGERECHT) listOfNotNull(links, oben) else listOfNotNull(oben, links)
            }) ?: return null
        } else null
        return Raetsel(id, art, groesse, stufe, nr, gitter, sortiert.mapIndexed { i, w ->
            Wort(nummern.getValue(w.z * b + w.s), w.z, w.s, w.r, w.text.length, frage(w.text), fragefelder?.get(i))
        })
    }

    /** Ordnet jedem Wort eines seiner möglichen Fragefelder zu: erst höchstens eine Frage je Feld, sonst zwei. */
    private fun verteile(moeglich: List<List<Int>>): List<Int>? {
        val belegt = HashMap<Int, MutableList<Int>>()
        fun setze(i: Int, platz: Int, gesehen: HashSet<Int>): Boolean {
            for (f in moeglich[i]) {
                if (!gesehen.add(f)) continue
                val hier = belegt.getOrPut(f) { ArrayList() }
                if (hier.size < platz) { hier += i; return true }
                for (j in hier.toList()) if (setze(j, platz, gesehen)) { hier -= j; hier += i; return true }
            }
            return false
        }
        val offen = moeglich.indices.filterNot { setze(it, 1, HashSet()) }
        if (!offen.all { setze(it, 2, HashSet()) }) return null
        val feld = IntArray(moeglich.size)
        belegt.forEach { (f, liste) -> liste.forEach { feld[it] = f } }
        return feld.toList()
    }

    companion object {
        private const val VERLAUF = 25
        private const val ANLAEUFE = 8
        const val MAX_FRAGE_SCHWEDEN = 32

        fun masse(art: Art, groesse: Groesse): Pair<Int, Int> = when (art) {
            Art.KLASSISCH -> if (groesse == Groesse.KLEIN) 9 to 9 else 11 to 13
            Art.SCHWEDEN -> if (groesse == Groesse.KLEIN) 8 to 10 else 10 to 13
        }
    }
}

/** Die Lösung eines Wortes. */
fun Raetsel.wortText(wort: Int): String = felder[wort].map { loesung[it] }.joinToString("")
