package fr.allyourtank.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Duration
import java.time.Instant

/** Tests des calculs des écrans : axes, tendance, préréglage, cadran, ordre des cartes. */
class CalculsTest {
    init {
        MotsDeTest.installer()
    }


    // ---------------------------------------------------------------- axes

    @Test
    fun bornesAvecMarge() {
        assertEquals(Pair(17.5, 23.0), Axe.bornes(listOf(18.0, 22.5, 20.0)))
        assertNull(Axe.bornes(emptyList()))
    }

    @Test
    fun graduationsArrondies() {
        assertEquals(listOf(20.0, 22.0), Axe.graduations(18.2, 22.9, 3))
        assertEquals(listOf(19.0, 20.0, 21.0, 22.0), Axe.graduations(18.2, 22.9, 4))
        // cuve très stable : 1 °C d'étendue, pas de 0,5
        assertEquals(listOf(20.5, 21.0, 21.5), Axe.graduations(20.5, 21.5, 3))
        // grande étendue : pas de 5 puis 10
        assertEquals(listOf(5.0, 10.0, 15.0), Axe.graduations(1.5, 19.5, 3))
        assertEquals(listOf(0.0, 10.0, 20.0, 30.0), Axe.graduations(-5.0, 35.0, 4))
        // négatifs
        assertEquals(listOf(-2.0, 0.0, 2.0), Axe.graduations(-2.5, 3.5, 3))
        // axe vide ou inversé
        assertEquals(emptyList<Double>(), Axe.graduations(5.0, 5.0, 3))
    }

    // ---------------------------------------------------------------- tendance

    private val maintenant = Instant.parse("2026-11-23T12:00:00Z")

    /** Des points toutes les 5 min sur 4 h, qui vont de « debut » à « fin » °C. */
    private fun rampe(debut: Double, fin: Double): List<Point> {
        val n = 48
        return (0..n).map { i ->
            Point(maintenant.minus(Duration.ofMinutes(5L * (n - i))), debut + (fin - debut) * i / n)
        }
    }

    @Test
    fun tendanceEnHausse() {
        // 4 h de 18 à 22 °C : +1 °C par heure, donc environ +3 °C en 3 h
        val e = Tendance.ecart(rampe(18.0, 22.0), maintenant)!!
        assertEquals(3.0, e, 0.01)
        assertEquals("En hausse : +3,0 °C en 3 h", Tendance.texte(e))
    }

    @Test
    fun tendanceTextes() {
        assertEquals("Stable sur 3 h", Tendance.texte(0.2))
        assertEquals("Stable sur 3 h", Tendance.texte(-0.29))
        assertEquals("En hausse : +1,4 °C en 3 h", Tendance.texte(1.4))
        assertEquals("En baisse : −0,9 °C en 3 h", Tendance.texte(-0.9))
    }

    @Test
    fun tendanceSansHistoriqueSuffisant() {
        assertNull(Tendance.ecart(emptyList(), maintenant))
        // seulement la dernière heure : rien d'il y a 3 h
        val recent = rampe(18.0, 22.0).filter { it.instant.isAfter(maintenant.minus(Duration.ofHours(1))) }
        assertNull(Tendance.ecart(recent, maintenant))
    }

    // ---------------------------------------------------------------- préréglage

    @Test
    fun prereglageQuiCorrespond() {
        val liste = Prereglages.PAR_DEFAUT
        assertEquals("Repos diacétyle", prereglageCorrespondant(liste, 21.0, 1.0)?.nom)
        assertNull(prereglageCorrespondant(liste, 21.0, 2.0))
        assertNull(prereglageCorrespondant(liste, 20.5, 1.0))
        assertNull(prereglageCorrespondant(liste, null, 1.0))
    }

    // ---------------------------------------------------------------- cadran

    @Test
    fun anglesDuCadran() {
        assertEquals(210.0, GeometrieCadran.angle(-5.0, -5.0, 35.0), 1e-9)
        assertEquals(90.0, GeometrieCadran.angle(15.0, -5.0, 35.0), 1e-9)
        assertEquals(-30.0, GeometrieCadran.angle(35.0, -5.0, 35.0), 1e-9)
        // hors échelle : en butée
        assertEquals(-30.0, GeometrieCadran.angle(50.0, -5.0, 35.0), 1e-9)
        assertEquals(210.0, GeometrieCadran.angle(-20.0, -5.0, 35.0), 1e-9)
    }

    // ---------------------------------------------------------------- ordre des cartes

    @Test
    fun cuvesEnAlerteEnTete() {
        val ok = EtatCuve(19.0, 19.0, 1.0, 0)
        val chaud = EtatCuve(22.4, 21.0, 1.0, 0)
        val muette = EtatCuve(12.0, 11.0, 1.0, 25)
        assertEquals(listOf(0, 1, 2), ordreCartes(listOf(ok, ok, ok)))
        assertEquals(listOf(1, 0, 2), ordreCartes(listOf(ok, chaud, ok)))
        assertEquals(listOf(1, 2, 0), ordreCartes(listOf(ok, chaud, muette)))
    }
}
