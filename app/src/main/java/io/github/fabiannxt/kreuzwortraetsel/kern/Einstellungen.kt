package io.github.fabiannxt.kreuzwortraetsel.kern

enum class Design(val text: String) { SYSTEM("Wie das Handy"), HELL("Hell"), DUNKEL("Dunkel") }

data class Einstellungen(
    val art: Art = Art.KLASSISCH,
    val groesse: Groesse = Groesse.KLEIN,
    val stufe: Stufe = Stufe.LEICHT,
    /** Beim Schreiben über schon gefüllte Felder hinweggehen. */
    val ueberspringen: Boolean = true,
    /** Nach einem vollen Wort zur nächsten offenen Frage gehen. */
    val weiterspringen: Boolean = true,
    /** Falsche Buchstaben sofort rot zeigen. */
    val sofortPruefen: Boolean = false,
    val vibrieren: Boolean = true,
    val design: Design = Design.SYSTEM,
) {
    val sorte get() = Sorte(art, groesse, stufe)
}
