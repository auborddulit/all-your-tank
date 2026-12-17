package fr.allyourtank.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.time.Instant

/** Tests du cache de l'historique (fichiers JSON). */
class CacheHistoriqueTest {
    init {
        MotsDeTest.installer()
    }

    @get:Rule
    val dossier = TemporaryFolder()

    private val p1 = Point(Instant.parse("2026-11-23T08:20:00Z"), 21.4)
    private val p2 = Point(Instant.parse("2026-11-23T08:25:00Z"), 21.6)

    @Test
    fun temperaturesParCuveEtParPeriode() {
        val cache = CacheHistorique(dossier.root)
        assertNull(cache.temperatures(1, Periode.H24))
        cache.enregistrerTemperatures(1, Periode.H24, CacheHistorique.Temperatures(1000, listOf(p1, p2)))
        assertEquals(CacheHistorique.Temperatures(1000, listOf(p1, p2)), cache.temperatures(1, Periode.H24))
        assertNull(cache.temperatures(1, Periode.J7))
        assertNull(cache.temperatures(2, Periode.H24))
    }

    @Test
    fun ajouterUneConsigne() {
        val cache = CacheHistorique(dossier.root)
        cache.ajouterConsigne(1, p2.instant, 20.0, 1.0)   // rien en cache : ignoré
        assertNull(cache.consignes(1))

        cache.enregistrerConsignes(1, CacheHistorique.Consignes(1000, listOf(p1), listOf(Point(p1.instant, 1.0))))
        cache.ajouterConsigne(1, p2.instant, 20.0, 2.0)
        val c = cache.consignes(1)!!
        assertEquals(listOf(p1, Point(p2.instant, 20.0)), c.cibles)
        assertEquals(listOf(Point(p1.instant, 1.0), Point(p2.instant, 2.0)), c.tolerances)
    }

    @Test
    fun fichierAbime() {
        File(dossier.root, "consigne-cuve3.json").writeText("{pas du json")
        assertNull(CacheHistorique(dossier.root).consignes(3))
    }

    @Test
    fun fraicheur() {
        assertTrue(CacheHistorique.frais(lu = 0, maintenant = 4 * 60 * 1000L))
        assertFalse(CacheHistorique.frais(lu = 0, maintenant = 5 * 60 * 1000L))
        // horloge du téléphone reculée : on relit
        assertFalse(CacheHistorique.frais(lu = 10_000, maintenant = 0))
    }
}
