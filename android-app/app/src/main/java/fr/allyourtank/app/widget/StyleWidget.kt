package fr.allyourtank.app.widget

import android.content.Context
import androidx.compose.ui.graphics.Color
import fr.allyourtank.app.Apparence
import fr.allyourtank.app.R
import fr.allyourtank.app.Ton
import fr.allyourtank.app.ui.Couleurs
import fr.allyourtank.app.ui.couleursClaires
import fr.allyourtank.app.ui.couleursSombres

/**
 * L'allure d'un widget : son fond et ses couleurs, en version claire (jour)
 * et sombre (nuit). Android 12 et plus choisit tout seul la bonne version
 * quand le téléphone change de mode ; avant, on prend le mode du moment.
 *
 * Si le thème est forcé dans les Réglages, jour et nuit sont identiques.
 * Sans fond (transparent), textes et cadrans sont blancs, la piste blanche
 * à 35 % : ils se lisent sur le fond d'écran.
 */
class StyleWidget(
    val fond: Apparence.Fond,
    val jour: Couleurs,
    val nuit: Couleurs,
    val image: Int?,   // le dessin du fond (coins arrondis du système), null = transparent
) {
    val transparent: Boolean get() = fond == Apparence.Fond.TRANSPARENT

    companion object {
        /** Le style d'un widget, selon le thème de l'appli et le fond et la couleur choisis pour lui. */
        fun pour(ctx: Context, fond: Apparence.Fond, couleurWidget: String?): StyleWidget {
            val id = couleurWidget ?: Apparence.couleur(ctx)
            val clair = couleursClaires(Color(Apparence.teinte(ctx, id, false)))
            val sombre = couleursSombres(Color(Apparence.teinte(ctx, id, true)))

            if (fond == Apparence.Fond.TRANSPARENT) {
                val blanc = surFondEcran(sombre)
                return StyleWidget(fond, blanc, blanc, null)
            }
            val semi = fond == Apparence.Fond.SEMI
            return when (Apparence.theme(ctx)) {
                Apparence.Theme.CLAIR -> StyleWidget(
                    fond, clair, clair,
                    if (semi) R.drawable.fond_widget_clair_semi else R.drawable.fond_widget_clair,
                )
                Apparence.Theme.SOMBRE -> StyleWidget(
                    fond, sombre, sombre,
                    if (semi) R.drawable.fond_widget_sombre_semi else R.drawable.fond_widget_sombre,
                )
                // Ce dessin suit le mode du téléphone (res/values-night)
                Apparence.Theme.TELEPHONE -> StyleWidget(
                    fond, clair, sombre,
                    if (semi) R.drawable.fond_widget_semi else R.drawable.fond_widget,
                )
            }
        }

        /** Les couleurs sans fond : blanc, mais rouge et bleu gardés pour les alertes. */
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
