package fr.allyourtank.app.widget

import android.content.Context
import android.content.res.Configuration
import androidx.compose.ui.graphics.Color
import fr.allyourtank.app.Apparence
import fr.allyourtank.app.R
import fr.allyourtank.app.Ton
import fr.allyourtank.app.ui.Couleurs
import fr.allyourtank.app.ui.couleursCuves
import io.github.auborddulit.kit.KitCouleurs
import io.github.auborddulit.kit.base.R as KitR

/**
 * L'allure d'un widget, selon les règles du kit : fond de carte du kit
 * (opaque, à 50 % ou sans fond), une couleur par cuve, et les couleurs du
 * kit en version claire (jour) et sombre (nuit). Le widget suit toujours le
 * mode du téléphone : Android 12 et plus change tout seul de version ; avant,
 * on prend le mode du moment.
 *
 * Sans fond (transparent), textes et cadrans sont blancs, la piste blanche
 * à 35 % : ils se lisent sur le fond d'écran. Les couleurs des cuves prennent
 * alors leur version pour le thème sombre (claires).
 */
class StyleWidget(
    val fond: Apparence.Fond,
    val jour: Couleurs,
    val nuit: Couleurs,
    /** La couleur de chaque cuve (nom et zone de tolérance) : version jour et nuit. */
    val cuves: List<Pair<Color, Color>>,
    val image: Int?,   // le dessin du fond (coins arrondis du système), null = transparent
) {
    val transparent: Boolean get() = fond == Apparence.Fond.TRANSPARENT

    companion object {
        /** Le style d'un widget, selon le fond et les couleurs choisis pour lui. */
        fun pour(ctx: Context, fond: Apparence.Fond, couleurs: List<Apparence.CouleurCuve>): StyleWidget {
            val clair = couleursCuves(kitCouleurs(ctx, sombre = false))
            val sombre = couleursCuves(kitCouleurs(ctx, sombre = true))
            val parCuve = couleurs.map { c ->
                Color(Apparence.teinte(ctx, c, false)) to Color(Apparence.teinte(ctx, c, true))
            }
            if (fond == Apparence.Fond.TRANSPARENT) {
                val blanc = surFondEcran(sombre)
                return StyleWidget(fond, blanc, blanc, parCuve.map { it.second to it.second }, null)
            }
            // Ce dessin suit le mode du téléphone (couleurs du kit, res/values-night)
            val image = if (fond == Apparence.Fond.SEMI) R.drawable.fond_widget_semi else R.drawable.fond_widget
            return StyleWidget(fond, clair, sombre, parCuve, image)
        }

        /** Les couleurs du kit (kit-base) en clair ou en sombre, lues dans ses ressources. */
        private fun kitCouleurs(ctx: Context, sombre: Boolean): KitCouleurs {
            val conf = Configuration(ctx.resources.configuration)
            conf.uiMode = (conf.uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or
                (if (sombre) Configuration.UI_MODE_NIGHT_YES else Configuration.UI_MODE_NIGHT_NO)
            val c = ctx.createConfigurationContext(conf)
            fun kit(id: Int) = Color(c.getColor(id))
            return KitCouleurs(
                fond = kit(KitR.color.kit_fond),
                carte = kit(KitR.color.kit_carte),
                texte = kit(KitR.color.kit_texte),
                texteSecondaire = kit(KitR.color.kit_texte_secondaire),
                texteAttenue = kit(KitR.color.kit_texte_attenue),
                separateur = kit(KitR.color.kit_separateur),
                accent = kit(KitR.color.kit_sarcelle),        // non utilisé : chaque cuve a sa couleur
                accentDoux = kit(KitR.color.kit_sarcelle_doux),
                texteAccentDoux = kit(KitR.color.kit_sarcelle_texte_doux),
                surAccent = kit(KitR.color.kit_sur_accent),
                erreur = kit(KitR.color.kit_erreur),
                sombre = sombre,
            )
        }

        /** Les couleurs sans fond : blanc, mais le rouge gardé pour les alertes. */
        private fun surFondEcran(sombre: Couleurs): Couleurs {
            val blanc = Color.White
            return sombre.copy(
                fond = Color.Transparent,
                encre = blanc,
                attenue = blanc.copy(alpha = 0.8f),
                piste = blanc.copy(alpha = 0.35f),
                graduation = blanc.copy(alpha = 0.6f),
            )
        }
    }
}

/** La couleur d'un texte selon son ton. */
fun Couleurs.ton(t: Ton): Color = when (t) {
    Ton.NORMAL -> encre
    Ton.ALERTE -> alerte
    Ton.FROID -> froid
    Ton.ATTENUE -> attenue
}
