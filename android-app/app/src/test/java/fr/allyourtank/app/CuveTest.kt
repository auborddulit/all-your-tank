package fr.allyourtank.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

/** Tests de EtatCuve (alerte, mesure ancienne) et de Format (textes affichés et envoyés). */
class CuveTest {
    init {
        MotsDeTest.installer()
    }


    private fun il_y_a(minutes: Long) = Instant.now().minusSeconds(minutes * 60).toString()

    @Test
    fun dansLaTolerance() {
        val e = EtatCuve(temp = 21.5, cible = 21.0, fourchette = 1.0, minutes = 0)
        assertFalse(e.chaud)
        assertFalse(e.froid)
        assertFalse(e.horsFourchette)
        assertEquals("21 ±1", e.detail())
    }

    @Test
    fun tropChaudEtTropFroid() {
        assertTrue(EtatCuve(22.4, 21.0, 1.0, 0).chaud)
        assertTrue(EtatCuve(19.9, 21.0, 1.0, 0).froid)
        // pile sur la limite : encore dans la tolérance
        assertFalse(EtatCuve(22.0, 21.0, 1.0, 0).chaud)
        assertFalse(EtatCuve(20.0, 21.0, 1.0, 0).froid)
    }

    @Test
    fun cibleNonReglee() {
        val e = EtatCuve(temp = 30.0, cible = null, fourchette = null, minutes = 0)
        assertFalse(e.horsFourchette)
        assertEquals("cible non réglée", e.detail())
    }

    @Test
    fun mesureAncienne() {
        assertFalse(EtatCuve(20.0, 20.0, 1.0, 10).ancienne)
        assertTrue(EtatCuve(20.0, 20.0, 1.0, 11).ancienne)
        assertEquals("il y a 25 min", EtatCuve(20.0, 20.0, 1.0, 25).detail())
        assertEquals("pas de mesure", EtatCuve(null, 20.0, 1.0, null).detail())
    }

    @Test
    fun lireDepuisLesFeeds() {
        val feeds = mapOf(
            "cuve2" to Valeur("22.4", il_y_a(3)),
            "cible-cuve2" to Valeur("21", il_y_a(60)),
            "fourchette-cuve2" to Valeur("1", il_y_a(60)),
        )
        val e = EtatCuve.lire(feeds, 2)
        assertEquals(22.4, e.temp!!, 1e-9)
        assertEquals(21.0, e.cible!!, 1e-9)
        assertEquals(1.0, e.fourchette!!, 1e-9)
        assertEquals(3L, e.minutes)
        assertTrue(e.chaud)

        val vide = EtatCuve.lire(feeds, 1)
        assertNull(vide.temp)
        assertNull(vide.minutes)
    }

    @Test
    fun formats() {
        assertEquals("19", Format.court(19.0))
        assertEquals("18,5", Format.court(18.5))
        assertEquals("18.5", Format.envoi(18.5))
        assertEquals("19", Format.envoi(19.0))
        assertEquals("18,7", Format.temp(18.66))
        assertEquals(18.5, Format.lireNombre(" 18,5 ")!!, 1e-9)
        assertEquals(18.5, Format.lireNombre("18.5")!!, 1e-9)
        assertNull(Format.lireNombre("abc"))
    }

    @Test
    fun ecartSigne() {
        assertEquals("+1,4", Format.ecart(1.4))
        assertEquals("−0,8", Format.ecart(-0.8))
        assertEquals("0,0", Format.ecart(0.02))
        assertEquals("0,0", Format.ecart(-0.04))
    }

    @Test
    fun durees() {
        assertEquals("25 min", Format.duree(25))
        assertEquals("3 h", Format.duree(200))
        assertEquals("3 jours", Format.duree(3 * 24 * 60))
    }
}
