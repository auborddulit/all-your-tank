package fr.allyourtank.app

import android.content.Context
import android.content.res.Configuration

/**
 * Les couleurs de l'appli (res/values/colors.xml pour le mode clair,
 * res/values-night/colors.xml pour le mode sombre), lues pour un mode donné.
 * « bande » est la couleur principale choisie (voir Apparence).
 */
data class Palette(
    val fond: Int,
    val carte: Int,
    val encre: Int,
    val attenue: Int,
    val piste: Int,
    val graduation: Int,
    val bande: Int,
    val alerte: Int,
    val froid: Int,
    val puce: Int,
    val surEncre: Int,
) {
    companion object {
        /** Mode sombre actif ? (tient compte d'un thème forcé dans les Réglages) */
        fun estNuit(ctx: Context): Boolean = Apparence.nuit(ctx)

        /** Les couleurs du mode actuel, avec la couleur principale de l'appli. */
        fun actuelle(ctx: Context): Palette = pour(ctx, estNuit(ctx))

        /**
         * Les couleurs du mode clair (nuit = false) ou sombre (nuit = true),
         * avec la couleur principale « couleur » (par défaut celle de l'appli).
         */
        fun pour(ctx: Context, nuit: Boolean, couleur: String = Apparence.couleur(ctx)): Palette {
            val conf = Configuration(ctx.resources.configuration)
            conf.uiMode = (conf.uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or
                (if (nuit) Configuration.UI_MODE_NIGHT_YES else Configuration.UI_MODE_NIGHT_NO)
            val c = ctx.createConfigurationContext(conf)
            return Palette(
                fond = c.getColor(R.color.fond),
                carte = c.getColor(R.color.carte),
                encre = c.getColor(R.color.encre),
                attenue = c.getColor(R.color.attenue),
                piste = c.getColor(R.color.piste),
                graduation = c.getColor(R.color.graduation),
                bande = Apparence.teinte(ctx, couleur, nuit),
                alerte = c.getColor(R.color.alerte),
                froid = c.getColor(R.color.froid),
                puce = c.getColor(R.color.puce),
                surEncre = c.getColor(R.color.sur_encre),
            )
        }
    }
}
