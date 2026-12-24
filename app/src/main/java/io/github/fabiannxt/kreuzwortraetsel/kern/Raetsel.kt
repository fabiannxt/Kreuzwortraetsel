package io.github.fabiannxt.kreuzwortraetsel.kern

enum class Art(val text: String) { KLASSISCH("Klassisch"), SCHWEDEN("Schwedenrätsel") }
enum class Groesse(val text: String) { KLEIN("Klein"), MITTEL("Mittelgroß") }
enum class Stufe(val text: String) { LEICHT("Leicht"), MITTEL("Mittelschwer") }
enum class Richtung(val text: String) { WAAGERECHT("waagerecht"), SENKRECHT("senkrecht") }

/** Ein Wort im Gitter. [frageFeld] ist nur beim Schwedenrätsel gesetzt: das Kästchen mit der Frage. */
data class Wort(
    val nummer: Int,
    val zeile: Int,
    val spalte: Int,
    val richtung: Richtung,
    val laenge: Int,
    val frage: String,
    val frageFeld: Int? = null,
)

/** Ein fertiges Rätsel. Felder sind zeilenweise durchnummeriert, "." im Gitter ist kein Buchstabenfeld. */
class Raetsel(
    val id: String,
    val art: Art,
    val groesse: Groesse,
    val stufe: Stufe,
    val nr: Int,
    val gitter: List<String>,
    val woerter: List<Wort>,
) {
    val hoehe = gitter.size
    val breite = gitter.first().length
    val loesung: String = gitter.joinToString("")
    val buchstabenFelder: List<Int> = loesung.indices.filter { loesung[it] != LEER }

    /** Für jedes Wort die Nummern seiner Felder, in Schreibrichtung. */
    val felder: List<List<Int>> = woerter.map { w ->
        List(w.laenge) { i ->
            if (w.richtung == Richtung.WAAGERECHT) w.zeile * breite + w.spalte + i
            else (w.zeile + i) * breite + w.spalte
        }
    }
    private val waagerecht = IntArray(loesung.length) { -1 }
    private val senkrecht = IntArray(loesung.length) { -1 }

    init {
        woerter.forEachIndexed { i, w ->
            val ziel = if (w.richtung == Richtung.WAAGERECHT) waagerecht else senkrecht
            felder[i].forEach { ziel[it] = i }
        }
    }

    fun istBuchstabe(feld: Int) = loesung.getOrNull(feld).let { it != null && it != LEER }

    /** Das Wort, das in dieser Richtung durch das Feld läuft, oder null. */
    fun wortAn(feld: Int, richtung: Richtung): Int? =
        (if (richtung == Richtung.WAAGERECHT) waagerecht else senkrecht)[feld].takeIf { it >= 0 }

    /** Das kreuzende Wort zu [wort] an diesem Feld. */
    fun kreuzung(feld: Int, wort: Int): Int? = wortAn(feld, woerter[wort].richtung.andere())

    /** Wörter, deren Frage in diesem Kästchen steht (Schwedenrätsel). Erst nach rechts, dann nach unten. */
    fun fragenIn(feld: Int): List<Int> = woerter.indices.filter { woerter[it].frageFeld == feld }
        .sortedBy { if (felder[it].first() == feld + 1) 0 else 1 }

    companion object { const val LEER = '.' }
}

/** Art, Größe und Schwierigkeit zusammen. */
data class Sorte(val art: Art, val groesse: Groesse, val stufe: Stufe)

val Raetsel.sorte get() = Sorte(art, groesse, stufe)

fun Richtung.andere() = if (this == Richtung.WAAGERECHT) Richtung.SENKRECHT else Richtung.WAAGERECHT
