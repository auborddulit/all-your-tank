package fr.allyourtank.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fr.allyourtank.app.Apparence

/*
 * Le thème Compose de l'appli : apparence « A2, neutre ».
 *
 * Fond blanc (ou noir), texte noir (ou blanc), gris neutres et une seule
 * couleur d'accent (noire ou blanche par défaut). Seules les alertes sont
 * en couleur : rouge pour « trop chaud », bleu pour « trop froid ».
 *
 * Utilisation dans un écran :
 *     ThemeAppli { ... }                 // lit les choix des Réglages
 *     val c = couleurs()                 // puis c.encre, c.alerte, c.accent…
 */

/** Les couleurs de l'appli pour un mode (clair ou sombre). */
data class Couleurs(
    val fond: Color,        // fond des écrans
    val carte: Color,       // cartes, champs, carte Consigne
    val encre: Color,       // texte, courbes, aiguille normale
    val attenue: Color,     // textes secondaires, étiquettes d'axes
    val piste: Color,       // arc de fond des cadrans
    val graduation: Color,  // graduations des cadrans
    val grille: Color,      // grilles des courbes, séparateurs
    val alerte: Color,      // trop chaud
    val froid: Color,       // trop froid
    val carteChaud: Color,  // fond d'une carte trop chaude
    val carteFroid: Color,  // fond d'une carte trop froide
    val accent: Color,      // tolérance, ligne de cible, bouton principal
    val surAccent: Color,   // texte posé sur l'accent (blanc ou noir)
    val nuit: Boolean,      // vrai en mode sombre
)

/** Texte lisible sur une couleur : noir sur une couleur claire, blanc sur une foncée. */
fun texteSur(c: Color): Color = if (c.luminance() > 0.5f) Color.Black else Color.White

/** Mode clair. « accent » = null : couleur Neutre (l'encre, ici noire). */
fun couleursClaires(accent: Color? = null): Couleurs {
    val a = accent ?: Color(0xFF000000)
    return Couleurs(
        fond = Color(0xFFFFFFFF),
        carte = Color(0xFFF3F3F3),
        encre = Color(0xFF000000),
        attenue = Color(0xFF5E5E5E),
        piste = Color(0xFFD2D2D2),       // A2 : #E0E0E0, foncé pour mieux se voir sur la carte
        graduation = Color(0xFF9A9A9A),
        grille = Color(0xFFDADADA),
        alerte = Color(0xFFB42318),
        froid = Color(0xFF1D5FA8),
        carteChaud = Color(0xFFFDEBE9),
        carteFroid = Color(0xFFE6EEF8),
        accent = a,
        surAccent = texteSur(a),
        nuit = false,
    )
}

/** Mode sombre. « accent » = null : couleur Neutre (l'encre, ici blanche). */
fun couleursSombres(accent: Color? = null): Couleurs {
    val a = accent ?: Color(0xFFFFFFFF)
    return Couleurs(
        fond = Color(0xFF000000),
        carte = Color(0xFF161616),
        encre = Color(0xFFFFFFFF),
        attenue = Color(0xFF9E9E9E),
        piste = Color(0xFF444444),       // A2 : #2A2A2A, éclairci pour mieux se voir sur la carte
        graduation = Color(0xFF6E6E6E),
        grille = Color(0xFF2A2A2A),
        alerte = Color(0xFFFF6F61),
        froid = Color(0xFF8CC4FF),
        carteChaud = Color(0xFF2A1412),
        carteFroid = Color(0xFF0F1B2A),
        accent = a,
        surAccent = texteSur(a),
        nuit = true,
    )
}

/** Les couleurs du thème en cours, transmises à tous les écrans par ThemeCuves. */
private val LocalCouleurs = staticCompositionLocalOf { couleursClaires() }

/** Les couleurs du thème en cours (à appeler dans une fonction @Composable). */
@Composable
@ReadOnlyComposable
fun couleurs(): Couleurs = LocalCouleurs.current

/**
 * Les textes : police du système (Roboto) et chiffres « tabulaires » (tnum),
 * tous de la même largeur, pour que « 21,8 » et « 11,1 » ne dansent pas.
 */
private fun tabulaire(s: TextStyle) = s.copy(fontFeatureSettings = "tnum")

private fun typographie(): Typography {
    val base = Typography()
    return Typography(
        displayLarge = tabulaire(base.displayLarge),
        displayMedium = tabulaire(base.displayMedium),
        displaySmall = tabulaire(base.displaySmall),
        // Titre de l'accueil « Brasserie »
        headlineLarge = tabulaire(base.headlineLarge.copy(fontSize = 28.sp, fontWeight = FontWeight.SemiBold)),
        headlineMedium = tabulaire(base.headlineMedium),
        headlineSmall = tabulaire(base.headlineSmall),
        // Nom de cuve sur une carte
        titleLarge = tabulaire(base.titleLarge.copy(fontSize = 20.sp, fontWeight = FontWeight.SemiBold)),
        titleMedium = tabulaire(base.titleMedium),
        titleSmall = tabulaire(base.titleSmall),
        bodyLarge = tabulaire(base.bodyLarge),
        // Textes de carte
        bodyMedium = tabulaire(base.bodyMedium.copy(fontSize = 14.sp)),
        bodySmall = tabulaire(base.bodySmall),
        labelLarge = tabulaire(base.labelLarge),
        labelMedium = tabulaire(base.labelMedium),
        // Étiquettes d'axes
        labelSmall = tabulaire(base.labelSmall.copy(fontSize = 11.sp)),
    )
}

/**
 * Le thème, avec un mode et un accent donnés (utile pour les aperçus).
 * Les composants Material 3 (boutons, puces, champs) prennent ces couleurs.
 */
@Composable
fun ThemeCuves(nuit: Boolean, accent: Color? = null, contenu: @Composable () -> Unit) {
    val c = if (nuit) couleursSombres(accent) else couleursClaires(accent)
    val base = if (nuit) darkColorScheme() else lightColorScheme()
    val schema = base.copy(
        primary = c.accent,
        onPrimary = c.surAccent,
        background = c.fond,
        onBackground = c.encre,
        surface = c.fond,
        onSurface = c.encre,
        surfaceVariant = c.carte,
        onSurfaceVariant = c.attenue,
        surfaceContainerLow = c.carte,
        surfaceContainer = c.carte,
        surfaceContainerHigh = c.carte,
        secondaryContainer = c.carte,
        onSecondaryContainer = c.encre,
        outline = c.attenue,
        outlineVariant = c.grille,
        error = c.alerte,
    )
    CompositionLocalProvider(LocalCouleurs provides c) {
        MaterialTheme(colorScheme = schema, typography = typographie(), content = contenu)
    }
}

/**
 * Le thème choisi dans les Réglages (réglages existants de Apparence) :
 * comme le téléphone ou forcé en clair / sombre, et la couleur d'accent.
 */
@Composable
fun ThemeAppli(contenu: @Composable () -> Unit) {
    val ctx = LocalContext.current
    val nuit = when (Apparence.theme(ctx)) {
        Apparence.Theme.CLAIR -> false
        Apparence.Theme.SOMBRE -> true
        Apparence.Theme.TELEPHONE -> isSystemInDarkTheme()
    }
    val id = Apparence.couleur(ctx)
    val accent = if (id == Apparence.NEUTRE) null else Color(Apparence.teinte(ctx, id, nuit))
    ThemeCuves(nuit, accent, contenu)
}

// ---------------------------------------------------------------- aperçus

/** Une pastille de couleur avec son nom. */
@Composable
private fun Pastille(nom: String, couleur: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(20.dp)
                .background(couleur, RoundedCornerShape(6.dp)),
        )
        Text(nom, Modifier.padding(start = 8.dp), style = MaterialTheme.typography.bodyMedium)
    }
}

/** Ce que montre l'aperçu : titres, chiffres et toutes les couleurs. */
@Composable
private fun ApercuTheme() {
    val c = couleurs()
    Column(
        Modifier
            .background(c.fond)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text("Brasserie", style = MaterialTheme.typography.headlineLarge, color = c.encre)
        Text("IPA  ·  22,4 °C  ·  11,1 °C", style = MaterialTheme.typography.titleLarge, color = c.encre)
        Text("▲ Trop chaud · +1,4", style = MaterialTheme.typography.bodyMedium, color = c.alerte, fontWeight = FontWeight.Bold)
        Text("▼ Trop froid · −0,8", style = MaterialTheme.typography.bodyMedium, color = c.froid, fontWeight = FontWeight.Bold)
        Text("13 h   19 h   1 h   7 h", style = MaterialTheme.typography.labelSmall, color = c.attenue)
        Pastille("carte", c.carte)
        Pastille("piste", c.piste)
        Pastille("graduation", c.graduation)
        Pastille("grille", c.grille)
        Pastille("carte_chaud", c.carteChaud)
        Pastille("carte_froid", c.carteFroid)
        Pastille("accent", c.accent)
    }
}

@Preview(name = "Thème clair")
@Composable
private fun ApercuClair() = ThemeCuves(nuit = false) { ApercuTheme() }

@Preview(name = "Thème sombre")
@Composable
private fun ApercuSombre() = ThemeCuves(nuit = true) { ApercuTheme() }

@Preview(name = "Clair, accent Houblon")
@Composable
private fun ApercuHoublon() = ThemeCuves(nuit = false, accent = Color(0xFF3F7A1C)) { ApercuTheme() }
