package com.dronerange.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.*
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.dronerange.app.data.Drone
import com.dronerange.app.data.DroneRepository
import com.dronerange.app.data.RangeCalculator

private enum class Tab { MAP, CATALOG, CALCULATOR }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DroneRangeApp() {
    var tab by remember { mutableStateOf(Tab.MAP) }
    var drones by remember { mutableStateOf(DroneRepository.starterDrones) }
    var selected by remember { mutableStateOf(drones.first()) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("DRONERANGE", style = MaterialTheme.typography.titleLarge)
                        Text("FLIGHT RANGE PLANNER", style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                NavigationBarItem(
                    selected = tab == Tab.MAP, onClick = { tab = Tab.MAP },
                    icon = { Icon(Icons.Default.Map, null) }, label = { Text("Карта") })
                NavigationBarItem(
                    selected = tab == Tab.CATALOG, onClick = { tab = Tab.CATALOG },
                    icon = { Icon(Icons.Default.Flight, null) }, label = { Text("Дроны") })
                NavigationBarItem(
                    selected = tab == Tab.CALCULATOR, onClick = { tab = Tab.CALCULATOR },
                    icon = { Icon(Icons.Default.Tune, null) }, label = { Text("Расчёт") })
            }
        }
    ) { padding ->
        when (tab) {
            Tab.MAP -> MapScreen(Modifier.padding(padding), selected)
            Tab.CATALOG -> CatalogScreen(
                Modifier.padding(padding), drones, selected,
                onSelect = { selected = it },
                onAdd = { drone ->
                    drones = drones + drone
                    selected = drone
                }
            )
            Tab.CALCULATOR -> CalculatorScreen(Modifier.padding(padding), selected)
        }
    }
}

@Composable
private fun MapScreen(modifier: Modifier, drone: Drone) {
    val estimate = RangeCalculator.estimate(drone.enduranceMinutes, drone.cruiseSpeedKmh)
    var latitude by remember { mutableDoubleStateOf(50.1109) }
    var longitude by remember { mutableDoubleStateOf(8.6821) }
    Column(modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatTile("МОДЕЛЬ", drone.name, Modifier.weight(1f))
            StatTile("РАСЧЁТНЫЙ РАДИУС", "%.1f км".format(estimate.returnSafeRadiusKm), Modifier.weight(1f))
        }
        OsmMap(
            latitude = latitude, longitude = longitude,
            radiusKm = estimate.returnSafeRadiusKm,
            onPointSelected = { lat, lon -> latitude = lat; longitude = lon },
            modifier = Modifier.weight(1f).fillMaxWidth()
        )
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("ТОЧКА СТАРТА", style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary)
                Text("%.5f, %.5f".format(latitude, longitude))
                Text("Нажмите на карту, чтобы переместить точку старта.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Карта показывает расчётную область, а не гарантированную зону связи или разрешённую зону полёта.",
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary)
            }
        }
    }
}

@Composable
private fun CatalogScreen(
    modifier: Modifier,
    drones: List<Drone>,
    selected: Drone,
    onSelect: (Drone) -> Unit,
    onAdd: (Drone) -> Unit
) {
    var showAdd by remember { mutableStateOf(false) }
    Column(modifier.fillMaxSize().padding(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("КАТАЛОГ БПЛА", style = MaterialTheme.typography.titleMedium)
                Text("${drones.size} моделей в текущей базе", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            FilledTonalButton(onClick = { showAdd = true }) {
                Icon(Icons.Default.Add, null); Spacer(Modifier.width(6.dp)); Text("Добавить")
            }
        }
        Spacer(Modifier.height(10.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(drones) { drone ->
                Card(
                    modifier = Modifier.fillMaxWidth().clickable { onSelect(drone) },
                    colors = CardDefaults.cardColors(
                        containerColor = if (selected.id == drone.id) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surface
                    )
                ) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(drone.name, style = MaterialTheme.typography.titleMedium)
                            Text("${drone.manufacturer} • ${drone.category}",
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("${drone.enduranceMinutes} мин • связь до ${drone.controlRangeKm} км",
                                style = MaterialTheme.typography.bodySmall)
                        }
                        if (selected.id == drone.id) Text("ВЫБРАНО", color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
    if (showAdd) AddDroneDialog(onDismiss = { showAdd = false }, onSave = {
        onAdd(it); showAdd = false
    })
}

@Composable
private fun AddDroneDialog(onDismiss: () -> Unit, onSave: (Drone) -> Unit) {
    var name by remember { mutableStateOf("") }
    var maker by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Custom") }
    var endurance by remember { mutableStateOf("25") }
    var speed by remember { mutableStateOf("35") }
    var link by remember { mutableStateOf("5") }
    var battery by remember { mutableStateOf("3000") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Новая модель") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Название") }, singleLine = true)
                OutlinedTextField(maker, { maker = it }, label = { Text("Производитель") }, singleLine = true)
                OutlinedTextField(category, { category = it }, label = { Text("Категория (FPV, Camera...)") }, singleLine = true)
                OutlinedTextField(endurance, { endurance = it }, label = { Text("Время полёта, мин") }, singleLine = true)
                OutlinedTextField(speed, { speed = it }, label = { Text("Крейсерская скорость, км/ч") }, singleLine = true)
                OutlinedTextField(link, { link = it }, label = { Text("Дальность связи, км") }, singleLine = true)
                OutlinedTextField(battery, { battery = it }, label = { Text("Аккумулятор, мА·ч") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(
                enabled = name.isNotBlank() && endurance.toIntOrNull() != null &&
                    (speed.toDoubleOrNull() ?: 0.0) > 0,
                onClick = {
                    onSave(Drone(
                        System.currentTimeMillis(), name.trim(), maker.ifBlank { "Custom" },
                        category.ifBlank { "Custom" }, endurance.toInt(), speed.toDouble(),
                        link.toDoubleOrNull() ?: 0.0, battery.toIntOrNull() ?: 0,
                        isCustom = true
                    ))
                }
            ) { Text("Сохранить") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } }
    )
}

@Composable
private fun CalculatorScreen(modifier: Modifier, drone: Drone) {
    var reserve by remember { mutableFloatStateOf(30f) }
    var wind by remember { mutableFloatStateOf(0f) }
    val result = RangeCalculator.estimate(
        drone.enduranceMinutes, drone.cruiseSpeedKmh, reserve.toInt(), wind.toInt()
    )
    Column(modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("РАСЧЁТ ДАЛЬНОСТИ", style = MaterialTheme.typography.titleLarge)
        Text(drone.name, color = MaterialTheme.colorScheme.secondary)
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.padding(16.dp)) {
                Text("Расчётный радиус с возвращением", style = MaterialTheme.typography.labelMedium)
                Text("%.2f км".format(result.returnSafeRadiusKm),
                    style = MaterialTheme.typography.displaySmall, color = MaterialTheme.colorScheme.primary)
                Text("Используемое время: %.1f мин".format(result.usableMinutes))
            }
        }
        Text("Резерв аккумулятора: ${reserve.toInt()}%")
        Slider(value = reserve, onValueChange = { reserve = it }, valueRange = 10f..70f)
        Text("Условное снижение скорости из-за ветра: ${wind.toInt()}%")
        Slider(value = wind, onValueChange = { wind = it }, valueRange = 0f..60f)
        Text(
            "Метод: время полёта за вычетом резерва делится на две части — путь туда и обратно. " +
                "Для предварительной оценки применяется крейсерская скорость с поправкой на ветер.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            "Важно: это упрощённая оценка. Она не учитывает реальные профили батареи, порывы ветра, " +
                "температуру, высоту, препятствия, качество GNSS/радиоканала и правовые ограничения.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.tertiary
        )
    }
}

@Composable
private fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.padding(12.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary)
            Text(value, style = MaterialTheme.typography.titleMedium)
        }
    }
}
