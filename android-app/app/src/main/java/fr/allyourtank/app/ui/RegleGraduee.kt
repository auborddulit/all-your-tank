package fr.allyourtank.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import fr.allyourtank.app.Format
import fr.allyourtank.app.Mots
import fr.allyourtank.app.R
import fr.allyourtank.app.ReglageConsigne
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToLong

/**
 * La règle graduée de la feuille « Consigne » : on la fait glisser de
 * gauche à droite sous un repère central fixe, et la valeur s'aimante au
 * 0,5 °C (un petit retour haptique à chaque cran).
 * Graduations tous les 0,5 °C, nombres tous les 1 °C, zone de tolérance
 * surlignée. Les boutons − / + à côté font la même chose pour qui ne peut
 * pas glisser.
 */

/** Écart entre deux graduations de 0,5 °C. */
private val CRAN = 28.dp
private val HAUTEUR = 64.dp

@Composable
fun RegleGraduee(
    valeur: Double,
    tolerance: Double,
    mini: Double,
    maxi: Double,
    onValeur: (Double) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = couleurs()
    val mesureur = rememberTextMeasurer()
    val style = MaterialTheme.typography.labelSmall.copy(color = c.attenue)
    val haptique = LocalHapticFeedback.current

    // Pendant un glissement : la position exacte (la valeur affichée, elle, est aimantée)
    var glisse by remember { mutableFloatStateOf(Float.NaN) }
    val valeurActuelle by rememberUpdatedState(valeur)
    val position = if (glisse.isNaN()) valeur else glisse.toDouble()

    Canvas(
        modifier
            .fillMaxWidth()
            .height(HAUTEUR)
            .semantics {
                contentDescription = Mots.t(R.string.regle_description)
                stateDescription = Mots.t(R.string.valeur_degres, Format.court(valeur))
            }
            .pointerInput(mini, maxi) {
                val pxParDegre = CRAN.toPx() / ReglageConsigne.PAS.toFloat()
                detectHorizontalDragGestures(
                    onDragStart = { glisse = valeurActuelle.toFloat() },
                    onDragEnd = { glisse = Float.NaN },
                    onDragCancel = { glisse = Float.NaN },
                ) { change, dx ->
                    change.consume()
                    // Glisser vers la gauche fait monter la valeur (la règle passe sous le repère)
                    glisse = (glisse - dx / pxParDegre).coerceIn(mini.toFloat(), maxi.toFloat())
                    val aimantee = ReglageConsigne.aimanter(glisse.toDouble(), mini, maxi)
                    if (aimantee != valeurActuelle) {
                        haptique.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onValeur(aimantee)
                    }
                }
            },
    ) {
        val pxParDegre = CRAN.toPx() / ReglageConsigne.PAS.toFloat()
        val milieu = size.width / 2f
        fun x(v: Double) = (milieu + (v - position) * pxParDegre).toFloat()
        val ligne = size.height * 0.55f

        // Zone de tolérance autour de la valeur choisie
        val x1 = x(valeur - tolerance).coerceAtLeast(0f)
        val x2 = x(valeur + tolerance).coerceAtMost(size.width)
        if (x2 > x1) {
            drawRect(c.accent.copy(alpha = 0.12f), Offset(x1, 0f), Size(x2 - x1, ligne))
        }

        // Graduations visibles, tous les 0,5 °C, bornées à l'échelle
        val demiLargeur = milieu / pxParDegre + 1
        val premier = maxOf(mini, floor((position - demiLargeur) / ReglageConsigne.PAS) * ReglageConsigne.PAS)
        val dernier = minOf(maxi, ceil((position + demiLargeur) / ReglageConsigne.PAS) * ReglageConsigne.PAS)
        var v = ceil(premier / ReglageConsigne.PAS) * ReglageConsigne.PAS
        while (v <= dernier + 1e-9) {
            val xv = x(v)
            val entier = kotlin.math.abs(v - v.roundToLong()) < 1e-6
            val longueur = if (entier) 18.dp.toPx() else 10.dp.toPx()
            drawLine(c.graduation, Offset(xv, ligne - longueur), Offset(xv, ligne), if (entier) 1.5.dp.toPx() else 1.dp.toPx())
            if (entier) {
                val t = mesureur.measure(v.roundToLong().toString(), style)
                drawText(t, topLeft = Offset(xv - t.size.width / 2f, ligne + 6.dp.toPx()))
            }
            v += ReglageConsigne.PAS
        }

        // Le repère central fixe
        drawLine(
            c.accent,
            Offset(milieu, 0f),
            Offset(milieu, ligne + 2.dp.toPx()),
            strokeWidth = 3.dp.toPx(),
            cap = StrokeCap.Round,
        )
    }
}
