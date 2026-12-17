package fr.allyourtank.app

import org.w3c.dom.Element
import java.io.File
import java.util.Locale
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Pour les tests sur l'ordinateur (sans téléphone) : Mots lit les textes
 * français directement dans res/values-fr/strings.xml (et res/values pour
 * ceux qui ne se traduisent pas). Les tests vérifient ainsi les vrais textes.
 */
object MotsDeTest {
    private val textes = mutableMapOf<String, String>()
    private val pluriels = mutableMapOf<String, Map<String, String>>()
    private val noms: Map<Int, String> by lazy {
        val r = mutableMapOf<Int, String>()
        listOf(R.string::class.java, R.plurals::class.java).forEach { c ->
            c.fields.forEach { f -> r[f.getInt(null)] = f.name }
        }
        r
    }

    fun installer() {
        if (textes.isEmpty()) {
            lire(File("src/main/res/values/strings.xml"))
            lire(File("src/main/res/values-fr/strings.xml"))
        }
        Mots.locale = Locale.FRANCE
        Mots.lire = { id, v ->
            val modele = textes[noms[id]] ?: error("Texte introuvable : ${noms[id] ?: id}")
            if (v.isEmpty()) modele else String.format(Locale.FRANCE, modele, *v)
        }
        Mots.lirePluriel = { id, n, v ->
            val formes = pluriels[noms[id]] ?: error("Pluriel introuvable : ${noms[id] ?: id}")
            // En français, 0 et 1 sont au singulier
            val modele = (if (n <= 1) formes["one"] else formes["other"]) ?: formes.values.first()
            String.format(Locale.FRANCE, modele, *v)
        }
    }

    private fun lire(f: File) {
        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(f)
        val s = doc.getElementsByTagName("string")
        for (i in 0 until s.length) {
            val e = s.item(i) as Element
            textes[e.getAttribute("name")] = deballer(e.textContent)
        }
        val p = doc.getElementsByTagName("plurals")
        for (i in 0 until p.length) {
            val e = p.item(i) as Element
            val items = e.getElementsByTagName("item")
            pluriels[e.getAttribute("name")] = (0 until items.length).associate {
                val item = items.item(it) as Element
                item.getAttribute("quantity") to deballer(item.textContent)
            }
        }
    }

    /** Comme Android : \' → ', \u00A0 → espace insécable, espaces des bords retirés. */
    private fun deballer(brut: String): String {
        val sb = StringBuilder()
        var i = 0
        val t = brut.trim()
        while (i < t.length) {
            val ch = t[i]
            if (ch == '\\' && i + 1 < t.length) {
                val n = t[i + 1]
                when (n) {
                    'u' -> { sb.append(t.substring(i + 2, i + 6).toInt(16).toChar()); i += 6; continue }
                    'n' -> sb.append('\n')
                    else -> sb.append(n)
                }
                i += 2
                continue
            }
            sb.append(ch)
            i++
        }
        return sb.toString()
    }
}
