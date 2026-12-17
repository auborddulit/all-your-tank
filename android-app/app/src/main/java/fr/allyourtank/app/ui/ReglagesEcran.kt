package fr.allyourtank.app.ui

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import fr.allyourtank.app.EtatReglages
import fr.allyourtank.app.Langue
import fr.allyourtank.app.LignePrereglage
import fr.allyourtank.app.NB_CUVES
import fr.allyourtank.app.R
import io.github.auborddulit.kit.Accent
import io.github.auborddulit.kit.Aide
import io.github.auborddulit.kit.BoutonPrincipal
import io.github.auborddulit.kit.Carte
import io.github.auborddulit.kit.EnTeteSecondaire
import io.github.auborddulit.kit.Kit
import io.github.auborddulit.kit.KitIcones
import io.github.auborddulit.kit.LigneReglage
import io.github.auborddulit.kit.ModeTheme
import io.github.auborddulit.kit.PiedDeVersion
import io.github.auborddulit.kit.SectionApparence
import io.github.auborddulit.kit.Selecteur
import io.github.auborddulit.kit.TitreSection
import io.github.auborddulit.kit.base.R as KitR

/*
 * Les Réglages, en cartes, dans l'ordre du guide du kit :
 *  1. ceux de l'appli : compte Adafruit IO, noms des cuves, échelle des
 *     cadrans, préréglages (enregistrés par « Enregistrer et tester »), widget ;
 *  2. Apparence (thème, couleur d'accent) ; 3. Langue ; 4. L'appli (À propos).
 * Apparence et langue s'appliquent tout de suite.
 */

@Composable
fun ReglagesEcran(
    etat: EtatReglages,
    onRetour: () -> Unit,
    onModifier: ((EtatReglages) -> EtatReglages) -> Unit,
    onEnregistrer: () -> Unit,
    onMode: (ModeTheme) -> Unit,
    onAccent: (Accent) -> Unit,
    onLangue: (Langue) -> Unit,
    onAPropos: () -> Unit,
) {
    val c = Kit.couleurs
    Column(
        Modifier
            .fillMaxSize()
            .background(c.fond)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .imePadding(),
    ) {
        EnTeteSecondaire(stringResource(KitR.string.kit_reglages), onRetour)

        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
        ) {
            // Compte
            TitreSection(stringResource(R.string.section_compte))
            Carte(espacement = 16.dp) {
                Aide(stringResource(R.string.aide_compte))
                Champ(etat.utilisateur, stringResource(R.string.champ_utilisateur)) { v -> onModifier { it.copy(utilisateur = v) } }
                var cleVisible by rememberSaveable { mutableStateOf(false) }
                Champ(
                    etat.cle,
                    stringResource(R.string.champ_cle),
                    masque = !cleVisible,
                    suffixe = {
                        TextButton(onClick = { cleVisible = !cleVisible }) {
                            Text(
                                stringResource(if (cleVisible) R.string.masquer else R.string.afficher),
                                color = c.accent,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    },
                ) { v -> onModifier { it.copy(cle = v) } }
            }

            // Noms des cuves
            TitreSection(stringResource(R.string.section_noms))
            Carte(espacement = 16.dp) {
                for (i in 0 until NB_CUVES) {
                    Champ(etat.noms[i], stringResource(R.string.cuve_numero, i + 1)) { v ->
                        onModifier { it.copy(noms = it.noms.toMutableList().also { l -> l[i] = v }) }
                    }
                }
            }

            // Échelle des cadrans
            TitreSection(stringResource(R.string.section_echelle))
            Carte(espacement = 14.dp) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Champ(etat.echelleMin, stringResource(R.string.champ_min), nombre = true, modifier = Modifier.weight(1f)) { v ->
                        onModifier { it.copy(echelleMin = v) }
                    }
                    Champ(etat.echelleMax, stringResource(R.string.champ_max), nombre = true, modifier = Modifier.weight(1f)) { v ->
                        onModifier { it.copy(echelleMax = v) }
                    }
                }
                Aide(stringResource(R.string.aide_echelle))
            }

            // Préréglages
            TitreSection(stringResource(R.string.section_prereglages))
            Carte(espacement = 16.dp) {
                Aide(stringResource(R.string.aide_prereglages))
                etat.prereglages.forEachIndexed { i, ligne ->
                    LignePrereglageEditeur(
                        ligne,
                        onChange = { nouvelle ->
                            onModifier { it.copy(prereglages = it.prereglages.toMutableList().also { l -> l[i] = nouvelle }) }
                        },
                        onSupprimer = {
                            onModifier { it.copy(prereglages = it.prereglages.toMutableList().also { l -> l.removeAt(i) }) }
                        },
                    )
                }
                TextButton(
                    onClick = { onModifier { it.copy(prereglages = it.prereglages + LignePrereglage()) } },
                    modifier = Modifier.height(48.dp),
                ) {
                    Icon(KitIcones.Ajouter, contentDescription = null, tint = c.accent, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.size(8.dp))
                    Text(stringResource(R.string.ajouter_prereglage), color = c.accent, fontWeight = FontWeight.Medium)
                }
            }

            // Enregistrer et tester (le seul bouton des réglages : le compte doit être testé)
            Spacer(Modifier.height(16.dp))
            BoutonPrincipal(
                stringResource(if (etat.enCours) R.string.connexion_en_cours else R.string.enregistrer_tester),
                onClick = onEnregistrer,
                actif = !etat.enCours,
            )
            Aide(stringResource(R.string.aide_enregistrer), Modifier.padding(start = 4.dp, end = 4.dp, top = 8.dp))
            etat.message?.let {
                Text(it, style = MaterialTheme.typography.bodyMedium, color = c.texte, modifier = Modifier.padding(start = 4.dp, top = 8.dp))
            }

            // Widget
            TitreSection(stringResource(R.string.section_widget))
            Carte {
                Text(stringResource(R.string.aide_widget), style = MaterialTheme.typography.bodyMedium, color = c.texteSecondaire)
            }

            // Apparence : le bloc commun du kit
            SectionApparence(etat.mode, onMode, etat.accent, onAccent)

            // Langue
            TitreSection(stringResource(KitR.string.kit_section_langue))
            Carte {
                Selecteur(
                    listOf(
                        Langue.SYSTEME to stringResource(KitR.string.kit_langue_systeme),
                        Langue.FRANCAIS to stringResource(R.string.langue_francais),
                        Langue.ANGLAIS to stringResource(R.string.langue_anglais),
                    ),
                    etat.langue,
                    onLangue,
                )
            }

            // L'appli
            TitreSection(stringResource(KitR.string.kit_section_l_appli))
            Carte(interieur = PaddingValues(0.dp), espacement = 0.dp) {
                LigneReglage(stringResource(KitR.string.kit_a_propos), onClick = onAPropos)
            }
            PiedDeVersion(stringResource(R.string.pied_version, versionAppli(LocalContext.current)))
        }
    }
}

/** Le numéro de version de l'appli (« 1.1.57 »). */
fun versionAppli(ctx: Context): String =
    runCatching { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName }.getOrNull() ?: ""

// ---------------------------------------------------------------- petits morceaux

/** Un champ de saisie aux couleurs du kit, sur le fond des écrans. */
@Composable
private fun Champ(
    valeur: String,
    etiquette: String,
    modifier: Modifier = Modifier.fillMaxWidth(),
    nombre: Boolean = false,
    masque: Boolean = false,
    suffixe: (@Composable () -> Unit)? = null,
    onChange: (String) -> Unit,
) {
    val c = Kit.couleurs
    OutlinedTextField(
        value = valeur,
        onValueChange = onChange,
        label = { Text(etiquette) },
        singleLine = true,
        visualTransformation = if (masque) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = when {
            nombre -> KeyboardOptions(keyboardType = KeyboardType.Decimal)
            masque -> KeyboardOptions(keyboardType = KeyboardType.Password)
            else -> KeyboardOptions.Default
        },
        trailingIcon = suffixe,
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = c.fond,
            unfocusedContainerColor = c.fond,
            focusedBorderColor = c.accent,
            unfocusedBorderColor = c.texteAttenue,
            focusedLabelColor = c.accent,
            unfocusedLabelColor = c.texteSecondaire,
            cursorColor = c.accent,
        ),
        modifier = modifier,
    )
}

/** Une ligne de l'éditeur : nom, cible, tolérance, et la corbeille. */
@Composable
private fun LignePrereglageEditeur(ligne: LignePrereglage, onChange: (LignePrereglage) -> Unit, onSupprimer: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Champ(ligne.nom, stringResource(R.string.nom), modifier = Modifier.weight(2.8f)) { onChange(ligne.copy(nom = it)) }
        Champ(ligne.cible, stringResource(R.string.champ_degres), nombre = true, modifier = Modifier.weight(1f)) {
            onChange(ligne.copy(cible = it))
        }
        Champ(ligne.tolerance, stringResource(R.string.champ_plus_moins), nombre = true, modifier = Modifier.weight(0.9f)) {
            onChange(ligne.copy(tolerance = it))
        }
        IconButton(onClick = onSupprimer, modifier = Modifier.size(40.dp)) {
            Icon(
                Icons.Outlined.Delete,
                contentDescription = stringResource(R.string.supprimer_nom, ligne.nom),
                tint = Kit.couleurs.texteSecondaire,
            )
        }
    }
}

// ---------------------------------------------------------------- aperçu

@Preview(name = "Réglages", heightDp = 2000)
@Composable
private fun ApercuReglages() = ThemeCuves(nuit = false) {
    ReglagesEcran(
        etat = EtatReglages(
            utilisateur = "brasseur-demo",
            cle = "aio_xxxx",
            noms = listOf("Blonde", "IPA", "Pils"),
            echelleMin = "-5",
            echelleMax = "35",
            prereglages = listOf(LignePrereglage("Ale", "19", "1"), LignePrereglage("Lager", "11", "1")),
        ),
        onRetour = {}, onModifier = {}, onEnregistrer = {}, onMode = {}, onAccent = {}, onLangue = {}, onAPropos = {},
    )
}

