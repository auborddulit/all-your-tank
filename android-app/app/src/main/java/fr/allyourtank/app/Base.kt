package fr.allyourtank.app

import android.app.Activity
import android.content.Context

/**
 * Base des écrans de l'appli : applique le thème choisi dans les Réglages
 * (comme le téléphone, ou forcé en clair ou en sombre).
 */
open class Base : Activity() {
    private var themeAuDemarrage: Apparence.Theme? = null

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(Apparence.contexte(newBase))
    }

    override fun onResume() {
        super.onResume()
        // Le thème a changé dans les Réglages : redessiner l'écran avec le nouveau
        val t = Apparence.theme(this)
        if (themeAuDemarrage != null && themeAuDemarrage != t) {
            themeAuDemarrage = t
            recreate()
            return
        }
        themeAuDemarrage = t
    }
}
