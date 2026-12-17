package fr.allyourtank.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import fr.allyourtank.app.Apparence
import io.github.auborddulit.kit.Accent
import io.github.auborddulit.kit.Kit
import io.github.auborddulit.kit.KitCouleurs
import io.github.auborddulit.kit.KitTheme
import io.github.auborddulit.kit.ModeTheme

/*
 * Le thème de l'appli : celui du kit graphisme commun (KitTheme), avec
 * quelques couleurs propres aux cuves, toutes tirées des couleurs du kit
 * (aucun code couleur dans les écrans).
 *
 * Utilisation dans un écran :
 *     ThemeAppli { ... }                 // lit les choix des Réglages
 *     val c = couleurs()                 // puis c.encre, c.alerte, c.accent…
 *     Kit.couleurs.texteSecondaire       // ou directement les couleurs du kit
 */

/** Les couleurs des cuves pour un mode (clair ou sombre). */
data class Couleurs(
    val fond: Color,        // fond des écrans
    val carte: Color,       // cartes, champs, carte Consigne
    val encre: Color,       // texte, courbes, aiguille normale
    val attenue: Color,     // textes secondaires, étiquettes d'axes
    val piste: Color,       // arc de fond des cadrans
    val graduation: Color,  // graduations des cadrans
    val grille: Color,      // grilles des courbes, séparateurs
    val alerte: Color,      // trop chaud
    val froid: Color,       // trop froid (le même rouge : le sens est dans ▲ ▼ et les mots)
    val carteChaud: Color,  // fond d'une carte en alerte
    val carteFroid: Color,
    val accent: Color,      // tolérance, ligne de cible, bouton principal
    val surAccent: Color,   // texte posé sur l'accent
    val nuit: Boolean,      // vrai en mode sombre
)

/** Les couleurs des cuves, tirées de celles du kit. */
fun couleursCuves(k: KitCouleurs): Couleurs {
    // Carte en alerte : un voile de rouge sur le fond
    val carteAlerte = k.erreur.copy(alpha = if (k.sombre) 0.14f else 0.10f).compositeOver(k.fond)
    return Couleurs(
        fond = k.fond,
        carte = k.carte,
        encre = k.texte,
        attenue = k.texteSecondaire,
        piste = k.texteAttenue.copy(alpha = 0.4f).compositeOver(k.carte),
        graduation = k.texteAttenue,
        grille = k.separateur,
        alerte = k.erreur,
        froid = k.erreur,
        carteChaud = carteAlerte,
        carteFroid = carteAlerte,
        accent = k.accent,
        surAccent = k.surAccent,
        nuit = k.sombre,
    )
}

private val LocalCouleurs = staticCompositionLocalOf<Couleurs?> { null }

/** Les couleurs du thème en cours (à appeler dans une fonction @Composable). */
@Composable
@ReadOnlyComposable
fun couleurs(): Couleurs = LocalCouleurs.current ?: couleursCuves(Kit.couleurs)

/**
 * Chiffres « tabulaires » (tnum), tous de la même largeur, pour que « 21,8 »
 * et « 11,1 » ne dansent pas. Les tailles sont celles du kit.
 */
private fun tabulaire(t: Typography): Typography {
    fun s(x: TextStyle) = x.copy(fontFeatureSettings = "tnum")
    return t.copy(
        displayLarge = s(t.displayLarge), displayMedium = s(t.displayMedium), displaySmall = s(t.displaySmall),
        headlineLarge = s(t.headlineLarge), headlineMedium = s(t.headlineMedium), headlineSmall = s(t.headlineSmall),
        titleLarge = s(t.titleLarge), titleMedium = s(t.titleMedium), titleSmall = s(t.titleSmall),
        bodyLarge = s(t.bodyLarge), bodyMedium = s(t.bodyMedium), bodySmall = s(t.bodySmall),
        labelLarge = s(t.labelLarge), labelMedium = s(t.labelMedium), labelSmall = s(t.labelSmall),
    )
}

/** Le thème du kit avec un mode et un accent donnés (utile pour les aperçus). */
@Composable
fun ThemeCuves(mode: ModeTheme, accent: Accent, contenu: @Composable () -> Unit) {
    KitTheme(mode = mode, accent = accent) {
        val c = couleursCuves(Kit.couleurs)
        CompositionLocalProvider(LocalCouleurs provides c) {
            MaterialTheme(
                colorScheme = MaterialTheme.colorScheme,
                typography = tabulaire(MaterialTheme.typography),
                content = contenu,
            )
        }
    }
}

/** Aperçus : clair ou sombre, accent Sarcelle. */
@Composable
fun ThemeCuves(nuit: Boolean, contenu: @Composable () -> Unit) =
    ThemeCuves(if (nuit) ModeTheme.SOMBRE else ModeTheme.CLAIR, Accent.SARCELLE, contenu)

/** Le thème choisi dans les Réglages : Système, Clair ou Sombre, et la couleur d'accent. */
@Composable
fun ThemeAppli(contenu: @Composable () -> Unit) {
    val ctx = LocalContext.current
    ThemeCuves(Apparence.mode(ctx), Apparence.accent(ctx), contenu)
}
