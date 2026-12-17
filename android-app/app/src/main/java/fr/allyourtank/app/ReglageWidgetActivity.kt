package fr.allyourtank.app

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.lifecycleScope
import fr.allyourtank.app.ui.ThemeAppli
import fr.allyourtank.app.widget.ReglageWidgetEcran
import fr.allyourtank.app.widget.WidgetCuves
import kotlinx.coroutines.launch

/*
 * Ce fichier reste à la racine du paquet (et non dans widget/) : son nom
 * complet est écrit dans le manifeste et dans res/xml/tank_widget_info.xml.
 */

/**
 * L'écran d'ajout du widget, en Compose (voir widget/ReglageWidgetEcran.kt) :
 * fond du widget et couleur de chaque cuve, avec un aperçu, puis « Ajouter le widget ».
 * Android l'ouvre quand on pose le widget, et ensuite par appui long sur le
 * widget, puis le crayon.
 */
class ReglageWidgetActivity : ComponentActivity() {
    private var numero = AppWidgetManager.INVALID_APPWIDGET_ID

    override fun attachBaseContext(newBase: Context) {
        // Thème forcé (clair ou sombre) et langue choisis dans les Réglages
        super.attachBaseContext(Langue.contexte(Apparence.contexte(newBase)))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        numero = intent?.extras?.getInt(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
            ?: AppWidgetManager.INVALID_APPWIDGET_ID
        // Si on quitte sans valider, Android n'ajoute pas le widget
        setResult(RESULT_CANCELED, resultat())
        if (numero == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        val barres = if (Apparence.nuit(this)) {
            SystemBarStyle.dark(Color.TRANSPARENT)
        } else {
            SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        }
        enableEdgeToEdge(statusBarStyle = barres, navigationBarStyle = barres)

        // Même clé que dans Apparence : ce widget a-t-il déjà été réglé ?
        val dejaRegle = getSharedPreferences("apparence", MODE_PRIVATE).contains("fond_$numero")
        val fond = Apparence.fondWidget(this, numero)
        val couleurs = Apparence.couleursWidget(this, numero)

        setContent {
            ThemeAppli {
                ReglageWidgetEcran(fond, couleurs, dejaRegle, onRetour = { finish() }) { f, c -> valider(f, c) }
            }
        }
    }

    private fun resultat() = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, numero)

    /** Enregistre le fond et les couleurs, dessine le widget, puis rend la main à Android. */
    private fun valider(fond: Apparence.Fond, couleurs: List<Apparence.CouleurCuve>) {
        Apparence.ecrireWidget(this, numero, fond, couleurs)
        RafraichirWorker.programmer(this)
        RafraichirWorker.maintenant(this)
        lifecycleScope.launch {
            runCatching { WidgetCuves.actualiser(applicationContext) }
            setResult(RESULT_OK, resultat())
            finish()
        }
    }
}
