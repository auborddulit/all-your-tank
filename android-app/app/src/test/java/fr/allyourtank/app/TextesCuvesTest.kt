package fr.allyourtank.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime

/** Tests des textes de l'accueil, des repères d'heures et de la bande de tolérance. */
class TextesCuvesTest {
    init {
        MotsDeTest.installer()
    }

    private val paris = ZoneId.of("Europe/Paris")
    private val maintenant = Instant.parse("2026-11-23T12:40:00Z")   // 13 h 40 à Paris
    private val ok = EtatCuve(19.3, 19.0, 1.0, 0)

    // ---------------------------------------------------------------- ligne d'état

    @Test
    fun ligneEtat() {
        assertEquals(
            "Touche Réglages pour entrer ton compte Adafruit IO",
            TextesCuves.ligneEtat(false, null, 0, null, listOf(ok), maintenant, paris).texte,
        )
        val heureLecture = Instant.parse("2026-11-23T11:58:00Z").toEpochMilli()
        assertEquals(
            "Hors ligne · dernières valeurs de 12:58",
            TextesCuves.ligneEtat(true, "Pas de connexion internet", heureLecture, null, listOf(ok), maintenant, paris).texte,
        )
        assertEquals(
            "Pas de connexion internet",
            TextesCuves.ligneEtat(true, "Pas de connexion internet", 0, null, listOf(ok), maintenant, paris).texte,
        )
        val muettes = listOf(EtatCuve(19.0, 19.0, 1.0, 25), EtatCuve(12.0, 11.0, 1.0, 30))
        val silence = TextesCuves.ligneEtat(true, null, heureLecture, maintenant, muettes, maintenant, paris)
        assertEquals("Le boîtier n'envoie plus rien depuis 25 min", silence.texte)
        assertEquals(Ton.ALERTE, silence.ton)
        assertEquals(
            "Boîtier en ligne · relevé il y a 40 s",
            TextesCuves.ligneEtat(true, null, heureLecture, maintenant.minusSeconds(40), listOf(ok), maintenant, paris).texte,
        )
        assertEquals(
            "Boîtier en ligne · relevé il y a 3 min",
            TextesCuves.ligneEtat(true, null, heureLecture, maintenant.minusSeconds(200), listOf(ok), maintenant, paris).texte,
        )
    }

    // ---------------------------------------------------------------- cartes

    @Test
    fun etatDUneCuve() {
        assertEquals(Ligne("✓ Dans la cible · +0,3", Ton.NORMAL), TextesCuves.etatCuve(ok))
        assertEquals(Ligne("▲ Trop chaud · +1,4", Ton.ALERTE), TextesCuves.etatCuve(EtatCuve(22.4, 21.0, 1.0, 0)))
        assertEquals(Ligne("▼ Trop froid · −1,2", Ton.FROID), TextesCuves.etatCuve(EtatCuve(9.8, 11.0, 1.0, 0)))
        assertEquals(Ligne("Sonde muette depuis 25 min", Ton.ATTENUE), TextesCuves.etatCuve(EtatCuve(22.4, 21.0, 1.0, 25)))
        assertEquals(Ligne("Cible non réglée", Ton.ATTENUE), TextesCuves.etatCuve(EtatCuve(20.0, null, null, 0)))
        assertEquals(Ligne("Pas encore de mesure", Ton.ATTENUE), TextesCuves.etatCuve(EtatCuve(null, 20.0, 1.0, null)))
    }

    @Test
    fun consigneEtPrereglage() {
        val liste = Prereglages.PAR_DEFAUT
        assertEquals("Cible 21 ±1 · Repos diacétyle", TextesCuves.consigne(EtatCuve(22.4, 21.0, 1.0, 0), liste))
        assertEquals("Cible 20,5 ±1", TextesCuves.consigne(EtatCuve(22.4, 20.5, 1.0, 0), liste))
        assertEquals("", TextesCuves.consigne(EtatCuve(22.4, null, null, 0), liste))
    }

    @Test
    fun descriptionPourLecteurDEcran() {
        assertEquals(
            "IPA : 22,4 °C, trop chaud, tolérance 20 à 22 °C",
            TextesCuves.descriptionCadran("IPA", EtatCuve(22.4, 21.0, 1.0, 0)),
        )
        assertEquals("Pils : pas de mesure", TextesCuves.descriptionCadran("Pils", EtatCuve(null, null, null, null)))
        assertEquals(
            "Pils : 11,0 °C, mesure d'il y a 25 min, tolérance 10 à 12 °C",
            TextesCuves.descriptionCadran("Pils", EtatCuve(11.0, 11.0, 1.0, 25)),
        )
    }

    // ---------------------------------------------------------------- heures

    @Test
    fun reperesToutesLes6Heures() {
        val reperes = TextesCuves.reperesHeures(ZonedDateTime.ofInstant(maintenant, paris))
        assertEquals(listOf("13 h", "19 h", "1 h", "7 h", "13 h"), reperes.map { TextesCuves.heure(it) })
        assertEquals(Duration.ofHours(24), Duration.between(reperes.first(), reperes.last()))
    }

    // ---------------------------------------------------------------- bande

    private val debut = Instant.parse("2026-11-22T12:00:00Z")
    private val fin = Instant.parse("2026-11-23T12:00:00Z")
    private fun t(iso: String) = Instant.parse(iso)

    @Test
    fun bandeEnEscalier() {
        val cibles = listOf(
            Point(t("2026-11-20T08:00:00Z"), 19.0),
            Point(t("2026-11-23T06:00:00Z"), 21.0),
        )
        val tolerances = listOf(Point(t("2026-11-20T08:00:00Z"), 1.0))
        val paliers = Bande.paliers(cibles, tolerances, debut, fin)
        assertEquals(
            listOf(
                Palier(debut, t("2026-11-23T06:00:00Z"), 19.0, 1.0),
                Palier(t("2026-11-23T06:00:00Z"), fin, 21.0, 1.0),
            ),
            paliers,
        )
    }

    @Test
    fun bandeSansChangementVisible() {
        // Même valeur renvoyée deux fois : un seul palier
        val cibles = listOf(Point(t("2026-11-20T08:00:00Z"), 19.0), Point(t("2026-11-23T06:00:00Z"), 19.0))
        val tolerances = listOf(Point(t("2026-11-20T08:00:00Z"), 1.0))
        assertEquals(listOf(Palier(debut, fin, 19.0, 1.0)), Bande.paliers(cibles, tolerances, debut, fin))
    }

    @Test
    fun bandeAvantLaPremiereConsigne() {
        val cibles = listOf(Point(t("2026-11-23T06:00:00Z"), 21.0))
        val tolerances = listOf(Point(t("2026-11-23T06:00:00Z"), 1.0))
        assertEquals(
            listOf(Palier(t("2026-11-23T06:00:00Z"), fin, 21.0, 1.0)),
            Bande.paliers(cibles, tolerances, debut, fin),
        )
    }

    @Test
    fun bandeSansHistorique() {
        assertEquals(listOf(Palier(debut, fin, 21.0, 1.0)), Bande.paliers(emptyList(), emptyList(), debut, fin, 21.0, 1.0))
        assertTrue(Bande.paliers(emptyList(), emptyList(), debut, fin).isEmpty())
    }
}
