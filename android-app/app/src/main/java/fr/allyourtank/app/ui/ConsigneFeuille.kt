package fr.allyourtank.app.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fr.allyourtank.app.CarteCuve
import fr.allyourtank.app.Envoi
import fr.allyourtank.app.EtatAccueil
import fr.allyourtank.app.Format
import fr.allyourtank.app.ReglageConsigne
import fr.allyourtank.app.TextesCuves
import fr.allyourtank.app.prereglageCorrespondant
import fr.allyourtank.app.surveillee
import kotlin.math.abs
import kotlinx.coroutines.launch

/*
 * La feuille « Consigne », qui monte du bas au-dessus du détail :
 * préréglages en puces, cible (règle graduée et − / +), tolérance en
 * boutons, résumé des seuils d'alerte, et le bouton « Envoyer au boîtier ».
 * Rien ne part tant qu'on n'a pas touché ce bouton.
 */

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConsigneFeuille(
    carte: CarteCuve,
    accueil: EtatAccueil,
    envoi: Envoi,
    onEnvoyer: (cible: Double, tolerance: Double) -> Unit,
    onEnregistrerPrereglage: (nom: String, cible: Double, tolerance: Double) -> Unit,
    onFermer: () -> Unit,
) {
    val c = couleurs()
    val e = carte.etat
    val mini = accueil.echelleMin
    val maxi = accueil.echelleMax
    val etatFeuille = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val portee = rememberCoroutineScope()

    // Les valeurs choisies (gardées si l'écran tourne)
    var cible by rememberSaveable(carte.n) { mutableDoubleStateOf(ReglageConsigne.cibleDeDepart(e, mini, maxi)) }
    var tolerance by rememberSaveable(carte.n) { mutableDoubleStateOf(e.fourchette ?: 1.0) }
    // La tolérance à reprendre si l'on réactive la surveillance
    var toleranceSurveillee by rememberSaveable(carte.n) {
        mutableDoubleStateOf(e.fourchette?.takeIf { !ReglageConsigne.sansSurveillance(it) } ?: 1.0)
    }
    val surveillee = !ReglageConsigne.sansSurveillance(tolerance)
    var demandeNom by remember { mutableStateOf(false) }

    val change = e.cible == null || e.fourchette == null ||
        abs(cible - e.cible) > 0.01 || abs(tolerance - e.fourchette) > 0.01
    val enCours = envoi == Envoi.EnCours

    fun fermer() {
        portee.launch { etatFeuille.hide() }.invokeOnCompletion { onFermer() }
    }

    // Envoi réussi : la feuille se ferme (le message « Consigne envoyée » s'affiche dessous)
    LaunchedEffect(envoi) {
        if (envoi == Envoi.Reussi) fermer()
    }

    ModalBottomSheet(
        onDismissRequest = onFermer,
        sheetState = etatFeuille,
        containerColor = c.fond,
        contentColor = c.encre,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 16.dp),
        ) {
            // Titre
            Text("Consigne ${TextesCuves.deNom(carte.nom)}", style = MaterialTheme.typography.titleLarge)
            val actuelle = if (e.cible != null && !e.surveillee) {
                "actuellement non surveillée"
            } else if (e.cible != null && e.fourchette != null) {
                "actuellement ${Format.court(e.cible)} °C ±${Format.court(e.fourchette)}"
            } else "consigne non réglée"
            Text("Cuve ${carte.n} · $actuelle", style = MaterialTheme.typography.bodyMedium, color = c.attenue)

            // Préréglages
            Spacer(Modifier.height(16.dp))
            val choisi = prereglageCorrespondant(accueil.prereglages, cible, tolerance)
            Row(
                Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val couleursPuce = FilterChipDefaults.filterChipColors(
                    containerColor = c.fond,
                    labelColor = c.encre,
                    selectedContainerColor = c.piste,
                    selectedLabelColor = c.encre,
                )
                accueil.prereglages.forEach { p ->
                    FilterChip(
                        selected = p == choisi,
                        onClick = {
                            cible = ReglageConsigne.aimanter(p.cible, mini, maxi)
                            tolerance = p.fourchette
                        },
                        label = { Text("${p.nom} · ${Format.court(p.cible)} ±${Format.court(p.fourchette)}") },
                        colors = couleursPuce,
                        modifier = Modifier.height(48.dp),
                    )
                }
                FilterChip(
                    selected = false,
                    onClick = { demandeNom = true },
                    label = { Text("+ Enregistrer") },
                    colors = couleursPuce,
                    modifier = Modifier.height(48.dp),
                )
            }

            // Cible
            Spacer(Modifier.height(20.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                BoutonRond("−", "Baisser la cible", enabled = cible > mini) {
                    cible = ReglageConsigne.aimanter(cible - ReglageConsigne.PAS, mini, maxi)
                }
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("${Format.court(cible)} °C", fontSize = 44.sp, fontWeight = FontWeight.Medium, color = c.encre)
                    val avant = if (e.cible != null && abs(cible - e.cible) > 0.01) "avant : ${Format.court(e.cible)} °C" else ""
                    Text(avant, style = MaterialTheme.typography.bodyMedium, color = c.attenue)
                }
                BoutonRond("+", "Monter la cible", enabled = cible < maxi) {
                    cible = ReglageConsigne.aimanter(cible + ReglageConsigne.PAS, mini, maxi)
                }
            }
            Spacer(Modifier.height(8.dp))
            // Non surveillée : pas de zone de tolérance sur la règle
            RegleGraduee(cible, if (surveillee) tolerance else 0.0, mini, maxi, onValeur = { cible = it })

            // Surveiller ou non (cuve vide…) : « non » envoie une tolérance grande ouverte
            Spacer(Modifier.height(16.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Surveiller cette cuve", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                Switch(
                    checked = surveillee,
                    onCheckedChange = { oui ->
                        if (oui) {
                            tolerance = toleranceSurveillee
                        } else {
                            toleranceSurveillee = tolerance
                            tolerance = ReglageConsigne.SANS_SURVEILLANCE
                        }
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = c.surAccent,
                        checkedTrackColor = c.accent,
                        uncheckedThumbColor = c.attenue,
                        uncheckedTrackColor = c.fond,
                        uncheckedBorderColor = c.attenue,
                    ),
                )
            }

            // Tolérance
            Spacer(Modifier.height(8.dp))
            Text("Tolérance", style = MaterialTheme.typography.bodyMedium, color = c.attenue)
            Spacer(Modifier.height(6.dp))
            val options = ReglageConsigne.tolerances(e.fourchette)
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                options.forEachIndexed { i, t ->
                    SegmentedButton(
                        selected = abs(t - tolerance) < 0.01,
                        onClick = { tolerance = t },
                        enabled = surveillee,
                        shape = SegmentedButtonDefaults.itemShape(i, options.size),
                        colors = SegmentedButtonDefaults.colors(
                            activeContainerColor = c.piste,
                            activeContentColor = c.encre,
                            activeBorderColor = c.attenue,
                            inactiveContainerColor = c.fond,
                            inactiveContentColor = c.encre,
                            inactiveBorderColor = c.attenue,
                            disabledInactiveContainerColor = c.fond,
                            disabledInactiveContentColor = c.attenue,
                            disabledInactiveBorderColor = c.grille,
                        ),
                        icon = {},   // pas de coche : la place est comptée
                    ) {
                        Text("±${Format.court(t)}", maxLines = 1)
                    }
                }
            }

            // Résumé des seuils d'alerte
            Spacer(Modifier.height(16.dp))
            Text(
                if (!surveillee) buildAnnotatedString {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append("Pas d'alerte de température") }
                    append(" pour cette cuve : ni sur le téléphone, ni sur le boîtier, ni par e-mail.")
                } else buildAnnotatedString {
                    append("Alerte en dessous de ")
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append("${Format.court(cible - tolerance)} °C") }
                    append(" et au-dessus de ")
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append("${Format.court(cible + tolerance)} °C") }
                    append(".")
                },
                style = MaterialTheme.typography.bodyMedium,
            )

            // Erreur d'envoi : la feuille reste ouverte
            if (envoi is Envoi.Echec) {
                Spacer(Modifier.height(8.dp))
                Text("⚠ ${envoi.message}", style = MaterialTheme.typography.bodyMedium, color = c.alerte, fontWeight = FontWeight.Bold)
            }

            // Boutons
            Spacer(Modifier.height(20.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(
                    onClick = { fermer() },
                    modifier = Modifier.weight(1f).height(48.dp),
                ) {
                    Text("Annuler", color = c.encre)
                }
                Button(
                    onClick = { onEnvoyer(cible, tolerance) },
                    enabled = change && !enCours,
                    modifier = Modifier.weight(1.6f).height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = c.surAccent),
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (enCours) "Envoi…" else "Envoyer au boîtier", maxLines = 1)
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "Le boîtier reçoit la consigne quelques secondes après l'envoi.",
                style = MaterialTheme.typography.bodySmall,
                color = c.attenue,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    if (demandeNom) {
        DemandeNom(
            onValider = { nom ->
                onEnregistrerPrereglage(nom, cible, tolerance)
                demandeNom = false
            },
            onAnnuler = { demandeNom = false },
        )
    }
}

/** Un bouton rond de 48 dp avec un signe (− ou +). */
@Composable
private fun BoutonRond(signe: String, description: String, enabled: Boolean, onClick: () -> Unit) {
    OutlinedIconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .size(48.dp)
            .semantics { contentDescription = description },
    ) {
        Text(signe, fontSize = 24.sp, color = couleurs().encre)
    }
}

/** La petite fenêtre qui demande le nom d'un nouveau préréglage. */
@Composable
private fun DemandeNom(onValider: (String) -> Unit, onAnnuler: () -> Unit) {
    var nom by rememberSaveable { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onAnnuler,
        title = { Text("Nouveau préréglage") },
        text = {
            OutlinedTextField(
                value = nom,
                onValueChange = { nom = it.take(30) },
                label = { Text("Nom") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            )
        },
        confirmButton = {
            TextButton(onClick = { onValider(nom) }, enabled = nom.isNotBlank()) { Text("Enregistrer") }
        },
        dismissButton = {
            TextButton(onClick = onAnnuler) { Text("Annuler") }
        },
    )
}
