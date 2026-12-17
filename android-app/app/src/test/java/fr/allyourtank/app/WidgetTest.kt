package fr.allyourtank.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Tailles et textes du widget. */
class WidgetTest {
    init {
        MotsDeTest.installer()
    }


    private fun etat(temp: Double?, cible: Double? = 19.0, tol: Double? = 1.0, minutes: Long? = 2) =
        EtatCuve(temp = temp, cible = cible, fourchette = tol, minutes = minutes)

    @Test
    fun dispositionSelonLaPlace() {
        assertEquals(TaillesWidget.Mode.COMPACT, TaillesWidget.mode(340f, 50f))
        assertEquals(TaillesWidget.Mode.PETIT, TaillesWidget.mode(160f, 100f))
        assertEquals(TaillesWidget.Mode.MOYEN, TaillesWidget.mode(280f, 140f))
        assertEquals(TaillesWidget.Mode.LARGE, TaillesWidget.mode(280f, 95f))
    }

    @Test
    fun grandsCadransQuandLeWidgetEstLargeEtPeuHaut() {
        // 280 × 95 dp (widget de 4 colonnes sur 1,5 ligne) : cadrans de 75 dp
        assertEquals(75f, TaillesWidget.cadran(TaillesWidget.Mode.LARGE, 280f, 95f)!!, 0.01f)
        assertTrue(TaillesWidget.TYPES.size <= 16)
    }

    @Test
    fun tailleDesCadransDeLaMaquette() {
        assertEquals(92f, TaillesWidget.cadran(TaillesWidget.Mode.MOYEN, 320f, 170f)!!, 0.01f)
        assertEquals(46f, TaillesWidget.cadran(TaillesWidget.Mode.PETIT, 180f, 150f)!!, 0.01f)
        // 4 × 1 : la hauteur limite le cadran (34 dp / 0,84)
        assertEquals(40.48f, TaillesWidget.cadran(TaillesWidget.Mode.COMPACT, 340f, 50f)!!, 0.01f)
    }

    @Test
    fun pasDeCadranQuandLaPlaceManque() {
        assertNull(TaillesWidget.cadran(TaillesWidget.Mode.COMPACT, 110f, 50f))
    }

    @Test
    fun chaqueTailleTypeADesCadransQuiTiennent() {
        for (t in TaillesWidget.TYPES) {
            val mode = TaillesWidget.mode(t.largeur, t.hauteur)
            val l = TaillesWidget.cadran(mode, t.largeur, t.hauteur) ?: continue
            assertTrue("$t", l * 3 + 2 * TaillesWidget.MARGE_H <= t.largeur)
            assertTrue("$t", l * DessinCadranRatio.RATIO + 2 * TaillesWidget.MARGE_V <= t.hauteur)
        }
    }

    @Test
    fun lignesSousLeCadran() {
        assertEquals(Ligne("19 ±1", Ton.NORMAL), TextesCuves.widgetLigne(etat(19.4)))
        assertEquals(Ligne("▲ CHAUD +1,4", Ton.ALERTE), TextesCuves.widgetLigne(etat(20.4)))
        assertEquals(Ton.FROID, TextesCuves.widgetLigne(etat(17.0)).ton)
        assertEquals(Ligne("cible non réglée", Ton.ATTENUE), TextesCuves.widgetLigne(etat(19.0, cible = null)))
        assertEquals("--", TextesCuves.widgetTemp(etat(null)))
        assertEquals("22,4°", TextesCuves.widgetTemp(etat(22.4)))
    }

    @Test
    fun tonDeLaTemperature() {
        assertEquals(Ton.NORMAL, TextesCuves.widgetTon(etat(19.4)))
        assertEquals(Ton.ALERTE, TextesCuves.widgetTon(etat(20.4)))
        assertEquals(Ton.FROID, TextesCuves.widgetTon(etat(17.0)))
        assertEquals(Ton.ATTENUE, TextesCuves.widgetTon(etat(20.4, minutes = 25)))
        assertEquals(Ton.ATTENUE, TextesCuves.widgetTon(etat(null)))
    }

    @Test
    fun cuveNonSurveillee() {
        val e = etat(4.2, cible = 2.0, tol = ReglageConsigne.SANS_SURVEILLANCE)
        assertEquals(Ligne("non surveillée", Ton.ATTENUE), TextesCuves.widgetLigne(e))
        assertEquals(Ligne("Non surveillée", Ton.ATTENUE), TextesCuves.etatCuve(e))
        assertEquals("Cible 2", TextesCuves.consigne(e, emptyList()))
        assertEquals("Vide : 4,2 °C, non surveillée", TextesCuves.descriptionCadran("Vide", e))
    }
}
