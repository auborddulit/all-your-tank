package fr.allyourtank.app

/*
 * Le journal des changements (CHANGELOG.md, copié dans l'appli à la
 * fabrication) pour l'écran « Quoi de neuf » : une entrée par version,
 * avec ses lignes dans la langue de l'appli.
 * Rien d'Android ici : testé sur l'ordinateur (voir src/test).
 */
object Journal {
    /** Une version : son titre (« 1.1 — 2026-12-17 ») et ses changements. */
    data class Version(val titre: String, val lignes: List<String>)

    /**
     * Lit le journal : « ## version », puis « ### Français » et « ### English »
     * suivis de lignes « - … ». [francais] choisit la langue gardée.
     */
    fun lire(texte: String, francais: Boolean): List<Version> {
        val versions = mutableListOf<Version>()
        var titre: String? = null
        var lignes = mutableListOf<String>()
        var garder = false
        fun finir() {
            titre?.let { versions.add(Version(it, lignes)) }
            lignes = mutableListOf()
        }
        for (brute in texte.lines()) {
            val l = brute.trim()
            when {
                l.startsWith("### ") -> {
                    val langue = l.removePrefix("### ").trim().lowercase()
                    garder = if (francais) langue.startsWith("fr") else langue.startsWith("en")
                }
                l.startsWith("## ") -> {
                    finir()
                    titre = l.removePrefix("## ").trim()
                    garder = false
                }
                garder && (l.startsWith("- ") || l.startsWith("* ")) -> lignes.add(l.substring(2).trim())
            }
        }
        finir()
        return versions
    }
}
