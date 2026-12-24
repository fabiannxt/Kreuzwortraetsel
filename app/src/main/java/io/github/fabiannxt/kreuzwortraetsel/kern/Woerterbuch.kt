package io.github.fabiannxt.kreuzwortraetsel.kern

/** Die Fragensammlung, aus der neue Rätsel entstehen. */
class Woerterbuch(val eintraege: List<Eintrag>) {
    class Eintrag(val wort: String, val leicht: Boolean, val fragen: List<String>)

    companion object {
        /** Je Zeile: WORT;stufe;Frage|Frage. Stufe l = leicht, m = nur für mittelschwer. */
        fun lese(text: String) = Woerterbuch(
            text.lineSequence().filter { it.isNotBlank() }.map { z ->
                val (wort, stufe, fragen) = z.split(';', limit = 3)
                Eintrag(wort, stufe == "l", fragen.split('|'))
            }.toList(),
        )

        /** Kennung einer Frage samt Lösung, zum Ausblenden. */
        fun schluessel(wort: String, frage: String) = "$wort;$frage"
    }
}
