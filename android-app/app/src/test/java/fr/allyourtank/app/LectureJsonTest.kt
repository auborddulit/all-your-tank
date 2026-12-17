package fr.allyourtank.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

/** Tests de la lecture des réponses d'Adafruit IO (historique et consignes). */
class LectureJsonTest {
    init {
        MotsDeTest.installer()
    }


    @Test
    fun chartAvecValeursEnTexteOuEnNombre() {
        val json = """
            {"feed": {"id": 1, "key": "cuve1"},
             "parameters": {"hours": 24, "resolution": 5},
             "columns": ["date", "avg_value"],
             "data": [
               ["2026-11-23T08:25:00Z", 21.6],
               ["2026-11-23T08:20:00.000Z", "21.4"],
               ["2026-11-23T08:30:00Z", null],
               ["pas une date", "20"],
               ["2026-11-23T08:35:00+01:00", "21,8"]
             ]}
        """.trimIndent()
        val points = LectureJson.chart(json)
        assertEquals(3, points.size)
        // triés du plus ancien au plus récent
        assertEquals(Instant.parse("2026-11-23T07:35:00Z"), points[0].instant)
        assertEquals(21.8, points[0].valeur, 1e-9)
        assertEquals(Instant.parse("2026-11-23T08:20:00Z"), points[1].instant)
        assertEquals(21.4, points[1].valeur, 1e-9)
        assertEquals(21.6, points[2].valeur, 1e-9)
    }

    @Test
    fun chartSansDonnees() {
        assertTrue(LectureJson.chart("""{"data": []}""").isEmpty())
        assertTrue(LectureJson.chart("""{}""").isEmpty())
    }

    @Test
    fun donneesDeConsigne() {
        val json = """
            [{"id": "b", "value": "21", "created_at": "2026-11-23T07:02:11Z"},
             {"id": "a", "value": "19.5", "created_at": "2026-11-20T18:00:00Z"},
             {"id": "c", "value": "", "created_at": "2026-11-19T18:00:00Z"}]
        """.trimIndent()
        val points = LectureJson.donnees(json)
        assertEquals(2, points.size)
        assertEquals(19.5, points[0].valeur, 1e-9)
        assertEquals(21.0, points[1].valeur, 1e-9)
    }

    @Test
    fun dates() {
        val attendu = Instant.parse("2026-11-23T08:20:33Z")
        assertEquals(attendu, LectureJson.date("2026-11-23T08:20:33Z"))
        assertEquals(attendu, LectureJson.date("2026-11-23T08:20:33.000Z"))
        assertEquals(attendu, LectureJson.date("2026-11-23T09:20:33+01:00"))
        assertEquals(attendu, LectureJson.date("2026-11-23 08:20:33"))
        assertNull(LectureJson.date(""))
        assertNull(LectureJson.date(null))
        assertNull(LectureJson.date("hier"))
    }

    @Test
    fun allerRetourDuCache() {
        val points = listOf(
            Point(Instant.parse("2026-11-23T08:20:00Z"), 21.4),
            Point(Instant.parse("2026-11-23T08:25:00Z"), -1.5),
        )
        assertEquals(points, LectureJson.depuisJson(LectureJson.versJson(points)))
    }
}
