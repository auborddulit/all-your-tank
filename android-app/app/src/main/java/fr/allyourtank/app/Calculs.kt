package fr.allyourtank.app

import java.time.Duration
import java.time.Instant
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor

/*
 * Petits calculs utilisés par les écrans, sans rien d'Android :
 * graduations des courbes, tendance sur 3 h, préréglage correspondant,
 * angle d'une température sur le cadran, ordre des cartes.
 * Ils sont testés sur l'ordinateur (voir src/test).
 */

/** Graduations « arrondies » d'un axe vertical de courbe. */
object Axe {
    /** Les pas possibles, en °C : on prend le plus petit qui donne assez peu de graduations. */
    private val PAS = listOf(0.5, 1.0, 2.0, 5.0, 10.0, 20.0, 50.0)

    /**
     * Les bornes d'une courbe : de la plus petite à la plus grande valeur,
     * avec une marge de « marge » °C de chaque côté. null si aucune valeur.
     */
    fun bornes(valeurs: List<Double>, marge: Double = 0.5): Pair<Double, Double>? {
        if (valeurs.isEmpty()) return null
        return Pair(valeurs.min() - marge, valeurs.max() + marge)
    }

    /**
     * Graduations entre mini et maxi : des multiples d'un pas « rond »
     * (0,5, 1, 2, 5, 10… °C), au plus « nombre » graduations.
     * Ex. de 18,2 à 22,9 : 20 et 22 (pas de 2) pour 3 graduations au plus,
     * 19, 20, 21 et 22 (pas de 1) pour 4 au plus.
     */
    fun graduations(mini: Double, maxi: Double, nombre: Int = 3): List<Double> {
        if (maxi <= mini || nombre < 1) return emptyList()
        for (pas in PAS) {
            val liste = multiples(mini, maxi, pas)
            if (liste.size <= nombre) return liste
        }
        return multiples(mini, maxi, PAS.last())
    }

    private fun multiples(mini: Double, maxi: Double, pas: Double): List<Double> {
        val premier = ceil(mini / pas - 1e-9)
        val dernier = floor(maxi / pas + 1e-9)
        if (dernier < premier) return emptyList()
        return (premier.toLong()..dernier.toLong()).map { it * pas }
    }
}

/** Tendance d'une cuve : la température monte-t-elle ou baisse-t-elle depuis 3 h ? */
object Tendance {
    private val FENETRE: Duration = Duration.ofMinutes(15)
    private val RECUL: Duration = Duration.ofHours(3)

    /** En dessous de cet écart (°C), on dit « stable ». */
    const val SEUIL_STABLE = 0.3

    /**
     * Écart (°C) entre la moyenne des 15 dernières minutes et celle des
     * 15 minutes d'il y a 3 h. null s'il manque des mesures dans l'une des deux.
     */
    fun ecart(points: List<Point>, maintenant: Instant = Instant.now()): Double? {
        val recent = moyenne(points, maintenant.minus(FENETRE), maintenant) ?: return null
        val avant = moyenne(points, maintenant.minus(RECUL).minus(FENETRE), maintenant.minus(RECUL)) ?: return null
        return recent - avant
    }

    private fun moyenne(points: List<Point>, debut: Instant, fin: Instant): Double? {
        val dedans = points.filter { !it.instant.isBefore(debut) && !it.instant.isAfter(fin) }
        return if (dedans.isEmpty()) null else dedans.map { it.valeur }.average()
    }

    /** « Stable sur 3 h », « En hausse : +1,4 °C en 3 h », « En baisse : −0,9 °C en 3 h ». */
    fun texte(ecart: Double): String = when {
        abs(ecart) < SEUIL_STABLE -> Mots.t(R.string.tendance_stable)
        ecart > 0 -> Mots.t(R.string.tendance_hausse, Format.ecart(ecart))
        else -> Mots.t(R.string.tendance_baisse, Format.ecart(ecart))
    }
}

/** Le préréglage dont la cible ET la tolérance sont exactement celles données, s'il existe. */
fun prereglageCorrespondant(liste: List<Prereglage>, cible: Double?, tolerance: Double?): Prereglage? {
    if (cible == null || tolerance == null) return null
    return liste.firstOrNull { abs(it.cible - cible) < 0.01 && abs(it.fourchette - tolerance) < 0.01 }
}

/**
 * Le cadran : un arc de 240°, ouvert vers le bas. echelleMin est en bas à
 * gauche (210°), echelleMax en bas à droite (−30°). Angles en degrés,
 * comptés comme en maths (0° = à droite, 90° = en haut).
 */
object GeometrieCadran {
    const val ARC = 240.0
    const val DEBUT = 210.0

    /** Position (de 0 à 1) d'une température sur l'échelle ; en butée hors échelle. */
    fun fraction(v: Double, mini: Double, maxi: Double): Double =
        ((v - mini) / (maxi - mini).coerceAtLeast(1.0)).coerceIn(0.0, 1.0)

    /** Angle (degrés) d'une température : 210° à mini, 90° au milieu, −30° à maxi. */
    fun angle(v: Double, mini: Double, maxi: Double): Double = DEBUT - fraction(v, mini, maxi) * ARC
}

/** La cuve est-elle surveillée ? Non si sa tolérance est grande ouverte (cuve vide…). */
val EtatCuve.surveillee: Boolean get() = !ReglageConsigne.sansSurveillance(fourchette)

/**
 * Une cuve demande-t-elle l'attention ? (trop chaude, trop froide, ou sonde
 * muette d'une cuve surveillée)
 */
val EtatCuve.enAlerte: Boolean get() = chaud || froid || (ancienne && surveillee)

/**
 * L'ordre des cartes de l'accueil : d'abord les cuves en alerte, puis les
 * autres, chaque groupe dans l'ordre 1, 2, 3. Renvoie les indices (0, 1, 2).
 */
fun ordreCartes(etats: List<EtatCuve>): List<Int> {
    val indices = etats.indices.toList()
    return indices.filter { etats[it].enAlerte } + indices.filter { !etats[it].enAlerte }
}

/** Le réglage de la consigne (feuille « Consigne ») : pas de 0,5 °C, tolérances proposées. */
object ReglageConsigne {
    /** Le pas de la cible : 0,5 °C (règle graduée et boutons − / +). */
    const val PAS = 0.5

    /** Les tolérances proposées en boutons. */
    val TOLERANCES = listOf(0.5, 1.0, 2.0, 3.0)

    /** Arrondit au 0,5 °C le plus proche, sans sortir de l'échelle des cadrans. */
    fun aimanter(v: Double, mini: Double, maxi: Double): Double {
        val bas = ceil(mini / PAS) * PAS
        val haut = floor(maxi / PAS) * PAS
        return (Math.round(v / PAS) * PAS).coerceIn(bas, maxOf(bas, haut))
    }

    /**
     * Tolérance envoyée pour ne plus surveiller une cuve (cuve vide…) : si
     * grande que la température n'en sort jamais. Le boîtier, l'appli et le
     * widget n'alertent alors plus ni chaud ni froid.
     */
    const val SANS_SURVEILLANCE = 99.0

    /**
     * À partir de cette tolérance, la cuve est considérée comme non surveillée
     * (aussi l'ancien préréglage « Vide » à ±20).
     */
    const val SEUIL_SANS_SURVEILLANCE = 20.0

    /** Une tolérance qui veut dire « ne pas surveiller » ? */
    fun sansSurveillance(tolerance: Double?): Boolean =
        tolerance != null && tolerance >= SEUIL_SANS_SURVEILLANCE - 0.01

    /**
     * Les tolérances proposées en boutons, plus l'actuelle si elle n'y est pas
     * (ex. ±1,5). Pas les très grandes : l'interrupteur « Surveiller » s'en charge.
     */
    fun tolerances(actuelle: Double?): List<Double> =
        if (actuelle == null || sansSurveillance(actuelle) || TOLERANCES.any { abs(it - actuelle) < 0.01 }) TOLERANCES
        else (TOLERANCES + actuelle).sorted()

    /** La cible proposée à l'ouverture : l'actuelle, sinon la température mesurée, sinon 19 °C. */
    fun cibleDeDepart(e: EtatCuve, mini: Double, maxi: Double): Double =
        aimanter(e.cible ?: e.temp ?: 19.0, mini, maxi)

    /** Ajoute un préréglage à la liste, ou remplace celui qui porte le même nom. */
    fun avecPrereglage(liste: List<Prereglage>, nouveau: Prereglage): List<Prereglage> {
        val i = liste.indexOfFirst { it.nom.equals(nouveau.nom, ignoreCase = true) }
        return if (i < 0) liste + nouveau else liste.toMutableList().also { it[i] = nouveau }
    }
}

/**
 * Les 4 dispositions du widget et la taille de ses cadrans (en dp).
 *
 * Glance prépare le widget pour quelques tailles types (TYPES) et montre la
 * plus grande qui tient dans la place réelle : un widget de 300 × 120 dp
 * prend la disposition de 280 × 100. Tout est donc calculé pour la taille
 * type, qui est toujours plus petite que la place réelle : rien ne déborde.
 */
object TaillesWidget {
    enum class Mode { PETIT, COMPACT, LARGE, MOYEN }

    /** Une taille type (dp). */
    data class Type(val largeur: Float, val hauteur: Float)

    /** Marges intérieures du widget (dp). */
    const val MARGE_H = 10f
    const val MARGE_V = 8f

    /** En dessous, le cadran est trop petit pour se lire : on ne le montre pas. */
    const val CADRAN_MINI = 20f

    /**
     * Les tailles types (Glance en accepte 16 au plus) : 4 × 1 (compact),
     * 2 × 2 (petit), large et peu haut (large, plusieurs hauteurs pour que
     * les cadrans grandissent avec le widget), 4 × 2 et plus (moyen).
     */
    val TYPES = listOf(
        Type(110f, 50f), Type(200f, 50f), Type(300f, 50f),
        Type(110f, 100f), Type(160f, 100f), Type(180f, 150f),
        Type(200f, 70f), Type(280f, 70f), Type(340f, 70f),
        Type(200f, 85f), Type(280f, 85f), Type(340f, 85f),
        Type(280f, 95f), Type(340f, 95f),
        Type(200f, 110f), Type(300f, 150f),
    )

    /**
     * La disposition selon la place : très bas → compact, étroit → petit,
     * large et peu haut → large (grand cadran, nom dessous), sinon moyen.
     */
    fun mode(largeur: Float, hauteur: Float): Mode = when {
        hauteur < 65f -> Mode.COMPACT
        largeur < 200f -> Mode.PETIT
        hauteur < 110f -> Mode.LARGE
        else -> Mode.MOYEN
    }

    /**
     * La largeur d'un cadran : celle de la maquette (46, 44 ou 92 dp), réduite
     * si la place manque (3 colonnes, et les textes au-dessus, dessous ou à
     * côté). null : trop petit, pas de cadran.
     */
    fun cadran(mode: Mode, largeur: Float, hauteur: Float): Float? {
        val colonne = (largeur - 2 * MARGE_H) / 3f
        val haut = hauteur - 2 * MARGE_V
        val l = when (mode) {
            // dessous : température (14 sp) et nom (11 sp)
            Mode.PETIT -> minOf(46f, colonne - 4f, (haut - 34f) / DessinCadranRatio.RATIO)
            // à côté : nom (12 sp) et température (17 sp), il leur faut ~48 dp
            Mode.COMPACT -> minOf(44f, colonne - 48f, haut / DessinCadranRatio.RATIO)
            // dessous le nom (11 sp) ; la valeur est au centre du cadran
            Mode.LARGE -> minOf(92f, colonne - 4f, (haut - 16f) / DessinCadranRatio.RATIO)
            // au-dessus le nom (13 sp), dessous la consigne (13 sp)
            Mode.MOYEN -> minOf(92f, colonne - 6f, (haut - 40f) / DessinCadranRatio.RATIO)
        }
        return if (l < CADRAN_MINI) null else l
    }
}

/** Le rapport hauteur / largeur du cadran (même valeur que DessinCadran.RATIO, sans Android). */
object DessinCadranRatio {
    const val RATIO = 0.84f
}
