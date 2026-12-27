package com.fuelcompare.ui

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Map
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.fuelcompare.R
import com.fuelcompare.ui.screens.DiscountsScreen
import com.fuelcompare.ui.screens.HomeScreen
import com.fuelcompare.ui.screens.InfoScreen
import com.fuelcompare.ui.screens.RouteScreen
import com.fuelcompare.ui.screens.VehicleDetailScreen
import com.fuelcompare.ui.screens.VehiclesScreen

private data class Dest(
    val route: String,
    @StringRes val labelRes: Int,
    val icon: ImageVector
)

private val destinations = listOf(
    Dest("home", R.string.nav_home, Icons.Default.Home),
    Dest("vehicles", R.string.nav_vehicles, Icons.Default.DirectionsCar),
    Dest("route", R.string.nav_route, Icons.Default.Map),
    // FC-022: "Descuentos" no cabe en el ancho de una pestaña y partía en dos líneas.
    // FC-037: "Ofertas" se confundía con otra pantalla; se usa "Dctos.".
    // FC-033: los rótulos se resuelven con recursos según el idioma del dispositivo.
    Dest("discounts", R.string.nav_discounts, Icons.Default.LocalOffer),
    // FC-023: la antigua pantalla "Ajustes" era informativa; ahora es "Info".
    Dest("info", R.string.nav_info, Icons.Default.Info)
)

@Composable
fun AppNav() {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val current = backStack?.destination?.route

    Scaffold(
        containerColor = Color.Transparent,
        bottomBar = {
            NavigationBar(
                containerColor = Color(0xD90D151A),
                tonalElevation = 0.dp
            ) {
                destinations.forEach { dest ->
                    val label = stringResource(dest.labelRes)
                    NavigationBarItem(
                        selected = current == dest.route,
                        onClick = {
                            navController.navigate(dest.route) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(dest.icon, contentDescription = label) },
                        label = { Text(label, maxLines = 1, softWrap = false) }
                    )
                }
            }
        }
    ) { padding ->
        NavHost(navController, startDestination = "home") {
            composable("home") {
                HomeScreen(
                    padding = padding,
                    onOpenVehicles = { navController.navigate("vehicles") }
                )
            }
            composable("vehicles") { VehiclesScreen(
                padding = padding,
                onOpenVehicle = { id -> navController.navigate("vehicle/$id") }
            ) }
            composable(
                route = "vehicle/{vehicleId}",
                arguments = listOf(navArgument("vehicleId") { type = NavType.LongType })
            ) {
                VehicleDetailScreen(
                    padding = padding,
                    onBack = { navController.popBackStack() }
                )
            }
            composable("discounts") { DiscountsScreen(padding) }
            composable("route") { RouteScreen(padding) }
            composable("info") { InfoScreen(padding) }
        }
    }
}