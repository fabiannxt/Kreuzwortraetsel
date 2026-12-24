package io.github.fabiannxt.kreuzwortraetsel

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.fabiannxt.kreuzwortraetsel.daten.Gespeichert
import io.github.fabiannxt.kreuzwortraetsel.daten.Speicher
import io.github.fabiannxt.kreuzwortraetsel.daten.passtZu
import io.github.fabiannxt.kreuzwortraetsel.kern.Einstellungen
import io.github.fabiannxt.kreuzwortraetsel.kern.Raetsel
import io.github.fabiannxt.kreuzwortraetsel.kern.Spiel
import io.github.fabiannxt.kreuzwortraetsel.kern.Spielstand
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class Seite { LISTE, SPIEL, EINSTELLUNGEN }

/** Die einzige Steuerung. Die Oberfläche liest hier den Stand und ruft hier alle Aktionen auf. */
class AppCore(app: Application) : AndroidViewModel(app) {
    private val speicher = Speicher(app)

    /** Leer, solange noch geladen wird. */
    var raetsel by mutableStateOf<List<Raetsel>>(emptyList()); private set
    var seite by mutableStateOf(Seite.LISTE); private set
    var einstellungen by mutableStateOf(Einstellungen()); private set
    var staende by mutableStateOf<Map<String, Spielstand>>(emptyMap()); private set
    var zuletzt by mutableStateOf<String?>(null); private set
    var geladen by mutableStateOf(false); private set

    /** Das geöffnete Rätsel mit Regeln und Stand. */
    var spiel by mutableStateOf<Spiel?>(null); private set
    var stand by mutableStateOf<Spielstand?>(null); private set

    /** Kurze Meldung am unteren Rand. */
    var meldung by mutableStateOf<String?>(null); private set

    private var sichernSpaeter: Job? = null

    init {
        viewModelScope.launch {
            val (r, g) = withContext(Dispatchers.IO) { speicher.raetsel() to speicher.laden() }
            einstellungen = g.einstellungen
            staende = g.staende
            zuletzt = g.zuletzt
            raetsel = r
            geladen = true
        }
    }

    // --- Seiten ---

    fun oeffne(r: Raetsel) {
        val s = Spiel(r, einstellungen)
        spiel = s
        stand = staende[r.id]?.takeIf { it.passtZu(r) } ?: s.neu()
        zuletzt = r.id
        meldung = null
        seite = Seite.SPIEL
    }

    fun zeigeEinstellungen() { seite = Seite.EINSTELLUNGEN }

    fun zurueck() {
        seite = Seite.LISTE
        meldung = null
        sichereJetzt()
    }

    /** Das nächste ungelöste Rätsel derselben Sorte, sonst null. */
    fun naechstesRaetsel(): Raetsel? {
        val r = spiel?.raetsel ?: return null
        val sorte = raetsel.filter { it.art == r.art && it.groesse == r.groesse && it.stufe == r.stufe }
        val ab = sorte.indexOf(r)
        return (1 until sorte.size).map { sorte[(ab + it) % sorte.size] }.firstOrNull { staende[it.id]?.geloest != true }
    }

    // --- Spielen ---

    private inline fun aendere(aktion: Spiel.(Spielstand) -> Spielstand) {
        val sp = spiel ?: return
        val alt = stand ?: return
        val neu = sp.aktion(alt)
        if (neu == alt) return
        stand = neu
        if (neu.buchstaben != alt.buchstaben) {
            meldung = if (!neu.geloest && sp.allesVoll(neu)) "Alles voll, aber irgendwo steckt noch ein Fehler." else null
        }
        staende = staende + (sp.raetsel.id to neu)
        sichereBald()
    }

    fun schreibe(zeichen: Char) = aendere { schreibe(it, zeichen) }
    fun loesche() = aendere { loesche(it) }
    fun tippe(feld: Int) = aendere { tippe(it, feld) }
    fun waehle(wort: Int) = aendere { waehle(it, wort) }
    fun blaettere(schritt: Int) = aendere { blaettere(it, schritt) }
    fun wechsleRichtung() = aendere { wechsleRichtung(it) }
    fun deckeAuf() = aendere { deckeAuf(it) }
    fun neuBeginnen() = aendere { neu() }

    fun pruefe() {
        aendere { pruefe(it) }
        meldung = when (val n = stand?.falsch?.size ?: 0) {
            0 -> "Bis hierher stimmt alles."
            1 -> "Ein Buchstabe stimmt nicht. Er ist rot markiert."
            else -> "$n Buchstaben stimmen nicht. Sie sind rot markiert."
        }
    }

    fun meldungWeg() { meldung = null }

    // --- Einstellungen und Speichern ---

    fun stelleEin(neu: Einstellungen) {
        einstellungen = neu
        spiel = spiel?.let { Spiel(it.raetsel, neu) }
        sichereBald()
    }

    private fun aktuell() = Gespeichert(einstellungen, staende, zuletzt)

    private fun sichereBald() {
        sichernSpaeter?.cancel()
        sichernSpaeter = viewModelScope.launch { delay(600); schreibeWeg(aktuell()) }
    }

    /** Beim Verlassen der App oder der Seite. */
    fun sichereJetzt() {
        if (!geladen) return
        sichernSpaeter?.cancel()
        val g = aktuell()
        viewModelScope.launch { schreibeWeg(g) }
    }

    private suspend fun schreibeWeg(g: Gespeichert) {
        val fehler = withContext(Dispatchers.IO) { runCatching { speicher.sichern(g) }.isFailure }
        if (fehler) meldung = "Speichern hat nicht geklappt. Ist der Speicher voll?"
    }
}
