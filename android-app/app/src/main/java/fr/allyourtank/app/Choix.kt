package fr.allyourtank.app

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView

/**
 * Petites briques d'interface construites en code, aux couleurs de l'appli :
 * titres de section, boutons « segmentés » (un seul choix parmi plusieurs)
 * et pastilles de couleur.
 */
object Choix {
    private fun dp(ctx: Context, v: Int) = (v * ctx.resources.displayMetrics.density).toInt()

    fun titre(ctx: Context, texte: String, p: Palette, haut: Int = 22): TextView = TextView(ctx).apply {
        text = texte
        textSize = 13f
        setTextColor(p.attenue)
        setTypeface(typeface, android.graphics.Typeface.BOLD)
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT,
        ).apply { topMargin = dp(ctx, haut) }
    }

    fun libelle(ctx: Context, texte: String, p: Palette, taille: Float = 15f, couleur: Int = p.encre): TextView =
        TextView(ctx).apply {
            text = texte
            textSize = taille
            setTextColor(couleur)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT,
            ).apply { topMargin = dp(ctx, 10) }
        }

    /** Une rangée de boutons dont un seul est choisi ; appelle quandChoisi(i) au toucher. */
    fun segments(
        ctx: Context, options: List<String>, choisi: Int, p: Palette, quandChoisi: (Int) -> Unit,
    ): LinearLayout {
        val rangee = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(dp(ctx, 3), dp(ctx, 3), dp(ctx, 3), dp(ctx, 3))
            background = GradientDrawable().apply { setColor(p.puce); cornerRadius = dp(ctx, 22).toFloat() }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT,
            ).apply { topMargin = dp(ctx, 6) }
        }
        var actuel = choisi
        val boutons = options.mapIndexed { i, o ->
            TextView(ctx).apply {
                text = o
                textSize = 13f
                gravity = Gravity.CENTER
                setPadding(dp(ctx, 4), dp(ctx, 9), dp(ctx, 4), dp(ctx, 9))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                isClickable = true
                rangee.addView(this)
            }
        }
        fun peindre() = boutons.forEachIndexed { i, b ->
            val oui = i == actuel
            b.background = if (oui) GradientDrawable().apply {
                setColor(p.bande); cornerRadius = dp(ctx, 19).toFloat()
            } else null
            b.setTextColor(if (oui) p.surEncre else p.encre)
        }
        boutons.forEachIndexed { i, b ->
            b.setOnClickListener {
                actuel = i
                peindre()
                quandChoisi(i)
            }
        }
        peindre()
        return rangee
    }

    /**
     * Pastilles de couleur sur deux lignes au plus. couleurs : (id, nom, teinte affichée).
     * La pastille choisie est entourée.
     */
    fun pastilles(
        ctx: Context, couleurs: List<Triple<String, String, Int>>, choisie: String, p: Palette,
        quandChoisie: (String) -> Unit,
    ): LinearLayout {
        val bloc = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT,
            ).apply { topMargin = dp(ctx, 8) }
        }
        val parLigne = 4
        val ronds = mutableListOf<Pair<String, FrameLayout>>()
        var ligne: LinearLayout? = null
        couleurs.forEachIndexed { i, (id, nom, teinte) ->
            if (i % parLigne == 0) {
                ligne = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
                bloc.addView(ligne)
            }
            val case = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                setPadding(0, dp(ctx, 6), 0, dp(ctx, 6))
                isClickable = true
                contentDescription = "Couleur $nom"
            }
            val cadre = FrameLayout(ctx).apply {
                layoutParams = LinearLayout.LayoutParams(dp(ctx, 50), dp(ctx, 50))
                setPadding(dp(ctx, 4), dp(ctx, 4), dp(ctx, 4), dp(ctx, 4))
            }
            cadre.addView(View(ctx).apply {
                background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(teinte) }
                layoutParams = FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT,
                )
            })
            case.addView(cadre)
            case.addView(TextView(ctx).apply {
                text = nom
                textSize = 11f
                gravity = Gravity.CENTER
                setTextColor(p.attenue)
            })
            case.setOnClickListener {
                ronds.forEach { (rid, c) -> entourer(ctx, c, rid == id, p) }
                quandChoisie(id)
            }
            ronds += id to cadre
            ligne!!.addView(case)
        }
        // Compléter la dernière ligne pour garder des cases de même largeur
        val reste = (parLigne - couleurs.size % parLigne) % parLigne
        repeat(reste) {
            ligne!!.addView(View(ctx).apply { layoutParams = LinearLayout.LayoutParams(0, 1, 1f) })
        }
        ronds.forEach { (rid, c) -> entourer(ctx, c, rid == choisie, p) }
        return bloc
    }

    private fun entourer(ctx: Context, cadre: FrameLayout, oui: Boolean, p: Palette) {
        cadre.background = if (oui) GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(Color.TRANSPARENT)
            setStroke(dp(ctx, 2), p.encre)
        } else null
    }
}
