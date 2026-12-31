package fr.allyourtank.app

import android.content.Context
import android.content.res.Configuration
import android.os.Build
import io.github.auborddulit.kit.Accent
import io.github.auborddulit.kit.ModeTheme
import io.github.auborddulit.kit.couleurSystemeDisponible
import io.github.auborddulit.kit.teintesFixes
import androidx.compose.ui.graphics.toArgb

/**
 * Apparence choisie dans les Réglages, avec le kit graphisme commun :
 *  - le thème : Système (comme le téléphone), Clair ou Sombre ;
 *  - la couleur d'accent : Système (celle du fond d'écran, Android 12 et plus)
 *    ou l'une des 6 couleurs du kit.
 *
 * Chaque widget a son fond (opaque, semi-transparent, transparent) et une
 * couleur par cuve : Système, une couleur du kit, ou « Perso » (une teinte).
 * Le rouge des alertes ne change jamais.
 *
 * Anciennes versions (1.0) : le thème était enregistré sous « theme »
 * (TELEPHONE, CLAIR, SOMBRE) et la couleur sous « couleur » (neutre, ambre,
 * houblon…). Au premier lancement, [migrer] écrit les nouveaux réglages à
 * partir des anciens, sans rien effacer.
 */
object Apparence {
    private const val PREFS = "apparence"

    enum class Fond { OPAQUE, SEMI, TRANSPARENT }

    /** La couleur d'une cuve du widget : une couleur du kit (ou Système), ou une teinte perso. */
    sealed interface CouleurCuve {
        data class DuKit(val accent: Accent) : CouleurCuve
        data class Perso(val teinte: Float) : CouleurCuve

        /** La valeur enregistrée : « systeme », « abricot »…, ou « perso:280 ». */
        val cle: String
            get() = when (this) {
                is DuKit -> accent.cle
                is Perso -> "perso:${teinte.toInt()}"
            }

        companion object {
            fun depuisCle(cle: String?): CouleurCuve {
                if (cle != null && cle.startsWith("perso:")) {
                    cle.removePrefix("perso:").toFloatOrNull()?.let { return Perso(it) }
                }
                return DuKit(Accent.depuisCle(cle))
            }
        }
    }

    /** Les couleurs des 3 cuves d'un nouveau widget : Système, Abricot, Sapin. */
    val COULEURS_NOUVEAU_WIDGET: List<CouleurCuve> = listOf(
        CouleurCuve.DuKit(Accent.SYSTEME),
        CouleurCuve.DuKit(Accent.ABRICOT),
        CouleurCuve.DuKit(Accent.SAPIN),
    )

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    // ------------------------------------------------------------------ appli
    fun mode(ctx: Context): ModeTheme = ModeTheme.depuisCle(prefs(ctx).getString("mode", null))

    fun ecrireMode(ctx: Context, m: ModeTheme) = prefs(ctx).edit().putString("mode", m.cle).apply()

    fun accent(ctx: Context): Accent = Accent.depuisCle(prefs(ctx).getString("accent", null))

    fun ecrireAccent(ctx: Context, a: Accent) = prefs(ctx).edit().putString("accent", a.cle).apply()

    // ------------------------------------------------------------------ par widget
    /** Le fond du dernier widget enregistré : point de départ d'un nouveau widget. */
    fun fondParDefaut(ctx: Context): Fond =
        runCatching { Fond.valueOf(prefs(ctx).getString("fond_widget", null) ?: "") }.getOrDefault(Fond.OPAQUE)

    fun fondWidget(ctx: Context, id: Int): Fond =
        runCatching { Fond.valueOf(prefs(ctx).getString("fond_$id", null) ?: "") }.getOrDefault(fondParDefaut(ctx))

    /** Les couleurs des 3 cuves du widget « id » (celles d'un nouveau widget s'il n'est pas encore réglé). */
    fun couleursWidget(ctx: Context, id: Int): List<CouleurCuve> {
        val p = prefs(ctx)
        return (1..NB_CUVES).map { n ->
            p.getString("couleur_${id}_$n", null)?.let { CouleurCuve.depuisCle(it) } ?: COULEURS_NOUVEAU_WIDGET[n - 1]
        }
    }

    fun ecrireWidget(ctx: Context, id: Int, fond: Fond, couleurs: List<CouleurCuve>) {
        prefs(ctx).edit().apply {
            putString("fond_$id", fond.name)
            putString("fond_widget", fond.name)   // le prochain widget part de ce fond
            couleurs.forEachIndexed { i, c -> putString("couleur_${id}_${i + 1}", c.cle) }
        }.apply()
    }

    fun oublierWidget(ctx: Context, id: Int) = prefs(ctx).edit().apply {
        remove("fond_$id")
        remove("couleur_$id")
        (1..NB_CUVES).forEach { remove("couleur_${id}_$it") }
    }.apply()

    // ------------------------------------------------------------------ anciens réglages
    /** Ancien thème (1.0) → nouveau. */
    fun convertirTheme(ancien: String?): ModeTheme = when (ancien) {
        "CLAIR" -> ModeTheme.CLAIR
        "SOMBRE" -> ModeTheme.SOMBRE
        else -> ModeTheme.SYSTEME   // TELEPHONE, ou rien
    }

    /** Ancienne couleur (1.0) → accent du kit. Une couleur qui n'existe plus devient Système. */
    fun convertirCouleur(ancienne: String?): Accent = when (ancienne) {
        "cuivre" -> Accent.ABRICOT
        "prune" -> Accent.GRENAT
        else -> Accent.SYSTEME      // neutre, telephone, ambre, houblon, blonde, menthe, ou rien
    }

    /**
     * Écrit les nouveaux réglages d'apparence à partir de ceux de la
     * version 1.0, une seule fois. Les anciennes valeurs restent en place.
     * Un widget déjà posé garde sa couleur, convertie, pour ses 3 cuves.
     */
    fun migrer(ctx: Context) {
        val p = prefs(ctx)
        if (p.getInt("version", 0) >= 2) return
        val e = p.edit()
        if (!p.contains("mode")) e.putString("mode", convertirTheme(p.getString("theme", null)).cle)
        val accentAppli = convertirCouleur(p.getString("couleur", null))
        if (!p.contains("accent")) e.putString("accent", accentAppli.cle)
        val widgets = p.all.keys.mapNotNull { Regex("fond_(\\d+)").matchEntire(it)?.groupValues?.get(1)?.toIntOrNull() }
        for (id in widgets) {
            if (p.contains("couleur_${id}_1")) continue
            // null : la couleur de l'appli ; « telephone » : Système
            val ancienne = p.getString("couleur_$id", null)
            val accent = if (ancienne == null) accentAppli else convertirCouleur(ancienne)
            (1..NB_CUVES).forEach { e.putString("couleur_${id}_$it", accent.cle) }
        }
        e.putInt("version", 2)
        e.apply()
    }

    // ------------------------------------------------------------------ calculs
    /** Le mode sombre est-il actif, en tenant compte d'un thème forcé ? */
    fun nuit(ctx: Context): Boolean = when (mode(ctx)) {
        ModeTheme.CLAIR -> false
        ModeTheme.SOMBRE -> true
        ModeTheme.SYSTEME -> telephoneEnSombre(ctx)
    }

    /** Le téléphone est-il en mode sombre (quel que soit le thème de l'appli) ? */
    fun telephoneEnSombre(ctx: Context): Boolean =
        (ctx.applicationContext.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES

    /** La teinte d'un accent du kit (ARGB). Système : la couleur du téléphone, ou Torrent avant Android 12. */
    fun teinte(ctx: Context, a: Accent, sombre: Boolean): Int {
        if (a == Accent.SYSTEME && couleurSystemeDisponible && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            // Les mêmes teintes que le thème Material You du kit (primary)
            return ctx.getColor(if (sombre) android.R.color.system_accent1_200 else android.R.color.system_accent1_600)
        }
        return teintesFixes(a, sombre).accent.toArgb()
    }

    /** La teinte d'une couleur de cuve du widget (ARGB). */
    fun teinte(ctx: Context, c: CouleurCuve, sombre: Boolean): Int = when (c) {
        is CouleurCuve.DuKit -> teinte(ctx, c.accent, sombre)
        is CouleurCuve.Perso -> CouleurPerso.teinte(c.teinte, sombre)
    }

    /**
     * Contexte de l'appli avec le thème forcé (clair ou sombre) appliqué :
     * les couleurs res/values(-night) suivent alors ce choix.
     */
    fun contexte(base: Context): Context {
        val m = mode(base)
        if (m == ModeTheme.SYSTEME) return base
        val conf = Configuration(base.resources.configuration)
        conf.uiMode = (conf.uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or
            (if (m == ModeTheme.SOMBRE) Configuration.UI_MODE_NIGHT_YES else Configuration.UI_MODE_NIGHT_NO)
        return base.createConfigurationContext(conf)
    }
}
