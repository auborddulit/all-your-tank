package fr.allyourtank.app

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import kotlin.math.cos
import kotlin.math.sin

/**
 * Le dessin du cadran (un seul code pour l'appli et, plus tard, le widget).
 *
 * Il dessine sur un android.graphics.Canvas : dans Compose avec
 * drawIntoCanvas { it.nativeCanvas }, dans le widget sur un Bitmap.
 *
 * Tout est calculé dans une boîte de 100 × 84 unités, mise à l'échelle de la
 * largeur demandée : centre (50, 52), rayon 40, arc de 240° ouvert vers le bas,
 * de echelleMin (en bas à gauche) à echelleMax (en bas à droite).
 * L'échelle est la même pour toutes les cuves (Réglages).
 */
object DessinCadran {
    /** Proportions de la boîte : hauteur = largeur × 0,84. */
    const val RATIO = 0.84f

    private const val CX = 50f
    private const val CY = 52f
    private const val R = 40f

    /** Épaisseur de l'aiguille (unités) : fine, pour ne pas masquer l'arc de tolérance. */
    private const val EPAISSEUR_AIGUILLE = 2.2f

    /** Les tailles de cadran : épaisseur de l'arc, graduations, valeur au centre. */
    enum class Taille(val epaisseur: Float, val gradueAuDegre: Boolean, val avecValeur: Boolean) {
        GRAND(5f, true, true),    // détail (300 dp)
        MOYEN(6f, false, true),   // accueil (124 dp), widget moyen (92 dp)
        PETIT(8f, false, false),  // widget petit et compact (44 à 46 dp)
    }

    /** Les couleurs utilisées (entiers ARGB, comme android.graphics.Color). */
    data class Couleurs(
        val fond: Int,        // ce qu'il y a derrière le cadran (liseré de l'aiguille)
        val piste: Int,
        val graduation: Int,
        val attenue: Int,
        val encre: Int,
        val accent: Int,
        val alerte: Int,
        val froid: Int,
    )

    private val moyen: Typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)

    /** La couleur de l'aiguille et de la valeur ; null = pas d'aiguille (pas de mesure récente). */
    fun couleurAiguille(e: EtatCuve, c: Couleurs): Int? = when {
        e.temp == null || e.ancienne -> null
        e.chaud -> c.alerte
        e.froid -> c.froid
        else -> c.encre
    }

    /**
     * Dessine le cadran en haut à gauche du canvas, sur « largeur » pixels
     * (hauteur = largeur × RATIO).
     */
    fun dessiner(
        canvas: Canvas,
        largeur: Float,
        e: EtatCuve,
        mini: Double,
        maxi: Double,
        c: Couleurs,
        taille: Taille,
    ) {
        // Pinceaux créés à chaque dessin : l'appli et le widget peuvent dessiner en même temps
        val trait = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
        }
        val texte = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            fontFeatureSettings = "tnum"   // chiffres de même largeur
        }
        val rect = RectF()

        val k = largeur / 100f   // unités → pixels
        canvas.save()
        canvas.scale(k, k)

        // Angle Android (degrés, sens des aiguilles d'une montre) d'une température
        fun angleEcran(v: Double): Float = -GeometrieCadran.angle(v, mini, maxi).toFloat()
        rect.set(CX - R, CY - R, CX + R, CY + R)

        // 1. La piste : l'arc complet
        trait.strokeWidth = taille.epaisseur
        trait.color = c.piste
        canvas.drawArc(rect, -GeometrieCadran.DEBUT.toFloat(), GeometrieCadran.ARC.toFloat(), false, trait)

        // 2. L'arc de tolérance
        if (e.cible != null && e.fourchette != null) {
            val debut = angleEcran(e.cible - e.fourchette)
            val fin = angleEcran(e.cible + e.fourchette)
            trait.color = c.accent
            trait.strokeCap = Paint.Cap.BUTT
            canvas.drawArc(rect, debut, (fin - debut).coerceAtLeast(1f), false, trait)
            trait.strokeCap = Paint.Cap.ROUND
        }

        // 3. Les graduations, à l'intérieur de l'arc
        val interieur = R - taille.epaisseur / 2f - 1.5f
        trait.color = c.graduation
        val pas = if (taille.gradueAuDegre) 1 else 5
        var degre = Math.ceil(mini / pas).toInt() * pas
        while (degre <= maxi) {
            val longue = !taille.gradueAuDegre || degre % 5 == 0
            val longueur = if (longue) 3.5f else 2f
            trait.strokeWidth = if (longue) 0.9f else 0.6f
            val a = Math.toRadians(GeometrieCadran.angle(degre.toDouble(), mini, maxi))
            ligne(canvas, trait, a, interieur - longueur, interieur)
            // Les nombres tous les 10 °C (grand cadran)
            if (taille.gradueAuDegre && degre % 10 == 0) {
                texte.textSize = 5.5f
                texte.typeface = Typeface.DEFAULT
                texte.color = c.attenue
                val r = interieur - 9f
                canvas.drawText(
                    degre.toString(),
                    CX + r * cos(a).toFloat(),
                    CY - r * sin(a).toFloat() + 2f,
                    texte,
                )
            }
            degre += pas
        }

        // 4. L'aiguille, avec un liseré couleur du fond pour la détacher de l'arc
        val couleur = couleurAiguille(e, c)
        if (couleur != null && e.temp != null) {
            val a = Math.toRadians(GeometrieCadran.angle(e.temp, mini, maxi))
            trait.strokeWidth = EPAISSEUR_AIGUILLE + 2f
            trait.color = c.fond
            ligne(canvas, trait, a, R - 8f, R + 7f)
            trait.strokeWidth = EPAISSEUR_AIGUILLE
            trait.color = couleur
            ligne(canvas, trait, a, R - 8f, R + 7f)
        }

        // 5. La valeur au centre et « °C » dessous
        if (taille.avecValeur) {
            texte.color = couleur ?: c.attenue
            texte.typeface = moyen
            texte.textSize = 24f
            val valeur = e.temp?.let { Format.temp(it) } ?: "—"
            canvas.drawText(valeur, CX, CY + 5f, texte)
            texte.typeface = Typeface.DEFAULT
            texte.textSize = 8f
            canvas.drawText("°C", CX, CY + 19f, texte)
        }

        canvas.restore()
    }

    /** Un trait le long d'un rayon, de r1 à r2 (angle a en radians, sens des maths). */
    private fun ligne(canvas: Canvas, trait: Paint, a: Double, r1: Float, r2: Float) {
        val cosA = cos(a).toFloat()
        val sinA = sin(a).toFloat()
        canvas.drawLine(CX + r1 * cosA, CY - r1 * sinA, CX + r2 * cosA, CY - r2 * sinA, trait)
    }
}
