package fr.allyourtank.app

/*
 * Le formulaire des Réglages, tel qu'il est tapé (du texte), et sa
 * vérification avant l'enregistrement. Rien d'Android ici : testé sur
 * l'ordinateur (voir src/test).
 */

/** Une ligne de l'éditeur de préréglages, telle qu'elle est tapée. */
data class LignePrereglage(val nom: String = "", val cible: String = "", val tolerance: String = "")

/** Une couleur d'accent proposée : identifiant, nom, teinte en mode clair et sombre (ARGB). */
data class OptionCouleur(val id: String, val nom: String, val clair: Int, val sombre: Int)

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
    // Apparence
    val theme: Apparence.Theme = Apparence.Theme.TELEPHONE,
    val couleur: String = Apparence.NEUTRE,
    val fondWidgets: Apparence.Fond = Apparence.Fond.OPAQUE,
    val couleurs: List<OptionCouleur> = emptyList(),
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
            a == null || b == null -> "indiquez un minimum et un maximum"
            a < ECHELLE_LIMITE_BASSE || b > ECHELLE_LIMITE_HAUTE ->
                "elle doit rester entre ${Format.court(ECHELLE_LIMITE_BASSE)} et ${Format.court(ECHELLE_LIMITE_HAUTE)} °C"
            b - a < ECHELLE_ECART_MINI ->
                "il faut au moins ${Format.court(ECHELLE_ECART_MINI)} °C entre le minimum et le maximum"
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
        (if (ignorees > 0) "\n⚠ $ignorees préréglage(s) incomplet(s) ignoré(s)." else "") +
            (if (problemeEchelle != null) "\n⚠ Échelle des cadrans non modifiée : $problemeEchelle." else "")
}
