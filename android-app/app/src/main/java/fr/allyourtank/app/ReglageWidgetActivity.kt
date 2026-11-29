package fr.allyourtank.app

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/**
 * Écran qui s'ouvre quand on pose le widget sur l'écran d'accueil
 * (et ensuite par appui long sur le widget, puis le crayon) :
 * on choisit le fond et la couleur, avec un aperçu, puis « Ajouter ».
 */
class ReglageWidgetActivity : Base() {
    private var id = AppWidgetManager.INVALID_APPWIDGET_ID
    private lateinit var fond: Apparence.Fond
    private var couleur: String? = null
    private lateinit var cadreApercu: FrameLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        id = intent?.extras?.getInt(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
            ?: AppWidgetManager.INVALID_APPWIDGET_ID
        // Si on quitte sans valider, Android n'ajoute pas le widget
        setResult(RESULT_CANCELED, resultat())
        if (id == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }
        val dejaRegle = getSharedPreferences("apparence", MODE_PRIVATE).contains("fond_$id")
        fond = Apparence.fondWidget(this, id)
        couleur = Apparence.couleurWidget(this, id)
        construire(dejaRegle)
    }

    private fun resultat() = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun construire(dejaRegle: Boolean) {
        val p = Palette.actuelle(this)
        val colonne = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(16), dp(20), dp(28))
        }
        colonne.addView(TextView(this).apply {
            text = if (dejaRegle) "Widget" else "Nouveau widget"
            textSize = 26f
            setTextColor(p.encre)
            setTypeface(typeface, android.graphics.Typeface.BOLD)
        })

        // Aperçu, posé sur un faux fond d'écran pour voir la transparence
        cadreApercu = FrameLayout(this).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(0xFF5B6B7A.toInt(), 0xFF2E3A46.toInt(), 0xFF8A7560.toInt()),
            ).apply { cornerRadius = dp(18).toFloat() }
            setPadding(dp(14), dp(18), dp(14), dp(18))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT,
            ).apply { topMargin = dp(16) }
        }
        colonne.addView(cadreApercu)

        colonne.addView(Choix.titre(this, "FOND", p))
        val fonds = Apparence.Fond.values()
        colonne.addView(Choix.segments(this, listOf("Opaque", "Semi-transparent", "Transparent"),
            fonds.indexOf(fond), p) { i ->
            fond = fonds[i]
            apercu()
        })

        if (Apparence.couleurTelephoneDispo && Apparence.couleur(this) != Apparence.TELEPHONE) {
            colonne.addView(Choix.titre(this, "COULEUR", p))
            val options = listOf(null, Apparence.TELEPHONE)
            colonne.addView(Choix.segments(this, listOf("Comme l'appli", "Couleur du téléphone"),
                options.indexOf(couleur).coerceAtLeast(0), p) { i ->
                couleur = options[i]
                apercu()
            })
        }

        colonne.addView(TextView(this).apply {
            text = "Le thème clair ou sombre suit celui de l'appli (Réglages). Sans fond, les textes sont blancs."
            textSize = 12f
            setTextColor(p.attenue)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT,
            ).apply { topMargin = dp(10) }
        })

        colonne.addView(Button(this).apply {
            text = if (dejaRegle) "Enregistrer" else "Ajouter"
            setAllCaps(false)
            textSize = 16f
            setTextColor(p.surEncre)
            background = GradientDrawable().apply { setColor(p.bande); cornerRadius = dp(24).toFloat() }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(52),
            ).apply { topMargin = dp(24) }
            setOnClickListener { valider() }
        })

        setContentView(ScrollView(this).apply {
            setBackgroundColor(p.fond)
            fitsSystemWindows = true
            addView(colonne)
        })
        apercu()
    }

    /** Redessine l'aperçu avec le fond et la couleur choisis. */
    private fun apercu() {
        cadreApercu.removeAllViews()
        val largeurDp = (resources.displayMetrics.widthPixels / resources.displayMetrics.density - 68f)
            .coerceIn(200f, 360f)
        val hauteurDp = largeurDp * 0.44f
        val vue = runCatching {
            Dessin.apercu(this, fond, couleur, largeurDp, hauteurDp).apply(this, cadreApercu)
        }.getOrNull() ?: return
        cadreApercu.addView(vue, FrameLayout.LayoutParams(dp(largeurDp.toInt()), dp(hauteurDp.toInt()), Gravity.CENTER))
    }

    private fun valider() {
        Apparence.ecrireWidget(this, id, fond, couleur)
        Dessin.mettreAJour(this, id)
        RafraichirWorker.programmer(this)
        RafraichirWorker.maintenant(this)
        setResult(RESULT_OK, resultat())
        finish()
    }
}
