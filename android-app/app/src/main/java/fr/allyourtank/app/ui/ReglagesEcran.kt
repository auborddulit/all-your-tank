package fr.allyourtank.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fr.allyourtank.app.Apparence
import fr.allyourtank.app.EtatReglages
import fr.allyourtank.app.LignePrereglage
import fr.allyourtank.app.NB_CUVES
import fr.allyourtank.app.OptionCouleur

/*
 * Les Réglages : compte Adafruit IO, noms des cuves, échelle des cadrans,
 * préréglages (enregistrés par « Enregistrer et tester »), puis l'apparence
 * (thème, couleur d'accent, fond des nouveaux widgets), appliquée tout de suite.
 */

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReglagesEcran(
    etat: EtatReglages,
    onRetour: () -> Unit,
    onModifier: ((EtatReglages) -> EtatReglages) -> Unit,
    onEnregistrer: () -> Unit,
    onTheme: (Apparence.Theme) -> Unit,
    onCouleur: (String) -> Unit,
    onFondWidgets: (Apparence.Fond) -> Unit,
) {
    val c = couleurs()
    Column(
        Modifier
            .fillMaxSize()
            .background(c.fond)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .imePadding()
            .verticalScroll(rememberScrollState()),
    ) {
        // Barre du haut
        Row(Modifier.fillMaxWidth().padding(start = 4.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onRetour, modifier = Modifier.size(48.dp)) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Retour", tint = c.encre)
            }
            Text(
                "Réglages",
                fontSize = 22.sp,
                fontWeight = FontWeight.SemiBold,
                color = c.encre,
                modifier = Modifier.padding(start = 4.dp).semantics { heading() },
            )
        }

        Column(Modifier.padding(horizontal = 20.dp)) {
            // Compte
            Titre("Compte Adafruit IO")
            Aide("Sur io.adafruit.com, icône de clé jaune : nom d'utilisateur (Username) et clé (Active Key, commence par aio_).")
            Champ(etat.utilisateur, "Nom d'utilisateur") { v -> onModifier { it.copy(utilisateur = v) } }
            var cleVisible by rememberSaveable { mutableStateOf(false) }
            Champ(
                etat.cle,
                "Clé (aio_…)",
                masque = !cleVisible,
                suffixe = {
                    TextButton(onClick = { cleVisible = !cleVisible }) {
                        Text(if (cleVisible) "Masquer" else "Afficher", color = c.encre)
                    }
                },
            ) { v -> onModifier { it.copy(cle = v) } }

            // Noms des cuves
            Titre("Noms des cuves")
            for (i in 0 until NB_CUVES) {
                Champ(etat.noms[i], "Cuve ${i + 1}") { v ->
                    onModifier { it.copy(noms = it.noms.toMutableList().also { l -> l[i] = v }) }
                }
            }

            // Échelle des cadrans
            Titre("Échelle des cadrans")
            Aide("Commune aux 3 cuves, dans l'appli et le widget. En °C, avec au moins 5 °C d'écart.")
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Champ(etat.echelleMin, "Min (°C)", nombre = true, modifier = Modifier.weight(1f)) { v ->
                    onModifier { it.copy(echelleMin = v) }
                }
                Champ(etat.echelleMax, "Max (°C)", nombre = true, modifier = Modifier.weight(1f)) { v ->
                    onModifier { it.copy(echelleMax = v) }
                }
            }

            // Préréglages
            Titre("Préréglages")
            Aide("Nom, température cible (°C) et tolérance (± °C).")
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
                Text("+ Ajouter un préréglage", color = c.encre)
            }

            // Enregistrer et tester
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = onEnregistrer,
                enabled = !etat.enCours,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = c.surAccent),
            ) {
                Text(if (etat.enCours) "Connexion…" else "Enregistrer et tester")
            }
            etat.message?.let {
                Text(it, style = MaterialTheme.typography.bodyMedium, color = c.encre, modifier = Modifier.padding(top = 8.dp))
            }

            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = c.grille)

            // Apparence (appliquée tout de suite)
            Titre("Apparence")
            Aide("Appliquée tout de suite, sans enregistrer.")
            SousTitre("Thème")
            Choix(
                options = listOf(Apparence.Theme.TELEPHONE to "Téléphone", Apparence.Theme.CLAIR to "Clair", Apparence.Theme.SOMBRE to "Sombre"),
                choisi = etat.theme,
                onChoix = onTheme,
            )
            SousTitre("Couleur d'accent")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                etat.couleurs.forEach { o -> PuceCouleur(o, o.id == etat.couleur) { onCouleur(o.id) } }
            }
            Aide("Pour la tolérance et les boutons. Le rouge et le bleu des alertes ne changent jamais.")
            SousTitre("Fond des nouveaux widgets")
            Choix(
                options = listOf(
                    Apparence.Fond.OPAQUE to "Opaque",
                    Apparence.Fond.SEMI to "Semi-transparent",
                    Apparence.Fond.TRANSPARENT to "Transparent",
                ),
                choisi = etat.fondWidgets,
                onChoix = onFondWidgets,
            )
            Aide("Chaque widget peut avoir le sien : appui long sur le widget, puis le crayon.")

            // Aide : ajouter le widget
            Titre("Ajouter le widget")
            Aide(
                "Appui long sur l'écran d'accueil, Widgets, puis All your tank. Touchez une cuve du widget " +
                    "pour ouvrir l'appli sur cette cuve : l'appli relit aussitôt les températures et met le widget à jour.",
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}

// ---------------------------------------------------------------- petits morceaux

@Composable
private fun Titre(texte: String) {
    Text(
        texte,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        color = couleurs().encre,
        modifier = Modifier.padding(top = 20.dp, bottom = 4.dp).semantics { heading() },
    )
}

@Composable
private fun SousTitre(texte: String) {
    Text(texte, style = MaterialTheme.typography.bodyMedium, color = couleurs().encre, modifier = Modifier.padding(top = 12.dp, bottom = 6.dp))
}

@Composable
private fun Aide(texte: String) {
    Text(texte, style = MaterialTheme.typography.bodySmall, color = couleurs().attenue, modifier = Modifier.padding(bottom = 6.dp))
}

/** Un champ de saisie aux couleurs du thème. */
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
    val c = couleurs()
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
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = c.encre,
            unfocusedBorderColor = c.attenue,
            focusedLabelColor = c.encre,
            unfocusedLabelColor = c.attenue,
            cursorColor = c.encre,
        ),
        modifier = modifier.padding(bottom = 8.dp),
    )
}

/** Une ligne de l'éditeur : nom, cible, tolérance, et la corbeille. */
@Composable
private fun LignePrereglageEditeur(ligne: LignePrereglage, onChange: (LignePrereglage) -> Unit, onSupprimer: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Champ(ligne.nom, "Nom", modifier = Modifier.weight(2f)) { onChange(ligne.copy(nom = it)) }
        Champ(ligne.cible, "°C", nombre = true, modifier = Modifier.weight(1f)) { onChange(ligne.copy(cible = it)) }
        Champ(ligne.tolerance, "±", nombre = true, modifier = Modifier.weight(1f)) { onChange(ligne.copy(tolerance = it)) }
        IconButton(onClick = onSupprimer, modifier = Modifier.size(48.dp)) {
            Icon(Icons.Filled.Delete, contentDescription = "Supprimer ${ligne.nom}", tint = couleurs().attenue)
        }
    }
}

/** Un choix parmi quelques options, en puces (le texte reste entier, même long). Aussi utilisé par l'écran du widget. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun <T> Choix(options: List<Pair<T, String>>, choisi: T, onChoix: (T) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { (valeur, texte) ->
            FilterChip(
                selected = valeur == choisi,
                onClick = { onChoix(valeur) },
                label = { Text(texte) },
                colors = couleursPuce(),
                modifier = Modifier.height(48.dp),
            )
        }
    }
}

/** Une couleur d'accent : une pastille et son nom. */
@Composable
private fun PuceCouleur(o: OptionCouleur, choisie: Boolean, onClick: () -> Unit) {
    val c = couleurs()
    FilterChip(
        selected = choisie,
        onClick = onClick,
        label = { Text(o.nom) },
        leadingIcon = {
            Box(
                Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(Color(if (c.nuit) o.sombre else o.clair))
                    .border(1.dp, c.attenue, CircleShape),
            )
        },
        colors = couleursPuce(),
        modifier = Modifier.height(48.dp),
    )
}

@Composable
private fun couleursPuce() = FilterChipDefaults.filterChipColors(
    containerColor = couleurs().fond,
    labelColor = couleurs().encre,
    selectedContainerColor = couleurs().piste,
    selectedLabelColor = couleurs().encre,
)

// ---------------------------------------------------------------- aperçu

@Preview(name = "Réglages", heightDp = 1600)
@Composable
private fun ApercuReglages() = ThemeCuves(nuit = false) {
    ReglagesEcran(
        etat = EtatReglages(
            utilisateur = "brasseur",
            cle = "aio_xxxx",
            noms = listOf("IPA", "Blonde", "Pils"),
            echelleMin = "-5",
            echelleMax = "35",
            prereglages = listOf(LignePrereglage("Ale", "19", "1"), LignePrereglage("Lager", "11", "1")),
            couleurs = listOf(
                OptionCouleur(Apparence.NEUTRE, "Neutre", 0xFF000000.toInt(), 0xFFFFFFFF.toInt()),
                OptionCouleur("ambre", "Ambre", 0xFFB87800.toInt(), 0xFFE8A33B.toInt()),
            ),
        ),
        onRetour = {}, onModifier = {}, onEnregistrer = {}, onTheme = {}, onCouleur = {}, onFondWidgets = {},
    )
}
