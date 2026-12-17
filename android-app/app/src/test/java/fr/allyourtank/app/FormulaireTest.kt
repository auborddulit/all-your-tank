package fr.allyourtank.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Tests de la vérification du formulaire des Réglages. */
class FormulaireTest {
    init {
        MotsDeTest.installer()
    }


    @Test
    fun echelleValable() {
        val e = Formulaire.lireEchelle("0", "30,5", -5.0, 35.0)
        assertEquals(0.0, e.mini, 1e-9)
        assertEquals(30.5, e.maxi, 1e-9)
        assertNull(e.probleme)
    }

    @Test
    fun echelleRefusee() {
        // champ vide : on garde l'ancienne
        val vide = Formulaire.lireEchelle("", "30", -5.0, 35.0)
        assertEquals(-5.0, vide.mini, 1e-9)
        assertEquals("indique un minimum et un maximum", vide.probleme)
        // hors limites
        assertEquals(
            "elle doit rester entre -20 et 60 °C",
            Formulaire.lireEchelle("-30", "30", -5.0, 35.0).probleme,
        )
        // trop serrée
        assertEquals(
            "il faut au moins 5 °C entre le minimum et le maximum",
            Formulaire.lireEchelle("10", "12", -5.0, 35.0).probleme,
        )
    }

    @Test
    fun prereglagesDuFormulaire() {
        val (liste, ignorees) = Formulaire.lirePrereglages(
            listOf(
                LignePrereglage("Ale", "19", "1"),
                LignePrereglage("", "", ""),             // vide : oubliée
                LignePrereglage("Lager", "11,5", "0,5"),
                LignePrereglage("Sans cible", "", "1"),  // incomplète
                LignePrereglage("Zéro", "10", "0"),      // tolérance nulle
            ),
        )
        assertEquals(listOf(Prereglage("Ale", 19.0, 1.0), Prereglage("Lager", 11.5, 0.5)), liste)
        assertEquals(2, ignorees)
    }

    @Test
    fun remplissageDepuisLesReglages() {
        val r = Reglages("brasseur", "aio_x", listOf("IPA", "Cuve 2", "Pils"), -5.0, 35.0)
        val f = Formulaire.depuis(r, listOf(Prereglage("Lager", 11.5, 1.0)))
        assertEquals("-5", f.echelleMin)
        assertEquals("35", f.echelleMax)
        assertEquals(listOf(LignePrereglage("Lager", "11,5", "1")), f.prereglages)
    }

    @Test
    fun avertissements() {
        assertEquals("", Formulaire.avertissements(0, null))
        assertEquals(
            "\n⚠ 2 préréglages incomplets ignorés.\n⚠ Échelle des cadrans non modifiée : indique un minimum et un maximum.",
            Formulaire.avertissements(2, "indique un minimum et un maximum"),
        )
    }
}
