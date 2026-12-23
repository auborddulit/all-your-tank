package fr.allyourtank.app.ui

import androidx.compose.foundation.layout.offset
import androidx.compose.ui.res.stringResource
import fr.allyourtank.app.R
import io.github.auborddulit.kit.EnTeteSecondaire
import io.github.auborddulit.kit.KitIcones
import io.github.auborddulit.kit.Selecteur

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fr.allyourtank.app.Bande
import fr.allyourtank.app.CarteCuve
import fr.allyourtank.app.Courbe
import fr.allyourtank.app.DessinCadran
import fr.allyourtank.app.EtatAccueil
import fr.allyourtank.app.EtatCuve
import fr.allyourtank.app.EtatDetail
import fr.allyourtank.app.EtatPauses
import fr.allyourtank.app.Format
import fr.allyourtank.app.Historique
import fr.allyourtank.app.Pauses
import fr.allyourtank.app.Periode
import fr.allyourtank.app.Point
import fr.allyourtank.app.Prereglages
import fr.allyourtank.app.TextesCuves
import fr.allyourtank.app.prereglageCorrespondant
import fr.allyourtank.app.surveillee
import kotlinx.coroutines.delay
import java.time.Duration
import java.time.Instant

/*
 * Le détail d'une cuve : grand cadran, graphique sur 6 h, 24 h, 7 jours ou
 * 30 jours (avec les changements de consigne), et la carte Consigne avec
 * le bouton « Modifier ».
 */

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailEcran(
    carte: CarteCuve,
    accueil: EtatAccueil,
    detail: EtatDetail,
    onRetour: () -> Unit,
    onPeriode: (Periode) -> Unit,
    onModifier: () -> Unit,
    onPause: () -> Unit = {},
    onReactiver: (cible: Int) -> Unit = {},
) {
    val c = couleurs()
    val e = carte.etat

    // L'heure, remise à jour toutes les 10 s pour « relevé il y a 40 s »
    var maintenant by remember { mutableStateOf(Instant.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(10_000)
            maintenant = Instant.now()
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(c.fond)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(rememberScrollState()),
    ) {
        // En-tête du kit sur une ligne : retour, nom, badge d'alerte ; dessous, le relevé
        EnTeteSecondaire(carte.nom, onRetour, Modifier.padding(end = 12.dp)) { Badge(e) }
        val numero = stringResource(R.string.cuve_numero, carte.n)
        Text(
            carte.dateMesure?.let { stringResource(R.string.detail_releve, numero, TextesCuves.age(Duration.between(it, maintenant))) }
                ?: numero,
            style = MaterialTheme.typography.bodyMedium,
            color = c.attenue,
            maxLines = 1,
            modifier = Modifier.padding(start = 56.dp, end = 20.dp).offset(y = (-10).dp),
        )

        // Grand cadran et, si alerte, l'écart à la tolérance
        Spacer(Modifier.height(8.dp))
        Cadran(
            etat = e,
            mini = accueil.echelleMin,
            maxi = accueil.echelleMax,
            taille = DessinCadran.Taille.GRAND,
            largeur = 300.dp,   // brief : 250 dp, agrandi à la demande
            fondDerriere = c.fond,
            description = TextesCuves.descriptionCadran(carte.nom, e),
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )
        TextesCuves.horsTolerance(e)?.let { ligne ->
            Text(
                ligne.texte,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = couleurTon(ligne.ton),
                modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 4.dp),
            )
        }

        // Choix de la période
        Spacer(Modifier.height(16.dp))
        Selecteur(
            Periode.entries.map { it to it.libelle },
            detail.periode,
            onPeriode,
            Modifier.padding(horizontal = 16.dp),
        )

        // Graphique
        Spacer(Modifier.height(12.dp))
        Box(
            Modifier
                .padding(horizontal = 16.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(c.carte)
                .padding(start = 12.dp, end = 12.dp, top = 14.dp, bottom = 10.dp),
        ) {
            CourbeCuve(
                nom = carte.nom,
                courbe = detail.courbe,
                etat = e,
                fondCarte = c.carte,
                periode = detail.periode,
                hauteurTrace = 190.dp,
                nbGraduations = 4,
                changements = accueil.prereglages,
            )
        }

        // Consigne
        Spacer(Modifier.height(12.dp))
        CarteConsigne(e, detail, accueil, maintenant, onModifier)

        // Alertes : actives ou en pause (rien à mettre en pause si la cuve n'est pas surveillée)
        if (e.surveillee) {
            Spacer(Modifier.height(12.dp))
            CarteAlertes(carte.n - 1, accueil.pauses, maintenant, onPause, onReactiver)
        }
        Spacer(Modifier.height(16.dp))
    }
}

/** Badge à droite de la barre du haut : « ▲ CHAUD » ou « ▼ FROID » (rien si tout va bien). */
@Composable
private fun Badge(e: EtatCuve) {
    val c = couleurs()
    val (texte, fond) = when {
        e.ancienne || e.temp == null -> return
        e.chaud -> stringResource(R.string.badge_chaud) to c.alerte
        e.froid -> stringResource(R.string.badge_froid) to c.froid
        else -> return
    }
    Text(
        texte,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = c.fond,   // blanc sur rouge foncé en clair, noir sur rouge clair en sombre
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(fond)
            .padding(horizontal = 10.dp, vertical = 6.dp),
    )
}

/**
 * La carte Alertes : « Actives », ou « En pause » et jusqu'à quand.
 * Pendant une pause générale, le bouton réactive tout : une cuve ne peut pas y échapper.
 */
@Composable
private fun CarteAlertes(
    cuve: Int,
    pauses: EtatPauses,
    maintenant: Instant,
    onPause: () -> Unit,
    onReactiver: (cible: Int) -> Unit,
) {
    val c = couleurs()
    val ms = maintenant.toEpochMilli()
    val finTout = pauses.finTout(ms)
    val fin = finTout ?: pauses.finCuve(cuve, ms)
    Row(
        Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(c.carte)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            if (fin != null) IconesAlertes.ClocheBarree else IconesAlertes.Cloche,
            contentDescription = null,
            tint = c.encre,
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                stringResource(
                    when {
                        finTout != null -> R.string.pause_tout_en_pause
                        fin != null -> R.string.pause_cuve_en_pause
                        else -> R.string.pause_actives
                    },
                ),
                style = MaterialTheme.typography.bodyLarge,
                color = c.encre,
            )
            if (fin != null) {
                Text(Pauses.jusqua(fin, maintenant), style = MaterialTheme.typography.bodyMedium, color = c.attenue)
            }
        }
        TextButton(
            onClick = {
                when {
                    finTout != null -> onReactiver(Pauses.TOUT)
                    fin != null -> onReactiver(cuve)
                    else -> onPause()
                }
            },
        ) {
            Text(
                stringResource(
                    when {
                        finTout != null -> R.string.pause_tout_reactiver
                        fin != null -> R.string.pause_reactiver
                        else -> R.string.pause_titre
                    },
                ),
                color = c.accent,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}

/** La carte Consigne : nom du préréglage, valeurs, depuis quand, bouton Modifier. */
@Composable
private fun CarteConsigne(
    e: EtatCuve,
    detail: EtatDetail,
    accueil: EtatAccueil,
    maintenant: Instant,
    onModifier: () -> Unit,
) {
    val c = couleurs()
    val nomPrereglage = prereglageCorrespondant(accueil.prereglages, e.cible, e.fourchette)?.nom
    val depuis = (detail.courbe as? Courbe.Prete)?.historique
        ?.let { Bande.dernierChangement(it.cibles, it.tolerances) }
        ?.let { TextesCuves.depuis(it, maintenant) } ?: ""
    Row(
        Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(c.carte)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                if (nomPrereglage != null) stringResource(R.string.consigne_prereglage, nomPrereglage)
                else stringResource(R.string.consigne),
                fontSize = 13.sp,
                color = c.attenue,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                when {
                    e.cible == null -> stringResource(R.string.consigne_non_reglee)
                    !e.surveillee -> stringResource(R.string.cuve_non_surveillee)
                    e.fourchette == null -> stringResource(R.string.valeur_degres, Format.court(e.cible))
                    else -> stringResource(R.string.valeur_degres_tolerance, Format.court(e.cible), Format.court(e.fourchette))
                },
                style = MaterialTheme.typography.headlineSmall.copy(fontSize = 24.sp),
                color = c.encre,
            )
            Text(depuis, style = MaterialTheme.typography.bodyMedium, color = c.attenue, maxLines = 1)
        }
        Spacer(Modifier.width(12.dp))
        Button(
            onClick = onModifier,
            modifier = Modifier.height(48.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = c.surAccent),
        ) {
            Icon(KitIcones.Crayon, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(if (e.cible == null) R.string.regler else R.string.modifier), fontSize = 15.sp)
        }
    }
}

// ---------------------------------------------------------------- aperçus

private fun exempleDetail(): Triple<CarteCuve, EtatAccueil, EtatDetail> {
    val maintenant = Instant.now()
    val temps = (0..288).map { i ->
        Point(maintenant.minus(Duration.ofMinutes(5L * (288 - i))), 20.2 + 2.2 * i / 288 + 0.15 * Math.sin(i / 9.0))
    }
    val cibles = listOf(Point(maintenant.minus(Duration.ofHours(40)), 19.0), Point(maintenant.minus(Duration.ofHours(7)), 21.0))
    val tol = listOf(Point(maintenant.minus(Duration.ofHours(40)), 1.0))
    val historique = Historique(temps, cibles, tol, 0)
    val carte = CarteCuve(2, "IPA", EtatCuve(22.4, 21.0, 1.0, 0), Courbe.Prete(historique), maintenant.minusSeconds(40))
    val accueil = EtatAccueil(compteRegle = true, cartes = listOf(carte), prereglages = Prereglages.PAR_DEFAUT)
    return Triple(carte, accueil, EtatDetail(2, Periode.H24, Courbe.Prete(historique)))
}

@Preview(name = "Détail clair", heightDp = 1000)
@Composable
private fun ApercuDetailClair() = ThemeCuves(nuit = false) {
    val (carte, accueil, detail) = exempleDetail()
    DetailEcran(carte, accueil, detail, {}, {}, {})
}

@Preview(name = "Détail sombre", heightDp = 1000)
@Composable
private fun ApercuDetailSombre() = ThemeCuves(nuit = true) {
    val (carte, accueil, detail) = exempleDetail()
    DetailEcran(carte, accueil, detail, {}, {}, {})
}
