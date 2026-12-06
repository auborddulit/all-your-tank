package fr.allyourtank.app.widget

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fr.allyourtank.app.Apparence
import fr.allyourtank.app.DessinCadran
import fr.allyourtank.app.NB_CUVES
import fr.allyourtank.app.TaillesWidget
import fr.allyourtank.app.TextesCuves
import fr.allyourtank.app.Ton
import fr.allyourtank.app.ui.Choix
import fr.allyourtank.app.ui.Couleurs
import fr.allyourtank.app.ui.couleurs
import fr.allyourtank.app.ui.couleursCadran
import kotlin.math.roundToInt

/**
 * L'écran qui s'ouvre quand on pose le widget (et ensuite par appui long sur
 * le widget, puis le crayon) : on choisit le fond et la couleur, avec un
 * aperçu, puis « Ajouter ».
 *
 * L'aperçu imite le widget moyen en Compose, sur un faux fond d'écran pour
 * voir la transparence. Les cadrans sont les mêmes images que le widget.
 */
@Composable
fun ReglageWidgetEcran(
    fondDeDepart: Apparence.Fond,
    couleurDeDepart: String?,
    dejaRegle: Boolean,
    onValider: (Apparence.Fond, String?) -> Unit,
) {
    val ctx = LocalContext.current
    val c = couleurs()
    var fond by rememberSaveable { mutableStateOf(fondDeDepart) }
    var couleur by rememberSaveable { mutableStateOf(couleurDeDepart) }
    val donnees = remember(fond, couleur) { DonneesWidget.lire(ctx, fond, couleur) }

    Column(
        Modifier
            .fillMaxSize()
            .background(c.fond)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
    ) {
        Text(
            if (dejaRegle) "Widget" else "Nouveau widget",
            style = MaterialTheme.typography.headlineLarge,
            color = c.encre,
            modifier = Modifier.semantics { heading() },
        )

        ApercuWidget(donnees, c.nuit, Modifier.padding(top = 16.dp))

        Titre("Fond")
        Choix(
            listOf(
                Apparence.Fond.OPAQUE to "Opaque",
                Apparence.Fond.SEMI to "Semi-transparent",
                Apparence.Fond.TRANSPARENT to "Transparent",
            ),
            fond,
        ) { fond = it }

        if (Apparence.couleurTelephoneDispo && Apparence.couleur(ctx) != Apparence.TELEPHONE) {
            Titre("Couleur")
            Choix(listOf(null to "Comme l'appli", Apparence.TELEPHONE to "Couleur du téléphone"), couleur) {
                couleur = it
            }
        }

        Text(
            "Le thème clair ou sombre suit celui de l'appli (Réglages). Sans fond, les textes sont blancs.",
            style = MaterialTheme.typography.bodySmall,
            color = c.attenue,
            modifier = Modifier.padding(top = 12.dp),
        )

        Button(
            onClick = { onValider(fond, couleur) },
            colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = c.surAccent),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 24.dp)
                .height(52.dp),
        ) {
            Text(if (dejaRegle) "Enregistrer" else "Ajouter", fontSize = 16.sp)
        }
    }
}

@Composable
private fun Titre(texte: String) {
    Text(
        texte,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        color = couleurs().encre,
        modifier = Modifier
            .padding(top = 20.dp, bottom = 4.dp)
            .semantics { heading() },
    )
}

// ---------------------------------------------------------------- aperçu

/** Faux fond d'écran : un dégradé gris-bleu et brun, pour voir la transparence. */
private val FOND_ECRAN = Brush.linearGradient(listOf(Color(0xFF5B6B7A), Color(0xFF2E3A46), Color(0xFF8A7560)))

/**
 * L'imitation du widget moyen (4 × 2) : mêmes textes, mêmes tailles, mêmes
 * images de cadran. « nuit » : la version sombre (sinon claire).
 */
@Composable
fun ApercuWidget(d: DonneesWidget, nuit: Boolean, modifier: Modifier = Modifier) {
    val s = d.style
    val c = if (nuit) s.nuit else s.jour
    val fondWidget = when (s.fond) {
        Apparence.Fond.OPAQUE -> c.fond
        Apparence.Fond.SEMI -> c.fond.copy(alpha = 0x8C / 255f)   // comme res/values/colors.xml
        Apparence.Fond.TRANSPARENT -> Color.Transparent
    }
    Box(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(FOND_ECRAN)
            .padding(horizontal = 14.dp, vertical = 18.dp)
            .semantics { contentDescription = "Aperçu du widget" },
    ) {
        BoxWithConstraints(
            Modifier
                .fillMaxWidth()
                .height(150.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(fondWidget),
        ) {
            val largeur = maxWidth.value
            val hauteur = maxHeight.value
            val cadran = TaillesWidget.cadran(TaillesWidget.Mode.MOYEN, largeur, hauteur)
            Row(
                Modifier
                    .fillMaxSize()
                    .padding(horizontal = TaillesWidget.MARGE_H.dp, vertical = TaillesWidget.MARGE_V.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                for (i in 0 until NB_CUVES) {
                    CuveApercu(d, c, i, cadran, Modifier.weight(1f))
                }
            }
        }
    }
}

/** Une colonne du widget moyen : nom, cadran, consigne ou alerte. */
@Composable
private fun CuveApercu(d: DonneesWidget, c: Couleurs, i: Int, cadran: Float?, modifier: Modifier) {
    val e = d.etats[i]
    val ligne = TextesCuves.widgetLigne(e)
    val alerte = ligne.ton == Ton.ALERTE || ligne.ton == Ton.FROID
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        TexteApercu(d.noms[i], c.encre, 13, gras = true)
        if (cadran != null) {
            val px = with(LocalDensity.current) { cadran.dp.toPx() }.roundToInt()
            val transparent = d.style.transparent
            val image = remember(d, c, px) {
                ImagesCadran.image(
                    px, e, d.mini, d.maxi, couleursCadran(c, Color.Transparent),
                    DessinCadran.Taille.MOYEN, ombre = transparent,
                ).asImageBitmap()
            }
            Image(
                image,
                contentDescription = TextesCuves.descriptionCadran(d.noms[i], e),
                modifier = Modifier.size(cadran.dp, (cadran * DessinCadran.RATIO).dp),
            )
        }
        TexteApercu(ligne.texte, c.ton(if (alerte) ligne.ton else Ton.ATTENUE), 13, gras = alerte)
    }
}

@Composable
private fun TexteApercu(texte: String, couleur: Color, sp: Int, gras: Boolean) {
    Text(
        texte,
        color = couleur,
        fontSize = sp.sp,
        fontWeight = if (gras) FontWeight.Medium else FontWeight.Normal,
        textAlign = TextAlign.Center,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}
