package fr.allyourtank.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** Un préréglage : une cible et une fourchette prêtes à appliquer à une cuve. */
data class Prereglage(val nom: String, val cible: Double, val fourchette: Double) {
    val texte: String get() = Mots.t(R.string.valeur_degres_tolerance, Format.court(cible), Format.court(fourchette))
}

/** La liste des préréglages, gardée sur le téléphone et modifiable dans les réglages. */
object Prereglages {
    private const val FICHIER = "prereglages"

    /**
     * Les préréglages proposés tant que l'utilisateur n'a pas enregistré sa
     * liste, avec leurs noms dans la langue de l'appli.
     */
    val PAR_DEFAUT: List<Prereglage>
        get() = listOf(
            Prereglage(Mots.t(R.string.prereglage_garde), 2.0, 1.0),
            Prereglage(Mots.t(R.string.prereglage_ale), 19.0, 1.0),
            Prereglage(Mots.t(R.string.prereglage_diacetyle), 21.0, 1.0),
            Prereglage(Mots.t(R.string.prereglage_lager), 11.0, 1.0),
        )

    fun lire(ctx: Context): List<Prereglage> {
        val texte = ctx.getSharedPreferences(FICHIER, Context.MODE_PRIVATE).getString("liste", null)
            ?: return PAR_DEFAUT
        return try {
            val json = JSONArray(texte)
            (0 until json.length()).map {
                val o = json.getJSONObject(it)
                Prereglage(o.getString("nom"), o.getDouble("cible"), o.getDouble("fourchette"))
            }
        } catch (e: Exception) {
            PAR_DEFAUT
        }
    }

    fun ecrire(ctx: Context, liste: List<Prereglage>) {
        val json = JSONArray()
        liste.forEach { json.put(JSONObject().put("nom", it.nom).put("cible", it.cible).put("fourchette", it.fourchette)) }
        ctx.getSharedPreferences(FICHIER, Context.MODE_PRIVATE).edit().putString("liste", json.toString()).apply()
    }
}
