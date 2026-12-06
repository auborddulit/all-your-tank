package fr.allyourtank.app

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import fr.allyourtank.app.ui.AccueilEcran
import fr.allyourtank.app.ui.ThemeAppli

/**
 * L'activité de l'appli (icône de l'écran d'accueil du téléphone), écrite en
 * Compose. Elle montre l'accueil : les 3 cuves sur un seul écran.
 *
 * Le widget et les notifications l'ouvrent avec EXTRA_CUVE (0, 1 ou 2) pour
 * aller directement à une cuve. Pendant la refonte, « aller à une cuve »
 * ouvre l'ancien écran (AncienEcranActivity), en attendant le nouveau détail.
 */
class MainActivity : ComponentActivity() {

    companion object {
        /** Numéro de la cuve à ouvrir : 0, 1 ou 2. */
        const val EXTRA_CUVE = "cuve"
    }

    private val modele: CuvesViewModel by viewModels()

    /** Thème et couleur au démarrage : s'ils changent dans les Réglages, on redessine. */
    private var apparence: String? = null

    override fun attachBaseContext(newBase: Context) {
        // Thème forcé (clair ou sombre) dans les Réglages
        super.attachBaseContext(Apparence.contexte(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        apparence = apparenceActuelle()

        // L'écran va sous les barres du téléphone ; leurs icônes suivent le thème
        val barres = if (Apparence.nuit(this)) {
            SystemBarStyle.dark(Color.TRANSPARENT)
        } else {
            SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        }
        enableEdgeToEdge(statusBarStyle = barres, navigationBarStyle = barres)

        demanderNotifications()

        setContent {
            ThemeAppli {
                val etat by modele.accueil.collectAsState()
                AccueilEcran(
                    etat = etat,
                    onActualiser = { modele.actualiser(forcer = true) },
                    onOuvrirCuve = { n -> ouvrirCuve(n - 1) },
                    onReglages = { startActivity(Intent(this, ReglagesActivity::class.java)) },
                )
            }
        }

        // Ouverte depuis le widget ou une notification (pas après une rotation)
        if (savedInstanceState == null) suivre(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        suivre(intent)
    }

    override fun onResume() {
        super.onResume()
        if (apparenceActuelle() != apparence) {
            recreate()
            return
        }
        if (Reglages.lire(this).complets) RafraichirWorker.programmer(this)
        modele.reprendre()
    }

    private fun apparenceActuelle() = "${Apparence.theme(this)}/${Apparence.couleur(this)}"

    /** Si l'intention demande une cuve, l'ouvrir. */
    private fun suivre(intent: Intent?) {
        if (intent?.hasExtra(EXTRA_CUVE) == true) {
            ouvrirCuve(intent.getIntExtra(EXTRA_CUVE, 0))
            intent.removeExtra(EXTRA_CUVE)
        }
    }

    /** Ouvre la cuve i (0, 1 ou 2). Provisoire : l'ancien écran, jusqu'à l'étape 5. */
    private fun ouvrirCuve(i: Int) {
        startActivity(
            Intent(this, AncienEcranActivity::class.java)
                .putExtra(EXTRA_CUVE, i.coerceIn(0, NB_CUVES - 1)),
        )
    }

    /** Android 13 et plus : demander une fois l'autorisation d'afficher les alertes. */
    private fun demanderNotifications() {
        Alertes.creerCanal(this)
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        }
    }
}
