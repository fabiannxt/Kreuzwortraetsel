package io.github.fabiannxt.kreuzwortraetsel.daten

import android.content.Context
import android.util.AtomicFile
import io.github.fabiannxt.kreuzwortraetsel.kern.Raetsel
import java.io.File

/** Dateien im privaten App-Ordner und die mitgelieferten Rätsel. Alle Aufrufe gehören in den Hintergrund. */
class Speicher(private val context: Context) {
    private val datei = AtomicFile(File(context.filesDir, "spielstand.json"))

    fun raetsel(): List<Raetsel> =
        leseRaetsel(context.assets.open("raetsel.json").use { it.readBytes().decodeToString() })

    fun laden(): Gespeichert {
        if (!datei.baseFile.exists()) return Gespeichert()
        val text = datei.readFully().decodeToString()
        return try {
            lese(text)
        } catch (_: Exception) {
            // Kaputte Datei aufheben statt überschreiben, dann neu beginnen.
            datei.baseFile.copyTo(File(context.filesDir, "spielstand-defekt.json"), overwrite = true)
            Gespeichert()
        }
    }

    @Synchronized
    fun sichern(g: Gespeichert) {
        val strom = datei.startWrite()
        try {
            strom.write(schreibe(g).encodeToByteArray())
            datei.finishWrite(strom)
        } catch (e: java.io.IOException) {
            datei.failWrite(strom)
            throw e
        }
    }
}
