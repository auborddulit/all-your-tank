package fr.allyourtank.app

import io.github.auborddulit.kit.Accent
import io.github.auborddulit.kit.ModeTheme

/*
 * Le formulaire des Réglages, tel qu'il est tapé (du texte), et sa
 * vérification avant l'enregistrement. Rien d'Android ici : testé sur
 * l'ordinateur (voir src/test).
 */

/** Une ligne de l'éditeur de préréglages, telle qu'elle est tapée. */
data class LignePrereglage(val nom: String = "", val cible: String = "", val tolerance: String = "")

/**
 * Tout l'écran des Réglages : le formulaire (enregistré par « Enregistrer et
 * tester ») et l'apparence (appliquée dès qu'on la touche).
 */
data class EtatReglages(
    val utilisateur: String = "",
    val cle: String = "",
    val noms: List<String> = List(NB_CUVES) { "" },
    val echelleMin: String = "",
    val echelleMax: String = "",
    val prereglages: List<LignePrereglage> = emptyList(),
    val enCours: Boolean = false,      // test de connexion en cours
    val message: String? = null,       // résultat du dernier enregistrement
    // Apparence et langue (appliquées dès qu'on les touche)
    val mode: ModeTheme = ModeTheme.SYSTEME,
    val accent: Accent = Accent.SYSTEME,
    val langue: Langue = Langue.SYSTEME,
)

object Formulaire {

    /** Le formulaire rempli avec les réglages enregistrés. */
    fun depuis(r: Reglages, liste: List<Prereglage>) = EtatReglages(
        utilisateur = r.utilisateur,
        cle = r.cle,
        noms = r.noms,
        echelleMin = Format.envoi(r.echelleMin),
        echelleMax = Format.envoi(r.echelleMax),
        prereglages = liste.map { LignePrereglage(it.nom, Format.court(it.cible), Format.court(it.fourchette)) },
    )

    /** Résultat de la lecture de l'échelle : les valeurs, ou le problème à expliquer. */
    data class Echelle(val mini: Double, val maxi: Double, val probleme: String?)

    /**
     * Lit l'échelle tapée. Si elle n'est pas valable, garde l'ancienne et
     * explique pourquoi.
     */
    fun lireEchelle(mini: String, maxi: String, ancienMin: Double, ancienMax: Double): Echelle {
        val a = Format.lireNombre(mini)
        val b = Format.lireNombre(maxi)
        val probleme = when {
            a == null || b == null -> Mots.t(R.string.echelle_vide)
            a < ECHELLE_LIMITE_BASSE || b > ECHELLE_LIMITE_HAUTE ->
                Mots.t(R.string.echelle_limites, Format.court(ECHELLE_LIMITE_BASSE), Format.court(ECHELLE_LIMITE_HAUTE))
            b - a < ECHELLE_ECART_MINI ->
                Mots.t(R.string.echelle_ecart, Format.court(ECHELLE_ECART_MINI))
            else -> null
        }
        return if (probleme != null || a == null || b == null) Echelle(ancienMin, ancienMax, probleme)
        else Echelle(a, b, null)
    }

    /**
     * Lit les lignes de l'éditeur de préréglages. Les lignes vides sont
     * oubliées ; les lignes incomplètes (ou tolérance ≤ 0) sont ignorées et
     * comptées pour prévenir l'utilisateur.
     */
    fun lirePrereglages(lignes: List<LignePrereglage>): Pair<List<Prereglage>, Int> {
        val resultat = mutableListOf<Prereglage>()
        var ignorees = 0
        for (l in lignes) {
            val nom = l.nom.trim()
            val c = Format.lireNombre(l.cible)
            val f = Format.lireNombre(l.tolerance)
            if (nom.isEmpty() && l.cible.isBlank() && l.tolerance.isBlank()) continue   // ligne vide
            if (nom.isEmpty() || c == null || f == null || f <= 0) {
                ignorees++
                continue
            }
            resultat.add(Prereglage(nom, c, f))
        }
        return resultat to ignorees
    }

    /** Les avertissements à ajouter au message après l'enregistrement. */
    fun avertissements(ignorees: Int, problemeEchelle: String?): String =
        (if (ignorees > 0) "\n" + Mots.p(R.plurals.prereglages_ignores, ignorees, ignorees) else "") +
            (if (problemeEchelle != null) "\n" + Mots.t(R.string.echelle_non_modifiee, problemeEchelle) else "")
}
