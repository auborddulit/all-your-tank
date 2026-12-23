package fr.allyourtank.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Notifications d'alerte, vérifiées à chaque relevé (environ toutes les 15 minutes).
 *
 *  - cuve hors fourchette (trop chaude / trop froide) ;
 *  - sonde en erreur : UNE cuve n'a plus de mesure depuis plus de 10 min
 *    (le boîtier n'envoie rien pour une sonde débranchée), sauf si la cuve
 *    n'est pas surveillée (tolérance grande ouverte : cuve vide…) ;
 *  - boîtier silencieux : AUCUNE cuve n'a de mesure depuis plus de 10 min.
 *
 * Une notification par problème, avec le son, la vibration et le pop-up réglés
 * dans le téléphone. Si le problème dure, un rappel toutes les heures.
 * Quand tout redevient normal, la notification s'efface sans bruit.
 *
 * Les alertes d'une cuve, ou toutes, peuvent être mises en pause : voir Pauses.kt.
 */
object Alertes {
    private const val CANAL = "alertes"
    private const val PREFS = "alertes"
    private const val ID_BOITIER = 100
    /** Un peu moins d'une heure : les relevés tombent environ tous les quarts d'heure. */
    private const val RAPPEL_MS = 55 * 60 * 1000L

    private enum class Type { CHAUD, FROID, SONDE, BOITIER }

    private val _changements = MutableStateFlow(0)

    /** Change à chaque pause ou reprise, d'où qu'elle vienne : l'écran ouvert se met à jour. */
    val changements: StateFlow<Int> = _changements.asStateFlow()

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** À appeler après une lecture réussie d'Adafruit IO. */
    @Synchronized
    fun verifier(ctx: Context, feeds: Map<String, Valeur>) {
        val r = Reglages.lire(ctx)
        if (!r.complets) return
        creerCanal(ctx)
        val cuves = (1..NB_CUVES).map { EtatCuve.lire(feeds, it) }

        // Le boîtier est silencieux si toutes les cuves qui ont déjà mesuré sont muettes.
        val connues = cuves.filter { it.minutes != null }
        val silencieux = connues.isNotEmpty() && connues.all { it.ancienne }

        if (silencieux) {
            val minutes = connues.minOf { it.minutes!! }
            signaler(ctx, ID_BOITIER, Type.BOITIER, null) { rappel, _ ->
                Texte(
                    Mots.t(if (rappel) R.string.alerte_boitier_rappel else R.string.alerte_boitier),
                    Mots.t(R.string.alerte_boitier_detail, Format.duree(minutes)),
                )
            }
            // Pas la peine d'annoncer aussi chaque cuve : c'est le boîtier.
            for (i in 0 until NB_CUVES) effacer(ctx, i)
            return
        }
        effacer(ctx, ID_BOITIER)

        cuves.forEachIndexed { i, e ->
            val nom = r.noms[i]
            val type = when {
                // Cuve non surveillée (tolérance grande ouverte) : sonde débranchée permise
                e.ancienne -> if (e.surveillee) Type.SONDE else null
                e.chaud -> Type.CHAUD
                e.froid -> Type.FROID
                else -> null
            }
            if (type == null) { effacer(ctx, i); return@forEachIndexed }
            signaler(ctx, i, type, i) { rappel, depuis ->
                when (type) {
                    Type.SONDE -> Texte(
                        Mots.t(if (rappel) R.string.alerte_sonde_rappel else R.string.alerte_sonde, nom),
                        Mots.t(R.string.alerte_sonde_detail, Format.duree(e.minutes!!)),
                    )
                    else -> {
                        val titre = when {
                            type == Type.CHAUD && rappel -> R.string.alerte_chaude_rappel
                            type == Type.CHAUD -> R.string.alerte_chaude
                            rappel -> R.string.alerte_froide_rappel
                            else -> R.string.alerte_froide
                        }
                        val cible = Format.court(e.cible!!)
                        val tol = Format.court(e.fourchette!!)
                        Texte(
                            Mots.t(titre, nom, Format.temp(e.temp!!)),
                            if (rappel) Mots.t(R.string.alerte_hors_tolerance_rappel, Format.duree(depuis), cible, tol)
                            else Mots.t(R.string.alerte_hors_tolerance, cible, tol),
                        )
                    }
                }
            }
        }
    }

    private class Texte(val titre: String, val detail: String)

    /**
     * Affiche la notification si le problème est nouveau, ou si le dernier
     * rappel date d'au moins une heure. Sinon, ne fait rien.
     * Pendant une pause : seulement si ce problème n'a pas encore été annoncé.
     */
    private fun signaler(
        ctx: Context, id: Int, type: Type, cuve: Int?,
        texte: (rappel: Boolean, depuisMinutes: Long) -> Texte,
    ) {
        val p = prefs(ctx)
        val maintenant = System.currentTimeMillis()
        val ancien = p.getString("type$id", null)
        val nouveau = ancien != type.name
        val debut = if (nouveau) maintenant else p.getLong("debut$id", maintenant)
        val dernier = p.getLong("dernier$id", 0L)
        val enPause = enPause(p, id, maintenant)
        val connus = if (enPause) p.getStringSet("connus$id", null).orEmpty() else emptySet()
        val nm = ctx.getSystemService(NotificationManager::class.java)
        if (!Pauses.fautSonner(nouveau, type.name in connus, enPause, maintenant - dernier, RAPPEL_MS)) {
            if (nouveau) {
                // Un problème déjà annoncé qui revient pendant la pause : on le note sans
                // bruit, et le rappel arrivera à la fin de la pause (dernier = 0).
                nm.cancel(id)
                p.edit().putString("type$id", type.name).putLong("debut$id", debut).putLong("dernier$id", 0L).apply()
            }
            return
        }

        val t = texte(!nouveau, (maintenant - debut) / 60_000)
        val ouvrir = Intent(ctx, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        if (cuve != null) ouvrir.putExtra(MainActivity.EXTRA_CUVE, cuve)
        val clic = PendingIntent.getActivity(
            ctx, 1000 + id, ouvrir,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val n = Notification.Builder(ctx, CANAL)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(Apparence.teinte(ctx, Apparence.accent(ctx), Apparence.nuit(ctx)))
            .setContentTitle(t.titre)
            .setContentText(t.detail)
            .setStyle(Notification.BigTextStyle().bigText(t.detail))
            .setContentIntent(clic)
            .setAutoCancel(true)
            .setCategory(Notification.CATEGORY_STATUS)
            .apply { boutonsPause(ctx, id).forEach { addAction(it) } }
            .build()

        // Effacer d'abord, pour que le rappel sonne et s'affiche à nouveau en pop-up.
        nm.cancel(id)
        try {
            nm.notify(id, n)
        } catch (e: SecurityException) {
            // Notifications refusées dans les réglages du téléphone : rien à faire.
        }
        p.edit()
            .putString("type$id", type.name)
            .putLong("debut$id", debut)
            .putLong("dernier$id", maintenant)
            .apply { if (enPause) putStringSet("connus$id", connus + type.name) }
            .apply()
    }

    // ---------------------------------------------------------------- pauses

    /** Les pauses enregistrées (peut-être déjà finies : comparer avec l'heure). */
    fun pauses(ctx: Context): EtatPauses {
        val p = prefs(ctx)
        return EtatPauses(
            p.getLong("pause${Pauses.TOUT}", 0L),
            List(NB_CUVES) { p.getLong("pause$it", 0L) },
        )
    }

    /** Les notifications que concerne une pause : une cuve, ou les 3 cuves et le boîtier. */
    private fun concernees(cible: Int): List<Int> =
        if (cible == Pauses.TOUT) (0 until NB_CUVES) + ID_BOITIER else listOf(cible)

    private fun enPause(p: SharedPreferences, id: Int, maintenant: Long): Boolean =
        p.getLong("pause${Pauses.TOUT}", 0L) > maintenant || p.getLong("pause$id", 0L) > maintenant

    /**
     * Met en pause les alertes d'une cuve (0, 1 ou 2) ou toutes (Pauses.TOUT)
     * jusqu'à l'heure « fin ». Les problèmes en cours sont notés comme déjà
     * annoncés et leurs notifications s'effacent.
     */
    @Synchronized
    fun mettreEnPause(ctx: Context, cible: Int, fin: Long) {
        val p = prefs(ctx)
        val maintenant = System.currentTimeMillis()
        if (fin <= maintenant) return
        val nm = ctx.getSystemService(NotificationManager::class.java)
        val e = p.edit()
        for (id in concernees(cible)) {
            // Une pause prolongée garde ce qui a déjà été annoncé ; une ancienne pause finie, non
            val connus = if (enPause(p, id, maintenant)) p.getStringSet("connus$id", null).orEmpty() else emptySet()
            val type = p.getString("type$id", null)
            e.putStringSet("connus$id", connus + listOfNotNull(type))
            // Si le problème dure encore, le rappel arrive dès la fin de la pause
            if (type != null) e.putLong("dernier$id", 0L)
            nm.cancel(id)
        }
        e.putLong("pause$cible", fin).apply()
        RafraichirWorker.finDePause(ctx, cible, fin - maintenant)
        _changements.value++
    }

    /** Réactive les alertes d'une cuve, ou toutes (Pauses.TOUT : les pauses des cuves aussi). */
    @Synchronized
    fun reactiver(ctx: Context, cible: Int) {
        val e = prefs(ctx).edit()
        val pauses = if (cible == Pauses.TOUT) (0 until NB_CUVES) + Pauses.TOUT else listOf(cible)
        for (c in pauses) {
            e.remove("pause$c")
            RafraichirWorker.annulerFinDePause(ctx, c)
        }
        e.apply()
        _changements.value++
    }

    /** Sous chaque alerte : « Pause 1 h », « Pause 4 h » et « Choisir… » (qui ouvre l'appli). */
    private fun boutonsPause(ctx: Context, id: Int): List<Notification.Action> {
        // Boîtier silencieux : c'est toute l'installation, donc toutes les alertes
        val cible = if (id == ID_BOITIER) Pauses.TOUT else id
        fun bouton(texte: String, action: PendingIntent) = Notification.Action.Builder(null, texte, action).build()
        val drapeaux = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val durees = listOf(1, 4).map { heures ->
            val pause = Intent(ctx, PauseRecepteur::class.java)
                .putExtra(PauseRecepteur.EXTRA_CIBLE, cible)
                .putExtra(PauseRecepteur.EXTRA_HEURES, heures)
            // Un numéro par alerte et par durée : sinon Android confond les boutons
            bouton(
                Mots.t(R.string.pause_bouton_heures, heures),
                PendingIntent.getBroadcast(ctx, 2000 + id * 10 + heures, pause, drapeaux),
            )
        }
        val choisir = Intent(ctx, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            .putExtra(MainActivity.EXTRA_PAUSE, cible)
        return durees + bouton(
            Mots.t(R.string.pause_bouton_choisir),
            PendingIntent.getActivity(ctx, 2000 + id * 10, choisir, drapeaux),
        )
    }

    private fun effacer(ctx: Context, id: Int) {
        val p = prefs(ctx)
        if (p.getString("type$id", null) == null) return
        ctx.getSystemService(NotificationManager::class.java).cancel(id)
        p.edit().remove("type$id").remove("debut$id").remove("dernier$id").apply()
    }

    /** Le « canal » Android : c'est lui qui suit les réglages de son, vibration et pop-up. */
    fun creerCanal(ctx: Context) {
        // Nom et description dans la langue de l'appli (mis à jour si elle change)
        val canal = NotificationChannel(CANAL, Mots.t(R.string.canal_alertes), NotificationManager.IMPORTANCE_HIGH).apply {
            description = Mots.t(R.string.canal_alertes_description)
        }
        ctx.getSystemService(NotificationManager::class.java).createNotificationChannel(canal)
    }
}
