package fr.allyourtank.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import fr.allyourtank.app.Pauses
import fr.allyourtank.app.R
import fr.allyourtank.app.TextesCuves
import io.github.auborddulit.kit.Aide
import io.github.auborddulit.kit.Carte
import io.github.auborddulit.kit.Kit
import io.github.auborddulit.kit.LigneReglage
import io.github.auborddulit.kit.Separateur
import io.github.auborddulit.kit.base.R as KitR
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime

/*
 * La feuille « Mettre en pause », qui monte du bas : des durées en un geste,
 * ou une date et une heure précises. La pause commence dès qu'on a choisi.
 * Et le bandeau de l'accueil, qui rappelle que tout est en pause.
 */

/** La cloche des alertes, au trait comme les icônes du kit ; barrée quand elles sont en pause. */
object IconesAlertes {
    private const val CLOCHE = "M6 16.5V11a6 6 0 0 1 12 0v5.5l1.5 1.5h-15zM10 20.8a2.2 2.2 0 0 0 4 0"
    val Cloche: ImageVector by lazy { icone("Cloche", CLOCHE) }
    val ClocheBarree: ImageVector by lazy { icone("ClocheBarree", CLOCHE, "M3.5 3.5l17 17") }

    private fun icone(nom: String, vararg chemins: String): ImageVector =
        ImageVector.Builder(nom, 24.dp, 24.dp, 24f, 24f).apply {
            chemins.forEach { d ->
                addPath(
                    pathData = addPathNodes(d),
                    stroke = SolidColor(Color.Black),
                    strokeLineWidth = 1.8f,
                    strokeLineCap = StrokeCap.Round,
                    strokeLineJoin = StrokeJoin.Round,
                )
            }
        }.build()
}

/** nomCuve : la cuve visée, ou null pour toutes les alertes. onChoisir reçoit l'heure de fin, en millisecondes. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PauseFeuille(
    nomCuve: String?,
    onChoisir: (fin: Long) -> Unit,
    onFermer: () -> Unit,
) {
    val c = couleurs()
    val etatFeuille = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val portee = rememberCoroutineScope()
    var choixPrecis by rememberSaveable { mutableStateOf(false) }

    fun choisir(fin: Long) {
        onChoisir(fin)
        portee.launch { etatFeuille.hide() }.invokeOnCompletion { onFermer() }
    }

    ModalBottomSheet(
        onDismissRequest = onFermer,
        sheetState = etatFeuille,
        containerColor = c.fond,
        contentColor = c.encre,
    ) {
        PauseContenu(nomCuve, onChoisir = { choisir(it) }, onChoixPrecis = { choixPrecis = true })
    }

    if (choixPrecis) {
        ChoixDateHeure(
            onValider = { fin ->
                choixPrecis = false
                choisir(fin)
            },
            onAnnuler = { choixPrecis = false },
        )
    }
}

/** Le contenu de la feuille : titre, durées, choix précis, et ce que fait la pause. */
@Composable
fun PauseContenu(nomCuve: String?, onChoisir: (fin: Long) -> Unit, onChoixPrecis: () -> Unit) {
    val c = couleurs()
    val ouverture = remember { ZonedDateTime.now() }
    val demain = Pauses.demainMatin(ouverture)
    Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(bottom = 16.dp),
    ) {
        Text(stringResource(R.string.pause_titre), style = MaterialTheme.typography.titleLarge)
        Text(
            if (nomCuve == null) stringResource(R.string.pause_pour_tout) else stringResource(R.string.pause_pour_cuve, TextesCuves.deNom(nomCuve)),
            style = MaterialTheme.typography.bodyMedium,
            color = c.attenue,
            modifier = Modifier.padding(top = 2.dp),
        )
        Spacer(Modifier.height(14.dp))
        Carte(interieur = PaddingValues(0.dp), espacement = 0.dp) {
            Pauses.DUREES_HEURES.forEach { heures ->
                val fin = ouverture.plusHours(heures.toLong()).toInstant().toEpochMilli()
                LigneReglage(
                    pluralStringResource(R.plurals.pause_heures, heures, heures),
                    valeur = Pauses.jusqua(fin, ouverture.toInstant()),
                    // Compté à partir du geste, pas de l'ouverture de la feuille
                    onClick = { onChoisir(System.currentTimeMillis() + heures * Pauses.HEURE_MS) },
                    chevron = false,
                )
                Separateur()
            }
            val finDemain = demain.toInstant().toEpochMilli()
            LigneReglage(
                stringResource(R.string.pause_demain_matin),
                valeur = Pauses.jusqua(finDemain, ouverture.toInstant()),
                onClick = { onChoisir(finDemain) },
                chevron = false,
            )
            Separateur()
            LigneReglage(stringResource(R.string.pause_choix_precis), onClick = onChoixPrecis)
        }
        Aide(stringResource(R.string.pause_aide), Modifier.padding(start = 4.dp, end = 4.dp, top = 12.dp))
    }
}

/** Le jour (calendrier), puis l'heure. Une heure déjà passée ne peut pas être validée. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChoixDateHeure(onValider: (fin: Long) -> Unit, onAnnuler: () -> Unit) {
    val k = Kit.couleurs
    val zone = remember { ZoneId.systemDefault() }
    val aujourdhui = remember { LocalDate.now(zone) }
    // Proposé au départ : dans une heure, à l'heure ronde (donc demain s'il est plus de 23 h)
    val propose = remember { ZonedDateTime.now(zone).plusHours(1) }
    var heureDemandee by rememberSaveable { mutableStateOf(false) }

    // Le calendrier compte les jours à minuit UTC
    val minuitUtc = aujourdhui.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    val date = rememberDatePickerState(
        initialSelectedDateMillis = propose.toLocalDate().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        yearRange = aujourdhui.year..aujourdhui.year + 1,
        selectableDates = remember {
            object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis >= minuitUtc
            }
        },
    )
    val heure = rememberTimePickerState(
        initialHour = propose.hour,
        initialMinute = 0,
        is24Hour = true,
    )

    if (!heureDemandee) {
        DatePickerDialog(
            onDismissRequest = onAnnuler,
            confirmButton = {
                TextButton(onClick = { heureDemandee = true }, enabled = date.selectedDateMillis != null) {
                    Text(stringResource(R.string.pause_suivant), fontWeight = FontWeight.Medium)
                }
            },
            dismissButton = {
                TextButton(onClick = onAnnuler) { Text(stringResource(KitR.string.kit_annuler)) }
            },
        ) {
            DatePicker(date, modifier = Modifier.verticalScroll(rememberScrollState()))
        }
    } else {
        val jour = date.selectedDateMillis?.let { Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate() } ?: aujourdhui
        val fin = jour.atTime(heure.hour, heure.minute).atZone(zone).toInstant()
        val maintenant = Instant.now()
        val passee = !fin.isAfter(maintenant)
        AlertDialog(
            onDismissRequest = onAnnuler,
            containerColor = k.fond,
            title = { Text(stringResource(R.string.pause_quelle_heure)) },
            text = {
                Column(
                    Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    TimePicker(heure)
                    Text(
                        if (passee) stringResource(R.string.pause_heure_passee)
                        else stringResource(R.string.pause_resume, Pauses.jusqua(fin.toEpochMilli(), maintenant, zone)),
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (passee) k.erreur else k.texteSecondaire,
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { if (fin.isAfter(Instant.now())) onValider(fin.toEpochMilli()) },
                    enabled = !passee,
                ) {
                    Text(stringResource(R.string.pause_titre), fontWeight = FontWeight.Medium)
                }
            },
            dismissButton = {
                TextButton(onClick = { heureDemandee = false }) { Text(stringResource(KitR.string.kit_retour)) }
            },
        )
    }
}

/** Sous l'en-tête de l'accueil : « Alertes en pause jusqu'à 18 h 30 · Réactiver ». */
@Composable
fun BandeauPause(texte: String, onReactiver: () -> Unit, modifier: Modifier = Modifier) {
    val k = Kit.couleurs
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(k.accentDoux)
            .heightIn(min = 52.dp)
            .padding(start = 14.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(IconesAlertes.ClocheBarree, contentDescription = null, tint = k.texteAccentDoux, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(10.dp))
        Text(texte, style = MaterialTheme.typography.bodyMedium, color = k.texteAccentDoux, modifier = Modifier.weight(1f))
        TextButton(onClick = onReactiver) {
            Text(stringResource(R.string.pause_reactiver), color = k.texteAccentDoux, fontWeight = FontWeight.Bold)
        }
    }
}
