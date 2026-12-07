package fr.allyourtank.app.ui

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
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
import fr.allyourtank.app.Format
import fr.allyourtank.app.Historique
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
        // Barre du haut : retour, nom, relevé, badge d'alerte
        Row(
            Modifier.fillMaxWidth().padding(start = 4.dp, end = 16.dp, top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onRetour, modifier = Modifier.size(48.dp)) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Retour", tint = c.encre)
            }
            Column(Modifier.weight(1f).padding(start = 4.dp)) {
                Text(
                    carte.nom,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = c.encre,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.semantics { heading() },
                )
                val releve = carte.dateMesure?.let {
                    " · relevé il y a ${TextesCuves.age(Duration.between(it, maintenant))}"
                } ?: ""
                Text(
                    "Cuve ${carte.n}$releve",
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.attenue,
                    maxLines = 1,
                )
            }
            Badge(e)
        }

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
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
            val periodes = Periode.entries
            periodes.forEachIndexed { i, p ->
                SegmentedButton(
                    selected = detail.periode == p,
                    onClick = { onPeriode(p) },
                    shape = SegmentedButtonDefaults.itemShape(i, periodes.size),
                    colors = SegmentedButtonDefaults.colors(
                        activeContainerColor = c.piste,
                        activeContentColor = c.encre,
                        activeBorderColor = c.attenue,
                        inactiveContainerColor = c.fond,
                        inactiveContentColor = c.encre,
                        inactiveBorderColor = c.attenue,
                    ),
                    modifier = Modifier.height(40.dp),
                ) {
                    Text(p.libelle, maxLines = 1)
                }
            }
        }

        // Graphique
        Spacer(Modifier.height(12.dp))
        Box(
            Modifier
                .padding(horizontal = 12.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(c.carte)
                .padding(horizontal = 12.dp, vertical = 16.dp),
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
        Spacer(Modifier.height(16.dp))
    }
}

/** Badge à droite de la barre du haut : « ▲ CHAUD » ou « ▼ FROID » (rien si tout va bien). */
@Composable
private fun Badge(e: EtatCuve) {
    val c = couleurs()
    val (texte, fond) = when {
        e.ancienne || e.temp == null -> return
        e.chaud -> "▲ CHAUD" to c.alerte
        e.froid -> "▼ FROID" to c.froid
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
            .padding(horizontal = 12.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(c.carte)
            .padding(20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                if (nomPrereglage != null) "Consigne · $nomPrereglage" else "Consigne",
                fontSize = 13.sp,
                color = c.attenue,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                when {
                    e.cible == null -> "Non réglée"
                    !e.surveillee -> "Non surveillée"
                    e.fourchette == null -> "${Format.court(e.cible)} °C"
                    else -> "${Format.court(e.cible)} °C ±${Format.court(e.fourchette)}"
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
            colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = c.surAccent),
        ) {
            Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(if (e.cible == null) "Régler" else "Modifier")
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
