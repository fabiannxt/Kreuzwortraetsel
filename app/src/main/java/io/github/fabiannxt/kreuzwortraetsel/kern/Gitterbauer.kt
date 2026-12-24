package io.github.fabiannxt.kreuzwortraetsel.kern

import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.random.Random

/**
 * Baut ein Gitter per simulierter Abkühlung: Wörter werden immer wieder probeweise eingesetzt.
 * Was das Gitter besser macht, bleibt. Am Anfang darf es auch schlechter werden, später kaum noch.
 * Am Ende ist jede Folge ab zwei Buchstaben ein Wort. Vorbild ist raetselbau/bauen.cpp.
 *
 * [woerter] dürfen 3 bis 12 Buchstaben haben, [kosten] macht einzelne Wörter unbeliebter.
 */
class Gitterbauer(
    private val breite: Int,
    private val hoehe: Int,
    private val schweden: Boolean,
    woerter: List<String>,
    kosten: FloatArray,
    private val zufall: Random,
) {
    // Ein leerer Rand rundum erspart Randprüfungen.
    private val b = breite + 2
    private val g = ByteArray(b * (hoehe + 2))
    private val reihen = DoubleArray(hoehe)
    private val spalten = DoubleArray(breite)
    private val felder = DoubleArray(g.size)
    private val gAlt = ByteArray(g.size)
    private val rAlt = DoubleArray(hoehe)
    private val sAlt = DoubleArray(breite)
    private val fAlt = DoubleArray(g.size)
    private var strenge = 1.0

    private val nachLaenge = Array(MAX + 1) { l -> woerter.filter { it.length == l }.map { w -> ByteArray(l) { (w[it] - 'A' + 1).toByte() } } }
    /** Je Länge, Stelle und Buchstabe ein Bitfeld der passenden Wörter. */
    private val bits = Array(MAX + 1) { l ->
        val n = (nachLaenge[l].size + 63) / 64
        Array(l * 27) { LongArray(n) }.also { a ->
            nachLaenge[l].forEachIndexed { i, w -> for (j in 0 until l) a[j * 27 + w[j]].let { it[i shr 6] = it[i shr 6] or (1L shl (i and 63)) } }
        }
    }
    private val maske = LongArray((nachLaenge.maxOf { it.size } + 63) / 64)

    // Offene Hashtabelle: Wort -> Kosten
    private val tabGroesse = Integer.highestOneBit(max(16, woerter.size)) * 4
    private val tabWort = LongArray(tabGroesse)
    private val tabKosten = FloatArray(tabGroesse)

    init {
        woerter.forEachIndexed { i, w ->
            val s = w.fold(0L) { a, c -> a * 32 + (c - 'A' + 1) }
            var p = platz(s)
            while (tabWort[p] != 0L) p = (p + 1) and (tabGroesse - 1)
            tabWort[p] = s
            tabKosten[p] = kosten[i]
        }
    }

    private fun platz(s: Long) = ((s * -0x61c8864680b583ebL) ushr 40).toInt() and (tabGroesse - 1)
    private fun suche(s: Long): Int {
        var p = platz(s)
        while (true) {
            if (tabWort[p] == s) return p
            if (tabWort[p] == 0L) return -1
            p = (p + 1) and (tabGroesse - 1)
        }
    }

    /** Bewertet alle Folgen einer Reihe oder Spalte. Klein ist gut. */
    private fun linie(reihe: Boolean, i: Int): Double {
        val n = if (reihe) breite else hoehe
        val schritt = if (reihe) 1 else b
        val davor = if (reihe) b else 1
        var p = if (reihe) (i + 1) * b + 1 else b + i + 1
        var e = 0.0
        var k = 0
        while (k < n) {
            if (g[p].toInt() == 0) { k++; p += schritt; continue }
            val s = k
            val start = p
            var h = 0L
            while (k < n && g[p].toInt() != 0) { h = h * 32 + g[p]; k++; p += schritt }
            val l = k - s
            if (l < 2) continue
            val t = if (l <= MAX) suche(h) else -1
            if (t < 0) { e += strenge * (2 + 2.0 * l); continue }
            e += tabKosten[t]
            if (l > 4) e -= 0.15 * (l - 4)
            // Beim Schwedenrätsel braucht jedes Wort ein freies Kästchen davor oder daneben für die Frage.
            if (schweden && s == 0 && !(i > 0 && g[start - davor].toInt() == 0)) e += strenge * 4
        }
        return e
    }

    private fun feld(p: Int, r: Int, s: Int): Double {
        val rechts = g[p + 1].toInt() != 0
        val unten = g[p + b].toInt() != 0
        if (g[p].toInt() != 0) {
            val w = rechts || g[p - 1].toInt() != 0
            val o = unten || g[p - b].toInt() != 0
            return if (w && o) 0.0 else if (w || o) (if (schweden) 0.75 else 0.6) else strenge * 5
        }
        if (schweden) {
            val schraeg = g[p + b + 1].toInt() != 0
            val nuetzlich = (rechts && (schraeg || (s + 2 < breite && g[p + 2].toInt() != 0))) ||
                (unten && (schraeg || (r + 2 < hoehe && g[p + 2 * b].toInt() != 0)))
            return if (nuetzlich) 1.15 else 3.0
        }
        var e = 1.5
        if (r + 1 < hoehe && !unten) e += 0.3
        if (s + 1 < breite && !rechts) e += 0.3
        return e
    }

    private fun allesNeu(): Double {
        var e = 0.0
        for (i in 0 until hoehe) { reihen[i] = linie(true, i); e += reihen[i] }
        for (i in 0 until breite) { spalten[i] = linie(false, i); e += spalten[i] }
        for (r in 0 until hoehe) for (s in 0 until breite) { val p = (r + 1) * b + s + 1; felder[p] = feld(p, r, s); e += felder[p] }
        return e
    }

    /** Rechnet nur neu, was sich durch die Stellen [von]..[bis] in Linie [i] ändert. */
    private fun teilNeu(reihe: Boolean, i: Int, von: Int, bis: Int): Double {
        val laengs = if (reihe) reihen else spalten
        val quer = if (reihe) spalten else reihen
        val m = laengs.size
        val n = quer.size
        var d = 0.0
        for (x in i..min(m - 1, if (schweden) i + 1 else i)) { val v = linie(reihe, x); d += v - laengs[x]; laengs[x] = v }
        for (x in max(0, von)..min(n - 1, bis + 1)) { val v = linie(!reihe, x); d += v - quer[x]; quer[x] = v }
        for (x in max(0, i - 2)..min(m - 1, i + 2)) for (k in max(0, von - 2)..min(n - 1, bis + 2)) {
            val r = if (reihe) x else k
            val s = if (reihe) k else x
            val p = (r + 1) * b + s + 1
            val v = feld(p, r, s)
            d += v - felder[p]
            felder[p] = v
        }
        return d
    }

    private val worte = LongArray(b * (hoehe + 2))
    private val besucht = BooleanArray(g.size)
    private val stapel = IntArray(g.size)

    private val einzige = IntArray(g.size)

    /** Schwedenrätsel: Kästchen, die für mehr als zwei Wörter der einzige Platz für die Frage wären. */
    private fun ueberfuellt(): Int {
        einzige.fill(0)
        var zuViel = 0
        for (r in 0 until hoehe) for (s in 0 until breite) {
            val p = (r + 1) * b + s + 1
            if (g[p].toInt() == 0) continue
            val links = s > 0 && g[p - 1].toInt() == 0
            val oben = r > 0 && g[p - b].toInt() == 0
            if (links == oben) continue // beide Plätze frei oder keiner
            val platz = if (links) p - 1 else p - b
            if (g[p - 1].toInt() == 0 && g[p + 1].toInt() != 0 && ++einzige[platz] > 2) zuViel++
            if (g[p - b].toInt() == 0 && g[p + b].toInt() != 0 && ++einzige[platz] > 2) zuViel++
        }
        return zuViel
    }

    /** Doppelte Wörter, getrennte Teile und überfüllte Fragefelder im Gitter. */
    private fun maengel(): Int {
        var n = 0
        fun sammle(start: Int, schritt: Int, laenge: Int) {
            var h = 0L; var l = 0; var p = start
            for (k in 0..laenge) {
                val x = if (k < laenge) g[p].toInt() else 0
                if (x != 0) { h = h * 32 + x; l++ } else { if (l > 1) worte[n++] = h; h = 0; l = 0 }
                p += schritt
            }
        }
        for (i in 0 until hoehe) sammle((i + 1) * b + 1, 1, breite)
        for (i in 0 until breite) sammle(b + i + 1, b, hoehe)
        java.util.Arrays.sort(worte, 0, n)
        var schlecht = 0
        for (i in 1 until n) if (worte[i] == worte[i - 1]) schlecht++
        besucht.fill(false)
        var teile = 0
        for (r in 0 until hoehe) for (s in 0 until breite) {
            val p0 = (r + 1) * b + s + 1
            if (g[p0].toInt() == 0 || besucht[p0]) continue
            teile++
            var t = 0
            stapel[t++] = p0; besucht[p0] = true
            while (t > 0) {
                val p = stapel[--t]
                for (q in intArrayOf(p + 1, p - 1, p + b, p - b)) if (g[q].toInt() != 0 && !besucht[q]) { besucht[q] = true; stapel[t++] = q }
            }
        }
        return schlecht + max(0, teile - 1) + if (schweden) ueberfuellt() else 0
    }

    private fun gueltig(): Boolean {
        for (r in 1..hoehe) for (s in 1..breite) {
            val p = r * b + s
            if (g[p].toInt() == 0) continue
            val links = g[p - 1].toInt() != 0
            val oben = g[p - b].toInt() != 0
            if (!links && !oben && g[p + 1].toInt() == 0 && g[p + b].toInt() == 0) return false
            for (richtung in 0..1) {
                val schritt = if (richtung == 0) 1 else b
                if (if (richtung == 0) links else oben) continue
                var h = 0L; var l = 0; var q = p
                while (g[q].toInt() != 0) { h = h * 32 + g[q]; l++; q += schritt }
                if (l > 1 && (l > MAX || suche(h) < 0)) return false
            }
        }
        return maengel() == 0
    }

    /** Wählt ein Wort, das zu möglichst vielen Kreuzungen passt. */
    private fun waehle(l: Int, start: Int, schritt: Int, quer: Int): ByteArray {
        val worte = nachLaenge[l]
        val n = (worte.size + 63) / 64
        var offen = 0 // Bit je Stelle, deren Buchstabe festliegt
        for (j in 0 until l) {
            val p = start + j * schritt
            if (g[p].toInt() != 0 && (g[p - quer].toInt() != 0 || g[p + quer].toInt() != 0)) offen = offen or (1 shl j)
        }
        while (true) {
            for (q in 0 until n) maske[q] = -1L
            if (worte.size and 63 != 0) maske[n - 1] = (1L shl (worte.size and 63)) - 1
            for (j in 0 until l) if (offen shr j and 1 == 1) {
                val x = bits[l][j * 27 + g[start + j * schritt]]
                for (q in 0 until n) maske[q] = maske[q] and x[q]
            }
            var anzahl = 0
            for (q in 0 until n) anzahl += java.lang.Long.bitCount(maske[q])
            if (anzahl > 0) {
                var k = zufall.nextInt(anzahl)
                for (q in 0 until n) {
                    val c = java.lang.Long.bitCount(maske[q])
                    if (k >= c) { k -= c; continue }
                    var y = maske[q]
                    repeat(k) { y = y and (y - 1) }
                    return worte[q * 64 + java.lang.Long.numberOfTrailingZeros(y)]
                }
            }
            // Eine zufällige Bedingung fallen lassen.
            var k = zufall.nextInt(Integer.bitCount(offen))
            var y = offen
            while (k-- > 0) y = y and (y - 1)
            offen = offen and (y and -y).inv()
        }
    }

    /** Rettet ein fast fertiges Gitter: nimmt die Buchstaben heraus, die am meisten stören. */
    private fun flicke(): Boolean {
        strenge = 8.0
        repeat(12) {
            if (gueltig()) return true
            var besteStelle = -1
            var beste = Double.MAX_VALUE
            for (r in 1..hoehe) for (s in 1..breite) {
                val p = r * b + s
                val vorher = g[p]
                if (vorher.toInt() == 0) continue
                g[p] = 0
                val e = allesNeu() + strenge * 3 * maengel()
                if (e < beste) { beste = e; besteStelle = p }
                g[p] = vorher
            }
            if (besteStelle < 0) return false
            g[besteStelle] = 0
        }
        return gueltig()
    }

    /**
     * @param versuche Zahl der Probeschritte; mehr = dichteres Gitter
     * @param weiter bekommt den Fortschritt von 0 bis 1 und sagt, ob weitergebaut werden soll
     * @return Gitterzeilen mit "." für leere Kästchen, oder null, wenn nichts Gültiges entstand
     */
    fun baue(versuche: Int, weiter: (Float) -> Boolean): List<String>? {
        g.fill(0)
        var bestes: ByteArray? = null
        var besteWertung = Double.MAX_VALUE
        var e = allesNeu()
        var extra = 0.0
        var f = 0.0
        var t = 1.0
        fun merke(wertung: Double) { bestes = g.copyOf(); besteWertung = wertung }

        for (i in 0 until versuche) {
            if (i and 4095 == 0) {
                f = i.toDouble() / versuche
                if (!weiter(f.toFloat())) return null
                strenge = 0.8 + 0.4 * f
                t = 0.35.pow(f)
                e = allesNeu()
                extra = if (f > 0.25) strenge * 3 * maengel() else 0.0
            }
            val reihe = zufall.nextBoolean()
            val n = if (reihe) breite else hoehe
            val m = if (reihe) hoehe else breite
            val l = min(min(3 + (-ln(1 - zufall.nextDouble()) * 2.2).toInt(), MAX), n)
            if (nachLaenge[l].isEmpty()) continue
            val linie = zufall.nextInt(m)
            val schritt = if (reihe) 1 else b
            val anfang = if (reihe) (linie + 1) * b + 1 else b + linie + 1

            System.arraycopy(g, 0, gAlt, 0, g.size)
            System.arraycopy(felder, 0, fAlt, 0, g.size)
            System.arraycopy(reihen, 0, rAlt, 0, hoehe)
            System.arraycopy(spalten, 0, sAlt, 0, breite)
            val von: Int
            val bis: Int
            if (zufall.nextInt(100) < 8) {
                von = zufall.nextInt(n); bis = von
                g[anfang + von * schritt] = 0
            } else {
                val s = zufall.nextInt(n - l + 1)
                val start = anfang + s * schritt
                val w = waehle(l, start, schritt, if (reihe) b else 1)
                for (j in 0 until l) g[start + j * schritt] = w[j]
                if (s > 0) g[start - schritt] = 0
                if (s + l < n) g[start + l * schritt] = 0
                von = s - 1; bis = s + l
            }
            val neu = e + teilNeu(reihe, linie, von, bis)
            val grenze = e + extra - t * ln(1 - zufall.nextDouble())
            var neuExtra = 0.0
            var gut = neu <= grenze
            if (gut && f > 0.25) { neuExtra = strenge * 3 * maengel(); gut = neu + neuExtra <= grenze }
            if (gut) {
                e = neu
                extra = neuExtra
                if (f > 0.4 && extra == 0.0 && e < besteWertung - 1e-6 && gueltig()) merke(e)
            } else {
                System.arraycopy(gAlt, 0, g, 0, g.size)
                System.arraycopy(fAlt, 0, felder, 0, g.size)
                System.arraycopy(rAlt, 0, reihen, 0, hoehe)
                System.arraycopy(sAlt, 0, spalten, 0, breite)
            }
        }
        if (bestes == null && flicke()) merke(0.0)
        val fertig = bestes ?: return null
        // Zu löchrige Gitter lieber verwerfen.
        val gefuellt = fertig.count { it.toInt() != 0 }.toDouble() / (breite * hoehe)
        if (gefuellt < if (schweden) 0.5 else 0.6) return null
        return List(hoehe) { r -> String(CharArray(breite) { s -> fertig[(r + 1) * b + s + 1].toInt().let { if (it == 0) Raetsel.LEER else 'A' + it - 1 } }) }
    }

    private companion object { const val MAX = 12 }
}
