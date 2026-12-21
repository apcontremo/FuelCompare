package com.fuelcompare.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import com.fuelcompare.data.model.FuelType
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.viewinterop.AndroidView
import com.fuelcompare.ui.labelEs
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import java.util.Locale

// FC-008: vista de mapa de las gasolineras cercanas.
@Composable
fun HomeScreen(
    padding: PaddingValues,
    onOpenVehicles: () -> Unit = {},
    viewModel: HomeViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    val fusedClient = remember(context) {
        LocationServices.getFusedLocationProviderClient(context)
    }
    val radiusKm = state.radiusKm
    var locationError by remember { mutableStateOf<String?>(null) }
    var selectedVehicleId by remember { mutableStateOf<Long?>(null) }
    var showVehiclePicker by remember { mutableStateOf(false) }

    // El ViewModel puede preseleccionar el coche favorito; reflejarlo en el selector.
    LaunchedEffect(state.vehicleSelection) {
        (state.vehicleSelection as? VehicleSelection.Single)?.let {
            selectedVehicleId = it.vehicleId
        }
    }
    var showMap by rememberSaveable { mutableStateOf(false) }
    // Filtro de las N gasolineras más baratas del combustible seleccionado (null = todas)
    var cheapestFilter by remember { mutableStateOf<Int?>(null) }

    // Configurar OSMDroid
    Configuration.getInstance().userAgentValue = "FuelCompare/1.0"

    fun searchHere() {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
            != PackageManager.PERMISSION_GRANTED
        ) return
        locationError = null
        // FC-002: leer el radio del ViewModel para usar el chip recién pulsado aunque
        // la composición aún no se haya actualizado.
        val currentRadiusKm = viewModel.state.value.radiusKm
        fusedClient.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, null)
            .addOnSuccessListener { location ->
                if (location != null) {
                    viewModel.searchNearby(location.latitude, location.longitude, currentRadiusKm)
                } else {
                    fusedClient.lastLocation.addOnSuccessListener { last ->
                        if (last != null) {
                            viewModel.searchNearby(last.latitude, last.longitude, currentRadiusKm)
                        } else {
                            locationError = "No se ha podido obtener tu ubicación. Activa el GPS."
                        }
                    }
                }
            }
            .addOnFailureListener { error ->
                locationError = "Error de ubicación: ${error.message ?: "desconocido"}"
            }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) searchHere()
        else locationError = "Permiso de ubicación denegado. Actívalo en los ajustes de la app."
    }

    fun searchWithPermission() {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
            == PackageManager.PERMISSION_GRANTED
        ) {
            searchHere()
        } else {
            permissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refresh() }

    val currentSelection = state.vehicleSelection
    val isSingleSelection = currentSelection is VehicleSelection.Single
    val selectedVehicle = state.vehicles.firstOrNull { it.id == selectedVehicleId }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("¿Qué me sale más barato hoy?", style = MaterialTheme.typography.headlineSmall)
        }

        // Selector de vehículo
        item {
            Column(Modifier.fillMaxWidth()) {
                Text(
                    "Vehículo para el cálculo",
                    style = MaterialTheme.typography.labelMedium
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FilterChip(
                        selected = currentSelection == VehicleSelection.AllVehicles,
                        onClick = {
                            viewModel.setVehicleSelection(VehicleSelection.AllVehicles)
                            selectedVehicleId = null
                        },
                        label = { Text("Mis coches") }
                    )
                    FilterChip(
                        selected = currentSelection == VehicleSelection.AllPrices,
                        onClick = {
                            viewModel.setVehicleSelection(VehicleSelection.AllPrices)
                            selectedVehicleId = null
                        },
                        label = { Text("Todos") }
                    )
                }
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = { showVehiclePicker = true },
                    enabled = state.vehicles.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            selectedVehicle?.name ?: "Coche específico",
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (selectedVehicle?.isFavorite == true) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = "Favorito"
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.ArrowDropDown,
                            contentDescription = "Desplegar"
                        )
                    }
                }
                if (showVehiclePicker && state.vehicles.isNotEmpty()) {
                    VehiclePicker(
                        vehicles = state.vehicles,
                        selectedId = selectedVehicleId,
                        onSelect = { id ->
                            selectedVehicleId = id
                            viewModel.setVehicleSelection(VehicleSelection.Single(id))
                            showVehiclePicker = false
                        },
                        onDismiss = { showVehiclePicker = false }
                    )
                } else if (showVehiclePicker && state.vehicles.isEmpty()) {
                    Text(
                        "Añade un vehículo primero",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = {
                            showVehiclePicker = false
                            onOpenVehicles()
                        }
                    ) {
                        Text("Ir a vehículos")
                    }
                }
            }
        }

        // Selector de combustible
        item {
            val availableFuelTypes = when (currentSelection) {
                is VehicleSelection.Single -> state.fuels
                    .filter { it.vehicleId == currentSelection.vehicleId }
                    .map { it.type }
                    .distinct()
                    .sortedBy { it.labelEs() }
                else -> state.fuels
                    .map { it.type }
                    .distinct()
                    .sortedBy { it.labelEs() }
            }

            Column(Modifier.fillMaxWidth()) {
                Text(
                    "Combustible para el cálculo",
                    style = MaterialTheme.typography.labelMedium
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FilterChip(
                        selected = state.selectedFuelType == null,
                        onClick = { viewModel.setFuelTypeFilter(null) },
                        label = { Text("Todos") }
                    )
                    availableFuelTypes.forEach { fuelType ->
                        FilterChip(
                            selected = state.selectedFuelType == fuelType,
                            onClick = { viewModel.setFuelTypeFilter(fuelType) },
                            label = { Text(fuelType.labelEs()) }
                        )
                    }
                }
            }
        }

        // Modo coste total con desplazamiento
        item {
            Column(Modifier.fillMaxWidth()) {
                Text(
                    "Coste total con desplazamiento",
                    style = MaterialTheme.typography.labelMedium
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FilterChip(
                        selected = !state.totalCostMode,
                        onClick = { viewModel.setTotalCostMode(false) },
                        label = { Text("Solo precio/L") }
                    )
                    FilterChip(
                        selected = state.totalCostMode,
                        onClick = { viewModel.setTotalCostMode(true) },
                        label = { Text("Incluir desplazamiento") }
                    )
                }
                if (state.totalCostMode) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Litros para el repostaje",
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(10, 20, 50).forEach { liters ->
                            FilterChip(
                                selected = state.selectedLiters == liters,
                                onClick = { viewModel.setLiters(liters) },
                                label = { Text("$liters L") }
                            )
                        }
                    }
                }
            }
        }

        // Resumen
        item {
            Text(
                "${state.vehicles.size} vehículo(s) · ${state.stationCount} gasolinera(s)",
                style = MaterialTheme.typography.bodySmall
            )
        }

        // Radio y búsqueda
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(5, 10, 20).forEach { km ->
                    FilterChip(
                        selected = radiusKm == km,
                        enabled = !state.loading,
                        onClick = {
                            viewModel.setRadiusKm(km)
                            searchWithPermission()
                        },
                        label = { Text("$km km") }
                    )
                }
            }
        }

        // Filtro de favoritas
        item {
            FilterChip(
                selected = state.showFavoritesOnly,
                onClick = {
                    viewModel.toggleFavoritesFilter()
                },
                label = { Text("⭐ Solo favoritas") }
            )
        }

        // Buscador de gasolineras por nombre
        item {
            var searchQuery by remember { mutableStateOf("") }
            var searchResults by remember { mutableStateOf<List<StationSearchResult>>(emptyList()) }
            androidx.compose.runtime.LaunchedEffect(searchQuery) {
                if (searchQuery.isBlank()) {
                    searchResults = emptyList()
                    return@LaunchedEffect
                }
                // Pequeño debounce: evita lanzar una búsqueda por cada tecla.
                kotlinx.coroutines.delay(350)
                searchResults = viewModel.searchStationsByName(searchQuery)
            }
            Column(Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = { Text("Buscar gasolinera por nombre") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                if (searchQuery.isNotBlank()) {
                    if (searchResults.isNotEmpty()) {
                        Text(
                            "Resultados (${searchResults.size})",
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                        searchResults.take(10).forEach { result ->
                            val station = result.station
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp)
                            ) {
                                Column(Modifier.padding(8.dp)) {
                                    Row(
                                        Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Text(station.name, style = MaterialTheme.typography.bodyMedium)
                                            Text(
                                                listOfNotNull(station.brand, station.town, station.address)
                                                    .filter { it.isNotBlank() }
                                                    .joinToString(" · "),
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                viewModel.toggleFavorite(station)
                                                // Actualizar el estado local para feedback inmediato
                                                searchResults = searchResults.map { r ->
                                                    if (r.station.id == station.id) {
                                                        r.copy(station = r.station.copy(isFavorite = !r.station.isFavorite))
                                                    } else r
                                                }
                                            }
                                        ) {
                                            Icon(
                                                imageVector = if (station.isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                                                contentDescription = "Favorita",
                                                tint = if (station.isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    // FC-012: precios y €/km como en la lista de cercanas.
                                    if (result.options.isEmpty()) {
                                        Text(
                                            "Sin precios disponibles",
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            ),
                                            modifier = Modifier.padding(top = 2.dp)
                                        )
                                    } else {
                                        result.options.forEach { option ->
                                            val priceText =
                                                if (option.effectivePricePerLiter < option.pricePerLiter - 0.001) {
                                                    "${format(option.pricePerLiter, 2)} → " +
                                                        "${format(option.effectivePricePerLiter, 2)} €/L"
                                                } else {
                                                    "${format(option.pricePerLiter, 3)} €/L"
                                                }
                                            val costText = option.costPerKm
                                                ?.let { " · ${format(it, 4)} €/km" }
                                                .orEmpty()
                                            Text(
                                                "${option.fuelTypeLabel} · $priceText$costText",
                                                style = MaterialTheme.typography.bodySmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.padding(top = 2.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        Text(
                            "No se encontraron gasolineras con ese nombre.",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }
        }
        item {
            Button(
                onClick = ::searchWithPermission,
                enabled = !state.loading,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    if (state.loading) "Buscando…"
                    else "Buscar gasolineras cercanas ($radiusKm km)"
                )
            }
        }

        if (state.loading) {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                    Text(state.status ?: "Cargando…", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        (state.error ?: locationError)?.let { error ->
            item { ErrorCard(error, onRetry = ::searchWithPermission) }
        }

        // Filtrar estaciones por combustible seleccionado y por favoritas
        val selectedFuelLabel = state.selectedFuelType?.labelEs()
        val filteredNearby = state.nearby.filter { row ->
            // Si hay filtro de combustible, solo mostrar estaciones que tengan ese combustible
            if (state.selectedFuelType != null) {
                row.options.any { it.fuelTypeLabel == selectedFuelLabel }
            } else {
                row.options.isNotEmpty()
            }
        }.filter { row ->
            if (state.showFavoritesOnly) {
                row.station.isFavorite
            } else {
                true
            }
        }

        // Top N más baratas del combustible seleccionado (si hay filtro activo)
        val topNearby = if (state.selectedFuelType != null && cheapestFilter != null) {
            val label = state.selectedFuelType!!.labelEs()
            filteredNearby
                .mapNotNull { row ->
                    row.options.firstOrNull { it.fuelTypeLabel == label }?.let {
                        row to it.pricePerLiter
                    }
                }
                .sortedBy { it.second }
                .take(cheapestFilter!!)
                .map { it.first }
        } else {
            filteredNearby
        }

        // Mejor opción global: el combustible/vehículo se elige por €/km (criterio
        // principal). Dentro de ese grupo, si el modo total está activo, se elige
        // la estación más barata para los litros seleccionados (incluye ida/vuelta).
        val allOptions = topNearby.flatMap { it.options }
        val optionsByGroup = allOptions
            .filter { it.costPerKm != null }
            .groupBy { it.vehicleId to it.fuelName }
        val bestGroup = optionsByGroup.values.minByOrNull { opts ->
            opts.minOf { it.costPerKm!! }
        }
        val bestOption = bestGroup?.let { opts ->
            if (state.totalCostMode) {
                opts.firstOrNull { it.cheapestNow } ?: opts.minByOrNull { it.costPerKm!! }
            } else {
                opts.minByOrNull { it.costPerKm!! }
            }
        }
        val bestStation = filteredNearby.firstOrNull { it.station.id == bestOption?.stationId }?.station

        // Mejor opción de cada combustible: con el modo total activo, la que gana
        // con los litros seleccionados; sin él, la de menor €/km.
        val bestByFuelType = allOptions
            .filter { it.costPerKm != null }
            .groupBy { it.fuelTypeLabel }
            .mapValues { (_, opts) ->
                if (state.totalCostMode) {
                    opts.filter { it.cheapestNow }.minByOrNull { it.costPerKm!! }
                        ?: opts.minByOrNull { it.costPerKm!! }!!
                } else {
                    opts.minByOrNull { it.costPerKm!! }!!
                }
            }
            .values
            .sortedBy { it.costPerKm ?: Double.MAX_VALUE }

        if (bestOption != null && bestOption.costPerKm != null) {
            item {
                RecommendationCard(
                    stationName = bestOption.stationName,
                    stationBrand = bestOption.stationBrand,
                    vehicleName = bestOption.vehicleName ?: "Vehículo",
                    fuelName = bestOption.fuelName,
                    pricePerLiter = bestOption.pricePerLiter,
                    effectivePricePerLiter = bestOption.effectivePricePerLiter,
                    costPerKm = bestOption.costPerKm!!,
                    totalCostWithDetour = bestOption.totalCostWithDetour,
                    vehicleId = bestOption.vehicleId,
                    cheapestFromLiters = bestOption.cheapestFromLiters,
                    cheapestToLiters = bestOption.cheapestToLiters,
                    distanceMeters = bestOption.distanceMeters ?: 0.0,
                    stationLat = bestStation?.latitude,
                    stationLon = bestStation?.longitude,
                    bestByFuelType = bestByFuelType,
                    nearbyStations = state.nearby,
                    state = state
                )
            }
        }

        // Toggle lista/mapa
        if (topNearby.isNotEmpty()) {
            item {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = !showMap,
                        onClick = { showMap = false },
                        label = { Text("Lista") }
                    )
                    FilterChip(
                        selected = showMap,
                        onClick = { showMap = true },
                        label = { Text("Mapa") }
                    )
                }
            }
        }

        // Vista de mapa o lista
        if (showMap && topNearby.isNotEmpty()) {
            item {
                // Filtrar por favoritas si está activo
                val mapStations = if (state.showFavoritesOnly) {
                    topNearby.filter { it.station.isFavorite }
                } else {
                    topNearby
                }
                // Filtro por combustible en el mapa
                val fuelTypes = mapStations.flatMap { it.options.map { o -> o.fuelTypeLabel } }.distinct().sorted()
                var mapFuelFilter by remember { mutableStateOf<String?>(null) }
                Column(Modifier.fillMaxWidth()) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FilterChip(
                            selected = mapFuelFilter == null,
                            onClick = { mapFuelFilter = null },
                            label = { Text("Todos") }
                        )
                        fuelTypes.forEach { ft ->
                            FilterChip(
                                selected = mapFuelFilter == ft,
                                onClick = { mapFuelFilter = ft },
                                label = { Text(ft) }
                            )
                        }
                    }
                    // Filtro de las N más baratas del combustible seleccionado
                    if (state.selectedFuelType != null) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Más baratas",
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            FilterChip(
                                selected = cheapestFilter == null,
                                onClick = { cheapestFilter = null },
                                label = { Text("Todas") }
                            )
                            listOf(3, 5).forEach { n ->
                                FilterChip(
                                    selected = cheapestFilter == n,
                                    onClick = { cheapestFilter = n },
                                    label = { Text("$n más baratas") }
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    if (mapStations.isEmpty()) {
                        Text(
                            "No hay gasolineras con este combustible en este radio.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    } else {
                        StationMapView(
                            stations = mapStations,
                            fuelFilter = mapFuelFilter,
                            totalCostMode = state.totalCostMode,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(400.dp)
                        )
                    }
                }
            }
        } else if (topNearby.isNotEmpty()) {
            item {
                Text(
                    "Gasolineras cercanas (${topNearby.size})" +
                        if (state.showFavoritesOnly) " (solo favoritas)" else "",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    "Opciones de combustible por vehículo · verde = más económica de la estación",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            items(topNearby, key = { it.station.id }) { row ->
                NearbyStationCard(
                    row = row,
                    totalCostMode = state.totalCostMode,
                    selectedLiters = state.selectedLiters,
                    allStations = topNearby,
                    onToggleFavorite = { viewModel.toggleFavorite(row.station) }
                )
            }
        } else if (state.showFavoritesOnly) {
            item {
                Text(
                    "No tienes gasolineras favoritas en este radio.",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        state.message?.let { message ->
            item {
                InfoCard(
                    message = message,
                    showVehiclesAction = state.vehicles.isEmpty(),
                    onOpenVehicles = onOpenVehicles
                )
            }
        }
    }
}

@Composable
private fun StationMapView(
    stations: List<HomeStationRow>,
    fuelFilter: String? = null,
    totalCostMode: Boolean = false,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    // Filtrar estaciones por combustible si se selecciona un filtro
    val filteredStations = if (fuelFilter != null) {
        stations.filter { row -> row.options.any { it.fuelTypeLabel == fuelFilter } }
    } else {
        stations
    }

    // Calcular tiers de precio (top 3 = verde, siguiente tercio = amarillo, resto = rojo, sin datos = gris)
    val stationCosts = filteredStations.mapNotNull { row ->
        val bestCost = if (totalCostMode) {
            row.options.minOfOrNull { it.totalCostWithDetour ?: Double.MAX_VALUE }
        } else {
            row.options.minOfOrNull { it.costPerKm ?: Double.MAX_VALUE }
        }
        if (bestCost != null && bestCost < Double.MAX_VALUE) row.station.id to bestCost else null
    }.toMap()
    val sortedCosts = stationCosts.values.sorted()
    val greenThreshold = sortedCosts.getOrElse(2) { Double.MAX_VALUE } // top 3
    val yellowThreshold = sortedCosts.getOrElse(sortedCosts.size / 2) { Double.MAX_VALUE } // mid

    // Encontrar centro inicial
    val centerLat = filteredStations.firstOrNull()?.station?.latitude ?: 40.4168
    val centerLon = filteredStations.firstOrNull()?.station?.longitude ?: -3.7038
    // Identifica el conjunto actual: solo reencuadramos cuando cambia de verdad,
    // para no pisar el zoom/desplazamiento manual del usuario en cada recomposición.
    val stationIds = filteredStations.map { it.station.id }

    AndroidView(
        factory = { ctx ->
            Configuration.getInstance().userAgentValue = "FuelCompare/1.0"
            val mapView = MapView(ctx)
            mapView.setTileSource(TileSourceFactory.MAPNIK)
            mapView.setMultiTouchControls(true)
            // Mismo tratamiento que el mapa de la pantalla Ruta: evita que el
            // MapView dibuje fuera de su caja dentro del LazyColumn.
            mapView.setTilesScaledToDpi(true)
            mapView.setClipToPadding(true)
            mapView.clipToOutline = true
            mapView.controller.setZoom(12.0)
            mapView.controller.setCenter(GeoPoint(centerLat, centerLon))

            val holder = StationMapHolder(StationInfoWindow(mapView))
            mapView.tag = holder
            for (row in filteredStations) {
                addStationMarker(mapView, row, greenThreshold, yellowThreshold, totalCostMode, holder.infoWindow)
            }

            mapView
        },
        modifier = modifier.clipToBounds(),
        update = { mapView ->
            val holder = mapView.tag as? StationMapHolder
                ?: StationMapHolder(StationInfoWindow(mapView)).also { mapView.tag = it }
            // Cerrar el rótulo abierto antes de reconstruir los overlays para que
            // no quede un InfoWindow huérfano al cambiar de filtro.
            holder.infoWindow.close()
            mapView.overlays.clear()
            for (row in filteredStations) {
                addStationMarker(mapView, row, greenThreshold, yellowThreshold, totalCostMode, holder.infoWindow)
            }
            // Encuadrar todas las estaciones cuando cambia el conjunto, esperando
            // a que el mapa tenga tamaño (igual que en la pantalla Ruta).
            if (holder.stationIds != stationIds) {
                holder.stationIds = stationIds
                mapView.post { fitStationsOnMap(mapView, filteredStations) }
            }
            mapView.invalidate()
        }
    )

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {}
                Lifecycle.Event.ON_PAUSE -> {}
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }
}

/** FC-024: datos que muestra el rótulo compartido de una estación en el mapa de Hoy. */
private data class StationInfoData(
    val title: String,
    val fuelType: String,
    val vehicle: String,
    val price: String,
    val detail: String
)

/**
 * FC-024: estado del mapa de Hoy. Todos los marcadores comparten un único
 * [StationInfoWindow], igual que el InfoWindow por defecto de Ruta: al abrir
 * el rótulo de otra estación se cierra el anterior en vez de quedar debajo.
 */
private class StationMapHolder(
    val infoWindow: StationInfoWindow,
    var stationIds: List<Long> = emptyList()
)

/** Encuadra el mapa para que todas las estaciones visibles quepan con margen. */
private fun fitStationsOnMap(
    mapView: MapView,
    stations: List<HomeStationRow>
) {
    if (stations.isEmpty()) return

    var minLat = Double.MAX_VALUE
    var maxLat = -Double.MAX_VALUE
    var minLon = Double.MAX_VALUE
    var maxLon = -Double.MAX_VALUE
    for (row in stations) {
        val lat = row.station.latitude
        val lon = row.station.longitude
        if (lat < minLat) minLat = lat
        if (lat > maxLat) maxLat = lat
        if (lon < minLon) minLon = lon
        if (lon > maxLon) maxLon = lon
    }

    if (minLat == maxLat && minLon == maxLon) {
        mapView.controller.setZoom(14.0)
        mapView.controller.setCenter(GeoPoint(minLat, minLon))
    } else {
        val box = org.osmdroid.util.BoundingBox(maxLat, maxLon, minLat, minLon)
        mapView.zoomToBoundingBox(box, false, 80)
    }
}

private fun addStationMarker(
    mapView: MapView,
    row: HomeStationRow,
    greenThreshold: Double,
    yellowThreshold: Double,
    totalCostMode: Boolean = false,
    sharedInfoWindow: StationInfoWindow
) {
    val marker = Marker(mapView)
    marker.position = GeoPoint(row.station.latitude, row.station.longitude)

    val bestOption = if (row.options.isNotEmpty()) {
        row.options.minByOrNull { o ->
            if (totalCostMode) o.totalCostWithDetour ?: Double.MAX_VALUE else o.costPerKm ?: Double.MAX_VALUE
        }
    } else null

    val cost = if (totalCostMode) bestOption?.totalCostWithDetour else bestOption?.costPerKm
    val color = when {
        cost == null -> android.graphics.Color.GRAY
        cost <= greenThreshold -> android.graphics.Color.parseColor("#4CAF50") // verde
        cost <= yellowThreshold -> android.graphics.Color.parseColor("#FF9800") // ámbar
        else -> android.graphics.Color.parseColor("#F44336") // rojo
    }

    val priceText = if (bestOption != null) {
        "${bestOption.fuelTypeLabel} ${format(bestOption.pricePerLiter, 2)} €/L"
    } else {
        row.station.brand ?: "Gasolinera"
    }

    marker.title = row.station.name
    val detailText = if (bestOption != null) {
        "${bestOption.fuelName} · ${format(bestOption.pricePerLiter, 3)} €/L · ${format(bestOption.costPerKm ?: 0.0, 4)} €/km${if (bestOption.isBest) " (mejor)" else ""}"
    } else {
        row.station.brand ?: "Gasolinera"
    }

    // FC-024: los datos se cargan en el InfoWindow compartido al pulsar el marcador;
    // así el rótulo anterior se cierra y no queda tapado por el nuevo.
    marker.relatedObject = StationInfoData(
        title = row.station.name,
        fuelType = bestOption?.fuelTypeLabel ?: "",
        vehicle = bestOption?.vehicleName ?: "",
        price = priceText,
        detail = detailText
    )
    marker.infoWindow = sharedInfoWindow
    marker.setOnMarkerClickListener { clicked, map ->
        val data = clicked.relatedObject as? StationInfoData
        if (data != null) {
            sharedInfoWindow.setData(
                title = data.title,
                fuelType = data.fuelType,
                vehicle = data.vehicle,
                price = data.price,
                detail = data.detail
            )
            clicked.showInfoWindow()
            map.controller.animateTo(clicked.position)
        }
        true
    }

    marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)

    // Color del marcador
    val drawable = mapView.context.resources.getDrawable(org.osmdroid.library.R.drawable.marker_default, null)
    drawable?.setTint(color)
    marker.icon = drawable

    mapView.overlays.add(marker)
}

@Composable
private fun VehiclePicker(
    vehicles: List<com.fuelcompare.data.model.Vehicle>,
    selectedId: Long?,
    onSelect: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            "Selecciona un coche",
            style = MaterialTheme.typography.labelSmall
        )
        vehicles.forEach { vehicle ->
            val isSelected = vehicle.id == selectedId
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable(onClick = { onSelect(vehicle.id) }),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isSelected) {
                    Icon(Icons.Default.Check, contentDescription = null)
                }
                Spacer(Modifier.width(4.dp))
                // FC-019: el nombre ya suele incluir la marca; muestra marca/año solo si aportan.
                val vehicleLabel = buildString {
                    append(vehicle.name)
                    if (vehicle.brand.isNotBlank() && !vehicle.name.contains(vehicle.brand, ignoreCase = true)) {
                        append(" · ${vehicle.brand}")
                    }
                    vehicle.year?.let { y ->
                        if (!vehicle.name.contains(y.toString())) append(" · $y")
                    }
                }
                Text(
                    vehicleLabel,
                    style = MaterialTheme.typography.bodyMedium
                )
                if (vehicle.isFavorite) {
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        Icons.Default.Star,
                        contentDescription = "Favorito",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun RecommendationCard(
    stationName: String,
    stationBrand: String?,
    vehicleName: String,
    fuelName: String,
    pricePerLiter: Double,
    effectivePricePerLiter: Double,
    costPerKm: Double,
    totalCostWithDetour: Double?,
    vehicleId: Long?,
    cheapestFromLiters: Double?,
    cheapestToLiters: Double?,
    distanceMeters: Double,
    stationLat: Double?,
    stationLon: Double?,
    bestByFuelType: List<HomeFuelOption>,
    nearbyStations: List<HomeStationRow>,
    state: HomeUiState
) {
    val context = LocalContext.current
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(
                "La opción más económica por km",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "$fuelName en $stationName",
                style = MaterialTheme.typography.titleLarge
            )
            Text(
                "$vehicleName" + (stationBrand?.let { " · $it" } ?: ""),
                style = MaterialTheme.typography.bodyMedium
            )
            Spacer(Modifier.height(12.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Metric("Coste/km", format(costPerKm, 3) + " €", highlight = true)
                Metric("Por 100 km", format(costPerKm * 100.0, 2) + " €")
                Metric("Precio/L", format(pricePerLiter, 3) + " €")
            }
            if (state.totalCostMode && totalCostWithDetour != null) {
                Spacer(Modifier.height(10.dp))
                HorizontalDivider()
                Spacer(Modifier.height(8.dp))
                Text(
                    "Repostaje de ${state.selectedLiters} L",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                val liters = state.selectedLiters.toDouble()
                val fuelCost = effectivePricePerLiter * liters
                val detourCost = (totalCostWithDetour - fuelCost).coerceAtLeast(0.0)
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Metric("Combustible", format(fuelCost, 2) + " €")
                    Metric("Desplazamiento", format(detourCost, 2) + " €")
                    Metric("Total", format(totalCostWithDetour, 2) + " €")
                }
                Spacer(Modifier.height(4.dp))
                val discountNote = if (effectivePricePerLiter < pricePerLiter - 0.001) " (con descuento)" else ""
                Text(
                    "${state.selectedLiters} L × ${format(effectivePricePerLiter, 3)} €/L$discountNote · " +
                        "ida y vuelta ${formatDistance(distanceMeters * 2.0)} × " +
                        "${format(costPerKm, 4)} €/km",
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )
                breakEvenHintWithCounterpart(
                    vehicleId = vehicleId,
                    fuelName = fuelName,
                    from = cheapestFromLiters,
                    to = cheapestToLiters,
                    stations = nearbyStations
                )?.let { hint ->
                    Spacer(Modifier.height(4.dp))
                    Text(
                        hint,
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.primary
                        )
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            if (stationLat != null && stationLon != null) {
                OutlinedButton(
                    onClick = {
                        val uri = Uri.parse("geo:$stationLat,$stationLon?q=$stationLat,$stationLon($stationName)")
                        val intent = Intent(Intent.ACTION_VIEW, uri)
                        intent.setPackage("com.google.android.apps.maps")
                        try {
                            context.startActivity(intent)
                        } catch (e: Exception) {
                            val fallback = Intent(Intent.ACTION_VIEW, uri)
                            context.startActivity(fallback)
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("a ${formatDistance(distanceMeters)}")
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.Default.Navigation, contentDescription = "Navegar")
                }
            } else {
                Text(
                    "Distancia: ${formatDistance(distanceMeters)}",
                    style = MaterialTheme.typography.bodySmall
                )
            }

            // Segundo apartado: otras opciones por cualquier estación
            if (bestByFuelType.size > 1) {
                Spacer(Modifier.height(12.dp))
                HorizontalDivider()
                Spacer(Modifier.height(8.dp))
                Text(
                    if (state.totalCostMode) {
                        "Otras opciones · mejor para ${state.selectedLiters} L"
                    } else {
                        "Otras opciones · mejor €/km"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                bestByFuelType.forEachIndexed { index, option ->
                    if (option.fuelTypeLabel != fuelName) {
                        val medal = when (index) {
                            0 -> "🥇"
                            1 -> "🥈"
                            2 -> "🥉"
                            else -> null
                        }
                        Column(Modifier.fillMaxWidth()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (medal != null) {
                                    Text(medal, style = MaterialTheme.typography.bodyMedium)
                                }
                                Text(
                                    option.fuelTypeLabel,
                                    style = if (index < 3) MaterialTheme.typography.bodyMedium
                                    else MaterialTheme.typography.bodySmall.copy(
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                            }
                            Text(
                                option.vehicleName ?: "—",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                            Text(
                                option.stationName,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                            val optionStation = state.nearby.firstOrNull { it.station.id == option.stationId }
                            val optionLat = optionStation?.station?.latitude
                            val optionLon = optionStation?.station?.longitude
                            val optionDist = optionStation?.distanceMeters ?: option.distanceMeters ?: 0.0
                            if (optionLat != null && optionLon != null) {
                                OutlinedButton(
                                    onClick = {
                                        val uri = Uri.parse("geo:$optionLat,$optionLon?q=$optionLat,$optionLon(${option.stationName})")
                                        val intent = Intent(Intent.ACTION_VIEW, uri)
                                        intent.setPackage("com.google.android.apps.maps")
                                        try {
                                            context.startActivity(intent)
                                        } catch (e: Exception) {
                                            val fallback = Intent(Intent.ACTION_VIEW, uri)
                                            context.startActivity(fallback)
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("a ${formatDistance(optionDist)}")
                                    Spacer(Modifier.width(4.dp))
                                    Icon(Icons.Default.Navigation, contentDescription = "Navegar")
                                }
                            } else {
                                Text(
                                    "Distancia: ${formatDistance(optionDist)}",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                            }
                            val optionCostLabel = "(${format(option.costPerKm ?: 0.0, 4)} €/km)"
                            // Cada entrada ya es la mejor de su combustible: se resalta
                            // igual que la opción más económica de cada estación.
                            val optionTextStyle = if (index < 3) {
                                MaterialTheme.typography.bodyMedium
                            } else {
                                MaterialTheme.typography.bodySmall
                            }
                            val priceSpan = SpanStyle(color = MaterialTheme.colorScheme.primary)
                            val costSpan = SpanStyle(
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            if (option.effectivePricePerLiter < option.pricePerLiter - 0.001) {
                                Text(
                                    "${format(option.pricePerLiter, 2)} €/L",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textDecoration = androidx.compose.ui.text.style.TextDecoration.LineThrough
                                    )
                                )
                                Text(
                                    buildAnnotatedString {
                                        withStyle(priceSpan) {
                                            append("${format(option.effectivePricePerLiter, 2)} €/L ")
                                        }
                                        withStyle(costSpan) { append(optionCostLabel) }
                                    },
                                    style = optionTextStyle
                                )
                            } else {
                                Text(
                                    buildAnnotatedString {
                                        withStyle(priceSpan) {
                                            append("${format(option.pricePerLiter, 2)} €/L ")
                                        }
                                        withStyle(costSpan) { append(optionCostLabel) }
                                    },
                                    style = optionTextStyle
                                )
                            }
                            if (state.totalCostMode) {
                                option.totalCostWithDetour?.let { total ->
                                    Text(
                                        "Total ${format(total, 2)} €",
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    )
                                }
                                breakEvenHintWithCounterpart(
                                    vehicleId = option.vehicleId,
                                    fuelName = option.fuelName,
                                    from = option.cheapestFromLiters,
                                    to = option.cheapestToLiters,
                                    stations = nearbyStations
                                )?.let { hint ->
                                    Text(
                                        hint,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    )
                                }
                            }
                        }
                        if (index < bestByFuelType.lastIndex) {
                            HorizontalDivider(Modifier.padding(vertical = 4.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Metric(label: String, value: String, highlight: Boolean = false) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            value,
            style = if (highlight) {
                MaterialTheme.typography.titleMedium.copy(
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            } else {
                MaterialTheme.typography.titleMedium
            }
        )
        Text(label, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
// FC-009: resaltar la caja de cada estación según su mejor coste/km (verde/ámbar/rojo).
private fun NearbyStationCard(
    row: HomeStationRow,
    totalCostMode: Boolean = false,
    selectedLiters: Int = 10,
    allStations: List<HomeStationRow> = emptyList(),
    onToggleFavorite: () -> Unit = {}
) {
    val context = LocalContext.current

    // FC-009: resaltar la caja según el mejor coste/km de la estación
    // (o coste total con desplazamiento si el modo está activado).
    val sortedOptions = row.options.sortedBy { it.costPerKm ?: Double.MAX_VALUE }
    val stationBestCost = sortedOptions.firstOrNull()?.let { opt ->
        if (totalCostMode) opt.totalCostWithDetour else opt.costPerKm
    }

    val boxColor = if (stationBestCost != null && allStations.isNotEmpty()) {
        val allCosts = allStations.map { r ->
            r.options.minByOrNull { o -> o.costPerKm ?: Double.MAX_VALUE }?.let { o ->
                if (totalCostMode) o.totalCostWithDetour else o.costPerKm
            }
        }.filterNotNull().sorted()
        val greenIdx = (2).coerceAtMost(allCosts.size - 1) // top 3 → verde
        val yellowIdx = allCosts.size / 2 // mediana → límite ámbar
        val greenThreshold = allCosts[greenIdx]
        val yellowThreshold = allCosts[yellowIdx]
        when {
            stationBestCost <= greenThreshold -> Color(0xFF4CAF50) // verde
            stationBestCost <= yellowThreshold -> Color(0xFFFF9800) // ámbar
            else -> Color(0xFFF44336) // rojo
        }
    } else null

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (boxColor != null) boxColor.copy(alpha = 0.08f)
            else MaterialTheme.colorScheme.surface
        ),
        border = if (boxColor != null) BorderStroke(2.dp, boxColor) else null
    ) {
        Column(Modifier.padding(12.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(
                    Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(row.station.name, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.width(8.dp))
                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(
                            imageVector = if (row.station.isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                            contentDescription = if (row.station.isFavorite) "Quitar de favoritas" else "Añadir a favoritas",
                            tint = if (row.station.isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                OutlinedButton(
                    onClick = {
                        val uri = Uri.parse("geo:${row.station.latitude},${row.station.longitude}?q=${row.station.latitude},${row.station.longitude}(${row.station.name})")
                        val intent = Intent(Intent.ACTION_VIEW, uri)
                        intent.setPackage("com.google.android.apps.maps")
                        try {
                            context.startActivity(intent)
                        } catch (e: Exception) {
                            val fallback = Intent(Intent.ACTION_VIEW, uri)
                            context.startActivity(fallback)
                        }
                    }
                ) {
                    Text("a ${formatDistance(row.distanceMeters)}")
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.Default.Navigation, contentDescription = "Navegar")
                }
            }
            row.station.address?.takeIf { it.isNotBlank() }?.let { address ->
                Spacer(Modifier.height(2.dp))
                Text(
                    address,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.height(6.dp))
            if (row.options.isEmpty()) {
                Text("Sin opciones de combustible", style = MaterialTheme.typography.bodySmall)
            } else {
                // El criterio principal es siempre el coste por km; el total con
                // desplazamiento se muestra solo como información adicional.
                sortedOptions.forEachIndexed { index, option ->
                    val isMedal = index < 3
                    val medalColor = when (index) {
                        0 -> Color(0xFFFFD700) // Oro
                        1 -> Color(0xFFC0C0C0) // Plata
                        2 -> Color(0xFFCD7F32) // Bronce
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    val medalEmoji = when (index) {
                        0 -> "🥇"
                        1 -> "🥈"
                        2 -> "🥉"
                        else -> null
                    }
                    val textStyle = if (isMedal) {
                        MaterialTheme.typography.bodyMedium
                    } else {
                        MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    val costLabel = "(${format(option.costPerKm ?: 0.0, 4)} €/km)"
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top
                    ) {
                        if (medalEmoji != null) {
                            Text(
                                medalEmoji,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(end = 4.dp, top = 2.dp)
                            )
                        }
                        Column(Modifier.weight(1f)) {
                            Text(
                                option.fuelName,
                                style = textStyle
                            )
                            Text(
                                option.vehicleName ?: "—",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                            val isCheapestOfStation = index == 0
                            val lineColor = when {
                                isCheapestOfStation -> MaterialTheme.colorScheme.primary
                                isMedal -> medalColor
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            val costSpan = if (isCheapestOfStation) {
                                SpanStyle(
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            } else {
                                SpanStyle(color = lineColor)
                            }
                            if (option.effectivePricePerLiter < option.pricePerLiter - 0.001) {
                                Text(
                                    "${format(option.pricePerLiter, 2)} €/L",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textDecoration = androidx.compose.ui.text.style.TextDecoration.LineThrough
                                    )
                                )
                                Text(
                                    buildAnnotatedString {
                                        withStyle(
                                            SpanStyle(
                                                color = if (isMedal) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        ) {
                                            append("${format(option.effectivePricePerLiter, 2)} €/L ")
                                        }
                                        withStyle(costSpan) { append(costLabel) }
                                    },
                                    style = textStyle
                                )
                            } else {
                                Text(
                                    buildAnnotatedString {
                                        withStyle(SpanStyle(color = lineColor)) {
                                            append("${format(option.pricePerLiter, 2)} €/L ")
                                        }
                                        withStyle(costSpan) { append(costLabel) }
                                    },
                                    style = textStyle
                                )
                            }
                            val total = option.totalCostWithDetour
                            if (totalCostMode && total != null) {
                                val fuelCost = option.effectivePricePerLiter * selectedLiters
                                val detourCost = (total - fuelCost).coerceAtLeast(0.0)
                                Text(
                                    "${format(total, 2)} € total = " +
                                        "${format(fuelCost, 2)} € combustible + " +
                                        "${format(detourCost, 2)} € desplazamiento",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                            }
                            if (totalCostMode && option.onCheapestEnvelope) {
                                breakEvenHintWithCounterpart(
                                    vehicleId = option.vehicleId,
                                    fuelName = option.fuelName,
                                    from = option.cheapestFromLiters,
                                    to = option.cheapestToLiters,
                                    stations = allStations
                                )?.let { rangeText ->
                                    Text(
                                        rangeText,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    )
                                }
                            }
                        }
                    }
                    if (index < sortedOptions.lastIndex) {
                        HorizontalDivider()
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
        }
    }
}

@Composable
private fun InfoCard(
    message: String,
    showVehiclesAction: Boolean,
    onOpenVehicles: () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(message, style = MaterialTheme.typography.bodyMedium)
            if (showVehiclesAction) {
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = onOpenVehicles) {
                    Text("Ir a vehículos y añadir combustible")
                }
            }
        }
    }
}

@Composable
private fun ErrorCard(message: String, onRetry: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(
                message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error
            )
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = onRetry) { Text("Reintentar") }
        }
    }
}

private fun formatDistance(meters: Double): String =
    if (meters < 1000.0) "${meters.toInt()} m"
    else String.format(Locale.US, "%.1f km", meters / 1000.0)

private fun format(value: Double, decimals: Int): String =
    String.format(Locale.US, "%.${decimals}f", value)

/** Texto del tramo de litros en el que una opción es la más barata. */
private fun breakEvenHintText(from: Double?, to: Double?): String? = when {
    from == null && to != null -> "Más barata hasta ${formatLiters(to)} L"
    from != null && to == null -> "Más barata desde ${formatLiters(from)} L"
    from != null && to != null -> "Más barata de ${formatLiters(from)} a ${formatLiters(to)} L"
    else -> null
}

/**
 * Busca la estación que gana justo al otro lado del punto de equilibrio, para
 * poder mostrar las dos caras del aviso ("hasta X L" y "desde X L").
 */
private fun breakEvenCounterpart(
    vehicleId: Long?,
    fuelName: String,
    from: Double?,
    to: Double?,
    stations: List<HomeStationRow>
): HomeFuelOption? {
    val target = when {
        from != null && to == null -> from
        from == null && to != null -> to
        else -> return null
    }
    // Si esta opción gana "hasta X", la contraria empieza en X; si gana
    // "desde X", la contraria termina en X.
    val counterpartStarts = from == null
    return stations.asSequence()
        .flatMap { it.options.asSequence() }
        .firstOrNull { candidate ->
            candidate.vehicleId == vehicleId &&
                candidate.fuelName == fuelName &&
                if (counterpartStarts) {
                    candidate.cheapestFromLiters
                        ?.let { kotlin.math.abs(it - target) < 0.05 } == true
                } else {
                    candidate.cheapestToLiters
                        ?.let { kotlin.math.abs(it - target) < 0.05 } == true
                }
        }
}

/** Aviso de punto de equilibrio con el nombre de la estación contraria. */
private fun breakEvenHintWithCounterpart(
    vehicleId: Long?,
    fuelName: String,
    from: Double?,
    to: Double?,
    stations: List<HomeStationRow>
): String? {
    val base = breakEvenHintText(from, to) ?: return null
    if (from != null && to != null) return base
    val other = breakEvenCounterpart(vehicleId, fuelName, from, to, stations) ?: return base
    val where = "${other.stationName} (${formatDistance(other.distanceMeters ?: 0.0)})"
    return if (from == null) "$base · después, $where" else "$base · antes, $where"
}

/** Litros sin decimales cuando son enteros y con un decimal en caso contrario. */
private fun formatLiters(value: Double): String =
    if (kotlin.math.abs(value - kotlin.math.round(value)) < 0.05) {
        kotlin.math.round(value).toInt().toString()
    } else {
        String.format(Locale.US, "%.1f", value)
    }