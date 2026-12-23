package fr.allyourtank.app

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import fr.allyourtank.app.ui.AProposEcran
import fr.allyourtank.app.ui.AccueilEcran
import fr.allyourtank.app.ui.QuoiDeNeufEcran
import fr.allyourtank.app.ui.ConsigneFeuille
import fr.allyourtank.app.ui.DetailEcran
import fr.allyourtank.app.ui.PauseFeuille
import fr.allyourtank.app.ui.ReglagesEcran
import fr.allyourtank.app.ui.ThemeAppli

/**
 * L'activité de l'appli (icône de l'écran d'accueil du téléphone), écrite en
 * Compose. Elle montre l'accueil (les 3 cuves), le détail d'une cuve ou les
 * réglages, selon l'écran courant gardé dans le ViewModel ; le bouton retour
 * du téléphone revient à l'accueil.
 *
 * Le widget et les notifications l'ouvrent avec EXTRA_CUVE (0, 1 ou 2) pour
 * aller directement au détail d'une cuve.
 * « Modifier » ouvre la feuille de consigne par-dessus le détail.
 */
class MainActivity : ComponentActivity() {

    companion object {
        /** Numéro de la cuve à ouvrir : 0, 1 ou 2. */
        const val EXTRA_CUVE = "cuve"

        /** Ouvrir la feuille « Mettre en pause » : une cuve (0, 1 ou 2) ou Pauses.TOUT. */
        const val EXTRA_PAUSE = "pause"
    }

    private val modele: CuvesViewModel by viewModels()

    /** Thème, couleur et langue au démarrage : s'ils changent, on redessine. */
    private var apparence: String? = null

    override fun attachBaseContext(newBase: Context) {
        // Thème forcé (clair ou sombre) et langue choisis dans les Réglages
        super.attachBaseContext(Langue.contexte(Apparence.contexte(newBase)))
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
                val ecran by modele.ecran.collectAsState()
                val accueil by modele.accueil.collectAsState()
                val detail by modele.detail.collectAsState()
                val envoi by modele.envoi.collectAsState()
                val reglages by modele.reglages.collectAsState()
                val pauseDemandee by modele.pauseDemandee.collectAsState()
                var feuilleOuverte by rememberSaveable { mutableStateOf(false) }
                val messages = remember { SnackbarHostState() }
                val texteEnvoyee = stringResource(R.string.consigne_envoyee)

                // Après un envoi réussi : « Consigne envoyée » en bas de l'écran
                LaunchedEffect(envoi) {
                    if (envoi == Envoi.Reussi) {
                        messages.showSnackbar(texteEnvoyee)
                        modele.oublierEnvoi()
                    }
                }

                // Retour à l'accueil : la feuille ne doit pas se rouvrir au prochain détail
                LaunchedEffect(ecran) {
                    if (ecran == Ecran.Accueil) feuilleOuverte = false
                }

                Box(Modifier.fillMaxSize()) {
                    val actuel = ecran
                    val carte = (actuel as? Ecran.Detail)?.let { d -> accueil.cartes.firstOrNull { it.n == d.n } }
                    if (carte != null) {
                        // Bouton retour du téléphone : revenir à l'accueil
                        BackHandler { modele.retour() }
                        DetailEcran(
                            carte = carte,
                            accueil = accueil,
                            detail = detail,
                            onRetour = { modele.retour() },
                            onPeriode = { p -> modele.choisirPeriode(carte.n, p) },
                            onModifier = {
                                modele.oublierEnvoi()
                                feuilleOuverte = true
                            },
                            onPause = { modele.demanderPause(carte.n - 1) },
                            onReactiver = { cible -> modele.reactiverAlertes(cible) },
                        )
                        if (feuilleOuverte) {
                            ConsigneFeuille(
                                carte = carte,
                                accueil = accueil,
                                envoi = envoi,
                                onEnvoyer = { cible, tolerance -> modele.envoyerConsigne(carte.n, cible, tolerance) },
                                onEnregistrerPrereglage = { nom, cible, tolerance ->
                                    modele.enregistrerPrereglage(nom, cible, tolerance)
                                },
                                onFermer = { feuilleOuverte = false },
                            )
                        }
                    } else if (actuel == Ecran.Reglages) {
                        BackHandler { modele.retour() }
                        ReglagesEcran(
                            etat = reglages,
                            onRetour = { modele.retour() },
                            onModifier = { changement -> modele.modifierReglages(changement) },
                            onEnregistrer = { modele.enregistrerReglages() },
                            // Thème, couleur et langue : on redessine toute l'activité
                            onMode = { m ->
                                modele.choisirMode(m)
                                recreate()
                            },
                            onAccent = { a ->
                                modele.choisirAccent(a)
                                recreate()
                            },
                            onLangue = { l ->
                                modele.choisirLangue(l)
                                // Android 13 et plus redessine l'appli lui-même dans la nouvelle langue
                                if (Build.VERSION.SDK_INT < 33) recreate()
                            },
                            onAPropos = { modele.ouvrirAPropos() },
                        )
                    } else if (actuel == Ecran.APropos) {
                        BackHandler { modele.retour() }
                        AProposEcran(onRetour = { modele.retour() }, onQuoiDeNeuf = { modele.ouvrirQuoiDeNeuf() })
                    } else if (actuel == Ecran.QuoiDeNeuf) {
                        BackHandler { modele.retour() }
                        QuoiDeNeufEcran(onRetour = { modele.retour() })
                    } else {
                        AccueilEcran(
                            etat = accueil,
                            onActualiser = { modele.actualiser(forcer = true) },
                            onOuvrirCuve = { n -> modele.ouvrirDetail(n) },
                            onReglages = { modele.ouvrirReglages() },
                            onPause = { modele.demanderPause(Pauses.TOUT) },
                            onReactiver = { modele.reactiverAlertes(Pauses.TOUT) },
                        )
                    }
                    pauseDemandee?.let { cible ->
                        PauseFeuille(
                            nomCuve = accueil.cartes.firstOrNull { it.n == cible + 1 }?.nom,
                            onChoisir = { fin -> modele.mettreEnPause(cible, fin) },
                            onFermer = { modele.fermerPause() },
                        )
                    }
                    SnackbarHost(
                        messages,
                        Modifier
                            .align(Alignment.BottomCenter)
                            .windowInsetsPadding(WindowInsets.safeDrawing),
                    )
                }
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

    private fun apparenceActuelle() = "${Apparence.mode(this)}/${Apparence.accent(this)}/${Langue.choisie(this)}"

    /** Si l'intention demande une cuve (widget, notification), ouvrir son détail. */
    private fun suivre(intent: Intent?) {
        if (intent?.hasExtra(EXTRA_CUVE) == true) {
            modele.ouvrirDetail(intent.getIntExtra(EXTRA_CUVE, 0).coerceIn(0, NB_CUVES - 1) + 1)
            intent.removeExtra(EXTRA_CUVE)
        }
        // « Choisir… » sous une alerte : la cuve concernée, et la feuille de pause par-dessus
        if (intent?.hasExtra(EXTRA_PAUSE) == true) {
            val cible = intent.getIntExtra(EXTRA_PAUSE, Pauses.TOUT).coerceIn(Pauses.TOUT, NB_CUVES - 1)
            if (cible != Pauses.TOUT) modele.ouvrirDetail(cible + 1)
            modele.demanderPause(cible)
            intent.removeExtra(EXTRA_PAUSE)
        }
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
