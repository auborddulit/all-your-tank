package fr.allyourtank.app.widget

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import fr.allyourtank.app.DessinCadran
import fr.allyourtank.app.EtatCuve
import fr.allyourtank.app.MainActivity
import fr.allyourtank.app.NB_CUVES
import fr.allyourtank.app.TaillesWidget
import fr.allyourtank.app.TextesCuves
import fr.allyourtank.app.Ton
import fr.allyourtank.app.ui.Couleurs
import fr.allyourtank.app.ui.couleursCadran
import kotlin.math.roundToInt

/**
 * Le widget de l'écran d'accueil, écrit avec Jetpack Glance : les 3 cuves
 * côte à côte, dans l'ordre 1, 2, 3, chacune avec son cadran.
 *
 * Quatre dispositions selon la place (voir TaillesWidget) :
 *  - petit (2 × 2) : petit cadran, dessous la température et le nom ;
 *  - compact (4 × 1) : petit cadran, à côté le nom et la température ;
 *  - large et peu haut : grand cadran avec la valeur, le nom dessous ;
 *  - moyen (4 × 2 et plus) : le nom, le cadran avec la valeur, puis
 *    « 19 ±1 » ou « ▲ CHAUD +1,4 ».
 * Une cuve en alerte se repère à son aiguille et à ses textes rouges (avec
 * ▲ ou ▼). Le nom et la zone de tolérance de chaque cuve prennent la couleur
 * choisie pour elle. Toucher une cuve ouvre son détail dans l'appli.
 *
 * Les données sont relues à chaque mise à jour (WidgetCuves.actualiser).
 */
class CuvesWidget : GlanceAppWidget() {

    companion object {
        /** Augmenté à chaque mise à jour : oblige le widget à se redessiner. */
        val VERSION = longPreferencesKey("version")
    }

    override val sizeMode = SizeMode.Responsive(
        TaillesWidget.TYPES.map { DpSize(it.largeur.dp, it.hauteur.dp) }.toSet(),
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val numero = GlanceAppWidgetManager(context).getAppWidgetId(id)
        provideContent {
            val version = currentState(VERSION) ?: 0L
            val donnees = remember(version) { DonneesWidget.lire(context, numero) }
            Contenu(donnees)
        }
    }
}

// ---------------------------------------------------------------- dispositions

@Composable
private fun Contenu(d: DonneesWidget) {
    val taille = LocalSize.current
    val largeur = taille.width.value
    val hauteur = taille.height.value
    val mode = TaillesWidget.mode(largeur, hauteur)
    val cadran = TaillesWidget.cadran(mode, largeur, hauteur)

    var racine = GlanceModifier.fillMaxSize().appWidgetBackground()
    d.style.image?.let { racine = racine.background(ImageProvider(it)) }

    Row(
        racine.padding(horizontal = TaillesWidget.MARGE_H.dp, vertical = TaillesWidget.MARGE_V.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for (i in 0 until NB_CUVES) {
            Box(
                GlanceModifier
                    .defaultWeight()
                    .fillMaxHeight()
                    .clickable(ouvrirCuve(LocalContext.current, i)),
                contentAlignment = Alignment.Center,
            ) {
                when (mode) {
                    TaillesWidget.Mode.PETIT -> CuvePetite(d, i, cadran)
                    TaillesWidget.Mode.COMPACT -> CuveCompacte(d, i, cadran)
                    TaillesWidget.Mode.LARGE -> CuveLarge(d, i, cadran)
                    TaillesWidget.Mode.MOYEN -> CuveMoyenne(d, i, cadran)
                }
            }
        }
    }
}

/** Petit (2 × 2) : cadran, puis température (14 sp) et nom (11 sp). */
@Composable
private fun CuvePetite(d: DonneesWidget, i: Int, cadran: Float?) {
    val e = d.etats[i]
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        if (cadran != null) CadranWidget(d, i, cadran, DessinCadran.Taille.PETIT)
        Texte(TextesCuves.widgetTemp(e), d, TextesCuves.widgetTon(e), 14, gras = true)
        TexteCuve(d.noms[i], d, i, 11)
    }
}

/** Compact (4 × 1) : cadran à gauche, nom (12 sp) et température (17 sp) à côté. */
@Composable
private fun CuveCompacte(d: DonneesWidget, i: Int, cadran: Float?) {
    val e = d.etats[i]
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (cadran != null) {
            CadranWidget(d, i, cadran, DessinCadran.Taille.PETIT)
            Spacer(GlanceModifier.width(4.dp))
        }
        Column {
            TexteCuve(d.noms[i], d, i, 12, centre = false)
            Texte(TextesCuves.widgetTemp(e), d, TextesCuves.widgetTon(e), 17, gras = true, centre = false)
        }
    }
}

/** Large et peu haut : le plus grand cadran possible, avec la valeur au centre, puis le nom (11 sp). */
@Composable
private fun CuveLarge(d: DonneesWidget, i: Int, cadran: Float?) {
    val e = d.etats[i]
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        if (cadran != null) {
            CadranWidget(d, i, cadran, DessinCadran.Taille.MOYEN)
        } else {
            Texte(TextesCuves.widgetTemp(e), d, TextesCuves.widgetTon(e), 17, gras = true)
        }
        TexteCuve(d.noms[i], d, i, 11)
    }
}

/** Moyen (4 × 2 et plus) : nom (13 sp), cadran avec la valeur, consigne ou alerte (13 sp). */
@Composable
private fun CuveMoyenne(d: DonneesWidget, i: Int, cadran: Float?) {
    val e = d.etats[i]
    val ligne = TextesCuves.widgetLigne(e)
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        TexteCuve(d.noms[i], d, i, 13, gras = true)
        if (cadran != null) {
            CadranWidget(d, i, cadran, DessinCadran.Taille.MOYEN)
        } else {
            Texte(TextesCuves.widgetTemp(e), d, TextesCuves.widgetTon(e), 17, gras = true)
        }
        // « 19 ±1 » en gris ; les alertes en gras, en rouge
        val alerte = ligne.ton == Ton.ALERTE || ligne.ton == Ton.FROID
        Texte(ligne.texte, d, if (alerte) ligne.ton else Ton.ATTENUE, 13, gras = alerte)
    }
}

// ---------------------------------------------------------------- morceaux

/** Un texte d'une ligne, dans la couleur de son ton (version claire et sombre). */
@Composable
private fun Texte(texte: String, d: DonneesWidget, ton: Ton, sp: Int, gras: Boolean = false, centre: Boolean = true) {
    Text(
        texte,
        maxLines = 1,
        style = TextStyle(
            color = jourNuit(d) { it.ton(ton) },
            fontSize = sp.sp,
            fontWeight = if (gras) FontWeight.Medium else FontWeight.Normal,
            textAlign = if (centre) TextAlign.Center else TextAlign.Start,
        ),
    )
}

/** Le nom d'une cuve, dans la couleur choisie pour elle (version claire et sombre). */
@Composable
private fun TexteCuve(texte: String, d: DonneesWidget, i: Int, sp: Int, gras: Boolean = false, centre: Boolean = true) {
    val (jour, nuit) = d.style.cuves[i]
    Text(
        texte,
        maxLines = 1,
        style = TextStyle(
            color = ColorProvider(day = jour, night = nuit),
            fontSize = sp.sp,
            fontWeight = if (gras) FontWeight.Medium else FontWeight.Normal,
            textAlign = if (centre) TextAlign.Center else TextAlign.Start,
        ),
    )
}

/**
 * Le cadran d'une cuve, « largeur » dp.
 * Avec un fond : 4 couches blanches empilées, chacune teinte en version claire
 * et sombre (le cadran change de couleurs avec le mode du téléphone).
 * Sans fond : une seule image blanche, avec une ombre.
 */
@Composable
private fun CadranWidget(d: DonneesWidget, i: Int, largeur: Float, taille: DessinCadran.Taille) {
    val ctx = LocalContext.current
    val e = d.etats[i]
    val px = (largeur * ctx.resources.displayMetrics.density).roundToInt()
    val place = GlanceModifier.size(largeur.dp, (largeur * DessinCadran.RATIO).dp)
    val description = TextesCuves.descriptionCadran(d.noms[i], e)

    if (d.style.transparent) {
        val couleurs = couleursCadran(d.style.nuit.copy(accent = d.style.cuves[i].second), Color.Transparent)
        Image(
            provider = ImageProvider(ImagesCadran.complet(px, e, d.mini, d.maxi, couleurs, taille, ombre = true)),
            contentDescription = description,
            modifier = place,
        )
        return
    }
    Box(place) {
        for (calque in DessinCadran.Calque.values()) {
            Image(
                provider = ImageProvider(ImagesCadran.calque(px, e, d.mini, d.maxi, taille, calque)),
                // La description une seule fois, sur la première couche
                contentDescription = if (calque == DessinCadran.Calque.PISTE) description else null,
                modifier = place,
                colorFilter = ColorFilter.tint(
                    if (calque == DessinCadran.Calque.TOLERANCE) {
                        // La zone de tolérance prend la couleur de la cuve
                        ColorProvider(day = d.style.cuves[i].first, night = d.style.cuves[i].second)
                    } else jourNuit(d) { teinte(it, e, calque) },
                ),
            )
        }
    }
}

/** La couleur d'une couche du cadran. */
private fun teinte(c: Couleurs, e: EtatCuve, calque: DessinCadran.Calque): Color = when (calque) {
    DessinCadran.Calque.PISTE -> c.piste
    DessinCadran.Calque.GRADUATIONS -> c.graduation
    DessinCadran.Calque.TOLERANCE -> c.accent
    // Aiguille et valeur : comme dans l'appli (encre, rouge, ou gris sans mesure récente)
    DessinCadran.Calque.AIGUILLE -> c.ton(TextesCuves.widgetTon(e))
}

/** Une couleur en version claire et sombre, prise dans les couleurs du widget. */
private fun jourNuit(d: DonneesWidget, choix: (Couleurs) -> Color): ColorProvider =
    ColorProvider(day = choix(d.style.jour), night = choix(d.style.nuit))

/** Toucher une cuve : ouvrir l'appli sur son détail (l'appli relit tout de suite). */
private fun ouvrirCuve(ctx: Context, i: Int): Action {
    val intent = Intent(ctx, MainActivity::class.java)
        .putExtra(MainActivity.EXTRA_CUVE, i)
        // Une adresse différente par cuve : Android garde 3 actions distinctes
        .setData(Uri.parse("allyourtank://cuve/$i"))
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
    return actionStartActivity(intent)
}
