package fr.allyourtank.app

import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.time.temporal.ChronoUnit

/*
 * Les textes et repères affichés par l'accueil (et plus tard le détail) :
 * ligne d'état du boîtier, lignes d'une carte, description du cadran pour
 * les lecteurs d'écran, heures sous les courbes, bande de tolérance.
 * Rien d'Android ici : tout se teste sur l'ordinateur (voir src/test).
 */

/** Le ton d'un texte : il choisit la couleur, mais le sens est toujours dans les mots. */
enum class Ton { NORMAL, ALERTE, FROID, ATTENUE }

/** Un texte et son ton. */
data class Ligne(val texte: String, val ton: Ton)

object TextesCuves {
    private val HEURE: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

    /** « 40 s », « 25 min », « 3 h »… */
    fun age(duree: Duration): String {
        val s = duree.seconds.coerceAtLeast(0)
        return if (s < 60) "$s s" else Format.duree(s / 60)
    }

    /**
     * La ligne d'état sous le titre de l'accueil.
     * derniereMesure = la mesure la plus récente des 3 cuves (null si aucune).
     */
    fun ligneEtat(
        compteRegle: Boolean,
        erreur: String?,
        heureLecture: Long,
        derniereMesure: Instant?,
        etats: List<EtatCuve>,
        maintenant: Instant,
        zone: ZoneId = ZoneId.systemDefault(),
    ): Ligne {
        if (!compteRegle) return Ligne("Touchez Réglages pour entrer votre compte Adafruit IO", Ton.ATTENUE)
        if (erreur != null) {
            return if (heureLecture > 0) {
                val heure = HEURE.format(Instant.ofEpochMilli(heureLecture).atZone(zone))
                Ligne("Hors ligne · dernières valeurs de $heure", Ton.ATTENUE)
            } else {
                Ligne(erreur, Ton.ATTENUE)
            }
        }
        val connues = etats.filter { it.minutes != null }
        if (connues.isNotEmpty() && connues.all { it.ancienne }) {
            val minutes = connues.minOf { it.minutes!! }
            return Ligne("Le boîtier n'envoie plus rien depuis ${Format.duree(minutes)}", Ton.ALERTE)
        }
        if (derniereMesure == null) return Ligne("En attente des premières mesures", Ton.ATTENUE)
        return Ligne("Boîtier en ligne · relevé il y a ${age(Duration.between(derniereMesure, maintenant))}", Ton.NORMAL)
    }

    /** La ligne d'état d'une carte : « ✓ Dans la cible · +0,3 », « ▲ Trop chaud · +1,4 »… */
    fun etatCuve(e: EtatCuve): Ligne = when {
        e.temp == null -> Ligne("Pas encore de mesure", Ton.ATTENUE)
        !e.surveillee -> Ligne("Non surveillée", Ton.ATTENUE)
        e.ancienne -> Ligne("Sonde muette depuis ${Format.duree(e.minutes!!)}", Ton.ATTENUE)
        e.cible == null || e.fourchette == null -> Ligne("Cible non réglée", Ton.ATTENUE)
        e.chaud -> Ligne("▲ Trop chaud · ${Format.ecart(e.temp - e.cible)}", Ton.ALERTE)
        e.froid -> Ligne("▼ Trop froid · ${Format.ecart(e.temp - e.cible)}", Ton.FROID)
        else -> Ligne("✓ Dans la cible · ${Format.ecart(e.temp - e.cible)}", Ton.NORMAL)
    }

    /** « Cible 21 ±1 · Repos diacétyle » (nom seulement si un préréglage correspond exactement). */
    fun consigne(e: EtatCuve, prereglages: List<Prereglage>): String {
        val cible = e.cible ?: return ""
        val tol = e.fourchette ?: return "Cible ${Format.court(cible)}"
        // Non surveillée : la ligne d'état le dit déjà, pas de « ±99 »
        if (!e.surveillee) return "Cible ${Format.court(cible)}"
        val texte = "Cible ${Format.court(cible)} ±${Format.court(tol)}"
        val p = prereglageCorrespondant(prereglages, cible, tol) ?: return texte
        return "$texte · ${p.nom}"
    }

    /** Pour les lecteurs d'écran : « IPA : 22,4 °C, trop chaud, tolérance 20 à 22 °C ». */
    fun descriptionCadran(nom: String, e: EtatCuve): String {
        if (e.temp == null) return "$nom : pas de mesure"
        val etat = when {
            !e.surveillee -> "non surveillée"
            e.ancienne -> "mesure d'il y a ${Format.duree(e.minutes!!)}"
            e.chaud -> "trop chaud"
            e.froid -> "trop froid"
            e.cible == null || e.fourchette == null -> "cible non réglée"
            else -> "dans la cible"
        }
        val tolerance = if (e.cible != null && e.fourchette != null && e.surveillee) {
            ", tolérance ${Format.court(e.cible - e.fourchette)} à ${Format.court(e.cible + e.fourchette)} °C"
        } else ""
        return "$nom : ${Format.temp(e.temp)} °C, $etat$tolerance"
    }

    // ---------------------------------------------------------------- détail

    /** Sous le grand cadran : « +1,4 °C au-dessus de la tolérance (22) », ou null si dans la tolérance. */
    fun horsTolerance(e: EtatCuve): Ligne? {
        if (e.temp == null || e.cible == null || e.fourchette == null || e.ancienne) return null
        val haut = e.cible + e.fourchette
        val bas = e.cible - e.fourchette
        return when {
            e.temp > haut -> Ligne("${Format.ecart(e.temp - haut)} °C au-dessus de la tolérance (${Format.court(haut)})", Ton.ALERTE)
            e.temp < bas -> Ligne("${Format.temp(bas - e.temp)} °C en dessous de la tolérance (${Format.court(bas)})", Ton.FROID)
            else -> null
        }
    }

    /** « 7 h » ou « 7 h 05 ». */
    fun heureMinutes(t: ZonedDateTime): String =
        if (t.minute == 0) "${t.hour} h" else "${t.hour} h ${String.format(Locale.ROOT, "%02d", t.minute)}"

    private val JOUR_SEMAINE = DateTimeFormatter.ofPattern("EEEE", Locale.FRANCE)
    private val JOUR_MOIS = DateTimeFormatter.ofPattern("d MMM", Locale.FRANCE)
    private val JOUR_COURT = DateTimeFormatter.ofPattern("EEE", Locale.FRANCE)

    /** « Depuis 7 h ce matin », « Depuis hier, 18 h », « Depuis lundi, 9 h », « Depuis le 20 nov. ». */
    fun depuis(quand: Instant, maintenant: Instant, zone: ZoneId = ZoneId.systemDefault()): String {
        val t = quand.atZone(zone)
        val aujourdhui = maintenant.atZone(zone).toLocalDate()
        val jours = ChronoUnit.DAYS.between(t.toLocalDate(), aujourdhui)
        val h = heureMinutes(t)
        return when {
            jours <= 0L -> when {
                t.hour < 12 -> "Depuis $h ce matin"
                t.hour < 18 -> "Depuis $h cet après-midi"
                else -> "Depuis $h ce soir"
            }
            jours == 1L -> "Depuis hier, $h"
            jours < 7L -> "Depuis ${JOUR_SEMAINE.format(t)}, $h"
            else -> "Depuis le ${JOUR_MOIS.format(t)}"
        }
    }

    /** Étiquette d'un changement de consigne sur le graphique : « 7 h · Repos diacétyle », « lun. 7 h · 21 ±1 »… */
    fun etiquetteChangement(p: Palier, periode: Periode, prereglages: List<Prereglage>, zone: ZoneId = ZoneId.systemDefault()): String {
        val t = p.debut.atZone(zone)
        val quand = when (periode) {
            Periode.H6, Periode.H24 -> heureMinutes(t)
            Periode.J7 -> "${JOUR_COURT.format(t)} ${t.hour} h"
            Periode.J30 -> JOUR_MOIS.format(t)
        }
        val quoi = when {
            ReglageConsigne.sansSurveillance(p.tolerance) -> "Non surveillée"
            else -> prereglageCorrespondant(prereglages, p.cible, p.tolerance)?.nom
                ?: "${Format.court(p.cible)} ±${Format.court(p.tolerance)}"
        }
        return "$quand · $quoi"
    }

    // ---------------------------------------------------------------- widget

    /** La température sous un cadran du widget : « 22,4° », ou « -- » sans mesure. */
    fun widgetTemp(e: EtatCuve): String = e.temp?.let { Format.temp(it) + "°" } ?: "--"

    /** Le ton de la température du widget : grisée si ancienne, rouge ou bleue hors tolérance. */
    fun widgetTon(e: EtatCuve): Ton = when {
        e.temp == null || e.ancienne -> Ton.ATTENUE
        e.chaud -> Ton.ALERTE
        e.froid -> Ton.FROID
        else -> Ton.NORMAL
    }

    /** La ligne sous le cadran du widget moyen : « 19 ±1 », « ▲ CHAUD +1,4 », « il y a 25 min »… */
    fun widgetLigne(e: EtatCuve): Ligne = when {
        e.temp == null -> Ligne("pas de mesure", Ton.ATTENUE)
        !e.surveillee -> Ligne("non surveillée", Ton.ATTENUE)
        e.ancienne -> Ligne("il y a ${Format.duree(e.minutes!!)}", Ton.ATTENUE)
        e.cible == null || e.fourchette == null -> Ligne("cible non réglée", Ton.ATTENUE)
        e.chaud -> Ligne("▲ CHAUD ${Format.ecart(e.temp - e.cible)}", Ton.ALERTE)
        e.froid -> Ligne("▼ FROID ${Format.ecart(e.temp - e.cible)}", Ton.FROID)
        else -> Ligne("${Format.court(e.cible)} ±${Format.court(e.fourchette)}", Ton.NORMAL)
    }

    /** « de l'IPA », « de Blonde » : élision devant une voyelle ou un h. */
    fun deNom(nom: String): String {
        val premiere = nom.trim().firstOrNull()?.lowercaseChar() ?: return "de $nom"
        return if (premiere in "aàâeéèêiîoôuyh") "de l'$nom" else "de $nom"
    }

    // ---------------------------------------------------------------- axe des temps

    /**
     * Les repères verticaux d'une courbe 24 h : heures rondes toutes les
     * « pas » heures, de « heures » avant l'heure ronde actuelle jusqu'à elle.
     * À 13 h 40 : 13 h (la veille), 19 h, 1 h, 7 h, 13 h.
     * Le premier repère est aussi le début de la courbe.
     */
    fun reperesHeures(maintenant: ZonedDateTime, heures: Long = 24, pas: Long = 6): List<ZonedDateTime> {
        val ronde = maintenant.truncatedTo(ChronoUnit.HOURS)
        return (0..heures / pas).map { ronde.minusHours(heures - it * pas) }
    }

    /** « 13 h » */
    fun heure(t: ZonedDateTime): String = "${t.hour} h"

    /** Un repère vertical et son étiquette. */
    data class Repere(val quand: ZonedDateTime, val texte: String)

    /** L'axe des temps d'une courbe : son début (la fin est « maintenant ») et ses repères. */
    data class AxeTemps(val debut: ZonedDateTime, val reperes: List<Repere>)

    /**
     * L'axe des temps selon la période :
     *  6 h : toutes les heures ; 24 h : toutes les 6 h ; 7 jours : chaque
     *  minuit (« lun. ») ; 30 jours : chaque semaine (« 23 nov. »).
     */
    fun axeTemps(periode: Periode, maintenant: ZonedDateTime): AxeTemps = when (periode) {
        Periode.H6 -> heures(maintenant, 6, 1)
        Periode.H24 -> heures(maintenant, 24, 6)
        Periode.J7 -> {
            val minuit = maintenant.truncatedTo(ChronoUnit.DAYS)
            val reperes = (0L..7L).map { minuit.minusDays(7 - it) }
            AxeTemps(reperes.first(), reperes.map { Repere(it, JOUR_COURT.format(it)) })
        }
        Periode.J30 -> {
            val minuit = maintenant.truncatedTo(ChronoUnit.DAYS)
            val reperes = (0L..4L).map { minuit.minusDays(28 - 7 * it) }
            AxeTemps(minuit.minusDays(30), reperes.map { Repere(it, JOUR_MOIS.format(it)) })
        }
    }

    private fun heures(maintenant: ZonedDateTime, heures: Long, pas: Long): AxeTemps {
        val reperes = reperesHeures(maintenant, heures, pas)
        return AxeTemps(reperes.first(), reperes.map { Repere(it, heure(it)) })
    }
}

/** Une consigne valable de « debut » à « fin » : un palier de la bande de tolérance. */
data class Palier(val debut: Instant, val fin: Instant, val cible: Double, val tolerance: Double)

object Bande {
    /**
     * Les paliers de la consigne entre debut et fin, d'après l'historique des
     * cibles et des tolérances (marches d'escalier quand elle a changé).
     * Avant la première consigne connue : pas de bande.
     * Sans aucun historique : la consigne actuelle sur toute la durée (si elle existe).
     */
    fun paliers(
        cibles: List<Point>,
        tolerances: List<Point>,
        debut: Instant,
        fin: Instant,
        cibleActuelle: Double? = null,
        toleranceActuelle: Double? = null,
    ): List<Palier> {
        if (!fin.isAfter(debut)) return emptyList()
        if (cibles.isEmpty() && tolerances.isEmpty()) {
            if (cibleActuelle == null || toleranceActuelle == null) return emptyList()
            return listOf(Palier(debut, fin, cibleActuelle, toleranceActuelle))
        }
        // Les instants où quelque chose change, dans la période
        val changements = (cibles + tolerances).map { it.instant }
            .filter { it.isAfter(debut) && it.isBefore(fin) }
        val bornes = (listOf(debut) + changements + listOf(fin)).distinct().sorted()

        val resultat = mutableListOf<Palier>()
        for (i in 0 until bornes.size - 1) {
            val t = bornes[i]
            val c = valeurA(cibles, t) ?: continue
            val f = valeurA(tolerances, t) ?: continue
            val precedent = resultat.lastOrNull()
            if (precedent != null && precedent.fin == t && precedent.cible == c && precedent.tolerance == f) {
                resultat[resultat.size - 1] = precedent.copy(fin = bornes[i + 1])
            } else {
                resultat.add(Palier(t, bornes[i + 1], c, f))
            }
        }
        return resultat
    }

    /**
     * Le dernier vrai changement de consigne (cible ou tolérance différente de
     * la précédente) ; si rien n'a jamais changé, la première valeur connue.
     */
    fun dernierChangement(cibles: List<Point>, tolerances: List<Point>): Instant? =
        listOfNotNull(dernierChangement(cibles), dernierChangement(tolerances)).maxOrNull()

    private fun dernierChangement(points: List<Point>): Instant? {
        for (i in points.indices.reversed()) {
            if (i == 0 || points[i].valeur != points[i - 1].valeur) return points[i].instant
        }
        return null
    }

    /** La dernière valeur envoyée au plus tard à l'instant t (null si aucune). */
    private fun valeurA(points: List<Point>, t: Instant): Double? =
        points.lastOrNull { !it.instant.isAfter(t) }?.valeur
}
