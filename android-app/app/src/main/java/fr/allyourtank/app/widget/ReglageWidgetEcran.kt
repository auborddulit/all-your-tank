package fr.allyourtank.app.widget

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fr.allyourtank.app.Apparence
import fr.allyourtank.app.Apparence.CouleurCuve
import fr.allyourtank.app.CouleurPerso
import fr.allyourtank.app.DessinCadran
import fr.allyourtank.app.NB_CUVES
import fr.allyourtank.app.R
import fr.allyourtank.app.TaillesWidget
import fr.allyourtank.app.TextesCuves
import fr.allyourtank.app.Ton
import fr.allyourtank.app.ui.Couleurs
import fr.allyourtank.app.ui.couleursCadran
import io.github.auborddulit.kit.Accent
import io.github.auborddulit.kit.Aide
import io.github.auborddulit.kit.BoutonPrincipal
import io.github.auborddulit.kit.BoutonSecondaire
import io.github.auborddulit.kit.Carte
import io.github.auborddulit.kit.EnTeteSecondaire
import io.github.auborddulit.kit.Kit
import io.github.auborddulit.kit.KitIcones
import io.github.auborddulit.kit.Selecteur
import io.github.auborddulit.kit.TitreSection
import io.github.auborddulit.kit.couleurAccent
import io.github.auborddulit.kit.base.R as KitR
import kotlin.math.roundToInt

/**
 * Les réglages d'un widget, sur le modèle commun du kit. L'écran s'ouvre
 * quand on pose le widget (et ensuite par appui long sur le widget, puis le
 * crayon) : un aperçu qui change en direct, le fond, une couleur par cuve
 * (Système, un des 6 accents ou Perso), puis « Ajouter le widget » (ou
 * « Enregistrer » pour un widget déjà posé).
 *
 * L'aperçu imite le widget moyen en Compose, sur un faux fond d'écran pour
 * voir la transparence. Les cadrans sont les mêmes images que le widget.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReglageWidgetEcran(
    fondDeDepart: Apparence.Fond,
    couleursDeDepart: List<CouleurCuve>,
    dejaRegle: Boolean,
    onRetour: () -> Unit,
    onValider: (Apparence.Fond, List<CouleurCuve>) -> Unit,
) {
    val ctx = LocalContext.current
    val k = Kit.couleurs
    var fond by rememberSaveable { mutableStateOf(fondDeDepart) }
    // Les couleurs des 3 cuves, gardées en texte (« systeme,abricot,perso:280 ») si l'écran tourne
    var cles by rememberSaveable { mutableStateOf(couleursDeDepart.joinToString(",") { it.cle }) }
    val couleurs = cles.split(",").map { CouleurCuve.depuisCle(it) }
    fun changer(i: Int, c: CouleurCuve) {
        cles = couleurs.toMutableList().also { it[i] = c }.joinToString(",") { it.cle }
    }
    // La cuve dont on choisit la couleur perso (-1 : feuille fermée)
    var persoOuvert by rememberSaveable { mutableIntStateOf(-1) }
    val donnees = remember(fond, cles) { DonneesWidget.lire(ctx, fond, couleurs) }

    Column(
        Modifier
            .fillMaxSize()
            .background(k.fond)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        EnTeteSecondaire(stringResource(R.string.widget_titre), onRetour)
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp),
        ) {
            ApercuWidget(donnees, k.sombre)
            Text(
                stringResource(KitR.string.kit_apercu),
                style = MaterialTheme.typography.labelSmall,
                color = k.texteSecondaire,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            )

            TitreSection(stringResource(KitR.string.kit_section_apparence))
            Carte(espacement = 8.dp) {
                Text(stringResource(KitR.string.kit_fond), style = MaterialTheme.typography.titleMedium, color = k.texte)
                Selecteur(
                    listOf(
                        Apparence.Fond.OPAQUE to stringResource(KitR.string.kit_fond_opaque),
                        Apparence.Fond.SEMI to stringResource(KitR.string.kit_fond_semi),
                        Apparence.Fond.TRANSPARENT to stringResource(KitR.string.kit_fond_transparent),
                    ),
                    fond,
                    { fond = it },
                )
                Text(
                    stringResource(KitR.string.kit_couleurs),
                    style = MaterialTheme.typography.titleMedium,
                    color = k.texte,
                    modifier = Modifier.padding(top = 10.dp),
                )
                for (i in 0 until NB_CUVES) {
                    Text(
                        stringResource(R.string.widget_cuve, stringResource(R.string.cuve_numero, i + 1), donnees.noms[i]),
                        style = MaterialTheme.typography.bodyMedium,
                        color = k.texteSecondaire,
                        modifier = Modifier.padding(top = if (i == 0) 6.dp else 2.dp),
                    )
                    ChoixCouleurCuve(couleurs[i], onChoix = { changer(i, it) }, onPerso = { persoOuvert = i })
                }
                Aide(stringResource(R.string.widget_aide_couleurs), Modifier.padding(top = 6.dp))
            }

            Spacer(Modifier.height(14.dp))
            BoutonPrincipal(
                stringResource(if (dejaRegle) R.string.enregistrer else KitR.string.kit_ajouter_widget),
                onClick = { onValider(fond, couleurs) },
            )
        }
    }

    if (persoOuvert in 0 until NB_CUVES) {
        val i = persoOuvert
        val depart = (couleurs[i] as? CouleurCuve.Perso)?.teinte ?: 280f
        FeuillePerso(
            nom = donnees.noms[i],
            teinteDeDepart = depart,
            etat = donnees.etats[i],
            mini = donnees.mini,
            maxi = donnees.maxi,
            onChoisir = { t ->
                changer(i, CouleurCuve.Perso(t))
                persoOuvert = -1
            },
            onFermer = { persoOuvert = -1 },
        )
    }
}

/**
 * Les pastilles de couleur d'une cuve : Système (palette), les 6 accents du
 * kit, puis Perso (crayon). Même allure que le choix d'accent du kit.
 */
@Composable
private fun ChoixCouleurCuve(choisie: CouleurCuve, onChoix: (CouleurCuve) -> Unit, onPerso: () -> Unit) {
    val k = Kit.couleurs
    val nb = Accent.entries.size + 1
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val taille = minOf(48.dp, maxWidth / nb)
        Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.SpaceBetween) {
            Accent.entries.forEach { a ->
                val oui = choisie == CouleurCuve.DuKit(a)
                Pastille(taille, oui, stringResource(a.nom), { onChoix(CouleurCuve.DuKit(a)) }) {
                    if (a == Accent.SYSTEME) {
                        Box(
                            Modifier.fillMaxSize(0.68f).border(1.5.dp, k.texteAttenue, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(KitIcones.Palette, contentDescription = null, tint = k.texteSecondaire, modifier = Modifier.fillMaxSize(0.62f))
                        }
                    } else {
                        Box(Modifier.fillMaxSize(0.68f).clip(CircleShape).background(couleurAccent(a, k.sombre)))
                    }
                }
            }
            // Perso : la teinte choisie, ou un rond vide avec le crayon
            val perso = choisie as? CouleurCuve.Perso
            Pastille(taille, perso != null, stringResource(KitR.string.kit_accent_perso), onPerso) {
                if (perso != null) {
                    Box(
                        Modifier.fillMaxSize(0.68f).clip(CircleShape).background(Color(CouleurPerso.teinte(perso.teinte, k.sombre))),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(KitIcones.Crayon, contentDescription = null, tint = k.fond, modifier = Modifier.fillMaxSize(0.55f))
                    }
                } else {
                    Box(
                        Modifier.fillMaxSize(0.68f).border(1.5.dp, k.texteAttenue, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(KitIcones.Crayon, contentDescription = null, tint = k.texteSecondaire, modifier = Modifier.fillMaxSize(0.6f))
                    }
                }
            }
        }
    }
}

@Composable
private fun Pastille(
    taille: androidx.compose.ui.unit.Dp,
    oui: Boolean,
    nom: String,
    onClick: () -> Unit,
    contenu: @Composable () -> Unit,
) {
    val k = Kit.couleurs
    Box(
        Modifier
            .size(taille)
            .clip(CircleShape)
            .selectable(selected = oui, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = nom },
        contentAlignment = Alignment.Center,
    ) {
        if (oui) Box(Modifier.fillMaxSize(0.92f).border(2.dp, k.texte, CircleShape))
        contenu()
    }
}

/**
 * La feuille « Couleur perso » : une barre des teintes, et le résultat en
 * thème clair et en thème sombre (toujours lisible), puis « Choisir ».
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FeuillePerso(
    nom: String,
    teinteDeDepart: Float,
    etat: fr.allyourtank.app.EtatCuve,
    mini: Double,
    maxi: Double,
    onChoisir: (Float) -> Unit,
    onFermer: () -> Unit,
) {
    val k = Kit.couleurs
    val ctx = LocalContext.current
    var teinte by rememberSaveable { mutableFloatStateOf(teinteDeDepart) }
    // Les couleurs du kit en clair et en sombre, pour les deux petits aperçus
    val styles = remember { DonneesWidget.lire(ctx, Apparence.Fond.OPAQUE, Apparence.COULEURS_NOUVEAU_WIDGET).style }
    ModalBottomSheet(
        onDismissRequest = onFermer,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = k.fond,
        contentColor = k.texte,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 16.dp),
        ) {
            Text(stringResource(R.string.couleur_perso_titre, nom), style = MaterialTheme.typography.titleLarge)
            Aide(stringResource(R.string.couleur_perso_aide), Modifier.padding(top = 6.dp))
            Text(
                stringResource(R.string.teinte),
                style = MaterialTheme.typography.bodyMedium,
                color = k.texteSecondaire,
                modifier = Modifier.padding(top = 18.dp, bottom = 6.dp),
            )
            // La barre des teintes : un dégradé, avec le curseur par-dessus
            val arc = (0..12).map { Color(CouleurPerso.hsl(it * 30f % 360f, 0.6f, if (k.sombre) 0.65f else 0.45f)) }
            Box(contentAlignment = Alignment.Center) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp)
                        .height(28.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Brush.horizontalGradient(arc)),
                )
                Slider(
                    value = teinte,
                    onValueChange = { teinte = it },
                    valueRange = 0f..359f,
                    colors = SliderDefaults.colors(
                        thumbColor = Color(CouleurPerso.teinte(teinte, k.sombre)),
                        activeTrackColor = Color.Transparent,
                        inactiveTrackColor = Color.Transparent,
                    ),
                    modifier = Modifier.semantics { contentDescription = nom },
                )
            }
            Row(Modifier.padding(top = 18.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MiniApercu(stringResource(R.string.theme_clair), nom, styles.jour, Color(CouleurPerso.teinte(teinte, false)), etat, mini, maxi, Modifier.weight(1f))
                MiniApercu(stringResource(R.string.theme_sombre), nom, styles.nuit, Color(CouleurPerso.teinte(teinte, true)), etat, mini, maxi, Modifier.weight(1f))
            }
            Row(
                Modifier.padding(top = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BoutonSecondaire(stringResource(KitR.string.kit_annuler), onFermer, Modifier.weight(1f))
                BoutonPrincipal(stringResource(R.string.choisir), { onChoisir(teinte) }, Modifier.weight(1f))
            }
        }
    }
}

/** Une petite carte : le nom et le cadran de la cuve, avec la couleur perso, en thème clair ou sombre. */
@Composable
private fun MiniApercu(
    titre: String,
    nom: String,
    c: Couleurs,
    couleur: Color,
    etat: fr.allyourtank.app.EtatCuve,
    mini: Double,
    maxi: Double,
    modifier: Modifier,
) {
    val px = with(LocalDensity.current) { 86.dp.toPx() }.roundToInt()
    val image = remember(c, couleur, etat, px) {
        ImagesCadran.image(
            px, etat, mini, maxi, couleursCadran(c.copy(accent = couleur), c.carte),
            DessinCadran.Taille.MOYEN, ombre = false,
        ).asImageBitmap()
    }
    Column(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .background(c.carte)
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(titre, fontSize = 12.sp, color = c.attenue)
        Text(nom, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = couleur, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Image(image, contentDescription = null, modifier = Modifier.size(86.dp, (86 * DessinCadran.RATIO).dp))
    }
}

// ---------------------------------------------------------------- aperçu

/** Faux fond d'écran : un dégradé, pour voir la transparence (pas une couleur de l'interface). */
private val FOND_ECRAN_CLAIR = Brush.linearGradient(listOf(Color(0xFF9DB1B5), Color(0xFFC7B8A3)))
private val FOND_ECRAN_SOMBRE = Brush.linearGradient(listOf(Color(0xFF26343A), Color(0xFF3B3328)))

/**
 * L'imitation du widget moyen (4 × 2) : mêmes textes, mêmes tailles, mêmes
 * images de cadran. « nuit » : la version sombre (sinon claire).
 */
@Composable
fun ApercuWidget(d: DonneesWidget, nuit: Boolean, modifier: Modifier = Modifier) {
    val s = d.style
    val c = if (nuit) s.nuit else s.jour
    val fondWidget = when (s.fond) {
        Apparence.Fond.OPAQUE -> c.carte
        Apparence.Fond.SEMI -> c.carte.copy(alpha = 0.5f)   // comme res/values/colors.xml
        Apparence.Fond.TRANSPARENT -> Color.Transparent
    }
    val description = stringResource(R.string.widget_apercu)
    Box(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(if (nuit) FOND_ECRAN_SOMBRE else FOND_ECRAN_CLAIR)
            .padding(horizontal = 14.dp, vertical = 14.dp)
            .semantics { contentDescription = description },
    ) {
        BoxWithConstraints(
            Modifier
                .fillMaxWidth()
                .height(158.dp)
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
                    val couleurCuve = if (nuit) s.cuves[i].second else s.cuves[i].first
                    CuveApercu(d, c.copy(accent = couleurCuve), i, cadran, Modifier.weight(1f))
                }
            }
        }
    }
}

/** Une colonne du widget moyen : nom (couleur de la cuve), cadran, consigne ou alerte. */
@Composable
private fun CuveApercu(d: DonneesWidget, c: Couleurs, i: Int, cadran: Float?, modifier: Modifier) {
    val e = d.etats[i]
    val ligne = TextesCuves.widgetLigne(e)
    val alerte = ligne.ton == Ton.ALERTE || ligne.ton == Ton.FROID
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        TexteApercu(d.noms[i], c.accent, 13, gras = true)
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
