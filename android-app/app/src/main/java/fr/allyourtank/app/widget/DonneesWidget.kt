package fr.allyourtank.app.widget

import android.content.Context
import fr.allyourtank.app.Apparence
import fr.allyourtank.app.Depot
import fr.allyourtank.app.EtatCuve

/**
 * Tout ce que montre un widget, lu d'un coup par le Depot (les mêmes
 * chiffres que l'appli) : noms et état des 3 cuves, échelle des cadrans,
 * et l'allure choisie pour ce widget.
 */
class DonneesWidget(
    val noms: List<String>,
    val etats: List<EtatCuve>,
    val mini: Double,
    val maxi: Double,
    val style: StyleWidget,
) {
    companion object {
        /** Les données du widget numéro « id » (numéro donné par Android). */
        fun lire(ctx: Context, id: Int): DonneesWidget =
            lire(ctx, Apparence.fondWidget(ctx, id), Apparence.couleurWidget(ctx, id))

        /** Les données avec un fond et une couleur donnés (aperçu de l'écran du widget). */
        fun lire(ctx: Context, fond: Apparence.Fond, couleur: String?): DonneesWidget {
            val depot = Depot(ctx)
            val r = depot.reglages()
            return DonneesWidget(
                noms = r.noms,
                etats = depot.etats(),
                mini = r.echelleMin,
                maxi = r.echelleMax,
                style = StyleWidget.pour(ctx, fond, couleur),
            )
        }
    }
}
