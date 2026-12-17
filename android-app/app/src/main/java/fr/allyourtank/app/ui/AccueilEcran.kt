package fr.allyourtank.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import fr.allyourtank.app.CarteCuve
import fr.allyourtank.app.Courbe
import fr.allyourtank.app.DessinCadran
import fr.allyourtank.app.EtatAccueil
import fr.allyourtank.app.EtatCuve
import fr.allyourtank.app.Historique
import fr.allyourtank.app.Point
import fr.allyourtank.app.Prereglages
import fr.allyourtank.app.Tendance
import fr.allyourtank.app.TextesCuves
import fr.allyourtank.app.Ton
import kotlinx.coroutines.delay
import java.time.Duration
import java.time.Instant

/*
 * L'accueil : les 3 cuves sur un seul écran, celles en alerte en tête.
 * Chaque carte : cadran, état, consigne, tendance, puis la courbe 24 h.
 * Tirer vers le bas relit Adafruit IO. Toucher une carte ouvre la cuve.
 */

/** La couleur d'un ton de texte. */
@Composable
fun couleurTon(ton: Ton): Color = when (ton) {
    Ton.NORMAL -> couleurs().encre
    Ton.ALERTE -> couleurs().alerte
    Ton.FROID -> couleurs().froid
    Ton.ATTENUE -> couleurs().attenue
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccueilEcran(
    etat: EtatAccueil,
    onActualiser: () -> Unit,
    onOuvrirCuve: (n: Int) -> Unit,
    onReglages: () -> Unit,
) {
    val c = couleurs()

    // L'heure, remise à jour toutes les 10 s pour « relevé il y a 40 s »
    var maintenant by remember { mutableStateOf(Instant.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(10_000)
            maintenant = Instant.now()
        }
    }

    // Tirer vers le bas pour actualiser : le rond tourne tant que la lecture dure
    val tirer = rememberPullToRefreshState()

    Column(
        Modifier
            .fillMaxSize()
            .background(c.fond)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        // En-tête : titre et bouton Réglages
        Row(
            Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "Brasserie",
                style = MaterialTheme.typography.headlineLarge,
                color = c.encre,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onReglages, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Outlined.Settings, contentDescription = "Réglages", tint = c.encre)
            }
        }

        // Ligne d'état du boîtier
        val ligne = TextesCuves.ligneEtat(
            etat.compteRegle, etat.erreur, etat.heureLecture, etat.derniereMesure,
            etat.cartes.sortedBy { it.n }.map { it.etat }, maintenant,
        )
        Row(
            Modifier.padding(start = 20.dp, end = 20.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(8.dp).clip(CircleShape).background(couleurTon(ligne.ton)))
            Spacer(Modifier.width(8.dp))
            Text(ligne.texte, style = MaterialTheme.typography.bodyMedium, color = c.attenue)
        }

        // Les cartes
        // clipToBounds : le rond « tirer pour actualiser » reste caché sous la ligne d'état
        PullToRefreshBox(
            isRefreshing = etat.actualisation,
            onRefresh = onActualiser,
            modifier = Modifier.fillMaxSize().clipToBounds(),
            state = tirer,
            indicator = {
                PullToRefreshDefaults.Indicator(
                    state = tirer,
                    isRefreshing = etat.actualisation,
                    modifier = Modifier.align(Alignment.TopCenter),
                    containerColor = c.carte,
                    color = c.encre,
                )
            },
        ) {
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(etat.cartes, key = { it.n }) { carte ->
                    CarteAccueil(carte, etat, onClick = { onOuvrirCuve(carte.n) })
                }
            }
        }
    }
}

/** Une carte de cuve. Sa structure est toujours la même : toutes les cartes ont la même hauteur. */
@Composable
private fun CarteAccueil(carte: CarteCuve, accueil: EtatAccueil, onClick: () -> Unit) {
    val c = couleurs()
    val e = carte.etat
    val (fond, bordure) = when {
        e.chaud && !e.ancienne -> c.carteChaud to c.alerte
        e.froid && !e.ancienne -> c.carteFroid to c.froid
        else -> c.carte to Color.Transparent
    }
    val forme = RoundedCornerShape(28.dp)
    val etatCuve = TextesCuves.etatCuve(e)
    val tendance = (carte.courbe as? Courbe.Prete)
        ?.let { Tendance.ecart(it.historique.temperatures) }
        ?.let { Tendance.texte(it) } ?: ""

    Column(
        Modifier
            .fillMaxWidth()
            .clip(forme)
            .background(fond)
            .border(2.dp, bordure, forme)
            .clickable(onClickLabel = "Ouvrir ${carte.nom}", onClick = onClick)
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Cadran(
                etat = e,
                mini = accueil.echelleMin,
                maxi = accueil.echelleMax,
                taille = DessinCadran.Taille.MOYEN,
                largeur = 124.dp,
                fondDerriere = fond,
                description = TextesCuves.descriptionCadran(carte.nom, e),
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        carte.nom,
                        style = MaterialTheme.typography.titleLarge,
                        color = c.encre,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    // « Cuve 2 » à côté du nom, sauf si le nom est déjà « Cuve 2 »
                    if (carte.nom != "Cuve ${carte.n}") {
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "Cuve ${carte.n}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.attenue,
                            maxLines = 1,
                            modifier = Modifier.padding(bottom = 2.dp),
                        )
                    }
                }
                Box(Modifier.height(22.dp), contentAlignment = Alignment.CenterStart) {
                    Text(
                        etatCuve.texte,
                        style = MaterialTheme.typography.bodyMedium,
                        color = couleurTon(etatCuve.ton),
                        fontWeight = when (etatCuve.ton) {
                            Ton.ALERTE, Ton.FROID -> FontWeight.Bold
                            Ton.NORMAL -> FontWeight.SemiBold
                            Ton.ATTENUE -> FontWeight.Normal
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    TextesCuves.consigne(e, accueil.prereglages),
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.encre,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    tendance,
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.attenue,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        HorizontalDivider(thickness = 1.dp, color = c.grille)
        Spacer(Modifier.height(8.dp))
        CourbeCuve(carte.nom, carte.courbe, e, fond)
    }
}

// ---------------------------------------------------------------- aperçus

/** Des données inventées pour les aperçus : IPA trop chaude, Blonde stable, Pils sans historique. */
private fun exemple(): EtatAccueil {
    val maintenant = Instant.now()
    fun rampe(debut: Double, fin: Double) = (0..288).map { i ->
        Point(maintenant.minus(Duration.ofMinutes(5L * (288 - i))), debut + (fin - debut) * i / 288 + 0.15 * Math.sin(i / 9.0))
    }
    val consigne = listOf(Point(maintenant.minus(Duration.ofHours(30)), 21.0))
    val tol = listOf(Point(maintenant.minus(Duration.ofHours(30)), 1.0))
    val ipa = EtatCuve(22.4, 21.0, 1.0, 0)
    val blonde = EtatCuve(19.3, 19.0, 1.0, 0)
    val pils = EtatCuve(11.2, 11.0, 1.0, 0)
    return EtatAccueil(
        compteRegle = true,
        cartes = listOf(
            CarteCuve(2, "IPA", ipa, Courbe.Prete(Historique(rampe(20.6, 22.4), consigne, tol, 0))),
            CarteCuve(1, "Blonde", blonde, Courbe.Prete(Historique(rampe(19.1, 19.3), emptyList(), emptyList(), 0))),
            CarteCuve(3, "Pils", pils, Courbe.Indisponible("Pas de connexion internet")),
        ),
        derniereMesure = maintenant.minusSeconds(40),
        prereglages = Prereglages.PAR_DEFAUT,
    )
}

@Preview(name = "Accueil clair", heightDp = 900)
@Composable
private fun ApercuAccueilClair() = ThemeCuves(nuit = false) {
    AccueilEcran(exemple(), {}, {}, {})
}

@Preview(name = "Accueil sombre", heightDp = 900)
@Composable
private fun ApercuAccueilSombre() = ThemeCuves(nuit = true) {
    AccueilEcran(exemple(), {}, {}, {})
}
