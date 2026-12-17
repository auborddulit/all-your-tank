package fr.allyourtank.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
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
import fr.allyourtank.app.R
import io.github.auborddulit.kit.base.R as KitR
import fr.allyourtank.app.ReglageConsigne
import fr.allyourtank.app.TextesCuves
import fr.allyourtank.app.prereglageCorrespondant
import fr.allyourtank.app.surveillee
import io.github.auborddulit.kit.BoutonPrincipal
import io.github.auborddulit.kit.BoutonSecondaire
import io.github.auborddulit.kit.Kit
import io.github.auborddulit.kit.Selecteur
import kotlinx.coroutines.launch
import kotlin.math.abs

/*
 * La feuille « Consigne », qui monte du bas au-dessus du détail (maquette,
 * variante C) : préréglages en gélules qui passent à la ligne, cible avec
 * − / + et la règle graduée, interrupteur « Surveiller », tolérance,
 * résumé des seuils d'alerte, et le bouton « Envoyer au boîtier ».
 * Rien ne part tant qu'on n'a pas touché ce bouton.
 */

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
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
    val k = Kit.couleurs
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
            Text(
                stringResource(R.string.consigne_titre, TextesCuves.deNom(carte.nom)),
                style = MaterialTheme.typography.titleLarge,
            )
            val actuelle = if (e.cible != null && !e.surveillee) {
                stringResource(R.string.consigne_actuelle_non_surveillee)
            } else if (e.cible != null && e.fourchette != null) {
                stringResource(R.string.consigne_actuelle, Format.court(e.cible), Format.court(e.fourchette))
            } else stringResource(R.string.consigne_pas_reglee)
            Text(
                stringResource(R.string.consigne_sous_titre, stringResource(R.string.cuve_numero, carte.n), actuelle),
                style = MaterialTheme.typography.bodyMedium,
                color = c.attenue,
                modifier = Modifier.padding(top = 2.dp),
            )

            // Préréglages : des gélules qui passent à la ligne. Aucune n'est cochée
            // si les valeurs choisies ne correspondent à aucun préréglage.
            Spacer(Modifier.height(14.dp))
            val choisi = prereglageCorrespondant(accueil.prereglages, cible, tolerance)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                accueil.prereglages.forEach { p ->
                    val texte = stringResource(R.string.prereglage_puce, p.nom, Format.court(p.cible), Format.court(p.fourchette))
                    Gelule(if (p == choisi) "✓ $texte" else texte, coche = p == choisi) {
                        cible = ReglageConsigne.aimanter(p.cible, mini, maxi)
                        tolerance = p.fourchette
                    }
                }
                Gelule(stringResource(R.string.enregistrer_prereglage), coche = false, pointillee = true) { demandeNom = true }
            }

            // Cible : − et + de part et d'autre, l'ancienne valeur et le pas dessous
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                BoutonSigne("−", stringResource(R.string.baisser_cible), actif = cible > mini) {
                    cible = ReglageConsigne.aimanter(cible - ReglageConsigne.PAS, mini, maxi)
                }
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        stringResource(R.string.valeur_degres, Format.court(cible)),
                        fontSize = 44.sp, fontWeight = FontWeight.Medium, color = c.encre, lineHeight = 48.sp,
                    )
                    val pas = Format.court(ReglageConsigne.PAS)
                    Text(
                        if (e.cible != null && abs(cible - e.cible) > 0.01) {
                            stringResource(R.string.consigne_avant_pas, Format.court(e.cible), pas)
                        } else stringResource(R.string.consigne_pas, pas),
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.attenue,
                    )
                }
                BoutonSigne("+", stringResource(R.string.monter_cible), actif = cible < maxi) {
                    cible = ReglageConsigne.aimanter(cible + ReglageConsigne.PAS, mini, maxi)
                }
            }
            Spacer(Modifier.height(6.dp))
            // Non surveillée : pas de zone de tolérance sur la règle
            RegleGraduee(cible, if (surveillee) tolerance else 0.0, mini, maxi, onValeur = { cible = it })

            // Surveiller ou non (cuve vide…) : « non » envoie une tolérance grande ouverte
            Spacer(Modifier.height(4.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable(role = Role.Switch) {
                        if (surveillee) {
                            toleranceSurveillee = tolerance
                            tolerance = ReglageConsigne.SANS_SURVEILLANCE
                        } else {
                            tolerance = toleranceSurveillee
                        }
                    },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(R.string.surveiller), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                Switch(
                    checked = surveillee,
                    onCheckedChange = null,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = k.surAccent,
                        checkedTrackColor = k.accent,
                        uncheckedThumbColor = k.texteAttenue,
                        uncheckedTrackColor = k.fond,
                        uncheckedBorderColor = k.texteAttenue,
                    ),
                )
            }

            // Tolérance (grisée quand la cuve n'est pas surveillée)
            Text(
                stringResource(R.string.tolerance),
                style = MaterialTheme.typography.bodyMedium,
                color = c.attenue,
                modifier = Modifier.padding(top = 4.dp, bottom = 8.dp),
            )
            val options = ReglageConsigne.tolerances(e.fourchette)
            val choisie = options.firstOrNull { abs(it - tolerance) < 0.01 }
            Selecteur(
                options.map { it to stringResource(R.string.tolerance_option, Format.court(it)) },
                choisie,
                onChoix = { t -> if (surveillee && t != null) tolerance = t },
                modifier = if (surveillee) Modifier else Modifier.alpha(0.4f),
            )

            // Résumé des seuils d'alerte
            Spacer(Modifier.height(12.dp))
            Text(
                if (!surveillee) {
                    avecGras(stringResource(R.string.resume_sans_alerte), stringResource(R.string.resume_sans_alerte_gras))
                } else {
                    avecGras(
                        stringResource(R.string.resume_alertes),
                        stringResource(R.string.valeur_degres, Format.court(cible - tolerance)),
                        stringResource(R.string.valeur_degres, Format.court(cible + tolerance)),
                    )
                },
                style = MaterialTheme.typography.bodyMedium,
            )

            // Erreur d'envoi : la feuille reste ouverte
            if (envoi is Envoi.Echec) {
                Text(
                    stringResource(R.string.envoi_erreur, envoi.message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.alerte,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }

            // Boutons
            Spacer(Modifier.height(14.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BoutonSecondaire(stringResource(KitR.string.kit_annuler), onClick = { fermer() }, modifier = Modifier.weight(1f))
                BoutonPrincipal(
                    stringResource(if (enCours) R.string.envoi_en_cours else R.string.envoyer),
                    onClick = { onEnvoyer(cible, tolerance) },
                    modifier = Modifier.weight(1.6f),
                    icone = Icons.AutoMirrored.Filled.Send,
                    actif = change && !enCours,
                )
            }
            Text(
                stringResource(R.string.note_envoi),
                style = MaterialTheme.typography.bodySmall,
                color = c.attenue,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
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

/**
 * Une phrase dont les valeurs insérées (%1$s, %2$s…) sont en gras :
 * « Alerte en dessous de **20 °C** et au-dessus de **21 °C**. »
 */
private fun avecGras(modele: String, vararg valeurs: String): AnnotatedString = buildAnnotatedString {
    var reste = modele
    val motif = Regex("%(\\d)\\\$s|%s")
    var suivant = 0
    while (true) {
        val m = motif.find(reste) ?: break
        append(reste.substring(0, m.range.first))
        val i = m.groupValues[1].toIntOrNull()?.minus(1) ?: suivant
        suivant = i + 1
        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(valeurs.getOrElse(i) { "" }) }
        reste = reste.substring(m.range.last + 1)
    }
    append(reste)
}

/** Une gélule de préréglage : fond de carte, ou fond doux de l'accent si elle est cochée ; en pointillés pour « + Enregistrer ». */
@Composable
private fun Gelule(texte: String, coche: Boolean, pointillee: Boolean = false, onClick: () -> Unit) {
    val k = Kit.couleurs
    val forme = RoundedCornerShape(20.dp)
    val fond = when {
        pointillee -> Color.Transparent
        coche -> k.accentDoux
        else -> k.carte
    }
    val bord = k.texteAttenue
    Box(
        Modifier
            .height(40.dp)
            .clip(forme)
            .background(fond)
            .then(
                if (pointillee) {
                    Modifier.drawBehind {
                        drawRoundRect(
                            color = bord,
                            cornerRadius = CornerRadius(20.dp.toPx()),
                            style = Stroke(width = 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 5f))),
                        )
                    }
                } else Modifier,
            )
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            texte,
            style = MaterialTheme.typography.bodyMedium,
            color = when {
                pointillee -> k.texteSecondaire
                coche -> k.texteAccentDoux
                else -> k.texte
            },
            fontWeight = if (coche) FontWeight.Medium else FontWeight.Normal,
            maxLines = 1,
        )
    }
}

/** Un bouton rond de 48 dp sur fond de carte, avec un signe (− ou +). */
@Composable
private fun BoutonSigne(signe: String, description: String, actif: Boolean, onClick: () -> Unit) {
    val k = Kit.couleurs
    Box(
        Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(k.carte)
            .clickable(enabled = actif, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description }
            .alpha(if (actif) 1f else 0.4f),
        contentAlignment = Alignment.Center,
    ) {
        Text(signe, fontSize = 24.sp, color = k.texte)
    }
}

/** La petite fenêtre qui demande le nom d'un nouveau préréglage. */
@Composable
private fun DemandeNom(onValider: (String) -> Unit, onAnnuler: () -> Unit) {
    var nom by rememberSaveable { mutableStateOf("") }
    val k = Kit.couleurs
    AlertDialog(
        onDismissRequest = onAnnuler,
        containerColor = k.fond,
        title = { Text(stringResource(R.string.nouveau_prereglage)) },
        text = {
            OutlinedTextField(
                value = nom,
                onValueChange = { nom = it.take(30) },
                label = { Text(stringResource(R.string.nom)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            )
        },
        confirmButton = {
            TextButton(onClick = { onValider(nom) }, enabled = nom.isNotBlank()) {
                Text(stringResource(R.string.enregistrer), color = k.accent)
            }
        },
        dismissButton = {
            TextButton(onClick = onAnnuler) { Text(stringResource(KitR.string.kit_annuler), color = k.texte) }
        },
    )
}
