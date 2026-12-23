package fr.allyourtank.app

import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit

/*
 * La pause des notifications (« je suis en déplacement, je ne peux rien faire
 * avant 18 h »), pour une cuve ou pour toutes les alertes.
 *
 * Pendant une pause, un problème déjà annoncé se tait, même s'il s'aggrave.
 * Un problème nouveau (une autre cuve, une sonde, le boîtier…) est annoncé
 * une seule fois, sans rappel. À la fin, si le problème dure, le rappel arrive.
 * Les e-mails d'Adafruit IO ne passent pas par l'appli : ils continuent.
 *
 * Ici, seulement les règles et les textes : tout se teste sur l'ordinateur.
 * La mémoire du téléphone et les notifications sont dans Alertes.kt.
 */

/** Les pauses en cours : l'heure de fin en millisecondes (0 = pas de pause). */
data class EtatPauses(
    val tout: Long = 0,
    val cuves: List<Long> = List(NB_CUVES) { 0L },
) {
    /** Fin de la pause générale, ou null si elle n'est pas en cours. */
    fun finTout(maintenant: Long): Long? = tout.takeIf { it > maintenant }

    /** Fin de la pause propre à la cuve (0, 1 ou 2), ou null. */
    fun finCuve(cuve: Int, maintenant: Long): Long? = cuves.getOrNull(cuve)?.takeIf { it > maintenant }

    /** Les alertes de cette cuve sont-elles en pause (la sienne ou la générale) ? */
    fun enPause(cuve: Int, maintenant: Long): Boolean =
        finTout(maintenant) != null || finCuve(cuve, maintenant) != null
}

object Pauses {
    /** Ce que vise une pause : toutes les alertes, ou le numéro d'une cuve (0, 1 ou 2). */
    const val TOUT = -1

    const val HEURE_MS = 60 * 60 * 1000L

    /** Les durées proposées en un geste, en heures. */
    val DUREES_HEURES = listOf(1, 4, 8)

    /**
     * Faut-il afficher la notification d'un problème ?
     *  - en pause : seulement s'il n'a pas encore été annoncé (connu) ;
     *  - sinon : s'il est nouveau, ou si le dernier rappel est assez ancien.
     */
    fun fautSonner(
        nouveau: Boolean, connu: Boolean, enPause: Boolean,
        depuisDernierRappel: Long, rappel: Long,
    ): Boolean = if (enPause) !connu else nouveau || depuisDernierRappel >= rappel

    /** « Demain matin » : le lendemain à 8 h. */
    fun demainMatin(maintenant: ZonedDateTime): ZonedDateTime =
        maintenant.toLocalDate().plusDays(1).atTime(8, 0).atZone(maintenant.zone)

    /** « jusqu'à 18 h 30 », « jusqu'à demain, 8 h », « jusqu'à lundi, 9 h », « jusqu'au 3 janv., 9 h ». */
    fun jusqua(fin: Long, maintenant: Instant, zone: ZoneId = ZoneId.systemDefault()): String {
        val t = Instant.ofEpochMilli(fin).atZone(zone)
        val jours = ChronoUnit.DAYS.between(maintenant.atZone(zone).toLocalDate(), t.toLocalDate())
        // Espaces insécables : « 8 h » ne se coupe pas en bout de ligne
        val h = TextesCuves.heureMinutes(t).replace(' ', '\u00A0')
        return when {
            jours <= 0L -> Mots.t(R.string.jusqua_heure, h)
            jours == 1L -> Mots.t(R.string.jusqua_demain, h)
            jours < 7L -> Mots.t(R.string.jusqua_jour, TextesCuves.jourSemaine(t), h)
            else -> Mots.t(R.string.jusqua_date, TextesCuves.jourMois(t), h)
        }
    }
}
