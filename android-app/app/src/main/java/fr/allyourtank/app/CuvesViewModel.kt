package fr.allyourtank.app

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant

/*
 * Le ViewModel de l'appli : il garde ce que montrent les écrans et survit
 * aux rotations de l'écran. Les écrans le lisent (StateFlow) et lui
 * demandent des actions (actualiser, ouvrir une cuve, envoyer une consigne).
 * Il ne parle qu'au Depot.
 *
 * Il garde aussi l'écran affiché (accueil, détail d'une cuve ou réglages) :
 * c'est toute la « navigation » de l'appli.
 */

/** L'écran affiché. */
sealed interface Ecran {
    data object Accueil : Ecran
    data class Detail(val n: Int) : Ecran   // n = 1, 2 ou 3
    data object Reglages : Ecran
}

/** La courbe d'une cuve : en chargement, prête, ou indisponible. */
sealed interface Courbe {
    data object Chargement : Courbe
    data class Prete(val historique: Historique) : Courbe
    data class Indisponible(val message: String) : Courbe
}

/** Une carte de l'accueil. n = numéro de la cuve (1, 2 ou 3) ; dateMesure = heure de la dernière mesure. */
data class CarteCuve(
    val n: Int,
    val nom: String,
    val etat: EtatCuve,
    val courbe: Courbe,
    val dateMesure: Instant? = null,
)

/** L'écran d'accueil. Les cartes sont déjà dans l'ordre d'affichage (alertes en tête). */
data class EtatAccueil(
    val compteRegle: Boolean = false,
    val cartes: List<CarteCuve> = emptyList(),
    val heureLecture: Long = 0,          // dernière lecture réussie (0 = jamais)
    val erreur: String? = null,          // dernière lecture ratée
    val actualisation: Boolean = false,  // lecture en cours
    val derniereMesure: Instant? = null, // la mesure la plus récente des 3 cuves
    val echelleMin: Double = ECHELLE_MIN_DEFAUT,   // échelle commune des cadrans
    val echelleMax: Double = ECHELLE_MAX_DEFAUT,
    val prereglages: List<Prereglage> = emptyList(),
)

/** Le détail d'une cuve. */
data class EtatDetail(
    val n: Int = 1,
    val periode: Periode = Periode.H24,
    val courbe: Courbe = Courbe.Chargement,
)

/** Où en est l'envoi d'une consigne. */
sealed interface Envoi {
    data object Repos : Envoi
    data object EnCours : Envoi
    data object Reussi : Envoi
    data class Echec(val message: String) : Envoi
}

class CuvesViewModel(app: Application) : AndroidViewModel(app) {
    private val depot = Depot(app)

    private val _ecran = MutableStateFlow<Ecran>(Ecran.Accueil)
    val ecran: StateFlow<Ecran> = _ecran.asStateFlow()

    private val _accueil = MutableStateFlow(EtatAccueil())
    val accueil: StateFlow<EtatAccueil> = _accueil.asStateFlow()

    private val _detail = MutableStateFlow(EtatDetail())
    val detail: StateFlow<EtatDetail> = _detail.asStateFlow()

    private val _reglages = MutableStateFlow(EtatReglages())
    val reglages: StateFlow<EtatReglages> = _reglages.asStateFlow()

    private val _envoi = MutableStateFlow<Envoi>(Envoi.Repos)
    val envoi: StateFlow<Envoi> = _envoi.asStateFlow()

    /** Les courbes 24 h de l'accueil, par numéro de cuve. */
    private val courbes = mutableMapOf<Int, Courbe>()

    init {
        afficherCache()
    }

    /** L'écran revient au premier plan : réglages relus, puis lecture (cache de l'historique s'il est frais). */
    fun reprendre() {
        afficherCache()
        actualiser(forcer = false)
        // Le graphique du détail ouvert : relu depuis le cache s'il est frais
        val e = _ecran.value
        if (e is Ecran.Detail) choisirPeriode(e.n, _detail.value.periode)
    }

    /** Bouton retour : du détail vers l'accueil. Renvoie false s'il n'y a rien à faire. */
    fun retour(): Boolean {
        if (_ecran.value == Ecran.Accueil) return false
        _ecran.value = Ecran.Accueil
        return true
    }

    // ---------------------------------------------------------------- accueil

    /** Montre tout de suite ce qui est gardé sur le téléphone. */
    private fun afficherCache() {
        val r = depot.reglages()
        val feeds = depot.feeds()
        val etats = depot.etats(feeds)
        val derniere = (1..NB_CUVES).mapNotNull { LectureJson.date(feeds["cuve$it"]?.date) }.maxOrNull()
        _accueil.update {
            it.copy(
                compteRegle = r.complets,
                cartes = ordreCartes(etats).map { i ->
                    CarteCuve(
                        i + 1, r.noms[i], etats[i], courbes[i + 1] ?: Courbe.Chargement,
                        LectureJson.date(feeds["cuve${i + 1}"]?.date),
                    )
                },
                heureLecture = depot.heureLecture(),
                erreur = depot.erreurLecture(),
                derniereMesure = derniere,
                echelleMin = r.echelleMin,
                echelleMax = r.echelleMax,
                prereglages = depot.prereglages(),
            )
        }
    }

    /**
     * Relit les dernières valeurs puis les courbes 24 h des 3 cuves.
     * forcer = true (tirer vers le bas) : ignore le cache de l'historique.
     */
    fun actualiser(forcer: Boolean = true) {
        if (_accueil.value.actualisation) return
        _accueil.update { it.copy(actualisation = true) }
        viewModelScope.launch {
            // En attendant le réseau : les courbes gardées sur le téléphone
            for (n in 1..NB_CUVES) {
                if (courbes[n] !is Courbe.Prete) {
                    withContext(Dispatchers.IO) { depot.historiqueGarde(n, Periode.H24) }
                        ?.let { courbes[n] = Courbe.Prete(it) }
                }
            }
            afficherCache()
            // Les dernières valeurs et les 3 courbes sont lues en même temps ;
            // chacune s'affiche dès qu'elle arrive.
            coroutineScope {
                launch {
                    if (depot.reglages().complets) {
                        try {
                            withContext(Dispatchers.IO) { depot.lire() }
                        } catch (e: ErreurLecture) {
                            // le message est dans le cache, afficherCache() le montre
                        }
                        // Le widget montre les mêmes chiffres que l'appli
                        depot.mettreAJourWidgets()
                    }
                    afficherCache()
                }
                for (n in 1..NB_CUVES) {
                    launch {
                        courbes[n] = lireCourbe(n, Periode.H24, forcer)
                        afficherCache()
                    }
                }
            }
            _accueil.update { it.copy(actualisation = false) }
        }
    }

    /** L'historique d'une cuve, ou « indisponible » (jamais d'exception). */
    private suspend fun lireCourbe(n: Int, periode: Periode, forcer: Boolean): Courbe =
        withContext(Dispatchers.IO) {
            try {
                Courbe.Prete(depot.historique(n, periode, forcer))
            } catch (e: ErreurLecture) {
                Courbe.Indisponible(e.message ?: "Historique indisponible")
            } catch (e: Exception) {
                Courbe.Indisponible("Historique indisponible")
            }
        }

    // ---------------------------------------------------------------- détail

    /** Ouvre le détail de la cuve n (1, 2 ou 3), sur 24 h. */
    fun ouvrirDetail(n: Int) {
        val cuve = n.coerceIn(1, NB_CUVES)
        _ecran.value = Ecran.Detail(cuve)
        choisirPeriode(cuve, Periode.H24)
    }

    /** Change la période du graphique du détail. */
    fun choisirPeriode(n: Int, periode: Periode) {
        // Même cuve et même période : on garde la courbe affichée pendant la relecture
        val actuel = _detail.value
        if (actuel.n != n || actuel.periode != periode) _detail.value = EtatDetail(n, periode, Courbe.Chargement)
        viewModelScope.launch {
            // En attendant le réseau : la courbe gardée sur le téléphone, s'il y en a une
            if (_detail.value.courbe == Courbe.Chargement) {
                val garde = withContext(Dispatchers.IO) { depot.historiqueGarde(n, periode) }
                val d = _detail.value
                if (garde != null && d.n == n && d.periode == periode && d.courbe == Courbe.Chargement) {
                    _detail.update { it.copy(courbe = Courbe.Prete(garde)) }
                }
            }
            val courbe = lireCourbe(n, periode, forcer = false)
            // L'utilisateur a pu changer de cuve ou de période entre-temps
            if (_detail.value.n == n && _detail.value.periode == periode) {
                _detail.update { it.copy(courbe = courbe) }
            }
        }
    }

    // ---------------------------------------------------------------- consigne

    /** Envoie la consigne de la cuve n ; le résultat arrive dans « envoi ». */
    fun envoyerConsigne(n: Int, cible: Double, tolerance: Double) {
        if (_envoi.value == Envoi.EnCours) return
        _envoi.value = Envoi.EnCours
        viewModelScope.launch {
            _envoi.value = try {
                withContext(Dispatchers.IO) { depot.envoyerConsigne(n, cible, tolerance) }
                Envoi.Reussi
            } catch (e: ErreurLecture) {
                Envoi.Echec(e.message ?: "Envoi impossible")
            }
            afficherCache()
            // La bande de tolérance du détail doit montrer la nouvelle consigne
            if (_detail.value.n == n) choisirPeriode(n, _detail.value.periode)
        }
    }

    /** « + Enregistrer » dans la feuille : nouveau préréglage avec les valeurs choisies. */
    fun enregistrerPrereglage(nom: String, cible: Double, tolerance: Double) {
        if (nom.isBlank()) return
        depot.enregistrerPrereglage(Prereglage(nom.trim(), cible, tolerance))
        afficherCache()
    }

    // ---------------------------------------------------------------- réglages

    /** Ouvre les Réglages, remplis avec ce qui est enregistré. */
    fun ouvrirReglages() {
        _reglages.value = Formulaire.depuis(depot.reglages(), depot.prereglages()).copy(
            theme = depot.theme(),
            couleur = depot.couleur(),
            fondWidgets = depot.fondWidgets(),
            couleurs = depot.couleursProposees(),
        )
        _ecran.value = Ecran.Reglages
    }

    /** Une saisie dans le formulaire (rien n'est enregistré avant « Enregistrer et tester »). */
    fun modifierReglages(changement: (EtatReglages) -> EtatReglages) = _reglages.update(changement)

    /** « Enregistrer et tester » : enregistre tout, puis essaie de lire Adafruit IO. */
    fun enregistrerReglages() {
        val f = _reglages.value
        if (f.enCours) return
        val ancien = depot.reglages()
        val echelle = Formulaire.lireEchelle(f.echelleMin, f.echelleMax, ancien.echelleMin, ancien.echelleMax)
        val (liste, ignorees) = Formulaire.lirePrereglages(f.prereglages)
        val r = Reglages(f.utilisateur, f.cle, f.noms, echelle.mini, echelle.maxi)
        depot.enregistrerReglages(r, liste)
        val avertissements = Formulaire.avertissements(ignorees, echelle.probleme)
        // Une échelle refusée revient à l'ancienne dans les champs
        _reglages.update { it.copy(echelleMin = Format.envoi(echelle.mini), echelleMax = Format.envoi(echelle.maxi)) }
        afficherCache()

        if (!r.complets) {
            _reglages.update {
                it.copy(message = "Enregistré. Indiquez votre nom d'utilisateur et votre clé Adafruit IO.$avertissements")
            }
            return
        }
        _reglages.update { it.copy(enCours = true, message = "Connexion à Adafruit IO…") }
        viewModelScope.launch {
            val message = try {
                val feeds = withContext(Dispatchers.IO) { depot.lire() }
                val n = (1..NB_CUVES).count { feeds["cuve$it"] != null }
                if (n == 0) "Connexion réussie, mais aucun feed cuve1, cuve2 ou cuve3 sur ce compte."
                else "✓ Enregistré, connexion réussie ($n cuve(s) trouvée(s))."
            } catch (e: ErreurLecture) {
                "✗ " + e.message
            }
            _reglages.update { it.copy(enCours = false, message = message + avertissements) }
            depot.mettreAJourWidgets()
            depot.programmerRafraichissement()
            afficherCache()
            actualiser(forcer = false)
        }
    }

    /** Thème, couleur d'accent, fond des nouveaux widgets : appliqués tout de suite. */
    fun choisirTheme(t: Apparence.Theme) {
        depot.ecrireTheme(t)
        _reglages.update { it.copy(theme = t) }
    }

    fun choisirCouleur(id: String) {
        depot.ecrireCouleur(id)
        _reglages.update { it.copy(couleur = id) }
    }

    fun choisirFondWidgets(f: Apparence.Fond) {
        depot.ecrireFondWidgets(f)
        _reglages.update { it.copy(fondWidgets = f) }
    }

    /** L'écran a montré le résultat de l'envoi : on revient au repos. */
    fun oublierEnvoi() {
        _envoi.value = Envoi.Repos
    }
}
