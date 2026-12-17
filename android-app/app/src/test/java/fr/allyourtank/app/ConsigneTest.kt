package fr.allyourtank.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Tests de la feuille « Consigne » : aimantation, tolérances, préréglages, titre. */
class ConsigneTest {
    init {
        MotsDeTest.installer()
    }


    @Test
    fun aimantationAuDemiDegre() {
        assertEquals(20.5, ReglageConsigne.aimanter(20.4, -5.0, 35.0), 1e-9)
        assertEquals(20.0, ReglageConsigne.aimanter(20.24, -5.0, 35.0), 1e-9)
        assertEquals(-1.5, ReglageConsigne.aimanter(-1.6, -5.0, 35.0), 1e-9)
        // bornes de l'échelle
        assertEquals(35.0, ReglageConsigne.aimanter(40.0, -5.0, 35.0), 1e-9)
        assertEquals(-5.0, ReglageConsigne.aimanter(-9.0, -5.0, 35.0), 1e-9)
        // échelle aux bornes non rondes
        assertEquals(-4.5, ReglageConsigne.aimanter(-9.0, -4.8, 30.2), 1e-9)
        assertEquals(30.0, ReglageConsigne.aimanter(31.0, -4.8, 30.2), 1e-9)
    }

    @Test
    fun tolerancesProposees() {
        assertEquals(listOf(0.5, 1.0, 2.0, 3.0), ReglageConsigne.tolerances(1.0))
        assertEquals(listOf(0.5, 1.0, 2.0, 3.0), ReglageConsigne.tolerances(null))
        assertEquals(listOf(0.5, 1.0, 1.5, 2.0, 3.0), ReglageConsigne.tolerances(1.5))
        // ±20 et plus : « ne pas surveiller », pas de bouton de tolérance
        assertEquals(listOf(0.5, 1.0, 2.0, 3.0), ReglageConsigne.tolerances(20.0))
        assertEquals(listOf(0.5, 1.0, 2.0, 3.0, 5.0), ReglageConsigne.tolerances(5.0))
    }

    @Test
    fun cibleAuDepart() {
        assertEquals(21.0, ReglageConsigne.cibleDeDepart(EtatCuve(22.4, 21.0, 1.0, 0), -5.0, 35.0), 1e-9)
        assertEquals(22.5, ReglageConsigne.cibleDeDepart(EtatCuve(22.4, null, null, 0), -5.0, 35.0), 1e-9)
        assertEquals(19.0, ReglageConsigne.cibleDeDepart(EtatCuve(null, null, null, null), -5.0, 35.0), 1e-9)
    }

    @Test
    fun enregistrerUnPrereglage() {
        val liste = Prereglages.PAR_DEFAUT
        val ajoute = ReglageConsigne.avecPrereglage(liste, Prereglage("Saison", 24.0, 1.0))
        assertEquals(liste.size + 1, ajoute.size)
        assertEquals("Saison", ajoute.last().nom)
        // même nom (sans tenir compte des majuscules) : remplacé
        val remplace = ReglageConsigne.avecPrereglage(liste, Prereglage("ale", 18.5, 1.0))
        assertEquals(liste.size, remplace.size)
        assertEquals(18.5, remplace[1].cible, 1e-9)
    }

    @Test
    fun titreAvecElision() {
        assertEquals("de l'IPA", TextesCuves.deNom("IPA"))
        assertEquals("de l'Eddy", TextesCuves.deNom("Eddy"))
        assertEquals("de l'hydromel", TextesCuves.deNom("hydromel"))
        assertEquals("de Blonde", TextesCuves.deNom("Blonde"))
        assertEquals("de Cuve 1", TextesCuves.deNom("Cuve 1"))
    }

    @Test
    fun cuveNonSurveillee() {
        assertTrue(EtatCuve(4.0, 2.0, ReglageConsigne.SANS_SURVEILLANCE, 2).surveillee.not())
        assertTrue(EtatCuve(4.0, 2.0, 20.0, 2).surveillee.not())   // ancien préréglage « Vide »
        assertTrue(EtatCuve(4.0, 2.0, 1.0, 2).surveillee)
        assertTrue(EtatCuve(4.0, null, null, 2).surveillee)        // consigne non réglée
        // Grande ouverte : jamais trop chaud ni trop froid
        val e = EtatCuve(30.0, 2.0, ReglageConsigne.SANS_SURVEILLANCE, 2)
        assertTrue(!e.chaud && !e.froid)
        // Sonde muette d'une cuve non surveillée : pas en tête de l'accueil
        assertTrue(!EtatCuve(4.0, 2.0, ReglageConsigne.SANS_SURVEILLANCE, 30).enAlerte)
        assertTrue(EtatCuve(4.0, 2.0, 1.0, 30).enAlerte)
    }
}
