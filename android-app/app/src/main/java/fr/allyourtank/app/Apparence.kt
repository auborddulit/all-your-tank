package fr.allyourtank.app

import android.content.Context
import android.content.res.Configuration
import android.os.Build

/**
 * Apparence choisie dans les Réglages :
 *  - le thème : comme le téléphone, ou forcé en clair ou en sombre ;
 *  - la couleur d'accent (tolérance, boutons) : « Neutre » (noir ou blanc,
 *    par défaut), une couleur fixe, ou celle du téléphone (tirée du fond
 *    d'écran, Android 12 et plus) ;
 *  - le fond des widgets : opaque, semi-transparent ou transparent.
 *
 * Le rouge et le bleu des alertes ne changent jamais.
 * Chaque widget peut avoir son fond et sa couleur (écran d'ajout du widget).
 */
object Apparence {
    private const val PREFS = "apparence"

    enum class Theme { TELEPHONE, CLAIR, SOMBRE }
    enum class Fond { OPAQUE, SEMI, TRANSPARENT }

    /** Une couleur principale : son nom, sa teinte en mode sombre et en mode clair. */
    class Couleur(val id: String, val nom: String, val sombre: Int, val clair: Int)

    const val TELEPHONE = "telephone"

    /** Couleur « Neutre » : noir en mode clair, blanc en mode sombre (piste A2). */
    const val NEUTRE = "neutre"

    /** Les couleurs fixes (assez claires sur fond noir, assez foncées sur fond blanc). */
    val COULEURS = listOf(
        Couleur("ambre", "Ambre", 0xFFE8A33B.toInt(), 0xFFB87800.toInt()),
        Couleur("houblon", "Houblon", 0xFF9CCC65.toInt(), 0xFF3F7A1C.toInt()),
        Couleur("blonde", "Blonde", 0xFFF2C94C.toInt(), 0xFF8A6A00.toInt()),
        Couleur("cuivre", "Cuivre", 0xFFE07B39.toInt(), 0xFFA04A10.toInt()),
        Couleur("prune", "Prune", 0xFFB39DDB.toInt(), 0xFF6A4FA0.toInt()),
        Couleur("menthe", "Menthe", 0xFF4DD0B5.toInt(), 0xFF00796B.toInt()),
    )

    /** Le téléphone sait-il donner sa couleur (fond d'écran) ? */
    val couleurTelephoneDispo: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    // ------------------------------------------------------------------ appli
    fun theme(ctx: Context): Theme =
        runCatching { Theme.valueOf(prefs(ctx).getString("theme", null) ?: "") }.getOrDefault(Theme.TELEPHONE)

    fun ecrireTheme(ctx: Context, t: Theme) = prefs(ctx).edit().putString("theme", t.name).apply()

    /** La couleur d'accent ; « Neutre » si l'utilisateur n'en a jamais choisi. */
    fun couleur(ctx: Context): String = prefs(ctx).getString("couleur", null) ?: NEUTRE

    fun ecrireCouleur(ctx: Context, id: String) = prefs(ctx).edit().putString("couleur", id).apply()

    fun fondParDefaut(ctx: Context): Fond =
        runCatching { Fond.valueOf(prefs(ctx).getString("fond_widget", null) ?: "") }.getOrDefault(Fond.OPAQUE)

    fun ecrireFondParDefaut(ctx: Context, f: Fond) = prefs(ctx).edit().putString("fond_widget", f.name).apply()

    // ------------------------------------------------------------------ par widget
    fun fondWidget(ctx: Context, id: Int): Fond =
        runCatching { Fond.valueOf(prefs(ctx).getString("fond_$id", null) ?: "") }.getOrDefault(fondParDefaut(ctx))

    /** null = la couleur de l'appli ; sinon TELEPHONE. */
    fun couleurWidget(ctx: Context, id: Int): String? = prefs(ctx).getString("couleur_$id", null)

    fun ecrireWidget(ctx: Context, id: Int, fond: Fond, couleur: String?) {
        prefs(ctx).edit().putString("fond_$id", fond.name).apply {
            if (couleur == null) remove("couleur_$id") else putString("couleur_$id", couleur)
        }.apply()
    }

    fun oublierWidget(ctx: Context, id: Int) = prefs(ctx).edit().remove("fond_$id").remove("couleur_$id").apply()

    // ------------------------------------------------------------------ calculs
    /** Le mode sombre est-il actif, en tenant compte d'un thème forcé ? */
    fun nuit(ctx: Context): Boolean = when (theme(ctx)) {
        Theme.CLAIR -> false
        Theme.SOMBRE -> true
        Theme.TELEPHONE -> (ctx.applicationContext.resources.configuration.uiMode and
            Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
    }

    /** La teinte de la couleur principale pour un mode donné. */
    fun teinte(ctx: Context, id: String, nuit: Boolean): Int {
        if (id == NEUTRE) return if (nuit) 0xFFFFFFFF.toInt() else 0xFF000000.toInt()
        if (id == TELEPHONE && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            return ctx.getColor(
                if (nuit) android.R.color.system_accent1_200 else android.R.color.system_accent1_600,
            )
        }
        val c = COULEURS.firstOrNull { it.id == id } ?: COULEURS[0]
        return if (nuit) c.sombre else c.clair
    }

    /**
     * Contexte de l'appli avec le thème forcé (clair ou sombre) appliqué :
     * les couleurs res/values(-night) suivent alors ce choix.
     */
    fun contexte(base: Context): Context {
        val t = theme(base)
        if (t == Theme.TELEPHONE) return base
        val conf = Configuration(base.resources.configuration)
        conf.uiMode = (conf.uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or
            (if (t == Theme.SOMBRE) Configuration.UI_MODE_NIGHT_YES else Configuration.UI_MODE_NIGHT_NO)
        return base.createConfigurationContext(conf)
    }
}
