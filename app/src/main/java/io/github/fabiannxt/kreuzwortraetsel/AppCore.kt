package io.github.fabiannxt.kreuzwortraetsel

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.fabiannxt.kreuzwortraetsel.daten.Gebaut
import io.github.fabiannxt.kreuzwortraetsel.daten.Gespeichert
import io.github.fabiannxt.kreuzwortraetsel.daten.Speicher
import io.github.fabiannxt.kreuzwortraetsel.daten.passtZu
import io.github.fabiannxt.kreuzwortraetsel.kern.Einstellungen
import io.github.fabiannxt.kreuzwortraetsel.kern.Raetsel
import io.github.fabiannxt.kreuzwortraetsel.kern.Raetselbauer
import io.github.fabiannxt.kreuzwortraetsel.kern.Sorte
import io.github.fabiannxt.kreuzwortraetsel.kern.Spiel
import io.github.fabiannxt.kreuzwortraetsel.kern.Spielstand
import io.github.fabiannxt.kreuzwortraetsel.kern.Woerterbuch
import io.github.fabiannxt.kreuzwortraetsel.kern.sorte
import io.github.fabiannxt.kreuzwortraetsel.kern.wortText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.Executors

enum class Seite { LISTE, SPIEL, EINSTELLUNGEN }

/** Die einzige Steuerung. Die Oberfläche liest hier den Stand und ruft hier alle Aktionen auf. */
class AppCore(app: Application) : AndroidViewModel(app) {
    private val speicher = Speicher(app)

    /** Die mitgelieferten und die auf dem Handy gebauten Rätsel. Leer, solange noch geladen wird. */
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

    /** Fragen, die in neuen Rätseln nicht mehr vorkommen. */
    var ausgeblendet by mutableStateOf<Set<String>>(emptySet()); private set

    /** Auf dieses neue Rätsel wird gerade gewartet. Es öffnet sich von selbst, sobald es fertig ist. */
    var wartetAuf by mutableStateOf<Sorte?>(null); private set
    var bauFortschritt by mutableFloatStateOf(0f); private set
    var bauFehler by mutableStateOf(false); private set

    private var gebaut = Gebaut()
    private var bau: Job? = null
    private var bauSorte: Sorte? = null
    private var sichtbar = false
    // Etwas nachrangig, damit Tippen und Zeichnen immer Vorfahrt haben.
    private val werkstatt = Executors.newSingleThreadExecutor { Thread(it, "Raetselbau").apply { priority = Thread.NORM_PRIORITY - 1 } }.asCoroutineDispatcher()
    private val bauer by lazy { Raetselbauer(speicher.woerterbuch()) }

    private var sichernSpaeter: Job? = null

    init {
        viewModelScope.launch {
            val (r, g, eigene) = withContext(Dispatchers.IO) { Triple(speicher.raetsel(), speicher.laden(), speicher.ladeGebaut()) }
            einstellungen = g.einstellungen
            staende = g.staende
            zuletzt = g.zuletzt
            ausgeblendet = g.ausgeblendet
            gebaut = eigene
            raetsel = r + eigene.raetsel
            geladen = true
            baueVor()
        }
    }

    // --- Seiten ---

    fun oeffne(r: Raetsel) {
        val s = Spiel(r, einstellungen)
        spiel = s
        stand = staende[r.id]?.takeIf { it.passtZu(r) } ?: s.neu()
        zuletzt = r.id
        meldung = null
        wartetAuf = null
        seite = Seite.SPIEL
        baueVor()
    }

    fun zeigeEinstellungen() { seite = Seite.EINSTELLUNGEN }

    fun zurueck() {
        seite = Seite.LISTE
        meldung = null
        wartetAuf = null
        sichereJetzt()
    }

    /** Das nächste ungelöste Rätsel derselben Sorte, sonst null. */
    fun naechstesRaetsel(): Raetsel? {
        val r = spiel?.raetsel ?: return null
        val gleiche = raetsel.filter { it.sorte == r.sorte }
        val ab = gleiche.indexOf(r)
        return (1 until gleiche.size).map { gleiche[(ab + it) % gleiche.size] }.firstOrNull { staende[it.id]?.geloest != true }
    }

    // --- Neue Rätsel bauen ---

    /** Öffnet ein neues Rätsel: sofort aus dem Vorrat oder sobald es gebaut ist. */
    fun neuesRaetsel(sorte: Sorte = einstellungen.sorte) {
        val fertig = gebaut.vorrat.firstOrNull { it.sorte == sorte }
        if (fertig != null) {
            gebaut = Gebaut(gebaut.raetsel + fertig, gebaut.vorrat - fertig)
            raetsel = raetsel + fertig
            sichereGebaut()
            oeffne(fertig)
            return
        }
        wartetAuf = sorte
        baue(sorte)
    }

    fun nichtMehrWarten() { wartetAuf = null }

    /** Baut im Hintergrund das nächste Rätsel der Sorte, die gerade gespielt oder ausgewählt ist. */
    private fun baueVor() {
        if (!sichtbar || !geladen || bauFehler || bau?.isActive == true) return
        val sorte = (if (seite == Seite.SPIEL) spiel?.raetsel?.sorte else null) ?: einstellungen.sorte
        if (gebaut.vorrat.none { it.sorte == sorte }) baue(sorte)
    }

    private fun baue(sorte: Sorte) {
        if (bau?.isActive == true) {
            if (bauSorte == sorte) return
            bau?.cancel()
        }
        bauFehler = false
        bauFortschritt = 0f
        bauSorte = sorte
        val verlauf = (listOfNotNull(raetsel.firstOrNull { it.id == zuletzt }) + gebaut.vorrat + gebaut.raetsel.asReversed() +
            raetsel.filter { it.id in staende }).distinctBy { it.id }
        val nr = (raetsel.filter { it.sorte == sorte }.maxOfOrNull { it.nr } ?: 0) + 1
        val id = "neu-${sorte.art}-${sorte.groesse}-${sorte.stufe}-$nr".lowercase()
        val ohne = ausgeblendet
        bau = viewModelScope.launch {
            val neues = withContext(werkstatt) {
                runCatching {
                    bauer.baue(id, nr, sorte.art, sorte.groesse, sorte.stufe, verlauf, ohne) { f ->
                        if (f - bauFortschritt > 0.02f) bauFortschritt = f
                        isActive
                    }
                }.getOrNull()
            }
            if (!isActive) return@launch
            bau = null
            if (neues == null) {
                bauFehler = true
                if (seite == Seite.SPIEL && wartetAuf != null) meldung = "Das hat nicht geklappt. Versuch es nochmal."
                wartetAuf = null
                return@launch
            }
            // Wurde inzwischen eine Frage daraus ausgeblendet, beginnt der Bau von vorn.
            if (!neues.enthaelt(ausgeblendet)) {
                gebaut = gebaut.copy(vorrat = gebaut.vorrat + neues)
                sichereGebaut()
            }
            if (wartetAuf == sorte) neuesRaetsel(sorte) else baueVor()
        }
    }

    private fun Raetsel.enthaelt(fragen: Set<String>) =
        fragen.isNotEmpty() && woerter.indices.any { Woerterbuch.schluessel(wortText(it), woerter[it].frage) in fragen }

    private fun sichereGebaut() {
        val g = gebaut
        viewModelScope.launch {
            if (withContext(Dispatchers.IO) { runCatching { speicher.sichern(g) }.isFailure }) meldung = SPEICHERFEHLER
        }
    }

    private fun frageSchluessel(): String? {
        val r = spiel?.raetsel ?: return null
        val wort = stand?.wort ?: return null
        return Woerterbuch.schluessel(r.wortText(wort), r.woerter[wort].frage)
    }

    fun istAusgeblendet() = frageSchluessel() in ausgeblendet

    /** Blendet die aktuelle Frage für neue Rätsel aus oder wieder ein. */
    fun frageUmschalten() {
        val f = frageSchluessel() ?: return
        val weg = f !in ausgeblendet
        ausgeblendet = if (weg) ausgeblendet + f else ausgeblendet - f
        meldung = if (weg) "Diese Frage kommt in neuen Rätseln nicht mehr vor." else "Diese Frage darf wieder vorkommen."
        val bleibt = gebaut.vorrat.filterNot { it.enthaelt(ausgeblendet) }
        if (bleibt.size != gebaut.vorrat.size) {
            gebaut = gebaut.copy(vorrat = bleibt)
            sichereGebaut()
            baueVor()
        }
        sichereBald()
    }

    fun alleFragenWiederZeigen() {
        ausgeblendet = emptySet()
        sichereBald()
    }

    /** Die App ist zu sehen oder nicht. Im Hintergrund beginnt kein neuer Bau. */
    fun sichtbar(an: Boolean) {
        sichtbar = an
        if (an) baueVor() else sichereJetzt()
    }

    override fun onCleared() = werkstatt.close()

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
        if (wartetAuf != null && wartetAuf != neu.sorte) wartetAuf = null
        bauFehler = false
        baueVor()
        sichereBald()
    }

    private fun aktuell() = Gespeichert(einstellungen, staende, zuletzt, ausgeblendet)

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
        if (fehler) meldung = SPEICHERFEHLER
    }

    private companion object { const val SPEICHERFEHLER = "Speichern hat nicht geklappt. Ist der Speicher voll?" }
}
