package fr.allyourtank.app

import android.app.Application
import android.content.res.Configuration

/**
 * Démarré avant tout le reste (appli, widget, tâche de fond, notifications) :
 * convertit une seule fois les anciens réglages d'apparence, puis prépare les
 * textes dans la langue choisie.
 */
class Appli : Application() {
    override fun onCreate() {
        super.onCreate()
        Apparence.migrer(this)
        Mots.installer(this)
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        // La langue du téléphone a pu changer
        Mots.installer(this)
    }
}
