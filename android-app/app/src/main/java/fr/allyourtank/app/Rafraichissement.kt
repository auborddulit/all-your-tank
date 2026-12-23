package fr.allyourtank.app

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import fr.allyourtank.app.widget.WidgetCuves
import kotlinx.coroutines.runBlocking
import java.util.concurrent.TimeUnit

/**
 * Tâche de fond : lit Adafruit IO (par le Depot), garde le résultat et redessine le widget.
 * Android la lance environ toutes les 15 minutes (le minimum qu'il autorise),
 * et tout de suite quand on touche le widget.
 * Vérifie aussi les alertes (notifications).
 */
class RafraichirWorker(ctx: Context, params: WorkerParameters) : Worker(ctx, params) {

    override fun doWork(): Result {
        val ctx = applicationContext
        try {
            // Lit Adafruit IO, garde le résultat et vérifie les alertes ;
            // en cas d'échec, le message est gardé pour l'affichage.
            Depot(ctx).lire()
        } catch (e: ErreurLecture) {
            // déjà noté dans le cache par le Dépôt
        }
        // Redessine les widgets (Glance) et attend la fin avant de rendre la main
        runBlocking { WidgetCuves.actualiser(ctx) }
        return Result.success()
    }

    companion object {
        private const val PERIODIQUE = "rafraichir-periodique"
        private const val IMMEDIAT = "rafraichir-maintenant"

        private val reseau = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        /** Programme le rafraîchissement régulier (sans le dupliquer s'il existe déjà). */
        fun programmer(ctx: Context) {
            val tache = PeriodicWorkRequestBuilder<RafraichirWorker>(15, TimeUnit.MINUTES)
                .setConstraints(reseau)
                .build()
            WorkManager.getInstance(ctx)
                .enqueueUniquePeriodicWork(PERIODIQUE, ExistingPeriodicWorkPolicy.KEEP, tache)
        }

        /** Demande une lecture tout de suite. */
        fun maintenant(ctx: Context) {
            val tache = OneTimeWorkRequestBuilder<RafraichirWorker>()
                .setConstraints(reseau)
                .build()
            WorkManager.getInstance(ctx)
                .enqueueUniqueWork(IMMEDIAT, ExistingWorkPolicy.REPLACE, tache)
        }

        /**
         * Programme une lecture à la fin d'une pause : si le problème dure, le
         * rappel arrive à l'heure choisie, sans attendre le prochain quart d'heure.
         */
        fun finDePause(ctx: Context, cible: Int, delaiMs: Long) {
            val tache = OneTimeWorkRequestBuilder<RafraichirWorker>()
                .setConstraints(reseau)
                .setInitialDelay(delaiMs + 1000, TimeUnit.MILLISECONDS)   // juste après la fin
                .build()
            WorkManager.getInstance(ctx)
                .enqueueUniqueWork("fin-de-pause-$cible", ExistingWorkPolicy.REPLACE, tache)
        }

        fun annulerFinDePause(ctx: Context, cible: Int) {
            WorkManager.getInstance(ctx).cancelUniqueWork("fin-de-pause-$cible")
        }

        fun arreter(ctx: Context) {
            WorkManager.getInstance(ctx).cancelUniqueWork(PERIODIQUE)
        }
    }
}
