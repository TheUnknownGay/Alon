package re.alon.sorties.ui.activities

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import re.alon.sorties.data.repository.ActivityDraft
import re.alon.sorties.domain.model.ActivityCategory
import re.alon.sorties.domain.model.ActivityOuting
import re.alon.sorties.domain.model.ReunionCommune
import re.alon.sorties.ui.map.OsmPointPickerDialog
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateOrEditActivityScreen(
    existingActivity: ActivityOuting? = null,
    defaultCommune: String,
    feedback: ActivitiesUiFeedback,
    onBack: (() -> Unit)? = null,
    onSubmit: (ActivityDraft) -> Unit
) {
    val initialCommune = remember(existingActivity, defaultCommune) {
        ReunionCommune.fromName(existingActivity?.commune ?: defaultCommune) ?: ReunionCommune.SAINT_DENIS
    }
    var title by remember(existingActivity) { mutableStateOf(existingActivity?.title ?: "") }
    var description by remember(existingActivity) { mutableStateOf(existingActivity?.description ?: "") }
    var category by remember(existingActivity) {
        mutableStateOf(existingActivity?.category ?: ActivityCategory.RANDONNEE_NATURE)
    }
    var categoryExpanded by remember { mutableStateOf(false) }
    var coverImageUrl by remember(existingActivity) { mutableStateOf(existingActivity?.coverImageUrl ?: "") }
    var selectedCommune by remember(existingActivity) { mutableStateOf(initialCommune) }
    var communeExpanded by remember { mutableStateOf(false) }
    var meetingPlace by remember(existingActivity) { mutableStateOf(existingActivity?.meetingPlace ?: "") }
    var latitude by remember(existingActivity) {
        mutableDoubleStateOf(existingActivity?.latitude ?: initialCommune.centerLat)
    }
    var longitude by remember(existingActivity) {
        mutableDoubleStateOf(existingActivity?.longitude ?: initialCommune.centerLng)
    }
    var maxParticipantsText by remember(existingActivity) {
        mutableStateOf((existingActivity?.maxParticipants ?: 8).toString())
    }
    var budgetText by remember(existingActivity) {
        mutableStateOf((existingActivity?.estimatedBudgetEur ?: 0.0).toInt().toString())
    }
    var additionalInfo by remember(existingActivity) { mutableStateOf(existingActivity?.additionalInfo ?: "") }
    var conditions by remember(existingActivity) { mutableStateOf(existingActivity?.conditions ?: "") }

    val defaultStart = remember(existingActivity) {
        existingActivity?.startTimeEpochMs ?: (System.currentTimeMillis() + 24L * 3600L * 1000L)
    }
    var selectedDateEpochMs by remember(existingActivity) { mutableLongStateOf(defaultStart) }
    var startHour by remember(existingActivity) {
        mutableStateOf(
            Calendar.getInstance().apply { timeInMillis = defaultStart }.get(Calendar.HOUR_OF_DAY)
                .toString().padStart(2, '0')
        )
    }
    var durationHoursText by remember(existingActivity) {
        mutableStateOf(
            if (existingActivity != null) {
                ((existingActivity.endTimeEpochMs - existingActivity.startTimeEpochMs) / 3_600_000L)
                    .coerceIn(1L, 72L)
                    .toString()
            } else {
                "3"
            }
        )
    }
    val initialMinute = remember(existingActivity) {
        if (existingActivity != null) {
            Calendar.getInstance().apply { timeInMillis = existingActivity.startTimeEpochMs }.get(Calendar.MINUTE)
        } else {
            0
        }
    }
    var showDatePicker by remember { mutableStateOf(false) }
    var showMapPicker by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }

    val dateFormatter = remember { SimpleDateFormat("EEEE d MMMM yyyy", Locale.FRENCH) }

    Scaffold(
        topBar = {
            if (onBack != null) {
                TopAppBar(
                    title = { Text("Modifier la sortie") },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Retour")
                        }
                    }
                )
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (onBack == null) {
                Text("Créer une sortie", style = MaterialTheme.typography.headlineSmall)
                Text(
                    text = "Une conversation de groupe sera automatiquement créée pour cette sortie.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it.take(100) },
                label = { Text("Titre de la sortie") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            ExposedDropdownMenuBox(
                expanded = categoryExpanded,
                onExpandedChange = { categoryExpanded = !categoryExpanded }
            ) {
                OutlinedTextField(
                    value = category.labelFr,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Catégorie") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryExpanded) },
                    modifier = Modifier
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        .fillMaxWidth()
                )
                ExposedDropdownMenu(
                    expanded = categoryExpanded,
                    onDismissRequest = { categoryExpanded = false }
                ) {
                    ActivityCategory.entries.forEach { cat ->
                        DropdownMenuItem(
                            text = { Text(cat.labelFr) },
                            onClick = {
                                category = cat
                                categoryExpanded = false
                            }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = description,
                onValueChange = { description = it.take(2000) },
                label = { Text("Description détaillée (10 caractères min.)") },
                minLines = 3,
                maxLines = 6,
                modifier = Modifier.fillMaxWidth()
            )

            ExposedDropdownMenuBox(
                expanded = communeExpanded,
                onExpandedChange = { communeExpanded = !communeExpanded }
            ) {
                OutlinedTextField(
                    value = selectedCommune.displayName,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Commune (La Réunion)") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = communeExpanded) },
                    modifier = Modifier
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        .fillMaxWidth()
                )
                ExposedDropdownMenu(
                    expanded = communeExpanded,
                    onDismissRequest = { communeExpanded = false }
                ) {
                    ReunionCommune.entries.forEach { commune ->
                        DropdownMenuItem(
                            text = { Text("${commune.displayName} (${commune.sector})") },
                            onClick = {
                                selectedCommune = commune
                                latitude = commune.centerLat
                                longitude = commune.centerLng
                                communeExpanded = false
                            }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = meetingPlace,
                onValueChange = { meetingPlace = it.take(160) },
                label = { Text("Lieu de rendez-vous précis") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedButton(
                onClick = { showMapPicker = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.Map, contentDescription = null)
                Text(
                    text = "  Placer sur la carte OSM (${"%.4f".format(latitude)}, ${"%.4f".format(longitude)})"
                )
            }

            OutlinedButton(
                onClick = { showDatePicker = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Date : ${dateFormatter.format(Date(selectedDateEpochMs))}")
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = startHour,
                    onValueChange = { startHour = it.filter { ch -> ch.isDigit() }.take(2) },
                    label = { Text("Heure début (0-23h)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = durationHoursText,
                    onValueChange = { durationHoursText = it.filter { ch -> ch.isDigit() }.take(2) },
                    label = { Text("Durée (heures)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = maxParticipantsText,
                    onValueChange = { maxParticipantsText = it.filter { ch -> ch.isDigit() }.take(3) },
                    label = { Text("Participants max") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = budgetText,
                    onValueChange = { budgetText = it.filter { ch -> ch.isDigit() }.take(5) },
                    label = { Text("Budget estimatif (€)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = coverImageUrl,
                onValueChange = { coverImageUrl = it.take(500) },
                label = { Text("URL image de couverture (optionnel)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = conditions,
                onValueChange = { conditions = it.take(500) },
                label = { Text("Conditions éventuelles (niveau, matériel...)") },
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = additionalInfo,
                onValueChange = { additionalInfo = it.take(1000) },
                label = { Text("Informations complémentaires") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            val err = localError ?: feedback.error
            if (err != null) {
                Text(text = err, color = MaterialTheme.colorScheme.error)
            }
            feedback.message?.let {
                Text(text = it, color = MaterialTheme.colorScheme.secondary)
            }

            Button(
                onClick = {
                    val hour = startHour.toIntOrNull()?.coerceIn(0, 23) ?: 9
                    val duration = durationHoursText.toIntOrNull()?.coerceIn(1, 72) ?: 2
                    val maxP = maxParticipantsText.toIntOrNull()
                    val budget = budgetText.toDoubleOrNull() ?: 0.0
                    if (maxP == null || maxP !in 2..500) {
                        localError = "Le nombre maximal de participants doit être entre 2 et 500."
                        return@Button
                    }
                    val startCal = Calendar.getInstance().apply {
                        timeInMillis = selectedDateEpochMs
                        set(Calendar.HOUR_OF_DAY, hour)
                        set(Calendar.MINUTE, initialMinute)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }
                    val startMs = startCal.timeInMillis
                    val endMs = startMs + duration * 3600L * 1000L
                    localError = null
                    onSubmit(
                        ActivityDraft(
                            title = title,
                            description = description,
                            category = category,
                            coverImageUrl = coverImageUrl,
                            startTimeEpochMs = startMs,
                            endTimeEpochMs = endMs,
                            commune = selectedCommune.displayName,
                            meetingPlace = meetingPlace,
                            latitude = latitude,
                            longitude = longitude,
                            maxParticipants = maxP,
                            estimatedBudgetEur = budget,
                            additionalInfo = additionalInfo,
                            conditions = conditions
                        )
                    )
                },
                enabled = !feedback.isBusy,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (existingActivity == null) "Publier la sortie" else "Enregistrer les modifications")
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = selectedDateEpochMs)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { selectedDateEpochMs = it }
                        showDatePicker = false
                    }
                ) { Text("Valider") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Annuler") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (showMapPicker) {
        OsmPointPickerDialog(
            initialLat = latitude,
            initialLng = longitude,
            onDismiss = { showMapPicker = false },
            onConfirm = { lat, lng ->
                latitude = lat
                longitude = lng
                showMapPicker = false
            }
        )
    }
}
