package fr.allyourtank.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime

/** Tests de la pause des notifications : ce qui sonne, ce qui se tait, et l'heure de fin en clair. */
class PausesTest {
    init {
        MotsDeTest.installer()
    }

    private val paris = ZoneId.of("Europe/Paris")
    private val maintenant = Instant.parse("2026-11-23T12:40:00Z")   // lundi, 13 h 40 à Paris
    private val rappel = 55L

    private fun sonne(nouveau: Boolean, connu: Boolean, enPause: Boolean, depuis: Long) =
        Pauses.fautSonner(nouveau, connu, enPause, depuis, rappel)

    @Test
    fun sansPause() {
        assertTrue("nouveau problème", sonne(nouveau = true, connu = false, enPause = false, depuis = 0))
        assertFalse("rappel trop tôt", sonne(nouveau = false, connu = false, enPause = false, depuis = 15))
        assertTrue("rappel", sonne(nouveau = false, connu = false, enPause = false, depuis = 55))
    }

    @Test
    fun enPause() {
        assertFalse("déjà annoncé : pas de rappel", sonne(nouveau = false, connu = true, enPause = true, depuis = 500))
        assertFalse("déjà annoncé, parti puis revenu", sonne(nouveau = true, connu = true, enPause = true, depuis = 500))
        assertTrue("problème nouveau", sonne(nouveau = true, connu = false, enPause = true, depuis = 0))
    }

    @Test
    fun etatDesPauses() {
        val p = EtatPauses(tout = 0, cuves = listOf(0L, 200L, 0L))
        assertTrue(p.enPause(1, 100))
        assertFalse("finie", p.enPause(1, 200))
        assertFalse("une autre cuve", p.enPause(0, 100))
        assertNull(p.finTout(100))
        assertTrue("pause générale", EtatPauses(tout = 200).enPause(2, 100))
    }

    @Test
    fun jusqua() {
        fun texte(iso: String) = Pauses.jusqua(Instant.parse(iso).toEpochMilli(), maintenant, paris).replace('\u00A0', ' ')
        assertEquals("jusqu'à 18 h 30", texte("2026-11-23T17:30:00Z"))
        assertEquals("jusqu'à demain, 8 h", texte("2026-11-24T07:00:00Z"))
        assertEquals("jusqu'à dimanche, 9 h", texte("2026-11-29T08:00:00Z"))
        assertEquals("jusqu'au 30 nov., 9 h", texte("2026-11-30T08:00:00Z"))
    }

    @Test
    fun demainMatin() {
        val soir = ZonedDateTime.of(2026, 11, 23, 22, 15, 0, 0, paris)
        assertEquals(ZonedDateTime.of(2026, 11, 24, 8, 0, 0, 0, paris), Pauses.demainMatin(soir))
    }
}
