package com.dronerange.app.ui

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import com.dronerange.app.R
import com.dronerange.app.data.AppLanguage
import com.dronerange.app.data.AppPreferences
import com.dronerange.app.data.Drone
import com.dronerange.app.data.DroneRepository
import com.dronerange.app.data.GeoMetrics
import com.dronerange.app.data.RangeCalculator
import com.dronerange.app.data.SavedPoint
import java.util.Locale

private enum class Tab { MAP, CATALOG, CALCULATOR }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DroneRangeApp(
    language: AppLanguage,
    onLanguageChange: (AppLanguage) -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { AppPreferences(context) }

    var tab by remember { mutableStateOf(Tab.MAP) }
    var mapLayer by remember { mutableStateOf(MapLayerType.STANDARD) }
    var customDrones by remember { mutableStateOf(prefs.getCustomDrones()) }
    val allDrones = remember(customDrones) { DroneRepository.starterDrones + customDrones }

    val savedDroneId = remember { prefs.getSelectedDroneId() }
    var selectedId by remember {
        mutableLongStateOf(allDrones.firstOrNull { it.id == savedDroneId }?.id ?: allDrones.first().id)
    }
    val selectedDrone = allDrones.firstOrNull { it.id == selectedId } ?: allDrones.first()

    val initialLocation = remember { prefs.getStartLocation() }
    var latitude by remember { mutableDoubleStateOf(initialLocation.first) }
    var longitude by remember { mutableDoubleStateOf(initialLocation.second) }

    var savedPoints by remember { mutableStateOf(prefs.getSavedPoints()) }
    var targetLat by remember { mutableStateOf<Double?>(null) }
    var targetLon by remember { mutableStateOf<Double?>(null) }

    var reserve by remember { mutableFloatStateOf(30f) }
    var wind by remember { mutableFloatStateOf(0f) }

    fun selectDrone(drone: Drone) {
        selectedId = drone.id
        prefs.setSelectedDroneId(drone.id)
    }

    fun updateLocation(lat: Double, lon: Double) {
        latitude = lat
        longitude = lon
        prefs.setStartLocation(lat, lon)
    }

    val onSaveDrone: (Drone, Boolean) -> Unit = { saved, isEdit ->
        val updatedCustom = if (isEdit) {
            customDrones.map { if (it.id == saved.id) saved else it }
        } else {
            customDrones + saved.copy(isCustom = true)
        }
        customDrones = updatedCustom
        prefs.setCustomDrones(updatedCustom)
        selectDrone(saved)
    }

    val onDeleteCustom: (Drone) -> Unit = { target ->
        val updatedCustom = customDrones.filterNot { it.id == target.id }
        customDrones = updatedCustom
        prefs.setCustomDrones(updatedCustom)
        if (selectedId == target.id) {
            selectDrone(DroneRepository.starterDrones.first())
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleLarge)
                        Text(
                            stringResource(R.string.app_subtitle),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                },
                actions = {
                    LanguageSelector(current = language, onSelect = onLanguageChange)
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                NavigationBarItem(
                    selected = tab == Tab.MAP,
                    onClick = { tab = Tab.MAP },
                    icon = { Icon(Icons.Default.Map, null) },
                    label = { Text(stringResource(R.string.tab_map)) }
                )
                NavigationBarItem(
                    selected = tab == Tab.CATALOG,
                    onClick = { tab = Tab.CATALOG },
                    icon = { Icon(Icons.Default.Flight, null) },
                    label = { Text(stringResource(R.string.tab_catalog)) }
                )
                NavigationBarItem(
                    selected = tab == Tab.CALCULATOR,
                    onClick = { tab = Tab.CALCULATOR },
                    icon = { Icon(Icons.Default.Tune, null) },
                    label = { Text(stringResource(R.string.tab_calculator)) }
                )
            }
        }
    ) { padding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            val isTablet = maxWidth >= 840.dp
            val mapCallbacks: @Composable (Modifier) -> Unit = { mod ->
                MapScreen(
                    modifier = mod,
                    drones = allDrones,
                    selected = selectedDrone,
                    latitude = latitude,
                    longitude = longitude,
                    targetLat = targetLat,
                    targetLon = targetLon,
                    onTargetChange = { lat, lon -> targetLat = lat; targetLon = lon },
                    savedPoints = savedPoints,
                    onSavePoint = { name ->
                        val updated = savedPoints + SavedPoint(
                            id = System.currentTimeMillis(),
                            name = name,
                            latitude = latitude,
                            longitude = longitude
                        )
                        savedPoints = updated
                        prefs.setSavedPoints(updated)
                    },
                    onDeletePoint = { pt ->
                        val updated = savedPoints.filterNot { it.id == pt.id }
                        savedPoints = updated
                        prefs.setSavedPoints(updated)
                    },
                    reservePercent = reserve.toInt(),
                    windPenaltyPercent = wind.toInt(),
                    mapLayer = mapLayer,
                    onMapLayerChange = { mapLayer = it },
                    onSelectDrone = ::selectDrone,
                    onLocationChange = ::updateLocation
                )
            }

            if (isTablet) {
                Row(
                    modifier = Modifier.fillMaxSize().padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    mapCallbacks(Modifier.weight(1.35f).fillMaxHeight())
                    Surface(
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        color = MaterialTheme.colorScheme.background
                    ) {
                        when (tab) {
                            Tab.CATALOG -> CatalogContent(
                                drones = allDrones,
                                selected = selectedDrone,
                                onSelect = ::selectDrone,
                                onSaveDrone = onSaveDrone,
                                onDeleteCustom = onDeleteCustom
                            )
                            else -> CalculatorContent(
                                drone = selectedDrone,
                                reserve = reserve,
                                wind = wind,
                                onReserveChange = { reserve = it },
                                onWindChange = { wind = it }
                            )
                        }
                    }
                }
            } else {
                when (tab) {
                    Tab.MAP -> mapCallbacks(Modifier.fillMaxSize().padding(12.dp))
                    Tab.CATALOG -> CatalogContent(
                        modifier = Modifier.padding(12.dp),
                        drones = allDrones,
                        selected = selectedDrone,
                        onSelect = ::selectDrone,
                        onSaveDrone = onSaveDrone,
                        onDeleteCustom = onDeleteCustom
                    )
                    Tab.CALCULATOR -> CalculatorContent(
                        modifier = Modifier.padding(16.dp),
                        drone = selectedDrone,
                        reserve = reserve,
                        wind = wind,
                        onReserveChange = { reserve = it },
                        onWindChange = { wind = it }
                    )
                }
            }
        }
    }
}

@SuppressLint("MissingPermission")
private fun readBestLastLocation(context: Context): Location? {
    val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
    val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
    return providers.mapNotNull { provider ->
        runCatching { manager.getLastKnownLocation(provider) }.getOrNull()
    }.maxByOrNull { it.time }
}

@Composable
private fun LanguageSelector(
    current: AppLanguage,
    onSelect: (AppLanguage) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = Modifier.padding(end = 8.dp)) {
        FilledTonalButton(
            onClick = { expanded = true },
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Icon(Icons.Default.Language, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text(current.tag.uppercase(), style = MaterialTheme.typography.labelLarge)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            AppLanguage.entries.forEach { lang ->
                DropdownMenuItem(
                    text = { Text(lang.label) },
                    onClick = {
                        expanded = false
                        onSelect(lang)
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MapScreen(
    modifier: Modifier,
    drones: List<Drone>,
    selected: Drone,
    latitude: Double,
    longitude: Double,
    targetLat: Double?,
    targetLon: Double?,
    onTargetChange: (Double?, Double?) -> Unit,
    savedPoints: List<SavedPoint>,
    onSavePoint: (String) -> Unit,
    onDeletePoint: (SavedPoint) -> Unit,
    reservePercent: Int,
    windPenaltyPercent: Int,
    mapLayer: MapLayerType,
    onMapLayerChange: (MapLayerType) -> Unit,
    onSelectDrone: (Drone) -> Unit,
    onLocationChange: (Double, Double) -> Unit
) {
    val context = LocalContext.current
    val estimate = RangeCalculator.estimate(
        enduranceMinutes = selected.enduranceMinutes,
        speedKmh = selected.cruiseSpeedKmh,
        reservePercent = reservePercent,
        windPenaltyPercent = windPenaltyPercent
    )
    var dropdownExpanded by remember { mutableStateOf(false) }
    var centerTrigger by remember { mutableIntStateOf(0) }
    var targetMode by remember { mutableStateOf(false) }
    var showPointsDialog by remember { mutableStateOf(false) }
    var newPointName by remember { mutableStateOf("") }

    val gpsUnavailableMsg = stringResource(R.string.gps_unavailable)

    val triggerGpsFix: () -> Unit = {
        val loc = readBestLastLocation(context)
        if (loc != null) {
            onLocationChange(loc.latitude, loc.longitude)
            centerTrigger++
        } else {
            Toast.makeText(context, gpsUnavailableMsg, Toast.LENGTH_SHORT).show()
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            triggerGpsFix()
        } else {
            Toast.makeText(context, gpsUnavailableMsg, Toast.LENGTH_SHORT).show()
        }
    }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .zIndex(2f),
            color = MaterialTheme.colorScheme.background,
            shadowElevation = 4.dp
        ) {
            Row(
                modifier = Modifier.padding(bottom = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ExposedDropdownMenuBox(
                    expanded = dropdownExpanded,
                    onExpandedChange = { dropdownExpanded = it },
                    modifier = Modifier.weight(1.35f)
                ) {
                    Card(
                        modifier = Modifier.menuAnchor().fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(Modifier.padding(12.dp)) {
                            Text(
                                stringResource(R.string.card_model),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    selected.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                            }
                        }
                    }
                    ExposedDropdownMenu(
                        expanded = dropdownExpanded,
                        onDismissRequest = { dropdownExpanded = false }
                    ) {
                        drones.forEach { item ->
                            DropdownMenuItem(
                                text = { Text("${item.name} (${item.manufacturer})") },
                                onClick = {
                                    dropdownExpanded = false
                                    onSelectDrone(item)
                                }
                            )
                        }
                    }
                }
                StatTile(
                    label = stringResource(R.string.card_radius),
                    value = stringResource(R.string.unit_km_short).format(Locale.US, estimate.returnSafeRadiusKm),
                    modifier = Modifier.weight(0.85f)
                )
            }
        }

        OsmMap(
            latitude = latitude,
            longitude = longitude,
            radiusKm = estimate.returnSafeRadiusKm,
            controlRangeKm = selected.controlRangeKm,
            targetLat = targetLat,
            targetLon = targetLon,
            layer = mapLayer,
            onLayerChange = onMapLayerChange,
            centerTrigger = centerTrigger,
            onPointSelected = { lat, lon ->
                if (targetMode) {
                    onTargetChange(lat, lon)
                    targetMode = false
                } else {
                    onLocationChange(lat, lon)
                }
            },
            modifier = Modifier.weight(1f).fillMaxWidth()
        )

        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            stringResource(R.string.start_point_title),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Text(String.format(Locale.US, "%.5f, %.5f", latitude, longitude))
                        Text(
                            stringResource(R.string.zone_center_label).format(Locale.US, latitude, longitude),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                    FilledTonalButton(onClick = { centerTrigger++ }) {
                        Icon(Icons.Default.MyLocation, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.center_on_start))
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        FilterChip(
                            selected = false,
                            onClick = {
                                val fineOk = ContextCompat.checkSelfPermission(
                                    context, Manifest.permission.ACCESS_FINE_LOCATION
                                ) == PackageManager.PERMISSION_GRANTED
                                val coarseOk = ContextCompat.checkSelfPermission(
                                    context, Manifest.permission.ACCESS_COARSE_LOCATION
                                ) == PackageManager.PERMISSION_GRANTED
                                if (fineOk || coarseOk) {
                                    triggerGpsFix()
                                } else {
                                    permissionLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.ACCESS_FINE_LOCATION,
                                            Manifest.permission.ACCESS_COARSE_LOCATION
                                        )
                                    )
                                }
                            },
                            leadingIcon = { Icon(Icons.Default.GpsFixed, null, modifier = Modifier.size(16.dp)) },
                            label = { Text(stringResource(R.string.gps_button)) }
                        )
                    }
                    item {
                        FilterChip(
                            selected = targetMode,
                            onClick = { targetMode = !targetMode },
                            leadingIcon = { Icon(Icons.Default.TrackChanges, null, modifier = Modifier.size(16.dp)) },
                            label = { Text(stringResource(R.string.target_mode)) }
                        )
                    }
                    if (targetLat != null && targetLon != null) {
                        item {
                            FilterChip(
                                selected = false,
                                onClick = { onTargetChange(null, null) },
                                label = { Text(stringResource(R.string.clear_target)) }
                            )
                        }
                    }
                    item {
                        FilterChip(
                            selected = false,
                            onClick = { showPointsDialog = true },
                            leadingIcon = { Icon(Icons.Default.Bookmarks, null, modifier = Modifier.size(16.dp)) },
                            label = { Text("${stringResource(R.string.saved_points)} (${savedPoints.size})") }
                        )
                    }
                }

                if (targetLat != null && targetLon != null) {
                    val dist = GeoMetrics.distanceKm(latitude, longitude, targetLat, targetLon)
                    val bearing = GeoMetrics.bearingDeg(latitude, longitude, targetLat, targetLon)
                    val inRange = dist <= estimate.returnSafeRadiusKm
                    Text(
                        stringResource(R.string.target_info).format(Locale.US, dist, bearing),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        stringResource(if (inRange) R.string.target_in_range else R.string.target_out_of_range),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (inRange) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                    )
                }

                Text(
                    stringResource(R.string.start_point_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    stringResource(R.string.map_disclaimer),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    if (showPointsDialog) {
        AlertDialog(
            onDismissRequest = { showPointsDialog = false },
            title = { Text(stringResource(R.string.saved_points)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(
                            value = newPointName,
                            onValueChange = { newPointName = it },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            label = { Text(stringResource(R.string.point_name_hint)) }
                        )
                        Button(
                            onClick = {
                                val title = newPointName.trim().ifBlank {
                                    String.format(Locale.US, "%.4f, %.4f", latitude, longitude)
                                }
                                onSavePoint(title)
                                newPointName = ""
                            }
                        ) { Text(stringResource(R.string.save)) }
                    }
                    LazyColumn(modifier = Modifier.heightIn(max = 260.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(savedPoints, key = { it.id }) { pt ->
                            Card(
                                modifier = Modifier.fillMaxWidth().clickable {
                                    onLocationChange(pt.latitude, pt.longitude)
                                    centerTrigger++
                                    showPointsDialog = false
                                },
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(pt.name, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            String.format(Locale.US, "%.5f, %.5f", pt.latitude, pt.longitude),
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                    TextButton(onClick = { onDeletePoint(pt) }) {
                                        Text(stringResource(R.string.delete_point), color = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPointsDialog = false }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }
}

@Composable
private fun CatalogContent(
    drones: List<Drone>,
    selected: Drone,
    onSelect: (Drone) -> Unit,
    onSaveDrone: (Drone, Boolean) -> Unit,
    onDeleteCustom: (Drone) -> Unit,
    modifier: Modifier = Modifier
) {
    var query by remember { mutableStateOf("") }
    var manufacturerFilter by remember { mutableStateOf<String?>(null) }
    var categoryFilter by remember { mutableStateOf<String?>(null) }
    var editingDrone by remember { mutableStateOf<Drone?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    val manufacturers = remember(drones) { drones.map { it.manufacturer }.distinct().sorted() }
    val categories = remember(drones) { drones.map { it.category }.distinct().sorted() }

    val filtered = remember(drones, query, manufacturerFilter, categoryFilter) {
        drones.filter { d ->
            (query.isBlank() || d.name.contains(query, ignoreCase = true)) &&
                (manufacturerFilter == null || d.manufacturer == manufacturerFilter) &&
                (categoryFilter == null || d.category == categoryFilter)
        }
    }

    Column(modifier = modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.catalog_title), style = MaterialTheme.typography.titleMedium)
                Text(
                    stringResource(R.string.catalog_count, filtered.size),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            FilledTonalButton(onClick = { showAddDialog = true }) {
                Icon(Icons.Default.Add, null)
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.add_drone))
            }
        }

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            leadingIcon = { Icon(Icons.Default.Search, null) },
            label = { Text(stringResource(R.string.search_drone)) }
        )

        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            item {
                FilterChip(
                    selected = manufacturerFilter == null,
                    onClick = { manufacturerFilter = null },
                    label = { Text(stringResource(R.string.filter_all)) }
                )
            }
            items(manufacturers) { maker ->
                FilterChip(
                    selected = manufacturerFilter == maker,
                    onClick = { manufacturerFilter = if (manufacturerFilter == maker) null else maker },
                    label = { Text(maker) }
                )
            }
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(categories) { cat ->
                FilterChip(
                    selected = categoryFilter == cat,
                    onClick = { categoryFilter = if (categoryFilter == cat) null else cat },
                    label = { Text(cat) }
                )
            }
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
            items(filtered, key = { it.id }) { drone ->
                val isSelected = selected.id == drone.id
                Card(
                    modifier = Modifier.fillMaxWidth().clickable { onSelect(drone) },
                    colors = CardDefaults.cardColors(
                        containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surface
                    )
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(drone.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            if (drone.isCustom) {
                                Text(
                                    stringResource(R.string.custom_badge),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                                Spacer(Modifier.width(8.dp))
                            }
                            if (isSelected) {
                                Text(
                                    stringResource(R.string.selected_badge),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Text(
                            "${drone.manufacturer} • ${drone.category}",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            stringResource(
                                R.string.drone_specs,
                                drone.enduranceMinutes,
                                String.format(Locale.US, "%.1f", drone.controlRangeKm),
                                drone.batteryMah
                            ),
                            style = MaterialTheme.typography.bodySmall
                        )
                        if (drone.notes.isNotBlank()) {
                            Text(
                                drone.notes,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (drone.isCustom) {
                            Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                                TextButton(onClick = { editingDrone = drone }) {
                                    Text(stringResource(R.string.edit_drone))
                                }
                                TextButton(onClick = { onDeleteCustom(drone) }) {
                                    Text(stringResource(R.string.delete_drone), color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        DroneEditorDialog(
            initial = null,
            onDismiss = { showAddDialog = false },
            onSave = { saved ->
                onSaveDrone(saved, false)
                showAddDialog = false
            }
        )
    }

    editingDrone?.let { target ->
        DroneEditorDialog(
            initial = target,
            onDismiss = { editingDrone = null },
            onSave = { saved ->
                onSaveDrone(saved, true)
                editingDrone = null
            }
        )
    }
}

@Composable
private fun DroneEditorDialog(
    initial: Drone?,
    onDismiss: () -> Unit,
    onSave: (Drone) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var maker by remember { mutableStateOf(initial?.manufacturer ?: "Custom") }
    var category by remember { mutableStateOf(initial?.category ?: "Custom") }
    var endurance by remember { mutableStateOf((initial?.enduranceMinutes ?: 25).toString()) }
    var speed by remember { mutableStateOf((initial?.cruiseSpeedKmh ?: 35.0).toString()) }
    var link by remember { mutableStateOf((initial?.controlRangeKm ?: 5.0).toString()) }
    var battery by remember { mutableStateOf((initial?.batteryMah ?: 3000).toString()) }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }
    var showError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(stringResource(if (initial == null) R.string.dialog_new_drone else R.string.dialog_edit_drone))
        },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                item { OutlinedTextField(name, { name = it }, label = { Text(stringResource(R.string.field_name)) }, singleLine = true) }
                item { OutlinedTextField(maker, { maker = it }, label = { Text(stringResource(R.string.field_manufacturer)) }, singleLine = true) }
                item { OutlinedTextField(category, { category = it }, label = { Text(stringResource(R.string.field_category)) }, singleLine = true) }
                item { OutlinedTextField(endurance, { endurance = it }, label = { Text(stringResource(R.string.field_endurance)) }, singleLine = true) }
                item { OutlinedTextField(speed, { speed = it }, label = { Text(stringResource(R.string.field_speed)) }, singleLine = true) }
                item { OutlinedTextField(link, { link = it }, label = { Text(stringResource(R.string.field_link)) }, singleLine = true) }
                item { OutlinedTextField(battery, { battery = it }, label = { Text(stringResource(R.string.field_battery)) }, singleLine = true) }
                item { OutlinedTextField(notes, { notes = it }, label = { Text(stringResource(R.string.field_notes)) }, singleLine = false) }
                if (showError) {
                    item {
                        Text(
                            stringResource(R.string.error_invalid_drone),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val endVal = endurance.toIntOrNull()
                    val spdVal = speed.toDoubleOrNull()
                    if (name.isBlank() || endVal == null || endVal <= 0 || spdVal == null || spdVal <= 0.0) {
                        showError = true
                        return@Button
                    }
                    onSave(
                        Drone(
                            id = initial?.id ?: System.currentTimeMillis(),
                            name = name.trim(),
                            manufacturer = maker.ifBlank { "Custom" }.trim(),
                            category = category.ifBlank { "Custom" }.trim(),
                            enduranceMinutes = endVal,
                            cruiseSpeedKmh = spdVal,
                            controlRangeKm = (link.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
                            batteryMah = (battery.toIntOrNull() ?: 0).coerceAtLeast(0),
                            notes = notes.trim(),
                            isCustom = true
                        )
                    )
                }
            ) { Text(stringResource(R.string.save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}

@Composable
private fun CalculatorContent(
    drone: Drone,
    reserve: Float,
    wind: Float,
    onReserveChange: (Float) -> Unit,
    onWindChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val result = RangeCalculator.estimate(
        enduranceMinutes = drone.enduranceMinutes,
        speedKmh = drone.cruiseSpeedKmh,
        reservePercent = reserve.toInt(),
        windPenaltyPercent = wind.toInt()
    )

    Column(modifier = modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.calc_title), style = MaterialTheme.typography.titleLarge)
        Text(drone.name, color = MaterialTheme.colorScheme.secondary)

        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(R.string.calc_radius_label), style = MaterialTheme.typography.labelMedium)
                Text(
                    stringResource(R.string.unit_km_precise).format(Locale.US, result.returnSafeRadiusKm),
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(stringResource(R.string.calc_usable_time, result.usableMinutes))
                Text(stringResource(R.string.calc_round_trip_time, result.roundTripMinutes))
            }
        }

        Text(stringResource(R.string.calc_reserve, reserve.toInt()))
        Slider(value = reserve, onValueChange = onReserveChange, valueRange = 10f..70f)

        Text(stringResource(R.string.calc_wind, wind.toInt()))
        Slider(value = wind, onValueChange = onWindChange, valueRange = 0f..60f)

        Text(
            stringResource(R.string.calc_method),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            stringResource(R.string.calc_disclaimer),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.tertiary
        )
    }
}

@Composable
private fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.padding(12.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
            Text(value, style = MaterialTheme.typography.titleMedium)
        }
    }
}
