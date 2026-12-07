package fr.allyourtank.app

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.Typeface
import kotlin.math.cos
import kotlin.math.sin

/**
 * Le dessin du cadran (un seul code pour l'appli et le widget).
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
    const val RATIO = DessinCadranRatio.RATIO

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

    /**
     * Les couches du cadran, pour le widget : chacune est dessinée en blanc
     * sur sa propre image, que le widget teinte ensuite en couleur claire ou
     * sombre selon le mode du téléphone.
     */
    enum class Calque { PISTE, GRADUATIONS, TOLERANCE, AIGUILLE }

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
        ombre: Boolean = false,   // widget sans fond : légère ombre pour se lire sur le fond d'écran
    ) = dessinerCalques(canvas, largeur, e, mini, maxi, c, taille, ombre, Calque.values().toSet())

    /**
     * Dessine une seule couche du cadran, en blanc, sur un canvas d'image
     * (Bitmap) transparent. Autour de l'aiguille, les autres couches sont
     * effacées : c'est le liseré, qui laisse voir le fond du widget.
     */
    fun dessinerCalque(
        canvas: Canvas,
        largeur: Float,
        e: EtatCuve,
        mini: Double,
        maxi: Double,
        taille: Taille,
        calque: Calque,
    ) {
        val b = Color.WHITE
        val blanc = Couleurs(Color.TRANSPARENT, b, b, b, b, b, b, b)
        dessinerCalques(canvas, largeur, e, mini, maxi, blanc, taille, false, setOf(calque))
    }

    /**
     * Le dessin lui-même, couche par couche. Si c.fond est transparent (image
     * du widget), le liseré de l'aiguille efface ce qui est dessous au lieu
     * de le peindre.
     */
    private fun dessinerCalques(
        canvas: Canvas,
        largeur: Float,
        e: EtatCuve,
        mini: Double,
        maxi: Double,
        c: Couleurs,
        taille: Taille,
        ombre: Boolean,
        calques: Set<Calque>,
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
        if (ombre) {
            // L'ombre est donnée en unités : elle grandit avec le cadran
            trait.setShadowLayer(1.6f, 0f, 0.6f, 0x99000000.toInt())
            texte.setShadowLayer(1.6f, 0f, 0.6f, 0x99000000.toInt())
        }
        val rect = RectF()

        val k = largeur / 100f   // unités → pixels
        canvas.save()
        canvas.scale(k, k)

        // Angle Android (degrés, sens des aiguilles d'une montre) d'une température
        fun angleEcran(v: Double): Float = -GeometrieCadran.angle(v, mini, maxi).toFloat()
        rect.set(CX - R, CY - R, CX + R, CY + R)

        // 1. La piste : l'arc complet
        if (Calque.PISTE in calques) {
            trait.strokeWidth = taille.epaisseur
            trait.color = c.piste
            canvas.drawArc(rect, -GeometrieCadran.DEBUT.toFloat(), GeometrieCadran.ARC.toFloat(), false, trait)
        }

        // 2. L'arc de tolérance
        // (pas d'arc pour une cuve non surveillée : tolérance grande ouverte)
        if (Calque.TOLERANCE in calques && e.cible != null && e.fourchette != null && e.surveillee) {
            trait.strokeWidth = taille.epaisseur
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
        while (Calque.GRADUATIONS in calques && degre <= maxi) {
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
            if (Color.alpha(c.fond) == 0) {
                // Image sans fond : on efface autour de l'aiguille (sans ombre)
                val gomme = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeCap = Paint.Cap.ROUND
                    strokeWidth = EPAISSEUR_AIGUILLE + 2f
                    xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
                }
                ligne(canvas, gomme, a, R - 8f, R + 7f)
            } else if (Calque.AIGUILLE in calques) {
                trait.strokeWidth = EPAISSEUR_AIGUILLE + 2f
                trait.color = c.fond
                ligne(canvas, trait, a, R - 8f, R + 7f)
            }
            if (Calque.AIGUILLE in calques) {
                trait.strokeWidth = EPAISSEUR_AIGUILLE
                trait.color = couleur
                ligne(canvas, trait, a, R - 8f, R + 7f)
            }
        }

        // 5. La valeur au centre et « °C » dessous (même couche que l'aiguille)
        if (Calque.AIGUILLE in calques && taille.avecValeur) {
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
