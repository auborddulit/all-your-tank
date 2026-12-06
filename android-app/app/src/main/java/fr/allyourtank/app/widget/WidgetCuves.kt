package fr.allyourtank.app.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.util.Log
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import fr.allyourtank.app.TankWidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * La mise à jour des widgets posés : après une lecture d'Adafruit IO (tâche
 * de fond ou appli), un changement de réglage, d'apparence ou de fond.
 * Chaque widget relit alors les dernières valeurs gardées par le Depot.
 */
object WidgetCuves {
    private val portee = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /** Redessine tous les widgets et attend la fin (tâche de fond, écran du widget). */
    suspend fun actualiser(ctx: Context) {
        val glance = GlanceAppWidgetManager(ctx)
        val widget = CuvesWidget()
        // Les numéros viennent d'Android : ils comprennent les widgets posés
        // avec l'ancienne version de l'appli.
        val numeros = AppWidgetManager.getInstance(ctx)
            .getAppWidgetIds(ComponentName(ctx, TankWidgetProvider::class.java))
        for (numero in numeros) {
            val id = glance.getGlanceIdBy(numero)
            updateAppWidgetState(ctx, id) { it[CuvesWidget.VERSION] = (it[CuvesWidget.VERSION] ?: 0L) + 1 }
            widget.update(ctx, id)
        }
    }

    /** Même chose sans attendre (depuis l'appli, sur le fil principal). */
    fun mettreAJourTous(ctx: Context) {
        val app = ctx.applicationContext
        portee.launch {
            try {
                actualiser(app)
            } catch (e: Exception) {
                Log.w("WidgetCuves", "Mise à jour du widget impossible", e)
            }
        }
    }
}
