package com.fuelcompare.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.IconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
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
    var radiusKm by rememberSaveable { mutableIntStateOf(10) }
    var locationError by remember { mutableStateOf<String?>(null) }
    var selectedVehicleId by remember { mutableStateOf<Long?>(null) }
    var showVehiclePicker by remember { mutableStateOf(false) }
    var showMap by rememberSaveable { mutableStateOf(false) }

    // Configurar OSMDroid
    Configuration.getInstance().userAgentValue = "FuelCompare/1.0"

    fun searchHere() {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
            != PackageManager.PERMISSION_GRANTED
        ) return
        locationError = null
        fusedClient.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, null)
            .addOnSuccessListener { location ->
                if (location != null) {
                    viewModel.searchNearby(location.latitude, location.longitude, radiusKm)
                } else {
                    fusedClient.lastLocation.addOnSuccessListener { last ->
                        if (last != null) {
                            viewModel.searchNearby(last.latitude, last.longitude, radiusKm)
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
                    Button(
                        onClick = { showVehiclePicker = true },
                        enabled = state.vehicles.isNotEmpty(),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                selectedVehicle?.name ?: "Coche específico",
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1
                            )
                            Icon(
                                imageVector = Icons.Default.ArrowDropDown,
                                contentDescription = "Desplegar"
                            )
                        }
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
                            radiusKm = km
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
            var searchResults by remember { mutableStateOf<List<com.fuelcompare.data.model.Station>>(emptyList()) }
            androidx.compose.runtime.LaunchedEffect(searchQuery) {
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
                        searchResults.take(10).forEach { station ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp)
                            ) {
                                Row(
                                    Modifier.padding(8.dp),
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
                                            searchResults = searchResults.map { s ->
                                                if (s.id == station.id) s.copy(isFavorite = !s.isFavorite) else s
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

        // Mejor opción global
        val allOptions = state.nearby.flatMap { it.options }
        val bestOption = allOptions.minByOrNull { it.costPerKm ?: Double.MAX_VALUE }
        val bestStation = state.nearby.firstOrNull { it.station.id == bestOption?.stationId }?.station

        val bestByFuelType = allOptions
            .filter { it.costPerKm != null }
            .groupBy { it.fuelTypeLabel }
            .mapValues { (_, opts) -> opts.minByOrNull { it.costPerKm!! }!! }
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
                    costPerKm = bestOption.costPerKm!!,
                    distanceMeters = bestOption.distanceMeters ?: 0.0,
                    stationLat = bestStation?.latitude,
                    stationLon = bestStation?.longitude,
                    bestByFuelType = bestByFuelType,
                    nearbyStations = state.nearby
                )
            }
        }

        // Toggle lista/mapa
        if (state.nearby.isNotEmpty()) {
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
        if (showMap && state.nearby.isNotEmpty()) {
            item {
                // Filtrar por favoritas si está activo
                val mapStations = if (state.showFavoritesOnly) {
                    state.nearby.filter { it.station.isFavorite }
                } else {
                    state.nearby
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
                    Spacer(Modifier.height(8.dp))
                    if (mapStations.isEmpty()) {
                        Text(
                            "No hay gasolineras favoritas en este radio.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    } else {
                        StationMapView(
                            stations = mapStations,
                            fuelFilter = mapFuelFilter,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(400.dp)
                        )
                    }
                }
            }
        } else if (state.nearby.isNotEmpty()) {
            val displayNearby = if (state.showFavoritesOnly) {
                state.nearby.filter { it.station.isFavorite }
            } else {
                state.nearby
            }
            if (displayNearby.isNotEmpty()) {
                item {
                    Text(
                        "Gasolineras cercanas (${displayNearby.size})" +
                            if (state.showFavoritesOnly) " (solo favoritas)" else "",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        "Opciones de combustible por vehículo · verde = más económica de la estación",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                items(displayNearby, key = { it.station.id }) { row ->
                    NearbyStationCard(
                        row = row,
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
        val bestCost = row.options.minOfOrNull { it.costPerKm ?: Double.MAX_VALUE }
        if (bestCost != null && bestCost < Double.MAX_VALUE) row.station.id to bestCost else null
    }.toMap()
    val sortedCosts = stationCosts.values.sorted()
    val greenThreshold = sortedCosts.getOrElse(2) { Double.MAX_VALUE } // top 3
    val yellowThreshold = sortedCosts.getOrElse(sortedCosts.size / 2) { Double.MAX_VALUE } // mid

    // Encontrar centro inicial
    val centerLat = filteredStations.firstOrNull()?.station?.latitude ?: 40.4168
    val centerLon = filteredStations.firstOrNull()?.station?.longitude ?: -3.7038

    AndroidView(
        factory = { ctx ->
            Configuration.getInstance().userAgentValue = "FuelCompare/1.0"
            val mapView = MapView(ctx)
            mapView.setTileSource(TileSourceFactory.MAPNIK)
            mapView.setMultiTouchControls(true)
            mapView.controller.setZoom(12.0)
            mapView.controller.setCenter(GeoPoint(centerLat, centerLon))

            for (row in filteredStations) {
                addStationMarker(mapView, row, greenThreshold, yellowThreshold)
            }

            mapView
        },
        modifier = modifier,
        update = { mapView ->
            mapView.overlays.clear()
            for (row in filteredStations) {
                addStationMarker(mapView, row, greenThreshold, yellowThreshold)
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

private fun addStationMarker(
    mapView: MapView,
    row: HomeStationRow,
    greenThreshold: Double,
    yellowThreshold: Double
) {
    val marker = Marker(mapView)
    marker.position = GeoPoint(row.station.latitude, row.station.longitude)

    val bestOption = if (row.options.isNotEmpty()) {
        row.options.minByOrNull { it.costPerKm ?: Double.MAX_VALUE }
    } else null

    val cost = bestOption?.costPerKm
    val color = when {
        cost == null -> android.graphics.Color.GRAY
        cost <= greenThreshold -> android.graphics.Color.parseColor("#4CAF50") // verde
        cost <= yellowThreshold -> android.graphics.Color.parseColor("#FF9800") // naranja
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

    // Usar InfoWindow personalizado con precio en línea propia
    val infoWindow = StationInfoWindow(mapView)
    infoWindow.setData(
        title = row.station.name,
        fuelType = bestOption?.fuelTypeLabel ?: "",
        vehicle = bestOption?.vehicleName ?: "",
        price = priceText,
        detail = detailText
    )
    marker.infoWindow = infoWindow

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
                Text(
                    "${vehicle.name}" + (vehicle.brand?.let { " · $it" } ?: ""),
                    style = MaterialTheme.typography.bodyMedium
                )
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
    costPerKm: Double,
    distanceMeters: Double,
    stationLat: Double?,
    stationLon: Double?,
    bestByFuelType: List<HomeFuelOption>,
    nearbyStations: List<HomeStationRow>
) {
    val context = LocalContext.current
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(
                "La opción más económica",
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
                Metric("Coste/km", format(costPerKm, 3) + " €")
                Metric("Por 100 km", format(costPerKm * 100.0, 2) + " €")
                Metric("Precio/L", format(pricePerLiter, 3) + " €")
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

            // Segundo apartado: otras opciones por tipo de combustible
            if (bestByFuelType.size > 1) {
                Spacer(Modifier.height(12.dp))
                HorizontalDivider()
                Spacer(Modifier.height(8.dp))
                Text(
                    "Otras opciones por combustible",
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
                        // Buscar la estación correspondiente para distancia y navegación
                        val optionStation = nearbyStations.firstOrNull { it.station.name == option.stationName }
                        val optionLat = optionStation?.station?.latitude
                        val optionLon = optionStation?.station?.longitude
                        val optionDist = optionStation?.distanceMeters ?: option.distanceMeters ?: 0.0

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
                            if (option.effectivePricePerLiter < option.pricePerLiter - 0.001) {
                                Text(
                                    "${format(option.pricePerLiter, 2)} €/L",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textDecoration = androidx.compose.ui.text.style.TextDecoration.LineThrough
                                    )
                                )
                                Text(
                                    "${format(option.effectivePricePerLiter, 2)} €/L (${format(option.costPerKm ?: 0.0, 4)} €/km)",
                                    style = if (index < 3) MaterialTheme.typography.bodyMedium.copy(
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    else MaterialTheme.typography.bodySmall.copy(
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                )
                            } else {
                                Text(
                                    "${format(option.pricePerLiter, 2)} €/L (${format(option.costPerKm ?: 0.0, 4)} €/km)",
                                    style = if (index < 3) MaterialTheme.typography.bodyMedium
                                    else MaterialTheme.typography.bodySmall.copy(
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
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
private fun Metric(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium)
        Text(label, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun NearbyStationCard(
    row: HomeStationRow,
    onToggleFavorite: () -> Unit = {}
) {
    val context = LocalContext.current
    Card(modifier = Modifier.fillMaxWidth()) {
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
                val sortedOptions = row.options.sortedBy { it.costPerKm ?: Double.MAX_VALUE }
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
                            if (option.effectivePricePerLiter < option.pricePerLiter - 0.001) {
                                Text(
                                    "${format(option.pricePerLiter, 2)} €/L",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textDecoration = androidx.compose.ui.text.style.TextDecoration.LineThrough
                                    )
                                )
                                Text(
                                    "${format(option.effectivePricePerLiter, 2)} €/L (${format(option.costPerKm ?: 0.0, 4)} €/km)",
                                    style = textStyle.copy(
                                        color = if (isMedal) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                            } else {
                                Text(
                                    "${format(option.pricePerLiter, 2)} €/L (${format(option.costPerKm ?: 0.0, 4)} €/km)",
                                    style = textStyle.copy(
                                        color = if (isMedal) medalColor
                                        else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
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