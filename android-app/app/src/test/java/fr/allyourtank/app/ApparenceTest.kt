package fr.allyourtank.app

import io.github.auborddulit.kit.Accent
import io.github.auborddulit.kit.ModeTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.w3c.dom.Element

class ApparenceTest {
    init {
        MotsDeTest.installer()
    }

    @Test
    fun anciensThemesConvertis() {
        assertEquals(ModeTheme.SYSTEME, Apparence.convertirTheme("TELEPHONE"))
        assertEquals(ModeTheme.CLAIR, Apparence.convertirTheme("CLAIR"))
        assertEquals(ModeTheme.SOMBRE, Apparence.convertirTheme("SOMBRE"))
        assertEquals(ModeTheme.SYSTEME, Apparence.convertirTheme(null))
    }

    @Test
    fun anciennesCouleursConverties() {
        assertEquals(Accent.ABRICOT, Apparence.convertirCouleur("cuivre"))
        assertEquals(Accent.GRENAT, Apparence.convertirCouleur("prune"))
        // Les couleurs qui n'existent plus deviennent « Système »
        for (c in listOf("neutre", "telephone", "ambre", "houblon", "blonde", "menthe", null, "inconnue")) {
            assertEquals(c, Accent.SYSTEME, Apparence.convertirCouleur(c))
        }
    }

    @Test
    fun couleurDeCuveEnregistreeEtRelue() {
        val liste = listOf(
            Apparence.CouleurCuve.DuKit(Accent.SYSTEME),
            Apparence.CouleurCuve.DuKit(Accent.GENET),
            Apparence.CouleurCuve.Perso(280f),
        )
        assertEquals(listOf("systeme", "genet", "perso:280"), liste.map { it.cle })
        assertEquals(liste, liste.map { Apparence.CouleurCuve.depuisCle(it.cle) })
        // Un accent de l'ancienne palette du kit donne celui qui le remplace
        assertEquals(Apparence.CouleurCuve.DuKit(Accent.TORRENT), Apparence.CouleurCuve.depuisCle("sarcelle"))
        assertEquals(Apparence.CouleurCuve.DuKit(Accent.GENTIANE), Apparence.CouleurCuve.depuisCle("bleu"))
        assertEquals(Apparence.CouleurCuve.DuKit(Accent.GRENAT), Apparence.CouleurCuve.depuisCle("prune"))
        assertEquals(Apparence.CouleurCuve.DuKit(Accent.ABRICOT), Apparence.CouleurCuve.depuisCle("cuivre"))
        assertEquals(Apparence.CouleurCuve.DuKit(Accent.GENET), Apparence.CouleurCuve.depuisCle("ocre"))
        assertEquals(Apparence.CouleurCuve.DuKit(Accent.SAPIN), Apparence.CouleurCuve.depuisCle("vert"))
        // Valeur abîmée : Système, sans plantage
        assertEquals(Apparence.CouleurCuve.DuKit(Accent.SYSTEME), Apparence.CouleurCuve.depuisCle("perso:abc"))
    }

    @Test
    fun couleurPersoToujoursLisible() {
        for (h in 0 until 360 step 5) {
            val clair = CouleurPerso.teinte(h.toFloat(), sombre = false)
            val sombre = CouleurPerso.teinte(h.toFloat(), sombre = true)
            assertTrue("teinte $h, thème clair", CouleurPerso.contraste(clair, 0xFFF3F3F3.toInt()) >= 4.5)
            assertTrue("teinte $h, thème sombre", CouleurPerso.contraste(sombre, 0xFF161616.toInt()) >= 4.5)
        }
    }

    @Test
    fun journalLuDansLesDeuxLangues() {
        val texte = File("../CHANGELOG.md").readText()
        val fr = Journal.lire(texte, francais = true)
        val en = Journal.lire(texte, francais = false)
        assertTrue(fr.first().titre.startsWith("1.2"))
        assertEquals(fr.map { it.titre }, en.map { it.titre })
        assertTrue(fr.all { it.lignes.isNotEmpty() })
        assertEquals(fr.map { it.lignes.size }, en.map { it.lignes.size })
    }

    @Test
    fun chaqueTexteExisteDansLesDeuxLangues() {
        fun textes(f: String): Map<String, String> {
            val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(File(f))
            val r = mutableMapOf<String, String>()
            for (tag in listOf("string", "plurals")) {
                val l = doc.getElementsByTagName(tag)
                for (i in 0 until l.length) {
                    val e = l.item(i) as Element
                    if (e.getAttribute("translatable") != "false") r[e.getAttribute("name")] = e.textContent
                }
            }
            return r
        }
        val en = textes("src/main/res/values/strings.xml")
        val fr = textes("src/main/res/values-fr/strings.xml").filterKeys { it != "code_langue" }
        assertEquals("textes sans traduction française", emptySet<String>(), en.keys - fr.keys)
        assertEquals("textes français sans version anglaise", emptySet<String>(), fr.keys - en.keys)
        // Mêmes valeurs à insérer (%s, %1$d…) dans les deux langues
        val motif = Regex("%(\\d\\$)?[0-9]*[sd]")
        for (cle in en.keys) {
            assertEquals(cle, motif.findAll(en.getValue(cle)).count(), motif.findAll(fr.getValue(cle)).count())
        }
    }
}
