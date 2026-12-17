package fr.allyourtank.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import fr.allyourtank.app.Axe
import fr.allyourtank.app.Bande
import fr.allyourtank.app.Courbe
import fr.allyourtank.app.EtatCuve
import fr.allyourtank.app.Format
import fr.allyourtank.app.Mots
import fr.allyourtank.app.R
import fr.allyourtank.app.Historique
import fr.allyourtank.app.Periode
import fr.allyourtank.app.Prereglage
import fr.allyourtank.app.ReglageConsigne
import fr.allyourtank.app.TextesCuves
import java.time.Duration
import java.time.Instant
import java.time.ZonedDateTime

/*
 * La courbe d'une cuve : températures, bande de tolérance (en escalier si la
 * consigne a changé), ligne de cible en pointillés, graduations à gauche et
 * heures (ou jours) dessous.
 *  - accueil : 24 h, 56 dp de haut, 3 graduations ;
 *  - détail : 6 h à 30 jours, 190 dp, 4 graduations, et un repère à chaque
 *    changement de consigne (« 7 h · Repos diacétyle »).
 *
 * Sa hauteur ne change jamais (chargement, erreur ou courbe), pour que
 * toutes les cartes aient la même hauteur.
 */

private val HAUT = 6.dp          // marge au-dessus (étiquette du haut)
private val HAUT_REPERES = 20.dp // marge au-dessus quand on écrit les changements de consigne
private val AXE = 18.dp          // heures sous la courbe
private val COLONNE = 18.dp      // nombres à gauche

@Composable
fun CourbeCuve(
    nom: String,
    courbe: Courbe,
    etat: EtatCuve,
    fondCarte: Color,
    modifier: Modifier = Modifier,
    periode: Periode = Periode.H24,
    hauteurTrace: Dp = 56.dp,
    nbGraduations: Int = 3,
    /** Préréglages pour nommer les changements de consigne ; null = pas de repères de changement. */
    changements: List<Prereglage>? = null,
) {
    val haut = if (changements != null) HAUT_REPERES else HAUT
    val zone = Modifier.fillMaxWidth().height(haut + hauteurTrace + AXE)
    when (courbe) {
        is Courbe.Chargement -> Box(modifier.then(zone))   // place gardée, vide
        is Courbe.Indisponible -> Message(Mots.t(R.string.historique_indisponible), modifier.then(zone))
        is Courbe.Prete -> {
            if (courbe.historique.temperatures.isEmpty()) {
                Message(Mots.t(R.string.courbe_pas_de_mesure, periode.libelle), modifier.then(zone))
            } else {
                Trace(
                    nom, courbe.historique, etat, fondCarte, modifier.then(zone),
                    periode, haut, hauteurTrace, nbGraduations, changements,
                )
            }
        }
    }
}

@Composable
private fun Message(texte: String, modifier: Modifier) {
    Box(modifier, contentAlignment = Alignment.Center) {
        Text(texte, style = MaterialTheme.typography.bodyMedium, color = couleurs().attenue)
    }
}

@Composable
private fun Trace(
    nom: String,
    h: Historique,
    etat: EtatCuve,
    fondCarte: Color,
    modifier: Modifier,
    periode: Periode,
    haut: Dp,
    hauteurTrace: Dp,
    nbGraduations: Int,
    changements: List<Prereglage>?,
) {
    val c = couleurs()
    val mesureur = rememberTextMeasurer()
    val styleAxe = MaterialTheme.typography.labelSmall.copy(color = c.attenue)
    val styleRepere = MaterialTheme.typography.labelSmall.copy(color = c.encre)

    // Période affichée : du début de l'axe (heure ou jour rond) à maintenant
    val maintenant = ZonedDateTime.now()
    val axe = TextesCuves.axeTemps(periode, maintenant)
    val debut = axe.debut.toInstant()
    val fin = maintenant.toInstant()
    val points = h.temperatures.filter { !it.instant.isBefore(debut) }
    val paliers = Bande.paliers(h.cibles, h.tolerances, debut, fin, etat.cible, etat.fourchette)
    // Pas de bande ni de ligne de cible quand la cuve n'était pas surveillée
    val bandes = paliers.filter { !ReglageConsigne.sansSurveillance(it.tolerance) }
    // Au-delà de cet écart entre deux mesures, la courbe s'interrompt (boîtier coupé)
    val trou = maxOf(Duration.ofMinutes(30), Duration.ofMinutes(3L * periode.resolution))

    // Échelle verticale propre à la cuve, bande de tolérance comprise
    val valeurs = points.map { it.valeur } +
        bandes.flatMap { listOf(it.cible - it.tolerance, it.cible + it.tolerance) }
    val (bas, hautY) = Axe.bornes(valeurs) ?: Pair(0.0, 1.0)
    val graduations = Axe.graduations(bas, hautY, nbGraduations)

    val couleurCourbe = when {
        etat.chaud -> c.alerte
        etat.froid -> c.froid
        else -> c.encre
    }
    val description = if (points.isEmpty()) Mots.t(R.string.courbe_description_vide, periode.libelle, nom) else
        Mots.t(
            R.string.courbe_description, periode.libelle, nom,
            Format.temp(points.minOf { it.valeur }), Format.temp(points.maxOf { it.valeur }),
        )

    Canvas(modifier.semantics { contentDescription = description }) {
        val gauche = COLONNE.toPx() + 4.dp.toPx()
        val droite = size.width - 6.dp.toPx()     // place pour le point final
        val dessus = haut.toPx()
        val dessous = dessus + hauteurTrace.toPx()
        val duree = Duration.between(debut, fin).toMillis().coerceAtLeast(1).toFloat()

        fun x(t: Instant) = gauche + (droite - gauche) * Duration.between(debut, t).toMillis() / duree
        fun y(v: Double) = (dessous - (dessous - dessus) * ((v - bas) / (hautY - bas))).toFloat()

        val pointilles = PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 3.dp.toPx()))

        // Graduations horizontales et nombres à gauche
        graduations.forEach { v ->
            drawLine(c.grille, Offset(gauche, y(v)), Offset(droite, y(v)), strokeWidth = 1.dp.toPx())
            val t = mesureur.measure(Format.court(v), styleAxe)
            drawText(t, topLeft = Offset(COLONNE.toPx() - t.size.width, y(v) - t.size.height / 2f))
        }

        // Repères verticaux et heures (ou jours) dessous
        axe.reperes.forEachIndexed { i, r ->
            val xr = x(r.quand.toInstant())
            drawLine(c.grille, Offset(xr, dessus), Offset(xr, dessous), 1.dp.toPx(), pathEffect = pointilles)
            etiquetteHeure(mesureur, r.texte, styleAxe, xr, dessous, gauche, size.width, i == axe.reperes.lastIndex)
        }

        // Bande de tolérance et ligne de cible
        bandes.forEach { p ->
            val x1 = x(p.debut)
            val x2 = x(p.fin)
            drawRect(
                c.accent.copy(alpha = 0.12f),
                topLeft = Offset(x1, y(p.cible + p.tolerance)),
                size = Size(x2 - x1, y(p.cible - p.tolerance) - y(p.cible + p.tolerance)),
            )
            drawLine(c.accent, Offset(x1, y(p.cible)), Offset(x2, y(p.cible)), 1.2.dp.toPx(), pathEffect = pointilles)
        }

        // Détail : un repère à chaque changement de consigne, avec son étiquette
        if (changements != null) {
            var finEtiquette = Float.NEGATIVE_INFINITY
            paliers.filter { it.debut.isAfter(debut) }.forEach { p ->
                val xc = x(p.debut)
                // Passage en « non surveillée » : repère gris plutôt que couleur d'accent
                val couleurRepere = if (ReglageConsigne.sansSurveillance(p.tolerance)) c.attenue else c.accent
                drawLine(couleurRepere, Offset(xc, dessus - 4.dp.toPx()), Offset(xc, dessous), 1.dp.toPx(), pathEffect = pointilles)
                val t = mesureur.measure(TextesCuves.etiquetteChangement(p, periode, changements), styleRepere)
                val w = t.size.width.toFloat()
                // À droite du repère, ou à sa gauche s'il est trop près du bord
                val xt = if (xc + 3.dp.toPx() + w <= size.width) xc + 3.dp.toPx() else xc - 3.dp.toPx() - w
                if (xt > finEtiquette) {   // pas d'étiquettes qui se chevauchent
                    drawText(t, topLeft = Offset(xt, dessus - 4.dp.toPx() - t.size.height))
                    finEtiquette = xt + w + 6.dp.toPx()
                }
            }
        }

        // La courbe, interrompue là où il manque des mesures
        val chemin = Path()
        points.forEachIndexed { i, p ->
            val coupe = i == 0 || Duration.between(points[i - 1].instant, p.instant) > trou
            if (coupe) chemin.moveTo(x(p.instant), y(p.valeur)) else chemin.lineTo(x(p.instant), y(p.valeur))
        }
        drawPath(chemin, couleurCourbe, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))

        // Le point de la dernière mesure, avec un liseré couleur de la carte
        points.lastOrNull()?.let { p ->
            val centre = Offset(x(p.instant), y(p.valeur))
            drawCircle(fondCarte, radius = 6.dp.toPx(), center = centre)
            drawCircle(couleurCourbe, radius = 4.dp.toPx(), center = centre)
        }
    }
}

/** Une heure sous la courbe, centrée sur son repère sans déborder de la carte. */
private fun DrawScope.etiquetteHeure(
    mesureur: TextMeasurer,
    texte: String,
    style: TextStyle,
    x: Float,
    dessous: Float,
    gauche: Float,
    largeur: Float,
    derniere: Boolean,
) {
    val t = mesureur.measure(texte, style)
    val w = t.size.width.toFloat()
    val xTexte = if (derniere) largeur - w else (x - w / 2f).coerceIn(gauche - w / 2f, largeur - w)
    drawText(t, topLeft = Offset(xTexte, dessous + 3.dp.toPx()))
}
