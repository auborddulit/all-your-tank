package fr.allyourtank.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime

/** Tests des textes et repères de l'écran de détail. */
class DetailTest {
    init {
        MotsDeTest.installer()
    }

    private val paris = ZoneId.of("Europe/Paris")
    // lundi 23 novembre 2026, 13 h 40 à Paris
    private val maintenant = Instant.parse("2026-11-23T12:40:00Z")
    private fun paris(iso: String) = ZonedDateTime.parse(iso).toInstant()

    @Test
    fun horsTolerance() {
        assertEquals(
            Ligne("+1,4 °C au-dessus de la tolérance (22)", Ton.ALERTE),
            TextesCuves.horsTolerance(EtatCuve(23.4, 21.0, 1.0, 0)),
        )
        assertEquals(
            Ligne("0,8 °C en dessous de la tolérance (18)", Ton.FROID),
            TextesCuves.horsTolerance(EtatCuve(17.2, 19.0, 1.0, 0)),
        )
        assertNull(TextesCuves.horsTolerance(EtatCuve(21.5, 21.0, 1.0, 0)))
        assertNull(TextesCuves.horsTolerance(EtatCuve(25.0, 21.0, 1.0, 30)))   // mesure ancienne
    }

    @Test
    fun depuisQuand() {
        assertEquals("Depuis 7 h ce matin", TextesCuves.depuis(paris("2026-11-23T07:00:00+01:00"), maintenant, paris))
        assertEquals("Depuis 13 h 05 cet après-midi", TextesCuves.depuis(paris("2026-11-23T13:05:00+01:00"), maintenant, paris))
        assertEquals("Depuis hier, 18 h", TextesCuves.depuis(paris("2026-11-22T18:00:00+01:00"), maintenant, paris))
        assertEquals("Depuis jeudi, 9 h", TextesCuves.depuis(paris("2026-11-19T09:00:00+01:00"), maintenant, paris))
        assertEquals("Depuis le 10 nov.", TextesCuves.depuis(paris("2026-11-10T09:00:00+01:00"), maintenant, paris))
    }

    @Test
    fun dernierChangementDeConsigne() {
        val t1 = Instant.parse("2026-11-20T08:00:00Z")
        val t2 = Instant.parse("2026-11-22T08:00:00Z")
        val t3 = Instant.parse("2026-11-23T06:00:00Z")
        // la cible renvoyée à t3 sans changer : le changement date de t2
        val cibles = listOf(Point(t1, 19.0), Point(t2, 21.0), Point(t3, 21.0))
        val tolerances = listOf(Point(t1, 1.0))
        assertEquals(t2, Bande.dernierChangement(cibles, tolerances))
        assertEquals(t1, Bande.dernierChangement(listOf(Point(t1, 19.0)), emptyList()))
        assertNull(Bande.dernierChangement(emptyList(), emptyList()))
    }

    @Test
    fun etiquettesDeChangement() {
        val p = Palier(paris("2026-11-23T07:00:00+01:00"), maintenant, 21.0, 1.0)
        assertEquals("7 h · Repos diacétyle", TextesCuves.etiquetteChangement(p, Periode.H24, Prereglages.PAR_DEFAUT, paris))
        assertEquals("lun. 7 h · Repos diacétyle", TextesCuves.etiquetteChangement(p, Periode.J7, Prereglages.PAR_DEFAUT, paris))
        assertEquals("23 nov. · 21 ±1", TextesCuves.etiquetteChangement(p, Periode.J30, emptyList(), paris))
    }

    @Test
    fun axesDesTemps() {
        val z = ZonedDateTime.ofInstant(maintenant, paris)
        val h6 = TextesCuves.axeTemps(Periode.H6, z)
        assertEquals(listOf("7 h", "8 h", "9 h", "10 h", "11 h", "12 h", "13 h"), h6.reperes.map { it.texte })
        assertEquals(h6.reperes.first().quand, h6.debut)

        val h24 = TextesCuves.axeTemps(Periode.H24, z)
        assertEquals(listOf("13 h", "19 h", "1 h", "7 h", "13 h"), h24.reperes.map { it.texte })

        val j7 = TextesCuves.axeTemps(Periode.J7, z)
        assertEquals(listOf("lun.", "mar.", "mer.", "jeu.", "ven.", "sam.", "dim.", "lun."), j7.reperes.map { it.texte })
        assertEquals(ZonedDateTime.parse("2026-11-16T00:00+01:00[Europe/Paris]"), j7.debut)

        val j30 = TextesCuves.axeTemps(Periode.J30, z)
        assertEquals(listOf("26 oct.", "2 nov.", "9 nov.", "16 nov.", "23 nov."), j30.reperes.map { it.texte })
        assertEquals(ZonedDateTime.parse("2026-10-24T00:00+02:00[Europe/Paris]"), j30.debut)
    }
}
