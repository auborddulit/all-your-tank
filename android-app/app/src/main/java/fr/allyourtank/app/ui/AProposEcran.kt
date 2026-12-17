package fr.allyourtank.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fr.allyourtank.app.Journal
import fr.allyourtank.app.R
import io.github.auborddulit.kit.Carte
import io.github.auborddulit.kit.EnTeteSecondaire
import io.github.auborddulit.kit.Kit
import io.github.auborddulit.kit.LigneReglage
import io.github.auborddulit.kit.Outfit
import io.github.auborddulit.kit.Separateur
import io.github.auborddulit.kit.TitreSection
import io.github.auborddulit.kit.base.R as KitR

/*
 * L'écran « À propos », sur le modèle commun du kit : icône, nom et
 * signature ; version et « Quoi de neuf » ; ce que l'appli envoie sur
 * Internet ; licence, code source, auteur ; bibliothèques ; crédits.
 */

private const val DEPOT = "https://github.com/auborddulit/all-your-tank"

/** Une bibliothèque utilisée par l'appli, avec sa licence. */
private class Bibliotheque(val nom: String, val licence: String)

private val BIBLIOTHEQUES = listOf(
    Bibliotheque("Jetpack Compose", "Apache 2.0"),
    Bibliotheque("Material 3", "Apache 2.0"),
    Bibliotheque("Material Icons", "Apache 2.0"),
    Bibliotheque("Jetpack Glance", "Apache 2.0"),
    Bibliotheque("WorkManager", "Apache 2.0"),
    Bibliotheque("DataStore", "Apache 2.0"),
    Bibliotheque("AndroidX Activity, Lifecycle", "Apache 2.0"),
    Bibliotheque("Kotlin, kotlinx.coroutines", "Apache 2.0"),
    Bibliotheque("kit-graphisme-app", "MIT"),
)

@Composable
fun AProposEcran(onRetour: () -> Unit, onQuoiDeNeuf: () -> Unit) {
    val c = Kit.couleurs
    val liens = LocalUriHandler.current
    var bibliotheques by rememberSaveable { mutableStateOf(false) }
    Column(
        Modifier
            .fillMaxSize()
            .background(c.fond)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        EnTeteSecondaire(stringResource(KitR.string.kit_a_propos), onRetour)
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
        ) {
            // Icône, nom et signature
            Column(
                Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(painterResource(R.drawable.ic_oeil), contentDescription = null, tint = c.texte, modifier = Modifier.size(72.dp))
                Text(
                    buildAnnotatedString {
                        withStyle(SpanStyle(fontFamily = Outfit, fontWeight = FontWeight.Light, color = c.texteSecondaire)) {
                            append(stringResource(R.string.nom_debut))
                        }
                        withStyle(SpanStyle(fontFamily = Outfit, fontWeight = FontWeight.Bold, color = c.accent)) {
                            append(stringResource(R.string.nom_fin))
                        }
                    },
                    fontSize = 28.sp,
                    modifier = Modifier.padding(top = 6.dp),
                )
                Text(
                    stringResource(R.string.signature),
                    style = MaterialTheme.typography.bodyMedium,
                    fontStyle = FontStyle.Italic,
                    color = c.texteSecondaire,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }

            // Version et Quoi de neuf
            Carte(interieur = PaddingValues(0.dp), espacement = 0.dp) {
                LigneReglage(stringResource(KitR.string.kit_version), valeur = versionAppli(LocalContext.current))
                Separateur()
                LigneReglage(stringResource(KitR.string.kit_quoi_de_neuf), onClick = onQuoiDeNeuf)
            }

            // Ce que l'appli envoie sur Internet
            TitreSection(stringResource(KitR.string.kit_envoi_internet))
            Carte(interieur = PaddingValues(0.dp), espacement = 0.dp) {
                LigneReglage(stringResource(R.string.adafruit), sousTitre = stringResource(R.string.envoi_adafruit))
            }

            // Licence, code source, auteur, bibliothèques
            Carte(Modifier.padding(top = 16.dp), interieur = PaddingValues(0.dp), espacement = 0.dp) {
                LigneReglage(stringResource(KitR.string.kit_licence), valeur = "MIT", onClick = { liens.openUri("$DEPOT/blob/main/LICENSE") })
                Separateur()
                LigneReglage(
                    stringResource(KitR.string.kit_code_source),
                    valeur = stringResource(R.string.code_source_valeur),
                    onClick = { liens.openUri(DEPOT) },
                )
                Separateur()
                LigneReglage(stringResource(KitR.string.kit_auteur), valeur = stringResource(R.string.auteur_valeur))
                Separateur()
                // Bibliothèques : à repli, ouvrable
                LigneReglage(
                    stringResource(KitR.string.kit_bibliotheques),
                    valeur = BIBLIOTHEQUES.size.toString(),
                    onClick = { bibliotheques = !bibliotheques },
                    chevron = false,
                )
                AnimatedVisibility(bibliotheques) {
                    Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        BIBLIOTHEQUES.forEach { b ->
                            Row {
                                Text(b.nom, style = MaterialTheme.typography.bodyMedium, color = c.texte, modifier = Modifier.weight(1f))
                                Text(b.licence, style = MaterialTheme.typography.bodyMedium, color = c.texteSecondaire)
                            }
                        }
                    }
                }
            }

            // Crédits
            Text(
                stringResource(R.string.non_officielle) + "\n" + stringResource(R.string.credit_police),
                style = MaterialTheme.typography.labelSmall,
                color = c.texteSecondaire,
                textAlign = TextAlign.Center,
                lineHeight = 18.sp,
                modifier = Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 24.dp),
            )
        }
    }
}

/** « Quoi de neuf » : le journal des changements, dans la langue de l'appli. */
@Composable
fun QuoiDeNeufEcran(onRetour: () -> Unit) {
    val c = Kit.couleurs
    val ctx = LocalContext.current
    val francais = stringResource(R.string.code_langue) == "fr"
    val versions = remember(francais) {
        val texte = runCatching { ctx.assets.open("CHANGELOG.md").bufferedReader().use { it.readText() } }.getOrDefault("")
        Journal.lire(texte, francais)
    }
    Column(
        Modifier
            .fillMaxSize()
            .background(c.fond)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        EnTeteSecondaire(stringResource(KitR.string.kit_quoi_de_neuf), onRetour)
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
        ) {
            if (versions.isEmpty()) {
                Text(stringResource(R.string.aucun_changement), color = c.texteSecondaire, modifier = Modifier.padding(16.dp))
            }
            versions.forEach { v ->
                TitreSection(v.titre)
                Carte(espacement = 8.dp) {
                    v.lignes.forEach { l ->
                        Row {
                            Text("•  ", style = MaterialTheme.typography.bodyMedium, color = c.accent)
                            Text(l, style = MaterialTheme.typography.bodyMedium, color = c.texte)
                        }
                    }
                }
            }
            androidx.compose.foundation.layout.Spacer(Modifier.padding(bottom = 24.dp))
        }
    }
}
