package io.github.fabiannxt.kreuzwortraetsel.kern

/** Alles, was sich beim Lösen ändert. Unveränderlich, jede Aktion liefert einen neuen Stand. */
data class Spielstand(
    /** Ein Zeichen je Feld, Leerzeichen = noch leer. */
    val buchstaben: String,
    val feld: Int,
    val wort: Int,
    val aufgedeckt: Set<Int> = emptySet(),
    /** Beim Prüfen als falsch erkannt, bis der Buchstabe geändert wird. */
    val falsch: Set<Int> = emptySet(),
    val geloest: Boolean = false,
    /** Das Feld wurde bewusst angetippt. Dann darf Löschen auch fertige Kreuzwörter ändern. */
    val angetippt: Boolean = false,
    /** Feld und Wort vor einem automatischen Sprung, damit Löschen dorthin zurückfindet. */
    val vorSprung: Pair<Int, Int>? = null,
)

/** Die Spielregeln, ohne Oberfläche und ohne Android. */
class Spiel(val raetsel: Raetsel, private val einstellungen: Einstellungen = Einstellungen()) {

    fun neu(): Spielstand {
        val wort = 0
        return Spielstand(" ".repeat(raetsel.loesung.length), raetsel.felder[wort].first(), wort)
    }

    fun istVoll(s: Spielstand, wort: Int) = raetsel.felder[wort].all { s.buchstaben[it] != ' ' }
    fun allesVoll(s: Spielstand) = raetsel.buchstabenFelder.all { s.buchstaben[it] != ' ' }
    fun richtig(s: Spielstand) = raetsel.buchstabenFelder.all { s.buchstaben[it] == raetsel.loesung[it] }
    fun falscheFelder(s: Spielstand): Set<Int> =
        raetsel.buchstabenFelder.filterTo(HashSet()) { s.buchstaben[it] != ' ' && s.buchstaben[it] != raetsel.loesung[it] }

    fun fortschritt(s: Spielstand): Float =
        raetsel.buchstabenFelder.count { s.buchstaben[it] != ' ' }.toFloat() / raetsel.buchstabenFelder.size

    // --- Auswählen ---

    fun tippe(s: Spielstand, feld: Int): Spielstand {
        if (!raetsel.istBuchstabe(feld)) {
            val fragen = raetsel.fragenIn(feld)
            if (fragen.isEmpty()) return s
            return waehle(s, fragen[(fragen.indexOf(s.wort) + 1) % fragen.size])
        }
        if (feld == s.feld) return wechsleRichtung(s).copy(angetippt = true)
        val richtung = raetsel.woerter[s.wort].richtung
        val wort = raetsel.wortAn(feld, richtung) ?: raetsel.wortAn(feld, richtung.andere()) ?: return s
        return s.copy(feld = feld, wort = wort, angetippt = true, vorSprung = null)
    }

    fun wechsleRichtung(s: Spielstand): Spielstand {
        val anderes = raetsel.kreuzung(s.feld, s.wort) ?: return s
        return s.copy(wort = anderes, vorSprung = null)
    }

    /** Geht zum Wort und dort zum ersten leeren Feld. */
    fun waehle(s: Spielstand, wort: Int): Spielstand {
        val felder = raetsel.felder[wort]
        val ziel = felder.firstOrNull { s.buchstaben[it] == ' ' } ?: felder.first()
        return s.copy(feld = ziel, wort = wort, angetippt = false, vorSprung = null)
    }

    /** Nächste (+1) oder vorige (-1) Frage. Volle Wörter werden ausgelassen, solange es offene gibt. */
    fun blaettere(s: Spielstand, schritt: Int): Spielstand {
        val n = raetsel.woerter.size
        val reihe = (1..n).map { (s.wort + schritt * it).mod(n) }
        return waehle(s, reihe.firstOrNull { it != s.wort && !istVoll(s, it) } ?: reihe.first())
    }

    // --- Schreiben ---

    fun schreibe(s: Spielstand, zeichen: Char): Spielstand {
        if (s.geloest) return s
        return when (val z = zeichen.uppercaseChar()) {
            'Ä' -> umlaut(s, 'A', 'E')
            'Ö' -> umlaut(s, 'O', 'E')
            'Ü' -> umlaut(s, 'U', 'E')
            'ß', 'ẞ' -> umlaut(s, 'S', 'S')
            in 'A'..'Z' -> weiter(s, setze(s, s.feld, z), s.feld)
            else -> s
        }
    }

    /** Zwei Buchstaben in zwei Nachbarfelder. Steht im zweiten Feld schon etwas, bleibt es stehen. */
    private fun umlaut(s: Spielstand, erster: Char, zweiter: Char): Spielstand {
        val felder = raetsel.felder[s.wort]
        var neu = setze(s, s.feld, erster)
        val daneben = felder.getOrNull(felder.indexOf(s.feld) + 1) ?: return weiter(s, neu, s.feld)
        if (neu.buchstaben[daneben] == ' ') neu = setze(neu, daneben, zweiter)
        return weiter(s, neu, daneben)
    }

    private fun setze(s: Spielstand, feld: Int, z: Char): Spielstand {
        if (feld in s.aufgedeckt) return s
        val b = StringBuilder(s.buchstaben).also { it.setCharAt(feld, z) }.toString()
        return s.copy(buchstaben = b, falsch = s.falsch - feld)
    }

    /** Sucht nach dem Schreiben das nächste Feld. */
    private fun weiter(vorher: Spielstand, s: Spielstand, von: Int): Spielstand {
        val neu = s.copy(angetippt = false, vorSprung = null, geloest = richtig(s))
        if (neu.geloest) return neu.copy(feld = von, falsch = emptySet())
        val felder = raetsel.felder[s.wort]
        val stelle = felder.indexOf(von)
        val warVoll = istVoll(vorher, s.wort)
        if (istVoll(neu, s.wort) && !warVoll) {
            if (einstellungen.weiterspringen) {
                val n = raetsel.woerter.size
                val naechstes = (1 until n).map { (s.wort + it) % n }.firstOrNull { !istVoll(neu, it) }
                if (naechstes != null) return waehle(neu, naechstes).copy(vorSprung = von to s.wort)
            }
            return neu.copy(feld = felder.getOrElse(stelle + 1) { von })
        }
        if (!warVoll && einstellungen.ueberspringen) {
            val leer = felder.drop(stelle + 1).firstOrNull { neu.buchstaben[it] == ' ' }
                ?: felder.first { neu.buchstaben[it] == ' ' }
            return neu.copy(feld = leer)
        }
        return neu.copy(feld = felder.getOrElse(stelle + 1) { von })
    }

    // --- Löschen ---

    private fun geschuetzt(s: Spielstand, feld: Int): Boolean {
        val kreuz = raetsel.kreuzung(feld, s.wort) ?: return false
        return istVoll(s, kreuz)
    }

    private fun leere(s: Spielstand, feld: Int) = setze(s, feld, ' ').copy(feld = feld, vorSprung = null)

    /**
     * Löscht rückwärts im Wort. Buchstaben aus fertigen Kreuzwörtern bleiben dabei stehen,
     * außer das Feld wurde vorher bewusst angetippt.
     */
    fun loesche(s: Spielstand): Spielstand {
        if (s.geloest) return s
        s.vorSprung?.let { (feld, wort) ->
            if (feld !in s.aufgedeckt) return leere(s.copy(wort = wort), feld).copy(angetippt = false)
        }
        if (s.buchstaben[s.feld] != ' ' && s.feld !in s.aufgedeckt && (s.angetippt || !geschuetzt(s, s.feld))) {
            return leere(s, s.feld).copy(angetippt = false)
        }
        val felder = raetsel.felder[s.wort]
        val davor = felder.take(felder.indexOf(s.feld)).reversed()
        val ziel = davor.firstOrNull { s.buchstaben[it] != ' ' && it !in s.aufgedeckt && !geschuetzt(s, it) }
            ?: return s.copy(feld = davor.firstOrNull() ?: s.feld, angetippt = false, vorSprung = null)
        return leere(s, ziel).copy(angetippt = false)
    }

    // --- Hilfe ---

    fun deckeAuf(s: Spielstand): Spielstand {
        if (s.geloest) return s
        val neu = setze(s, s.feld, raetsel.loesung[s.feld])
        return weiter(s, neu.copy(aufgedeckt = neu.aufgedeckt + s.feld), s.feld)
    }

    fun pruefe(s: Spielstand) = s.copy(falsch = falscheFelder(s), vorSprung = null)
}
