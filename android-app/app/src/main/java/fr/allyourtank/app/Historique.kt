package fr.allyourtank.app

import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

/*
 * L'historique d'une cuve, lu sur Adafruit IO : les températures sur une
 * période, et les consignes (cible, tolérance) avec leur date de changement.
 * Ce fichier ne contient que des données et leur lecture en JSON : il ne
 * dépend pas d'Android et se teste sur l'ordinateur (voir src/test).
 */

/** Une valeur datée : une température, une cible ou une tolérance. */
data class Point(val instant: Instant, val valeur: Double)

/**
 * Les périodes proposées, avec ce qu'on demande à Adafruit IO :
 * « heures » d'historique, et « resolution » = une moyenne toutes les N minutes.
 */
enum class Periode(val heures: Int, val resolution: Int, private val texte: Int) {
    H6(6, 1, R.string.periode_6h),
    H24(24, 5, R.string.periode_24h),
    J7(168, 30, R.string.periode_7j),
    J30(720, 120, R.string.periode_30j);

    /** « 6 h », « 7 jours »… dans la langue de l'appli. */
    val libelle: String get() = Mots.t(texte)
}

/**
 * Tout ce qu'il faut pour dessiner une courbe : températures, cibles et
 * tolérances (du plus ancien au plus récent), et l'heure de la lecture
 * (en millisecondes, comme System.currentTimeMillis()).
 */
data class Historique(
    val temperatures: List<Point>,
    val cibles: List<Point>,
    val tolerances: List<Point>,
    val lu: Long,
)

/** Lecture (et écriture, pour le cache) des réponses JSON d'Adafruit IO. */
object LectureJson {

    /**
     * Réponse de GET …/feeds/{feed}/data/chart :
     *   {"data": [["2026-11-23T08:20:00Z", "21.4"], …], …}
     * Les valeurs peuvent être du texte ou des nombres ; les paires illisibles
     * (date inconnue, valeur vide) sont ignorées.
     */
    fun chart(texte: String): List<Point> {
        val data = JSONObject(texte).optJSONArray("data") ?: return emptyList()
        val points = mutableListOf<Point>()
        for (i in 0 until data.length()) {
            val paire = data.optJSONArray(i) ?: continue
            if (paire.length() < 2) continue
            val instant = date(paire.optString(0)) ?: continue
            val valeur = nombre(paire.opt(1)) ?: continue
            points.add(Point(instant, valeur))
        }
        return points.sortedBy { it.instant }
    }

    /**
     * Réponse de GET …/feeds/{feed}/data?limit=100 :
     *   [{"value": "21", "created_at": "2026-11-23T07:02:11Z", …}, …]
     * (du plus récent au plus ancien ; on renvoie du plus ancien au plus récent).
     */
    fun donnees(texte: String): List<Point> {
        val liste = JSONArray(texte)
        val points = mutableListOf<Point>()
        for (i in 0 until liste.length()) {
            val o = liste.optJSONObject(i) ?: continue
            val instant = date(o.optString("created_at")) ?: continue
            val valeur = nombre(o.opt("value")) ?: continue
            points.add(Point(instant, valeur))
        }
        return points.sortedBy { it.instant }
    }

    /** Un nombre écrit « 21.4 », « 21,4 » ou 21.4 ; null si illisible. */
    fun nombre(v: Any?): Double? = when (v) {
        null, JSONObject.NULL -> null
        is Number -> v.toDouble().takeIf { !it.isNaN() && !it.isInfinite() }
        else -> v.toString().trim().replace(',', '.').toDoubleOrNull()
    }

    private val SANS_FUSEAU = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")

    /**
     * Une date ISO 8601 : « 2026-11-23T08:20:33Z », avec ou sans millisecondes,
     * avec un décalage (« +01:00 »), ou « 2026-11-23 08:20:33 » (pris en UTC).
     */
    fun date(texte: String?): Instant? {
        val t = texte?.trim()
        if (t.isNullOrEmpty()) return null
        return runCatching { Instant.parse(t) }.getOrNull()
            ?: runCatching { OffsetDateTime.parse(t).toInstant() }.getOrNull()
            ?: runCatching { LocalDateTime.parse(t, SANS_FUSEAU).toInstant(ZoneOffset.UTC) }.getOrNull()
            ?: runCatching { LocalDateTime.parse(t).toInstant(ZoneOffset.UTC) }.getOrNull()
    }

    // ---------------------------------------------------------------- cache

    /** Une liste de points en JSON compact : [[millisecondes, valeur], …]. */
    fun versJson(points: List<Point>): JSONArray {
        val a = JSONArray()
        points.forEach { a.put(JSONArray().put(it.instant.toEpochMilli()).put(it.valeur)) }
        return a
    }

    fun depuisJson(a: JSONArray?): List<Point> {
        if (a == null) return emptyList()
        val points = mutableListOf<Point>()
        for (i in 0 until a.length()) {
            val p = a.optJSONArray(i) ?: continue
            points.add(Point(Instant.ofEpochMilli(p.getLong(0)), p.getDouble(1)))
        }
        return points
    }
}
