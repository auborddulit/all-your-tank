package fr.allyourtank.app

import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Build
import android.os.LocaleList
import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import java.util.Locale

/**
 * La langue de l'appli : comme le téléphone, français ou anglais.
 *
 * Android 13 et plus garde lui-même ce choix (il apparaît aussi dans les
 * paramètres du téléphone, « Langues des applis »). Avant Android 13,
 * l'appli le garde dans ses préférences et l'applique à chaque écran.
 */
enum class Langue(val cle: String, val etiquette: String?) {
    SYSTEME("systeme", null),
    FRANCAIS("fr", "fr"),
    ANGLAIS("en", "en");

    companion object {
        private const val PREFS = "apparence"
        private const val CLE = "langue"

        fun depuisCle(cle: String?): Langue = entries.firstOrNull { it.cle == cle } ?: SYSTEME

        /** La langue choisie. */
        fun choisie(ctx: Context): Langue {
            if (Build.VERSION.SDK_INT >= 33) {
                val liste = ctx.getSystemService(LocaleManager::class.java)?.applicationLocales
                if (liste == null || liste.isEmpty) return SYSTEME
                return when (liste[0].language) {
                    "fr" -> FRANCAIS
                    "en" -> ANGLAIS
                    else -> SYSTEME
                }
            }
            return depuisCle(ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(CLE, null))
        }

        /** Enregistre la langue. Les écrans ouverts doivent ensuite être redessinés. */
        fun choisir(ctx: Context, l: Langue) {
            ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(CLE, l.cle).apply()
            if (Build.VERSION.SDK_INT >= 33) {
                ctx.getSystemService(LocaleManager::class.java)?.applicationLocales =
                    if (l.etiquette == null) LocaleList.getEmptyLocaleList() else LocaleList.forLanguageTags(l.etiquette)
            }
            Mots.installer(ctx.applicationContext)
        }

        /** La langue du téléphone (pas celle de l'appli). */
        private fun systeme(): Locale = Resources.getSystem().configuration.locales[0]

        /** La langue à utiliser : celle choisie, ou celle du téléphone. */
        fun locale(ctx: Context): Locale = when (choisie(ctx)) {
            SYSTEME -> systeme()
            FRANCAIS -> Locale.FRANCE
            ANGLAIS -> Locale.UK
        }

        /**
         * Le contexte avec la langue choisie : les textes de res/values(-fr)
         * suivent ce choix. Utile surtout avant Android 13.
         */
        fun contexte(base: Context): Context {
            if (choisie(base) == SYSTEME) return base
            val conf = Configuration(base.resources.configuration)
            conf.setLocales(LocaleList(locale(base)))
            return base.createConfigurationContext(conf)
        }
    }
}

/**
 * Les textes pour le code qui n'est pas un écran (textes des cartes, du
 * widget, des notifications, messages d'erreur…).
 *
 * Installé au lancement de l'appli (Appli.onCreate), et après un changement
 * de langue. Dans les tests sur l'ordinateur, il lit res/values-fr à la place.
 */
object Mots {
    /** Lit un texte : identifiant et valeurs à insérer. */
    var lire: (Int, Array<out Any>) -> String = { id, _ -> "#$id" }

    /** Lit un texte au pluriel : identifiant, nombre, valeurs à insérer. */
    var lirePluriel: (Int, Int, Array<out Any>) -> String = { id, _, _ -> "#$id" }

    /** La langue des textes, pour écrire les nombres et les dates (virgule ou point…). */
    var locale: Locale = Locale.FRANCE

    fun t(@StringRes id: Int, vararg valeurs: Any): String = lire(id, valeurs)

    fun p(@PluralsRes id: Int, nombre: Int, vararg valeurs: Any): String = lirePluriel(id, nombre, valeurs)

    /** Les textes dans la langue choisie. */
    fun installer(ctx: Context) {
        val c = Langue.contexte(ctx)
        val res = c.resources
        lire = { id, v -> if (v.isEmpty()) res.getString(id) else res.getString(id, *v) }
        lirePluriel = { id, n, v -> res.getQuantityString(id, n, *v) }
        // Les nombres et les dates suivent la langue des textes réellement affichés
        locale = if (res.getString(R.string.code_langue) == "fr") Locale.FRANCE else Locale.UK
    }
}
