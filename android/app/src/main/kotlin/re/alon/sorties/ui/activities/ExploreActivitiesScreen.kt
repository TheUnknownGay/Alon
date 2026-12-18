package re.alon.sorties.ui.activities

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil3.compose.AsyncImage
import org.osmdroid.util.GeoPoint
import re.alon.sorties.domain.model.ActivityCategory
import re.alon.sorties.domain.model.ActivityFilter
import re.alon.sorties.domain.model.ActivityOuting
import re.alon.sorties.domain.model.BudgetFilterOption
import re.alon.sorties.domain.model.DateFilterOption
import re.alon.sorties.domain.model.GeoUtils
import re.alon.sorties.domain.model.ReunionCommune
import re.alon.sorties.ui.map.ReunionOsmMap
import re.alon.sorties.ui.map.readLastKnownDeviceLocation
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class ExploreViewMode { LIST, MAP }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExploreActivitiesScreen(
    activities: List<ActivityOuting>,
    filter: ActivityFilter,
    favoriteIds: Set<String>,
    onFilterChange: ((ActivityFilter) -> ActivityFilter) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onOpenActivity: (String) -> Unit
) {
    val context = LocalContext.current
    var viewMode by remember { mutableStateOf(ExploreViewMode.LIST) }
    var showCommuneMenu by remember { mutableStateOf(false) }
    var showCategoryMenu by remember { mutableStateOf(false) }
    var selectedMapOuting by remember { mutableStateOf<ActivityOuting?>(null) }
    var focusPoint by remember {
        mutableStateOf(GeoPoint(GeoUtils.REUNION_CENTER_LAT, GeoUtils.REUNION_CENTER_LNG))
    }
    var userLocation by remember { mutableStateOf<GeoPoint?>(null) }

    val locationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            readLastKnownDeviceLocation(context)?.let { loc ->
                userLocation = loc
                focusPoint = loc
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            OutlinedTextField(
                value = filter.query,
                onValueChange = { text ->
                    onFilterChange { it.copy(query = text) }
                    GeoUtils.findDestinationSuggestion(text)?.let { matchedCommune ->
                        focusPoint = GeoPoint(matchedCommune.centerLat, matchedCommune.centerLng)
                    }
                },
                placeholder = { Text("Rechercher une sortie, commune, lieu...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(8.dp))

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = viewMode == ExploreViewMode.LIST,
                    onClick = { viewMode = ExploreViewMode.LIST },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    icon = { Icon(Icons.AutoMirrored.Rounded.List, contentDescription = null) }
                ) {
                    Text("Liste (${activities.size})")
                }
                SegmentedButton(
                    selected = viewMode == ExploreViewMode.MAP,
                    onClick = { viewMode = ExploreViewMode.MAP },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    icon = { Icon(Icons.Rounded.Map, contentDescription = null) }
                ) {
                    Text("Carte OSM")
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box {
                    FilterChip(
                        selected = filter.commune != null,
                        onClick = { showCommuneMenu = true },
                        label = { Text(filter.commune ?: "Toutes communes") }
                    )
                    DropdownMenu(
                        expanded = showCommuneMenu,
                        onDismissRequest = { showCommuneMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Toutes communes") },
                            onClick = {
                                onFilterChange { it.copy(commune = null) }
                                focusPoint = GeoPoint(GeoUtils.REUNION_CENTER_LAT, GeoUtils.REUNION_CENTER_LNG)
                                showCommuneMenu = false
                            }
                        )
                        ReunionCommune.entries.forEach { commune ->
                            DropdownMenuItem(
                                text = { Text("${commune.displayName} (${commune.sector})") },
                                onClick = {
                                    onFilterChange { it.copy(commune = commune.displayName) }
                                    focusPoint = GeoPoint(commune.centerLat, commune.centerLng)
                                    showCommuneMenu = false
                                }
                            )
                        }
                    }
                }

                Box {
                    FilterChip(
                        selected = filter.category != null,
                        onClick = { showCategoryMenu = true },
                        label = { Text(filter.category?.labelFr ?: "Catégorie") }
                    )
                    DropdownMenu(
                        expanded = showCategoryMenu,
                        onDismissRequest = { showCategoryMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Toutes catégories") },
                            onClick = {
                                onFilterChange { it.copy(category = null) }
                                showCategoryMenu = false
                            }
                        )
                        ActivityCategory.entries.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat.labelFr) },
                                onClick = {
                                    onFilterChange { it.copy(category = cat) }
                                    showCategoryMenu = false
                                }
                            )
                        }
                    }
                }

                DateFilterOption.entries.forEach { option ->
                    if (option != DateFilterOption.ALL) {
                        FilterChip(
                            selected = filter.dateOption == option,
                            onClick = {
                                onFilterChange {
                                    it.copy(
                                        dateOption = if (it.dateOption == option) DateFilterOption.ALL else option
                                    )
                                }
                            },
                            label = { Text(option.labelFr) }
                        )
                    }
                }

                BudgetFilterOption.entries.forEach { option ->
                    if (option != BudgetFilterOption.ALL) {
                        FilterChip(
                            selected = filter.budgetOption == option,
                            onClick = {
                                onFilterChange {
                                    it.copy(
                                        budgetOption = if (it.budgetOption == option) BudgetFilterOption.ALL else option
                                    )
                                }
                            },
                            label = { Text(option.labelFr) }
                        )
                    }
                }

                FilterChip(
                    selected = filter.favoritesOnly,
                    onClick = { onFilterChange { it.copy(favoritesOnly = !it.favoritesOnly) } },
                    label = { Text("Favoris") }
                )
            }
        }

        if (viewMode == ExploreViewMode.LIST) {
            if (activities.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Aucune sortie correspondante", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Essayez d'élargir vos filtres ou publiez la première sortie dans cette commune.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextButton(onClick = { onFilterChange { ActivityFilter() } }) {
                        Text("Réinitialiser les filtres")
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(activities, key = { it.id }) { outing ->
                        ActivitySummaryCard(
                            outing = outing,
                            isFavorite = favoriteIds.contains(outing.id),
                            userLocation = userLocation,
                            onToggleFavorite = { onToggleFavorite(outing.id) },
                            onClick = { onOpenActivity(outing.id) }
                        )
                    }
                    item { Spacer(modifier = Modifier.height(16.dp)) }
                }
            }
        } else {
            Box(modifier = Modifier.fillMaxSize()) {
                ReunionOsmMap(
                    activities = activities,
                    focusPoint = focusPoint,
                    userLocation = userLocation,
                    onActivitySelected = { selectedMapOuting = it },
                    onRequestLocation = {
                        val hasPerm = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                        ) == PackageManager.PERMISSION_GRANTED
                        if (hasPerm) {
                            readLastKnownDeviceLocation(context)?.let { loc ->
                                userLocation = loc
                                focusPoint = loc
                            }
                        } else {
                            locationLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_COARSE_LOCATION,
                                    Manifest.permission.ACCESS_FINE_LOCATION
                                )
                            )
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )

                selectedMapOuting?.let { outing ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 84.dp, bottom = 16.dp)
                            .clickable { onOpenActivity(outing.id) }
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = outing.title,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${outing.commune} • ${outing.meetingPlace}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Voir les détails et participer →",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ActivitySummaryCard(
    outing: ActivityOuting,
    isFavorite: Boolean,
    userLocation: GeoPoint?,
    onToggleFavorite: () -> Unit,
    onClick: () -> Unit
) {
    val dateFormat = remember { SimpleDateFormat("EEE d MMM • HH:mm", Locale.FRENCH) }
    val distanceLabel = userLocation?.let { loc ->
        val km = GeoUtils.distanceKm(loc.latitude, loc.longitude, outing.latitude, outing.longitude)
        " • ${GeoUtils.formatDistanceKm(km)}"
    }.orEmpty()

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Column {
            if (outing.coverImageUrl.isNotBlank()) {
                AsyncImage(
                    model = outing.coverImageUrl,
                    contentDescription = outing.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                )
            }
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = MaterialTheme.shapes.small
                    ) {
                        Text(
                            text = outing.category.labelFr,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    IconButton(onClick = onToggleFavorite) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                            contentDescription = "Favori",
                            tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Text(
                    text = outing.title,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = dateFormat.format(Date(outing.startTimeEpochMs)),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Place,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${outing.commune} — ${outing.meetingPlace}$distanceLabel",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val budgetText = if (outing.estimatedBudgetEur <= 0.0) {
                        "Gratuit"
                    } else {
                        "${outing.estimatedBudgetEur.toInt()} € est."
                    }
                    Text(
                        text = budgetText,
                        style = MaterialTheme.typography.labelMedium
                    )
                    Text(
                        text = "${outing.acceptedCount}/${outing.maxParticipants} participants (${outing.status.labelFr})",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        }
    }
}
