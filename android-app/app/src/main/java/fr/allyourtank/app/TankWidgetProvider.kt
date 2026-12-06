package fr.allyourtank.app

import android.appwidget.AppWidgetManager
import android.content.Context
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import fr.allyourtank.app.widget.CuvesWidget

/*
 * Ce fichier reste à la racine du paquet (et non dans widget/) : son nom
 * complet, fr.allyourtank.app.TankWidgetProvider, est écrit dans le
 * manifeste. S'il changeait, les widgets déjà posés disparaîtraient.
 */

/**
 * Le récepteur du widget : reçoit les événements d'Android (widget posé,
 * redimensionné, retiré…). Le dessin est fait par CuvesWidget (Glance).
 */
class TankWidgetProvider : GlanceAppWidgetReceiver() {

    override val glanceAppWidget: GlanceAppWidget = CuvesWidget()

    override fun onEnabled(ctx: Context) {
        super.onEnabled(ctx)
        // Premier widget posé sur l'écran d'accueil
        RafraichirWorker.programmer(ctx)
        RafraichirWorker.maintenant(ctx)
    }

    override fun onUpdate(ctx: Context, manager: AppWidgetManager, ids: IntArray) {
        // Glance redessine les widgets ; on s'assure que le rafraîchissement
        // régulier est programmé (sans en relancer un autre).
        super.onUpdate(ctx, manager, ids)
        RafraichirWorker.programmer(ctx)
    }

    override fun onDeleted(ctx: Context, ids: IntArray) {
        super.onDeleted(ctx, ids)
        // Widgets retirés : oublier leur fond et leur couleur
        ids.forEach { Apparence.oublierWidget(ctx, it) }
    }

    override fun onDisabled(ctx: Context) {
        super.onDisabled(ctx)
        // Dernier widget retiré : plus besoin de lire Adafruit IO
        RafraichirWorker.arreter(ctx)
    }
}
