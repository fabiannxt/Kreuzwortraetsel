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
    /** Fragen, die in neuen Rätseln nicht mehr vorkommen sollen, siehe Woerterbuch.schluessel. */
    val ausgeblendet: Set<String> = emptySet(),
)

/** Auf dem Handy gebaute Rätsel. [vorrat] ist fertig, aber noch nicht angefangen und steht nicht in der Übersicht. */
data class Gebaut(val raetsel: List<Raetsel> = emptyList(), val vorrat: List<Raetsel> = emptyList())

fun leseRaetsel(text: String): List<Raetsel> = JSONObject(text).raetselListe("raetsel")

fun leseGebaut(text: String): Gebaut = JSONObject(text).let { Gebaut(it.raetselListe("raetsel"), it.raetselListe("vorrat")) }

fun schreibe(g: Gebaut): String = JSONObject().put("fassung", 1)
    .put("raetsel", JSONArray(g.raetsel.map(::alsJson))).put("vorrat", JSONArray(g.vorrat.map(::alsJson))).toString()

private fun JSONObject.raetselListe(name: String): List<Raetsel> =
    optJSONArray(name)?.let { a -> List(a.length()) { alsRaetsel(a.getJSONObject(it)) } } ?: emptyList()

private fun alsRaetsel(o: JSONObject): Raetsel {
    val g = o.getJSONArray("gitter")
    val gitter = List(g.length()) { g.getString(it) }
    val breite = gitter.first().length
    val w = o.getJSONArray("woerter")
    return Raetsel(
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

private fun alsJson(r: Raetsel): JSONObject = JSONObject()
    .put("id", r.id).put("art", r.art.name.lowercase()).put("groesse", r.groesse.name.lowercase())
    .put("stufe", r.stufe.name.lowercase()).put("nr", r.nr).put("gitter", JSONArray(r.gitter))
    .put("woerter", JSONArray(r.woerter.map { w ->
        val o = JSONObject().put("n", w.nummer).put("z", w.zeile).put("s", w.spalte)
            .put("r", if (w.richtung == Richtung.WAAGERECHT) "w" else "s").put("l", w.laenge).put("f", w.frage)
        w.frageFeld?.let { o.put("fz", it / r.breite).put("fs", it % r.breite) }
        o
    }))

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
    if (g.ausgeblendet.isNotEmpty()) o.put("ausgeblendet", JSONArray(g.ausgeblendet.sorted()))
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
        ausgeblendet = o.optJSONArray("ausgeblendet")?.let { a -> List(a.length()) { a.getString(it) }.toSet() } ?: emptySet(),
    )
}

/** Passt ein gespeicherter Stand noch zum Rätsel? Sonst lieber neu beginnen als abstürzen. */
fun Spielstand.passtZu(r: Raetsel): Boolean =
    buchstaben.length == r.loesung.length && wort in r.woerter.indices && feld in r.felder[wort] &&
        buchstaben.indices.all { r.istBuchstabe(it) || buchstaben[it] == ' ' }
