package fr.allyourtank.app

import kotlin.math.abs
import kotlin.math.pow

/*
 * La couleur « Perso » d'une cuve du widget : une teinte (0 à 360°) choisie
 * par l'utilisateur, dont on tire une version foncée pour le thème clair et
 * une version claire pour le thème sombre, toujours lisibles (contraste d'au
 * moins 4,5 contre le fond des cartes du kit).
 * Rien d'Android ici : testé sur l'ordinateur (voir src/test).
 */
object CouleurPerso {
    /** Fond des cartes du kit (kit_carte), en clair et en sombre. */
    private const val CARTE_CLAIRE = 0xFFF3F3F3.toInt()
    private const val CARTE_SOMBRE = 0xFF161616.toInt()

    const val CONTRASTE_MINI = 4.5

    /** La version pour le thème clair (foncée) ou sombre (claire), en ARGB. */
    fun teinte(teinte: Float, sombre: Boolean): Int {
        val h = ((teinte % 360f) + 360f) % 360f
        val fond = if (sombre) CARTE_SOMBRE else CARTE_CLAIRE
        var l = if (sombre) 0.65f else 0.45f
        var c = hsl(h, 0.6f, l)
        // On fonce (thème clair) ou on éclaircit (thème sombre) jusqu'à être lisible
        while (contraste(c, fond) < CONTRASTE_MINI && l in 0.02f..0.98f) {
            l += if (sombre) 0.02f else -0.02f
            c = hsl(h, 0.6f, l)
        }
        return c
    }

    /** Une couleur TSL (teinte 0–360, saturation et luminosité 0–1) en ARGB opaque. */
    fun hsl(h: Float, s: Float, l: Float): Int {
        val c = (1 - abs(2 * l - 1)) * s
        val x = c * (1 - abs((h / 60f) % 2 - 1))
        val m = l - c / 2
        val (r, g, b) = when {
            h < 60 -> Triple(c, x, 0f)
            h < 120 -> Triple(x, c, 0f)
            h < 180 -> Triple(0f, c, x)
            h < 240 -> Triple(0f, x, c)
            h < 300 -> Triple(x, 0f, c)
            else -> Triple(c, 0f, x)
        }
        fun canal(v: Float) = ((v + m) * 255f).toInt().coerceIn(0, 255)
        return (0xFF shl 24) or (canal(r) shl 16) or (canal(g) shl 8) or canal(b)
    }

    /** Le contraste entre deux couleurs (règles WCAG), de 1 à 21. */
    fun contraste(a: Int, b: Int): Double {
        val la = luminance(a)
        val lb = luminance(b)
        return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
    }

    private fun luminance(c: Int): Double {
        fun lin(v: Int): Double {
            val s = v / 255.0
            return if (s <= 0.03928) s / 12.92 else ((s + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * lin((c shr 16) and 0xFF) + 0.7152 * lin((c shr 8) and 0xFF) + 0.0722 * lin(c and 0xFF)
    }
}
