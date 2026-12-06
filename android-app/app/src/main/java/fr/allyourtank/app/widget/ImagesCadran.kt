package fr.allyourtank.app.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Icon
import android.util.LruCache
import fr.allyourtank.app.DessinCadran
import fr.allyourtank.app.EtatCuve
import java.io.ByteArrayOutputStream
import kotlin.math.ceil

/**
 * Les images des cadrans du widget (Glance ne sait pas dessiner librement :
 * on lui donne des images toutes faites, dessinées par DessinCadran).
 *
 * Les images sont envoyées à l'écran d'accueil en PNG (Icon) : bien plus
 * léger qu'une image brute, et le widget en contient beaucoup (3 cadrans,
 * 4 couches, une version par taille type).
 * Les dernières images faites sont gardées : tant que rien ne change, on ne
 * les redessine pas.
 */
object ImagesCadran {
    private val memoire = LruCache<String, Icon>(150)

    /** Une couche du cadran, en blanc (le widget la teinte), sur « largeurPx » pixels. */
    fun calque(
        largeurPx: Int,
        e: EtatCuve,
        mini: Double,
        maxi: Double,
        taille: DessinCadran.Taille,
        calque: DessinCadran.Calque,
    ): Icon = garder("$largeurPx/$e/$mini/$maxi/$taille/$calque") {
        dessiner(largeurPx) { canvas ->
            DessinCadran.dessinerCalque(canvas, largeurPx.toFloat(), e, mini, maxi, taille, calque)
        }
    }

    /** Le cadran entier en couleurs, avec une ombre si demandé (widget sans fond). */
    fun complet(
        largeurPx: Int,
        e: EtatCuve,
        mini: Double,
        maxi: Double,
        c: DessinCadran.Couleurs,
        taille: DessinCadran.Taille,
        ombre: Boolean,
    ): Icon = garder("$largeurPx/$e/$mini/$maxi/$taille/$c/$ombre") {
        dessiner(largeurPx) { canvas ->
            DessinCadran.dessiner(canvas, largeurPx.toFloat(), e, mini, maxi, c, taille, ombre)
        }
    }

    /** Le cadran entier en couleurs, en image (aperçu de l'écran du widget). */
    fun image(
        largeurPx: Int,
        e: EtatCuve,
        mini: Double,
        maxi: Double,
        c: DessinCadran.Couleurs,
        taille: DessinCadran.Taille,
        ombre: Boolean,
    ): Bitmap = bitmap(largeurPx) { canvas ->
        DessinCadran.dessiner(canvas, largeurPx.toFloat(), e, mini, maxi, c, taille, ombre)
    }

    private fun garder(cle: String, faire: () -> Icon): Icon =
        memoire.get(cle) ?: faire().also { memoire.put(cle, it) }

    private fun bitmap(largeurPx: Int, dessin: (Canvas) -> Unit): Bitmap {
        val l = largeurPx.coerceAtLeast(1)
        val h = ceil(l * DessinCadran.RATIO).toInt().coerceAtLeast(1)
        val b = Bitmap.createBitmap(l, h, Bitmap.Config.ARGB_8888)
        dessin(Canvas(b))
        return b
    }

    private fun dessiner(largeurPx: Int, dessin: (Canvas) -> Unit): Icon {
        val b = bitmap(largeurPx, dessin)
        val png = ByteArrayOutputStream().use {
            b.compress(Bitmap.CompressFormat.PNG, 100, it)
            it.toByteArray()
        }
        b.recycle()
        return Icon.createWithData(png, 0, png.size)
    }
}
