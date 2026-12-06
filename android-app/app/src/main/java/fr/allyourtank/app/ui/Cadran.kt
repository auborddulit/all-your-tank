package fr.allyourtank.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import fr.allyourtank.app.DessinCadran
import fr.allyourtank.app.EtatCuve

/**
 * Le cadran d'une cuve, dans un écran Compose. Le dessin lui-même est dans
 * DessinCadran (partagé avec le widget) ; ici, on lui donne les couleurs du
 * thème et la place.
 *
 * fondDerriere : la couleur sous le cadran (fond de la carte), pour le liseré
 * de l'aiguille. description : ce que lit le lecteur d'écran.
 */
/** Les couleurs du thème, sous la forme attendue par DessinCadran (aussi pour le widget). */
fun couleursCadran(c: Couleurs, fondDerriere: Color) = DessinCadran.Couleurs(
    fond = fondDerriere.toArgb(),
    piste = c.piste.toArgb(),
    graduation = c.graduation.toArgb(),
    attenue = c.attenue.toArgb(),
    encre = c.encre.toArgb(),
    accent = c.accent.toArgb(),
    alerte = c.alerte.toArgb(),
    froid = c.froid.toArgb(),
)

@Composable
fun Cadran(
    etat: EtatCuve,
    mini: Double,
    maxi: Double,
    taille: DessinCadran.Taille,
    largeur: Dp,
    fondDerriere: Color,
    description: String,
    modifier: Modifier = Modifier,
) {
    val couleursCadran = couleursCadran(couleurs(), fondDerriere)
    Canvas(
        modifier
            .size(largeur, largeur * DessinCadran.RATIO)
            .semantics { contentDescription = description },
    ) {
        drawIntoCanvas {
            DessinCadran.dessiner(it.nativeCanvas, size.width, etat, mini, maxi, couleursCadran, taille)
        }
    }
}
