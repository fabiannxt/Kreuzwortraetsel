package io.github.fabiannxt.kreuzwortraetsel.daten

import android.content.Context
import android.util.AtomicFile
import io.github.fabiannxt.kreuzwortraetsel.kern.Raetsel
import io.github.fabiannxt.kreuzwortraetsel.kern.Woerterbuch
import java.io.File

/** Dateien im privaten App-Ordner und mitgelieferte Daten. Alle Aufrufe gehören in den Hintergrund. */
class Speicher(private val context: Context) {
    private val stand = "spielstand"
    private val eigene = "eigene-raetsel"

    fun raetsel(): List<Raetsel> = leseRaetsel(beigelegt("raetsel.json"))
    fun woerterbuch(): Woerterbuch = Woerterbuch.lese(beigelegt("woerter.txt"))

    fun laden(): Gespeichert = lade(stand, ::lese) ?: Gespeichert()
    fun ladeGebaut(): Gebaut = lade(eigene, ::leseGebaut) ?: Gebaut()

    fun sichern(g: Gespeichert) = sichere(stand, schreibe(g))
    fun sichern(g: Gebaut) = sichere(eigene, schreibe(g))

    private fun beigelegt(name: String) = context.assets.open(name).use { it.readBytes().decodeToString() }
    private fun datei(name: String) = AtomicFile(File(context.filesDir, "$name.json"))

    private fun <T> lade(name: String, lese: (String) -> T): T? {
        val datei = datei(name)
        if (!datei.baseFile.exists()) return null
        val text = datei.readFully().decodeToString()
        return try {
            lese(text)
        } catch (_: Exception) {
            // Kaputte Datei aufheben statt überschreiben, dann neu beginnen.
            datei.baseFile.copyTo(File(context.filesDir, "$name-defekt.json"), overwrite = true)
            null
        }
    }

    @Synchronized
    private fun sichere(name: String, text: String) {
        val datei = datei(name)
        val strom = datei.startWrite()
        try {
            strom.write(text.encodeToByteArray())
            datei.finishWrite(strom)
        } catch (e: java.io.IOException) {
            datei.failWrite(strom)
            throw e
        }
    }
}
