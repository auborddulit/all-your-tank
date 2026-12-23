package fr.allyourtank.app

import android.content.Context
import io.github.auborddulit.kit.Accent
import io.github.auborddulit.kit.ModeTheme
import fr.allyourtank.app.widget.WidgetCuves
import java.time.Instant

/**
 * La seule porte vers les données : Adafruit IO, le cache des dernières
 * valeurs, le cache de l'historique et les préférences.
 *
 * Les écrans passent par le ViewModel, qui passe par ici ; la tâche de fond
 * (RafraichirWorker) aussi. L'appli et le widget montrent donc les mêmes chiffres.
 *
 * Les fonctions qui lisent le réseau sont BLOQUANTES : à appeler hors du fil
 * principal (withContext(Dispatchers.IO), ou depuis la tâche de fond).
 * En cas de problème, elles lèvent une ErreurLecture dont le message
 * s'affiche tel quel.
 */
class Depot(context: Context) {
    private val ctx = context.applicationContext
    private val cacheHistorique = CacheHistorique(ctx.filesDir)

    // ---------------------------------------------------------------- préférences et cache

    fun reglages(): Reglages = Reglages.lire(ctx)

    fun prereglages(): List<Prereglage> = Prereglages.lire(ctx)

    /** Enregistre un préréglage (remplace celui qui porte le même nom). */
    fun enregistrerPrereglage(p: Prereglage) =
        Prereglages.ecrire(ctx, ReglageConsigne.avecPrereglage(prereglages(), p))

    /** Dernières valeurs gardées sur le téléphone (vide au premier lancement). */
    fun feeds(): Map<String, Valeur> = Cache.feeds(ctx)

    /** L'état des 3 cuves (indices 0, 1, 2) d'après des valeurs lues. */
    fun etats(feeds: Map<String, Valeur> = feeds()): List<EtatCuve> =
        (1..NB_CUVES).map { EtatCuve.lire(feeds, it) }

    /** Heure de la dernière lecture réussie (0 = jamais). */
    fun heureLecture(): Long = Cache.heure(ctx)

    /** Message de la dernière lecture ratée (null si elle a réussi). */
    fun erreurLecture(): String? = Cache.erreur(ctx)

    /** Enregistre le compte, les noms, l'échelle et les préréglages, puis redessine les widgets. */
    fun enregistrerReglages(r: Reglages, liste: List<Prereglage>) {
        Reglages.ecrire(ctx, r)
        Prereglages.ecrire(ctx, liste)
        mettreAJourWidgets()
    }

    // ---------------------------------------------------------------- pauses des alertes

    fun pauses(): EtatPauses = Alertes.pauses(ctx)

    /** Met en pause une cuve (0, 1 ou 2) ou tout (Pauses.TOUT) jusqu'à « fin » (millisecondes). */
    fun mettreEnPause(cible: Int, fin: Long) = Alertes.mettreEnPause(ctx, cible, fin)

    fun reactiver(cible: Int) = Alertes.reactiver(ctx, cible)

    // ---------------------------------------------------------------- apparence et widgets

    fun mode(): ModeTheme = Apparence.mode(ctx)
    fun accent(): Accent = Apparence.accent(ctx)
    fun langue(): Langue = Langue.choisie(ctx)

    // Le widget suit le mode du téléphone et a ses propres couleurs :
    // le thème et l'accent de l'appli ne le changent pas.
    fun ecrireMode(m: ModeTheme) = Apparence.ecrireMode(ctx, m)
    fun ecrireAccent(a: Accent) = Apparence.ecrireAccent(ctx, a)

    /** Change la langue, puis redessine les widgets (leurs textes changent). */
    fun ecrireLangue(l: Langue) {
        Langue.choisir(ctx, l)
        mettreAJourWidgets()
    }

    /** Redessine tous les widgets posés (après un changement de réglage ou de données). */
    fun mettreAJourWidgets() = WidgetCuves.mettreAJourTous(ctx)

    /** Programme la relecture régulière en arrière-plan (sans la dupliquer). */
    fun programmerRafraichissement() = RafraichirWorker.programmer(ctx)

    // ---------------------------------------------------------------- dernières valeurs

    /**
     * Relit les dernières valeurs sur Adafruit IO, les garde dans le cache et
     * vérifie les alertes (notifications). Bloquant.
     */
    fun lire(): Map<String, Valeur> {
        val r = reglages()
        if (!r.complets) {
            Cache.enregistrerErreur(ctx, pasDeCompte())
            throw ErreurLecture(pasDeCompte())
        }
        try {
            val feeds = AdafruitIO.lireFeeds(r.utilisateur, r.cle)
            Cache.enregistrer(ctx, feeds)
            Alertes.verifier(ctx, feeds)
            return feeds
        } catch (e: ErreurLecture) {
            Cache.enregistrerErreur(ctx, e.message ?: Mots.t(R.string.erreur_lecture))
            throw e
        } catch (e: Exception) {
            Cache.enregistrerErreur(ctx, Mots.t(R.string.erreur_lecture))
            throw ErreurLecture(Mots.t(R.string.erreur_lecture))
        }
    }

    // ---------------------------------------------------------------- historique

    /**
     * L'historique de la cuve n (1, 2 ou 3) sur une période. Bloquant.
     * Pris dans le cache s'il a moins de 5 minutes (sauf si « forcer »).
     * Si Adafruit IO ne répond pas, on garde l'ancien cache ; s'il n'y en a
     * pas, ErreurLecture. Un échec sur les consignes n'empêche pas d'avoir
     * les températures (la bande de tolérance manquera, c'est tout).
     */
    fun historique(n: Int, periode: Periode, forcer: Boolean = false): Historique {
        val r = reglages()

        var temps = cacheHistorique.temperatures(n, periode)
        if (forcer || temps == null || !CacheHistorique.frais(temps.lu)) {
            try {
                if (!r.complets) throw ErreurLecture(pasDeCompte())
                val points = AdafruitIO.lireHistorique(r.utilisateur, r.cle, "cuve$n", periode)
                temps = CacheHistorique.Temperatures(System.currentTimeMillis(), points)
                cacheHistorique.enregistrerTemperatures(n, periode, temps)
            } catch (e: Exception) {
                if (temps == null) throw (e as? ErreurLecture ?: ErreurLecture(Mots.t(R.string.historique_indisponible)))
            }
        }

        var consignes = cacheHistorique.consignes(n)
        if (forcer || consignes == null || !CacheHistorique.frais(consignes.lu)) {
            try {
                if (!r.complets) throw ErreurLecture(pasDeCompte())
                consignes = CacheHistorique.Consignes(
                    System.currentTimeMillis(),
                    AdafruitIO.lireValeurs(r.utilisateur, r.cle, "cible-cuve$n"),
                    AdafruitIO.lireValeurs(r.utilisateur, r.cle, "fourchette-cuve$n"),
                )
                cacheHistorique.enregistrerConsignes(n, consignes)
            } catch (e: Exception) {
                // On garde l'ancien cache, ou rien.
            }
        }

        return Historique(
            temperatures = temps!!.points,
            cibles = consignes?.cibles ?: emptyList(),
            tolerances = consignes?.tolerances ?: emptyList(),
            lu = temps.lu,
        )
    }

    /**
     * L'historique gardé sur le téléphone, quel que soit son âge, sans
     * lire le réseau (rapide). null s'il n'y en a pas encore. Sert à
     * montrer l'ancienne courbe pendant qu'on lit la nouvelle.
     */
    fun historiqueGarde(n: Int, periode: Periode): Historique? {
        val temps = cacheHistorique.temperatures(n, periode) ?: return null
        val consignes = cacheHistorique.consignes(n)
        return Historique(
            temperatures = temps.points,
            cibles = consignes?.cibles ?: emptyList(),
            tolerances = consignes?.tolerances ?: emptyList(),
            lu = temps.lu,
        )
    }

    // ---------------------------------------------------------------- envoi

    /**
     * Envoie la consigne de la cuve n (1, 2 ou 3) : 2 envois, cible puis
     * tolérance (le compte gratuit en permet 30 par minute). Bloquant.
     * Met le cache à jour tout de suite, sans attendre la prochaine lecture.
     */
    fun envoyerConsigne(n: Int, cible: Double, tolerance: Double) {
        val r = reglages()
        if (!r.complets) throw ErreurLecture(Mots.t(R.string.erreur_compte_d_abord))
        val valeurs = linkedMapOf(
            "cible-cuve$n" to Format.envoi(cible),
            "fourchette-cuve$n" to Format.envoi(tolerance),
        )
        val envoyees = mutableMapOf<String, String>()
        try {
            valeurs.forEach { (feed, v) ->
                AdafruitIO.envoyer(r.utilisateur, r.cle, feed, v)
                envoyees[feed] = v
            }
        } catch (e: Exception) {
            // Ce qui est parti est parti : le cache doit le refléter.
            if (envoyees.isNotEmpty()) Cache.mettreAJour(ctx, envoyees)
            throw (e as? ErreurLecture ?: ErreurLecture(Mots.t(R.string.erreur_envoi)))
        }
        Cache.mettreAJour(ctx, valeurs)
        cacheHistorique.ajouterConsigne(n, Instant.now(), cible, tolerance)
    }

    companion object {
        /** Le message quand le compte Adafruit IO n'est pas encore entré. */
        fun pasDeCompte(): String = Mots.t(R.string.erreur_pas_de_compte)
    }
}
