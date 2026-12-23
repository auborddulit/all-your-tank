package fr.allyourtank.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Les boutons « Pause 1 h » et « Pause 4 h » des notifications : la pause
 * commence tout de suite, sans ouvrir l'appli, et la notification s'efface.
 */
class PauseRecepteur : BroadcastReceiver() {
    companion object {
        /** Une cuve (0, 1 ou 2) ou Pauses.TOUT. */
        const val EXTRA_CIBLE = "cible"
        const val EXTRA_HEURES = "heures"
    }

    override fun onReceive(ctx: Context, intent: Intent) {
        val heures = intent.getIntExtra(EXTRA_HEURES, 0)
        val cible = intent.getIntExtra(EXTRA_CIBLE, Pauses.TOUT)
        if (heures <= 0 || cible !in Pauses.TOUT until NB_CUVES) return
        Alertes.mettreEnPause(ctx, cible, System.currentTimeMillis() + heures * Pauses.HEURE_MS)
    }
}
