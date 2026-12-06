package fr.allyourtank.app

import org.json.JSONObject
import java.io.File
import java.time.Instant

/**
 * L'historique gardé sur le téléphone, pour ne pas relire Adafruit IO à
 * chaque ouverture d'écran : un petit fichier JSON par cuve et par période
 * (températures) et un par cuve (consignes), dans le dossier privé de l'appli.
 *
 * On relit Adafruit IO seulement si le fichier a plus de 5 minutes, ou quand
 * l'utilisateur tire l'écran vers le bas pour actualiser.
 */
class CacheHistorique(private val dossier: File) {

    /** Températures d'une période, et heure de leur lecture (millisecondes). */
    data class Temperatures(val lu: Long, val points: List<Point>)

    /** Historique des consignes d'une cuve, et heure de sa lecture. */
    data class Consignes(val lu: Long, val cibles: List<Point>, val tolerances: List<Point>)

    // ---------------------------------------------------------------- températures

    fun temperatures(n: Int, periode: Periode): Temperatures? = lireFichier(nomTemperatures(n, periode)) { o ->
        Temperatures(o.getLong("lu"), LectureJson.depuisJson(o.optJSONArray("t")))
    }

    fun enregistrerTemperatures(n: Int, periode: Periode, t: Temperatures) {
        val o = JSONObject().put("lu", t.lu).put("t", LectureJson.versJson(t.points))
        ecrireFichier(nomTemperatures(n, periode), o)
    }

    // ---------------------------------------------------------------- consignes

    fun consignes(n: Int): Consignes? = lireFichier(nomConsignes(n)) { o ->
        Consignes(
            o.getLong("lu"),
            LectureJson.depuisJson(o.optJSONArray("c")),
            LectureJson.depuisJson(o.optJSONArray("f")),
        )
    }

    fun enregistrerConsignes(n: Int, c: Consignes) {
        val o = JSONObject()
            .put("lu", c.lu)
            .put("c", LectureJson.versJson(c.cibles))
            .put("f", LectureJson.versJson(c.tolerances))
        ecrireFichier(nomConsignes(n), o)
    }

    /** Après un envoi : ajoute la nouvelle consigne, sans attendre la prochaine lecture. */
    fun ajouterConsigne(n: Int, quand: Instant, cible: Double, tolerance: Double) {
        val c = consignes(n) ?: return   // rien en cache : la prochaine lecture la trouvera
        enregistrerConsignes(
            n,
            c.copy(cibles = c.cibles + Point(quand, cible), tolerances = c.tolerances + Point(quand, tolerance)),
        )
    }

    // ---------------------------------------------------------------- fichiers

    private fun nomTemperatures(n: Int, periode: Periode) = "historique-cuve$n-${periode.name}.json"
    private fun nomConsignes(n: Int) = "consigne-cuve$n.json"

    /** Lit un fichier JSON ; null s'il n'existe pas ou s'il est abîmé. */
    private fun <T> lireFichier(nom: String, lire: (JSONObject) -> T): T? {
        val f = File(dossier, nom)
        if (!f.exists()) return null
        return try {
            lire(JSONObject(f.readText()))
        } catch (e: Exception) {
            null
        }
    }

    /** Écrit d'abord dans un fichier temporaire : un fichier à moitié écrit ne remplace jamais le bon. */
    private fun ecrireFichier(nom: String, o: JSONObject) {
        val tmp = File(dossier, "$nom.tmp")
        tmp.writeText(o.toString())
        if (!tmp.renameTo(File(dossier, nom))) tmp.delete()
    }

    companion object {
        /** Au-delà de 5 minutes, on relit Adafruit IO. */
        const val DUREE_FRAIS_MS = 5 * 60 * 1000L

        fun frais(lu: Long, maintenant: Long = System.currentTimeMillis()): Boolean =
            maintenant - lu in 0 until DUREE_FRAIS_MS
    }
}
