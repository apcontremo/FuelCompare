package com.fuelcompare.ui.screens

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextButton
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.hilt.navigation.compose.hiltViewModel
import com.fuelcompare.data.model.FavoriteRoute
import com.fuelcompare.data.model.FuelType
import com.fuelcompare.data.model.Station
import com.fuelcompare.domain.RouteDetour
import com.fuelcompare.R
import com.fuelcompare.ui.consumptionUnit
import com.fuelcompare.ui.displayFuelName
import com.fuelcompare.ui.energyUnit
import com.fuelcompare.ui.fuelTypeLabel
import com.fuelcompare.ui.theme.GlassCard
import com.fuelcompare.ui.pricePerUnit
import com.fuelcompare.utils.AppLogger
import android.content.Context
import android.content.pm.PackageManager
import android.widget.Toast
import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import java.util.Locale

// Guarda las coordenadas de origen (o null) como texto para sobrevivir a cambios de pestaña.
private val NullableDoubleSaver = Saver<Double?, String>(
    save = { value -> value?.toString().orEmpty() },
    restore = { text -> text.toDoubleOrNull() }
)

// FC-005: pantalla de ruta origen/destino con gasolineras en el corredor.
// FC-008: vista de mapa de la ruta y sus estaciones.
// FC-015: origen desde ubicación actual (FusedLocation).
@Composable
fun RouteScreen(
    padding: PaddingValues,
    viewModel: RouteViewModel = hiltViewModel()
) {
    val state = viewModel.state.collectAsState().value
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current

    // FC-013: conservar origen/destino/coordenadas al cambiar de pestaña para
    // no recalcular la misma ruta solo porque el GPS se haya movido.
    var origin by rememberSaveable { mutableStateOf("") }
    var destination by rememberSaveable { mutableStateOf("") }
    var waypoint by rememberSaveable { mutableStateOf("") }
    var originLat by rememberSaveable(stateSaver = NullableDoubleSaver) {
        mutableStateOf<Double?>(null)
    }
    var originLon by rememberSaveable(stateSaver = NullableDoubleSaver) {
        mutableStateOf<Double?>(null)
    }
    val currentLocationLabel = stringResource(R.string.current_location)

    // Permiso y obtención de ubicación actual (FC-015)
    var locationPermissionGranted by remember { mutableStateOf(false) }

    val getCurrentLocationAsOrigin: (Boolean) -> Unit = { forceUpdate ->
        val fusedClient = LocationServices.getFusedLocationProviderClient(context)
        fun applyLocation(location: android.location.Location) {
            // No pisar un origen que el usuario haya escrito a mano, salvo que
            // pulse explícitamente «Mi ubicación».
            if (forceUpdate || origin.isBlank() ||
                (origin == currentLocationLabel && originLat == null && originLon == null)
            ) {
                originLat = location.latitude
                originLon = location.longitude
                origin = currentLocationLabel
            }
        }
        // FC-016: lastLocation puede ser una posición de hace horas o días.
        // Para «origen = ubicación actual» pedimos primero una posición fresca
        // y solo usamos la última conocida si no hay forma de obtenerla.
        // FC-030: sin permiso de ubicación no debe fallar: se usa la última
        // posición conocida o simplemente no se establece el origen (el
        // usuario puede escribir el origen a mano).
        fun lastLocationOrNull() {
            val task = try {
                fusedClient.lastLocation
            } catch (e: SecurityException) {
                return
            }
            task.addOnSuccessListener { last ->
                if (last != null) applyLocation(last)
            }
        }
        try {
            fusedClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
                .addOnSuccessListener { location ->
                    if (location != null) {
                        applyLocation(location)
                    } else {
                        lastLocationOrNull()
                    }
                }
                .addOnFailureListener { e ->
                    AppLogger.warning("RouteScreen", "No se pudo obtener ubicación actual", e)
                    lastLocationOrNull()
                }
        } catch (e: SecurityException) {
            lastLocationOrNull()
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        RequestPermission()
    ) { granted ->
        locationPermissionGranted = granted
        if (granted) {
            getCurrentLocationAsOrigin(true)
        } else {
            // FC-030: si solo se concedió el permiso aproximado (COARSE),
            // usar la última posición conocida.
            val coarseGranted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
            if (coarseGranted) {
                locationPermissionGranted = true
                getCurrentLocationAsOrigin(true)
            }
        }
    }

    val requestCurrentLocationAsOrigin = {
        val fineGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (fineGranted) {
            locationPermissionGranted = true
            getCurrentLocationAsOrigin(true)
        } else {
            // FC-030: aceptar también el permiso aproximado (COARSE).
            val coarseGranted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
            if (coarseGranted) {
                locationPermissionGranted = true
                getCurrentLocationAsOrigin(true)
            } else {
                permissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
            }
        }
    }

    // FC-015: al entrar en Ruta, usar la ubicación actual como origen por defecto
    // para ahorrarle un clic al usuario. Solo si no hay origen ya establecido.
    var originInitialized by remember { mutableStateOf(false) }
    LaunchedEffect(originInitialized) {
        if (!originInitialized && origin.isBlank() && originLat == null && originLon == null) {
            originInitialized = true
            requestCurrentLocationAsOrigin()
        }
    }
    var showSearchForm by remember { mutableStateOf(true) }
    var showMap by remember { mutableStateOf(false) }
    var mapStationLimit by remember { mutableStateOf(5) } // 3, 5, 10, o todas

    val hasResults = state.routeDistance > 0 ||
        state.stations.isNotEmpty() ||
        state.routePolyline.isNotEmpty()

    // FC-029: filtro por combustible del vehículo, igual que en Hoy.
    val filteredStations = filterRouteStationsByFuel(state.stations, state.selectedFuelType)
        .sortedForRoute()
    // FC-043: además del top global por coste/km, se muestra la mejor estación
    // de cada combustible para que gasolina y GLP aparezcan ambos.
    val displayStations = routeDisplayStations(filteredStations, mapStationLimit)
    val displayedStationIds = displayStations.map { it.station.id }
    val detourCandidateIds = routeDetourCandidateIds(filteredStations, displayedStationIds)
    val noStationsText = state.selectedFuelType?.let { fuelType ->
        stringResource(R.string.no_stations_for_fuel, fuelTypeLabel(fuelType))
    } ?: stringResource(R.string.no_stations_corridor)
    // FC-030: sin vehículos útiles se muestran todos los precios ("Todos").
    val effectiveSelection = effectiveVehicleSelection(
        state.vehicleSelection,
        state.vehicles,
        state.fuels
    )

    // FC-011/FC-043: desvío real de las estaciones mostradas y de las mejores
    // alternativas por combustible que alimentan su punto de equilibrio.
    LaunchedEffect(state.routePolyline, detourCandidateIds) {
        if (detourCandidateIds.isNotEmpty()) {
            viewModel.ensureDetours(detourCandidateIds)
        }
    }

    // Al calcular una ruta nueva, mostramos el mapa directamente con la polilínea.
    LaunchedEffect(state.routePolyline) {
        if (state.routePolyline.isNotEmpty()) {
            showMap = true
            showSearchForm = false
        }
    }

    // Colapsar el formulario cuando hay resultados para dejar espacio.
    LaunchedEffect(hasResults) {
        if (hasResults) {
            showSearchForm = false
        }
    }

    // Si falla el cálculo o la carga de una favorita, reabrir el formulario para reintentar.
    LaunchedEffect(state.error) {
        if (state.error != null) {
            showSearchForm = true
        }
    }

    // FC-025: confirmación breve al guardar o borrar una ruta favorita.
    LaunchedEffect(state.favoriteNotice) {
        state.favoriteNotice?.let { notice ->
            Toast.makeText(context, notice, Toast.LENGTH_SHORT).show()
            viewModel.clearFavoriteNotice()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding)
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Text(stringResource(R.string.route_title), style = MaterialTheme.typography.headlineSmall)

        // FC-027: estado de la última búsqueda/calculación (p. ej. que la
        // ruta se calculó sin precios de combustible).
        state.status?.let { status ->
            Text(
                status,
                style = MaterialTheme.typography.bodySmall.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )
            Spacer(Modifier.height(4.dp))
        }

        Spacer(Modifier.height(8.dp))

        // FC-025: rutas favoritas para recargarlas con un toque.
        if (state.favoriteRoutes.isNotEmpty()) {
            FavoriteRoutesCard(
                routes = state.favoriteRoutes,
                onLoad = { route ->
                    keyboardController?.hide()
                    origin = route.originText
                    destination = route.destinationText
                    waypoint = route.waypointText.orEmpty()
                    originLat = null
                    originLon = null
                    viewModel.setFuelTypeFilter(null)
                    viewModel.setCorridorMeters(route.corridorMeters)
                    showSearchForm = false
                    viewModel.calculateFavoriteRoute(route)
                },
                onDelete = { route -> viewModel.deleteFavoriteRoute(route) }
            )
            Spacer(Modifier.height(8.dp))
        }

        // Botón para expandir/colapsar el formulario de búsqueda
        if (hasResults) {
            Button(
                onClick = { showSearchForm = !showSearchForm },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (showSearchForm) stringResource(R.string.hide_search) else stringResource(R.string.show_search))
            }
            Spacer(Modifier.height(8.dp))
        }

        // Formulario de búsqueda (colapsable)
        if (showSearchForm) {
            // Selector de vehículo compartido con Hoy (spinner + Mis coches/Todos)
            VehicleSelector(
                vehicles = state.vehicles,
                selection = effectiveSelection,
                onSelect = {
                    keyboardController?.hide()
                    viewModel.setVehicleSelection(it)
                }
            )

            Spacer(Modifier.height(8.dp))

            // FC-029: selector de combustible por vehículo, debajo del coche como en Hoy.
            FuelTypeSelector(
                selectedFuelType = state.selectedFuelType,
                availableFuelTypes = fuelTypesForVehicle(
                    state.fuels,
                    effectiveSelection.singleVehicleId
                ),
                onSelect = { viewModel.setFuelTypeFilter(it) }
            )

            Spacer(Modifier.height(8.dp))

            // Etiqueta de origen con enlace discreto a ubicación actual (FC-015)
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.origin_label), style = MaterialTheme.typography.labelMedium)
                if (originLat == null && originLon == null) {
                    TextButton(
                        onClick = { requestCurrentLocationAsOrigin() },
                        enabled = !state.loading
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = stringResource(R.string.use_current_location),
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(2.dp))
                            Text(
                                stringResource(R.string.current_location),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = MaterialTheme.colorScheme.primary
                                )
                            )
                        }
                    }
                } else {
                    Text(
                        stringResource(R.string.current_location_paren),
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                }
            }
            OutlinedTextField(
                value = origin,
                onValueChange = {
                    origin = it
                    originLat = null
                    originLon = null
                    viewModel.searchPlaces(it, true)
                },
                label = { Text(stringResource(R.string.place_hint)) },
                modifier = Modifier.fillMaxWidth()
            )
            if (state.originResults.isNotEmpty()) {
                Column(Modifier.fillMaxWidth()) {
                    state.originResults.take(5).forEach { result ->
                        Text(
                            text = result.displayName,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(4.dp)
                                .clickable {
                                    origin = result.displayName
                                    viewModel.clearOriginResults()
                                    keyboardController?.hide()
                                }
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            Text(stringResource(R.string.destination_label), style = MaterialTheme.typography.labelMedium)
            OutlinedTextField(
                value = destination,
                onValueChange = {
                    destination = it
                    viewModel.searchPlaces(it, false)
                },
                label = { Text(stringResource(R.string.place_hint)) },
                modifier = Modifier.fillMaxWidth()
            )
            if (state.destinationResults.isNotEmpty()) {
                Column(Modifier.fillMaxWidth()) {
                    state.destinationResults.take(5).forEach { result ->
                        Text(
                            text = result.displayName,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(4.dp)
                                .clickable {
                                    destination = result.displayName
                                    viewModel.clearDestinationResults()
                                    keyboardController?.hide()
                                }
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            Text(stringResource(R.string.waypoint_optional), style = MaterialTheme.typography.labelMedium)
            OutlinedTextField(
                value = waypoint,
                onValueChange = {
                    waypoint = it
                    viewModel.searchPlaces(it, false, true)
                },
                label = { Text(stringResource(R.string.place_hint)) },
                modifier = Modifier.fillMaxWidth()
            )
            if (state.waypointResults.isNotEmpty()) {
                Column(Modifier.fillMaxWidth()) {
                    state.waypointResults.take(5).forEach { result ->
                        Text(
                            text = result.displayName,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(4.dp)
                                .clickable {
                                    waypoint = result.displayName
                                    viewModel.clearWaypointResults()
                                    keyboardController?.hide()
                                }
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            Text(stringResource(R.string.search_corridor), style = MaterialTheme.typography.labelMedium)
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val corridorMeters = state.corridorMeters
                listOf(2000, 5000, 10000, 20000).forEach { meters ->
                    FilterChip(
                        selected = corridorMeters == meters,
                        onClick = { viewModel.setCorridorMeters(meters) },
                        label = { Text("${meters / 1000} km") }
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            Button(
                onClick = {
                    keyboardController?.hide()
                    showSearchForm = false
                    if (originLat != null && originLon != null) {
                        viewModel.calculateRouteFromCurrentLocation(
                            originLat = originLat!!,
                            originLon = originLon!!,
                            destinationText = destination,
                            corridorMeters = state.corridorMeters,
                            vehicleSelection = state.vehicleSelection,
                            waypointText = waypoint.takeIf { it.isNotBlank() }
                        )
                    } else {
                        viewModel.calculateRouteByText(
                            originText = origin,
                            destinationText = destination,
                            corridorMeters = state.corridorMeters,
                            vehicleSelection = state.vehicleSelection,
                            waypointText = waypoint.takeIf { it.isNotBlank() }
                        )
                    }
                },
                enabled = ((originLat != null && originLon != null) || origin.isNotEmpty())
                    && destination.isNotEmpty()
                    && !state.loading,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (state.loading) Text(stringResource(R.string.calculating_route))
                else if (originLat != null && originLon != null) Text(stringResource(R.string.search_from_my_location))
                else Text(stringResource(R.string.search_route))
            }

            Spacer(Modifier.height(12.dp))
        }

        state.error?.let { error ->
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                accent = MaterialTheme.colorScheme.error
            ) {
                Text(
                    text = error,
                    modifier = Modifier.padding(12.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
            }
            Spacer(Modifier.height(8.dp))
        }

        if (hasResults) {
            Text(
                stringResource(
                    R.string.route_summary,
                    formatDistance(state.routeDistance),
                    formatDuration(state.routeDuration)
                ),
                style = MaterialTheme.typography.bodyMedium
            )

            // FC-025: guardar la ruta calculada con su origen, destino, parada y corredor.
            state.activeRoute?.let {
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { viewModel.saveActiveRouteAsFavorite() },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.save_route_favorite))
                }
            }

            Spacer(Modifier.height(8.dp))

            // Toggle lista/mapa
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = !showMap,
                    onClick = { showMap = false },
                    label = { Text(stringResource(R.string.list)) }
                )
                FilterChip(
                    selected = showMap,
                    onClick = { showMap = true },
                    label = { Text(stringResource(R.string.map)) }
                )
            }

            Spacer(Modifier.height(8.dp))

            // Filtro de número de estaciones más baratas
            Text(stringResource(R.string.show_cheapest), style = MaterialTheme.typography.labelMedium)
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf(3, 5, 10, 0).forEach { limit ->
                    FilterChip(
                        selected = mapStationLimit == limit,
                        onClick = { mapStationLimit = limit },
                        label = { Text(if (limit == 0) stringResource(R.string.common_all_f) else "$limit") }
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            Text(
                stringResource(R.string.stations_in_corridor, displayStations.size, state.stations.size),
                style = MaterialTheme.typography.titleMedium
            )

            Spacer(Modifier.height(4.dp))

            Text(
                stringResource(R.string.tolls_notice),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (showMap) {
                // El mapa se muestra aunque no haya gasolineras, para poder ver la ruta.
                RouteMapView(
                    stations = displayStations,
                    polyline = state.routePolyline,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(360.dp)
                        .clipToBounds()
                )
                if (filteredStations.isEmpty()) {
                    Text(
                        noStationsText,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            } else if (filteredStations.isEmpty()) {
                Text(
                    noStationsText,
                    style = MaterialTheme.typography.bodyMedium
                )
            } else {
                // FC-041/FC-042: la lista usa exactamente el mismo ranking y
                // paleta que el mapa (verde, verde amarillento, amarillo...).
                val stationTiers = routeMarkerTiers(displayStations)

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(displayStations, key = { it.station.id }) { swp ->
                        val tier = stationTiers[swp.station.id] ?: RouteMarkerTier.NONE
                        StationRouteCard(
                            row = swp,
                            context = context,
                            boxColor = Color(stationTierColor(tier)),
                            allStations = filteredStations
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FavoriteRoutesCard(
    routes: List<FavoriteRoute>,
    onLoad: (FavoriteRoute) -> Unit,
    onDelete: (FavoriteRoute) -> Unit
) {
    GlassCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            Text(stringResource(R.string.favorite_routes_title), style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            routes.forEachIndexed { index, route ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onLoad(route) }
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            route.name,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        route.waypointText?.takeIf { it.isNotBlank() }?.let { waypoint ->
                            Text(
                                stringResource(R.string.waypoint_stop, waypoint),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(onClick = { onDelete(route) }) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = stringResource(R.string.delete_favorite_route)
                        )
                    }
                }
                if (index < routes.lastIndex) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
        }
    }
}

@Composable
// FC-009: resaltar la caja de cada estación según su mejor coste/km (verde/ámbar/rojo).
private fun StationRouteCard(
    row: RouteStationRow,
    context: android.content.Context,
    boxColor: Color?,
    allStations: List<RouteStationRow> = emptyList()
) {
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        accent = boxColor
    ) {
        Column(Modifier.padding(12.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(row.station.name, style = MaterialTheme.typography.titleMedium)
                    val subtitle = listOfNotNull(row.station.brand, row.station.town)
                        .filter { it.isNotBlank() }
                        .distinct()
                        .joinToString(" · ")
                    if (subtitle.isNotBlank()) {
                        Text(subtitle, style = MaterialTheme.typography.bodySmall)
                    }
                    Text(
                        stringResource(R.string.distance_from_route, formatDistance(row.distanceMeters)),
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                    // FC-011: desvío real por carretera (ida y vuelta) calculado
                    // insertando la estación como waypoint en la ruta.
                    when {
                        row.detourLoading -> Text(
                            stringResource(R.string.detour_calculating),
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                        row.detourFailed -> Text(
                            stringResource(R.string.detour_unavailable),
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = MaterialTheme.colorScheme.error
                            )
                        )
                        row.detourMeters != null -> {
                            val extra = row.detourMeters
                            val text = if (extra < 1.0) {
                                stringResource(R.string.on_route_no_detour)
                            } else {
                                stringResource(R.string.round_trip_detour, formatDistance(extra))
                            }
                            Text(
                                text,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                    }
                }
                IconButton(
                    onClick = {
                        val uri = android.net.Uri.parse(
                            "geo:${row.station.latitude},${row.station.longitude}?q=${row.station.latitude},${row.station.longitude}(${row.station.name})"
                        )
                        val intent = android.content.Intent(android.content.Intent.ACTION_VIEW, uri)
                        intent.setPackage("com.google.android.apps.maps")
                        try {
                            context.startActivity(intent)
                        } catch (e: Exception) {
                            val fallback = android.content.Intent(android.content.Intent.ACTION_VIEW, uri)
                            context.startActivity(fallback)
                        }
                    }
                ) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = stringResource(R.string.common_navigate)
                    )
                }
            }

            if (row.options.isEmpty()) {
                Text(stringResource(R.string.no_fuel_options), style = MaterialTheme.typography.bodySmall)
            } else {
                row.options.forEach { option ->
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                displayFuelName(option.fuelName, option.fuelType),
                                style = MaterialTheme.typography.bodySmall
                            )
                            // Gasto estimado desde el origen: el conductor decide si
                            // le llega con el combustible que lleva en ese momento.
                            val distanceToStation = row.alongRouteMeters?.plus(row.distanceMeters)
                            val price = option.effectivePricePerLiter
                            val consumption = if (price > 0.0) {
                                (option.costPerKm ?: 0.0) * 100.0 / price
                            } else 0.0
                            val estimatedLiters = distanceToStation?.let { meters ->
                                if (consumption > 0.0) meters / 1000.0 * consumption / 100.0 else null
                            }
                            if (estimatedLiters != null && distanceToStation != null) {
                                Text(
                                    stringResource(
                                        R.string.estimated_from_origin,
                                        format(estimatedLiters, 1),
                                        option.fuelType.energyUnit(),
                                        formatDistance(distanceToStation)
                                    ),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                                Text(
                                    stringResource(
                                        R.string.estimated_consumption,
                                        format(consumption, 1),
                                        option.fuelType.consumptionUnit()
                                    ),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                            }
                            // FC-011: coste de ida y vuelta del desvío para esta
                            // opción de combustible (km extra × coste/km).
                            val detourMeters = row.detourMeters
                            val costPerKm = option.costPerKm
                            if (detourMeters != null && costPerKm != null) {
                                val detourCost = RouteDetour.costEuros(detourMeters, costPerKm)
                                val detourLiters = if (consumption > 0.0) {
                                    detourMeters / 1000.0 * consumption / 100.0
                                } else 0.0
                                Text(
                                    stringResource(
                                        R.string.detour_cost_line,
                                        format(detourCost, 2),
                                        format(detourLiters, 2),
                                        option.fuelType.energyUnit()
                                    ),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                            }
                            // FC-040: tramo de litros en el que la opción es la
                            // más barata teniendo en cuenta el coste del desvío.
                            if (option.onCheapestEnvelope) {
                                routeBreakEvenHint(
                                    vehicleId = option.vehicleId,
                                    fuelName = option.fuelName,
                                    fuelType = option.fuelType,
                                    from = option.cheapestFromLiters,
                                    to = option.cheapestToLiters,
                                    stations = allStations
                                )?.let { hint ->
                                    Text(
                                        hint,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    )
                                }
                            }
                            // FC-043: comparación interna dentro del mismo
                            // combustible, debajo y en otro color.
                            routeFuelBreakEvenHint(
                                fuelName = option.fuelName,
                                fuelType = option.fuelType,
                                from = option.cheapestFromLiters,
                                to = option.cheapestToLiters,
                                onEnvelope = option.onCheapestEnvelope,
                                isLeader = option.isFuelLeader
                            )?.let { fuelHint ->
                                Text(
                                    fuelHint,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = MaterialTheme.colorScheme.tertiary
                                    )
                                )
                            }
                        }
                        Column(
                            modifier = Modifier.padding(start = 8.dp),
                            horizontalAlignment = Alignment.End
                        ) {
                            if (option.effectivePricePerLiter < option.pricePerLiter - 0.001) {
                                Text(
                                    pricePerUnit(option.pricePerLiter, option.fuelType),
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textDecoration = androidx.compose.ui.text.style.TextDecoration.LineThrough
                                    )
                                )
                                Text(
                                    pricePerUnit(option.effectivePricePerLiter, option.fuelType),
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                )
                            } else {
                                Text(
                                    pricePerUnit(option.pricePerLiter, option.fuelType),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            option.costPerKm?.let { costPerKm ->
                                Text(
                                    "${format(costPerKm, 4)} €/km",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// FC-040: aviso de punto de equilibrio del desvío ("Más barata hasta/desde X L").
@Composable
private fun routeBreakEvenHintText(from: Double?, to: Double?, fuelType: FuelType): String? {
    val unit = fuelType.energyUnit()
    return when {
        from == null && to != null ->
            stringResource(R.string.break_even_until, formatBreakEvenLiters(to), unit)
        from != null && to == null ->
            stringResource(R.string.break_even_from, formatBreakEvenLiters(from), unit)
        from != null && to != null ->
            stringResource(
                R.string.break_even_range,
                formatBreakEvenLiters(from),
                formatBreakEvenLiters(to),
                unit
            )
        else -> null
    }
}

/** Busca la estación que gana justo al otro lado del punto de equilibrio. */
private fun routeBreakEvenCounterpart(
    vehicleId: Long?,
    fuelName: String,
    from: Double?,
    to: Double?,
    stations: List<RouteStationRow>
): RouteStationRow? {
    val target = when {
        from != null && to == null -> from
        from == null && to != null -> to
        else -> return null
    }
    val counterpartStarts = from == null
    return stations.firstOrNull { row ->
        row.options.any { candidate ->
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
}

@Composable
private fun routeBreakEvenHint(
    vehicleId: Long?,
    fuelName: String,
    fuelType: FuelType,
    from: Double?,
    to: Double?,
    stations: List<RouteStationRow>
): String? {
    val base = routeBreakEvenHintText(from, to, fuelType) ?: return null
    if (from != null && to != null) return base
    val other = routeBreakEvenCounterpart(vehicleId, fuelName, from, to, stations) ?: return base
    val where = stationNameWithTown(other.station.name, other.station.town)
    return if (from == null) {
        stringResource(R.string.break_even_after, base, where)
    } else {
        stringResource(R.string.break_even_before, base, where)
    }
}

/**
 * FC-043: pista de la comparación interna por combustible. Se muestra debajo
 * de la pista general y en otro color; si la opción es la líder de su
 * combustible pero aún no hay cruce calculado, indica al menos que es la más
 * barata de ese combustible.
 */
@Composable
private fun routeFuelBreakEvenHint(
    fuelName: String,
    fuelType: FuelType,
    from: Double?,
    to: Double?,
    onEnvelope: Boolean,
    isLeader: Boolean
): String? {
    val fuel = displayFuelName(fuelName, fuelType)
    if (onEnvelope) {
        val unit = fuelType.energyUnit()
        val rangeHint = when {
            from == null && to != null ->
                stringResource(R.string.break_even_fuel_until, fuel, formatBreakEvenLiters(to), unit)
            from != null && to == null ->
                stringResource(R.string.break_even_fuel_from, fuel, formatBreakEvenLiters(from), unit)
            from != null && to != null ->
                stringResource(
                    R.string.break_even_fuel_range,
                    fuel,
                    formatBreakEvenLiters(from),
                    formatBreakEvenLiters(to),
                    unit
                )
            else -> null
        }
        if (rangeHint != null) return rangeHint
    }
    return if (isLeader) stringResource(R.string.break_even_fuel_best, fuel) else null
}

/** Litros sin decimales cuando son enteros y con un decimal en caso contrario. */
private fun formatBreakEvenLiters(value: Double): String =
    if (kotlin.math.abs(value - kotlin.math.round(value)) < 0.05) {
        kotlin.math.round(value).toInt().toString()
    } else {
        String.format(Locale.getDefault(), "%.1f", value)
    }

@Composable
private fun RouteMapView(
    stations: List<RouteStationRow>,
    polyline: List<Pair<Double, Double>> = emptyList(),
    modifier: Modifier = Modifier
) {
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current

    val initialCenter = polyline.firstOrNull()
        ?: stations.firstOrNull()?.station?.let { it.latitude to it.longitude }
        ?: (40.4168 to -3.7038)

    // Textos de los marcadores del mapa, localizados según el idioma del dispositivo.
    val originTitle = stringResource(R.string.origin_label)
    val destinationTitle = stringResource(R.string.destination_label)
    // FC-041: color de cada marcador según el ranking de coste/km.
    val markerTiers = routeMarkerTiers(stations)
    val stationMarkers = mutableListOf<RouteMapStationMarker>()
    for (row in stations) {
        stationMarkers.add(
            routeMapStationMarker(
                row = row,
                tier = markerTiers[row.station.id] ?: RouteMarkerTier.NONE
            )
        )
    }

    androidx.compose.ui.viewinterop.AndroidView(
        factory = { ctx ->
            org.osmdroid.config.Configuration.getInstance().userAgentValue = "FuelCompare/1.0"
            val mapView = org.osmdroid.views.MapView(ctx)
            mapView.setTileSource(org.osmdroid.tileprovider.tilesource.TileSourceFactory.MAPNIK)
            mapView.setMultiTouchControls(true)
            mapView.setTilesScaledToDpi(true)
            mapView.setClipToPadding(true)
            mapView.clipToOutline = true
            mapView.controller.setZoom(10.0)
            mapView.controller.setCenter(
                org.osmdroid.util.GeoPoint(initialCenter.first, initialCenter.second)
            )
            // FC-042: globo compartido igual que en el mapa de Hoy.
            mapView.tag = RouteMapHolder(StationInfoWindow(mapView))
            mapView
        },
        update = { mapView ->
            val holder = mapView.tag as? RouteMapHolder
                ?: RouteMapHolder(StationInfoWindow(mapView)).also { mapView.tag = it }
            // Cerrar el globo abierto antes de reconstruir los overlays para que
            // no quede un InfoWindow huérfano al cambiar de filtro o estaciones.
            holder.infoWindow.close()
            mapView.overlays.clear()
            addRouteOverlays(
                mapView,
                stationMarkers,
                polyline,
                originTitle,
                destinationTitle,
                holder.infoWindow
            )

            // Ajustar el zoom a la ruta solo cuando cambia (no en cada recomposición).
            if (polyline.isNotEmpty() && holder.polyline != polyline) {
                holder.polyline = polyline
                // Esperar a que el mapa tenga tamaño antes de calcular el encuadre.
                mapView.post { fitRouteOnMap(mapView, polyline) }
            }

            mapView.invalidate()
        },
        modifier = modifier
    )

    DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            when (event) {
                androidx.lifecycle.Lifecycle.Event.ON_RESUME -> {}
                androidx.lifecycle.Lifecycle.Event.ON_PAUSE -> {}
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }
}

/** FC-042: estado del mapa de Ruta con el globo compartido y la ruta ya encuadrada. */
private class RouteMapHolder(
    val infoWindow: StationInfoWindow,
    var polyline: List<Pair<Double, Double>> = emptyList()
)

private fun addRouteOverlays(
    mapView: org.osmdroid.views.MapView,
    stationMarkers: List<RouteMapStationMarker>,
    polyline: List<Pair<Double, Double>>,
    originTitle: String,
    destinationTitle: String,
    sharedInfoWindow: StationInfoWindow
) {
    if (polyline.size >= 2) {
        val points = polyline.map { (lat, lon) ->
            org.osmdroid.util.GeoPoint(lat, lon)
        }

        // Borde oscuro para que la línea destaque sobre el mapa.
        val casing = org.osmdroid.views.overlay.Polyline(mapView)
        casing.setPoints(points)
        casing.outlinePaint.color = android.graphics.Color.parseColor("#0D47A1")
        casing.outlinePaint.strokeWidth = 14f
        casing.outlinePaint.strokeCap = android.graphics.Paint.Cap.ROUND
        casing.outlinePaint.strokeJoin = android.graphics.Paint.Join.ROUND
        mapView.overlays.add(casing)

        val routeLine = org.osmdroid.views.overlay.Polyline(mapView)
        routeLine.setPoints(points)
        routeLine.outlinePaint.color = android.graphics.Color.parseColor("#2196F3")
        routeLine.outlinePaint.strokeWidth = 8f
        routeLine.outlinePaint.strokeCap = android.graphics.Paint.Cap.ROUND
        routeLine.outlinePaint.strokeJoin = android.graphics.Paint.Join.ROUND
        mapView.overlays.add(routeLine)
    }

    if (polyline.isNotEmpty()) {
        addEndpointMarker(mapView, polyline.first(), originTitle, "#4CAF50")
        addEndpointMarker(mapView, polyline.last(), destinationTitle, "#F44336")
    }

    for (marker in stationMarkers) {
        addStationMarker(mapView, marker, sharedInfoWindow)
    }
}

private fun addEndpointMarker(
    mapView: org.osmdroid.views.MapView,
    point: Pair<Double, Double>,
    title: String,
    color: String
) {
    val density = mapView.resources.displayMetrics.density
    val size = (16 * density).toInt()
    val dot = android.graphics.drawable.GradientDrawable().apply {
        shape = android.graphics.drawable.GradientDrawable.OVAL
        setColor(android.graphics.Color.parseColor(color))
        setStroke((3 * density).toInt(), android.graphics.Color.WHITE)
        setSize(size, size)
    }

    val marker = org.osmdroid.views.overlay.Marker(mapView)
    marker.position = org.osmdroid.util.GeoPoint(point.first, point.second)
    marker.title = title
    marker.icon = dot
    marker.setAnchor(
        org.osmdroid.views.overlay.Marker.ANCHOR_CENTER,
        org.osmdroid.views.overlay.Marker.ANCHOR_CENTER
    )
    mapView.overlays.add(marker)
}

private data class RouteMapStationMarker(
    val position: Pair<Double, Double>,
    val info: StationInfoData,
    val tier: RouteMarkerTier
)

// FC-033/FC-042: los textos del marcador se localizan con los helpers y el
// globo muestra los mismos campos que en el mapa de Hoy.
@Composable
private fun routeMapStationMarker(
    row: RouteStationRow,
    tier: RouteMarkerTier
): RouteMapStationMarker {
    val stationNameFallback = stringResource(R.string.station_default_name)
    val bestOption = row.options.minByOrNull { it.costPerKm ?: Double.MAX_VALUE }
    val station = row.station
    val info = if (bestOption == null) {
        val name = station.brand?.takeIf { it.isNotBlank() } ?: stationNameFallback
        StationInfoData(
            title = station.name,
            fuelType = "",
            vehicle = "",
            price = name,
            detail = name,
            latitude = station.latitude,
            longitude = station.longitude,
            stationName = station.name
        )
    } else {
        val fuelLabel = fuelTypeLabel(bestOption.fuelType)
        val priceText = "$fuelLabel ${pricePerUnit(bestOption.pricePerLiter, bestOption.fuelType)}"
        val detailText = bestOption.costPerKm?.let { "${format(it, 4)} €/km" }
            ?: stringResource(R.string.all_prices)
        StationInfoData(
            title = station.name,
            fuelType = fuelLabel,
            vehicle = bestOption.vehicleName ?: "",
            price = priceText,
            detail = detailText,
            latitude = station.latitude,
            longitude = station.longitude,
            stationName = station.name
        )
    }
    return RouteMapStationMarker(
        position = station.latitude to station.longitude,
        info = info,
        tier = tier
    )
}

private fun addStationMarker(
    mapView: org.osmdroid.views.MapView,
    stationMarker: RouteMapStationMarker,
    sharedInfoWindow: StationInfoWindow
) {
    val marker = org.osmdroid.views.overlay.Marker(mapView)
    marker.position = org.osmdroid.util.GeoPoint(stationMarker.position.first, stationMarker.position.second)
    marker.title = stationMarker.info.title
    // FC-042: mismo globo compartido que en Hoy, con botón de navegación.
    marker.relatedObject = stationMarker.info
    marker.infoWindow = sharedInfoWindow
    marker.setOnMarkerClickListener { clicked, map ->
        val data = clicked.relatedObject as? StationInfoData
        if (data != null) {
            sharedInfoWindow.setData(data)
            clicked.showInfoWindow()
            map.controller.animateTo(clicked.position)
        }
        true
    }
    marker.setAnchor(
        org.osmdroid.views.overlay.Marker.ANCHOR_CENTER,
        org.osmdroid.views.overlay.Marker.ANCHOR_BOTTOM
    )
    val drawable = mapView.context.resources.getDrawable(
        org.osmdroid.library.R.drawable.marker_default,
        null
    )
    drawable?.setTint(stationTierColor(stationMarker.tier))
    marker.icon = drawable
    mapView.overlays.add(marker)
}

private fun fitRouteOnMap(
    mapView: org.osmdroid.views.MapView,
    polyline: List<Pair<Double, Double>>
) {
    var minLat = Double.MAX_VALUE
    var maxLat = -Double.MAX_VALUE
    var minLon = Double.MAX_VALUE
    var maxLon = -Double.MAX_VALUE
    for ((lat, lon) in polyline) {
        if (lat < minLat) minLat = lat
        if (lat > maxLat) maxLat = lat
        if (lon < minLon) minLon = lon
        if (lon > maxLon) maxLon = lon
    }

    if (minLat == maxLat && minLon == maxLon) {
        mapView.controller.setZoom(14.0)
        mapView.controller.setCenter(org.osmdroid.util.GeoPoint(minLat, minLon))
    } else {
        val box = org.osmdroid.util.BoundingBox(maxLat, maxLon, minLat, minLon)
        mapView.zoomToBoundingBox(box, false, 80)
    }
}

private fun format(value: Double, decimals: Int): String =
    String.format(Locale.getDefault(), "%.${decimals}f", value)

private fun formatDistance(meters: Double): String {
    if (meters < 1000.0) return "${meters.toInt()} m"
    return String.format(Locale.getDefault(), "%.1f km", meters / 1000.0)
}

private fun formatDuration(seconds: Double): String {
    val minutes = (seconds / 60).toInt()
    val hours = minutes / 60
    val mins = minutes % 60
    return if (hours > 0) "${hours}h ${mins}min" else "${mins} min"
}