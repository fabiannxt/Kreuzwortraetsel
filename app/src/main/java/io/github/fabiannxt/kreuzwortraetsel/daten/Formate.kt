package io.github.fabiannxt.kreuzwortraetsel.daten

import io.github.fabiannxt.kreuzwortraetsel.kern.*
import org.json.JSONArray
import org.json.JSONObject

/** Was gespeichert wird. Neue Angaben immer als zusätzliches Feld mit Standardwert ergänzen. */
data class Gespeichert(
    val einstellungen: Einstellungen = Einstellungen(),
    val staende: Map<String, Spielstand> = emptyMap(),
    /** Kennung des zuletzt gespielten Rätsels. */
    val zuletzt: String? = null,
)

fun leseRaetsel(text: String): List<Raetsel> {
    val liste = JSONObject(text).getJSONArray("raetsel")
    return List(liste.length()) { i ->
        val o = liste.getJSONObject(i)
        val g = o.getJSONArray("gitter")
        val gitter = List(g.length()) { g.getString(it) }
        val breite = gitter.first().length
        val w = o.getJSONArray("woerter")
        Raetsel(
            id = o.getString("id"),
            art = enumValueOf<Art>(o.getString("art").uppercase()),
            groesse = enumValueOf<Groesse>(o.getString("groesse").uppercase()),
            stufe = enumValueOf<Stufe>(o.getString("stufe").uppercase()),
            nr = o.getInt("nr"),
            gitter = gitter,
            woerter = List(w.length()) { k ->
                val x = w.getJSONObject(k)
                Wort(
                    nummer = x.getInt("n"), zeile = x.getInt("z"), spalte = x.getInt("s"),
                    richtung = if (x.getString("r") == "w") Richtung.WAAGERECHT else Richtung.SENKRECHT,
                    laenge = x.getInt("l"), frage = x.getString("f"),
                    frageFeld = if (x.has("fz")) x.getInt("fz") * breite + x.getInt("fs") else null,
                )
            },
        )
    }
}

fun schreibe(g: Gespeichert): String {
    val e = g.einstellungen
    val einst = JSONObject()
        .put("art", e.art.name).put("groesse", e.groesse.name).put("stufe", e.stufe.name)
        .put("ueberspringen", e.ueberspringen).put("weiterspringen", e.weiterspringen)
        .put("sofortPruefen", e.sofortPruefen).put("vibrieren", e.vibrieren).put("design", e.design.name)
    val staende = JSONObject()
    g.staende.forEach { (id, s) ->
        staende.put(
            id,
            JSONObject().put("buchstaben", s.buchstaben).put("feld", s.feld).put("wort", s.wort)
                .put("aufgedeckt", JSONArray(s.aufgedeckt.sorted())).put("falsch", JSONArray(s.falsch.sorted()))
                .put("geloest", s.geloest),
        )
    }
    val o = JSONObject().put("fassung", 1).put("einstellungen", einst).put("staende", staende)
    g.zuletzt?.let { o.put("zuletzt", it) }
    return o.toString()
}

private inline fun <reified T : Enum<T>> JSONObject.wahl(name: String, sonst: T): T =
    enumValues<T>().firstOrNull { it.name == optString(name) } ?: sonst

private fun JSONObject.zahlen(name: String): Set<Int> =
    optJSONArray(name)?.let { a -> (0 until a.length()).map { a.getInt(it) }.toSet() } ?: emptySet()

fun lese(text: String): Gespeichert {
    val o = JSONObject(text)
    val s = Einstellungen()
    val e = o.optJSONObject("einstellungen") ?: JSONObject()
    val staende = o.optJSONObject("staende") ?: JSONObject()
    return Gespeichert(
        einstellungen = Einstellungen(
            art = e.wahl("art", s.art), groesse = e.wahl("groesse", s.groesse), stufe = e.wahl("stufe", s.stufe),
            ueberspringen = e.optBoolean("ueberspringen", s.ueberspringen),
            weiterspringen = e.optBoolean("weiterspringen", s.weiterspringen),
            sofortPruefen = e.optBoolean("sofortPruefen", s.sofortPruefen),
            vibrieren = e.optBoolean("vibrieren", s.vibrieren),
            design = e.wahl("design", s.design),
        ),
        staende = staende.keys().asSequence().associateWith { id ->
            val x = staende.getJSONObject(id)
            Spielstand(
                buchstaben = x.getString("buchstaben"), feld = x.optInt("feld"), wort = x.optInt("wort"),
                aufgedeckt = x.zahlen("aufgedeckt"), falsch = x.zahlen("falsch"), geloest = x.optBoolean("geloest"),
            )
        },
        zuletzt = if (o.has("zuletzt")) o.getString("zuletzt") else null,
    )
}

/** Passt ein gespeicherter Stand noch zum Rätsel? Sonst lieber neu beginnen als abstürzen. */
fun Spielstand.passtZu(r: Raetsel): Boolean =
    buchstaben.length == r.loesung.length && wort in r.woerter.indices && feld in r.felder[wort] &&
        buchstaben.indices.all { r.istBuchstabe(it) || buchstaben[it] == ' ' }
