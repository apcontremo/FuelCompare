package com.fuelcompare.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.view.View
import android.widget.Button
import android.widget.TextView
import com.fuelcompare.R
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.infowindow.InfoWindow

/** FC-024/FC-042: datos que muestra el globo compartido de una estación en los mapas de Hoy y Ruta. */
data class StationInfoData(
    val title: String,
    val fuelType: String,
    val vehicle: String,
    val price: String,
    val detail: String,
    val latitude: Double,
    val longitude: Double,
    val stationName: String = title
)

/** FC-042: URI geo de navegación hacia una estación, igual que el botón de las tarjetas. */
internal fun stationNavigationUri(latitude: Double, longitude: Double, stationName: String): String =
    "geo:$latitude,$longitude?q=$latitude,$longitude($stationName)"

/** FC-042: abre la ubicación de la estación en Google Maps y, si no está, en cualquier app de mapas. */
private fun openStationInMaps(context: Context, data: StationInfoData) {
    val uri = Uri.parse(stationNavigationUri(data.latitude, data.longitude, data.stationName))
    val intent = Intent(Intent.ACTION_VIEW, uri)
    intent.setPackage("com.google.android.apps.maps")
    try {
        context.startActivity(intent)
    } catch (e: Exception) {
        val fallback = Intent(Intent.ACTION_VIEW, uri)
        context.startActivity(fallback)
    }
}

/** FC-024/FC-042: globo de estación compartido por los mapas de Hoy y Ruta. */
class StationInfoWindow(mapView: MapView) : InfoWindow(R.layout.station_info_window, mapView) {
    fun setData(data: StationInfoData) {
        mView.findViewById<TextView>(R.id.station_title)?.text = data.title
        mView.findViewById<TextView>(R.id.station_fuel_type)?.text = data.fuelType
        mView.findViewById<TextView>(R.id.station_vehicle)?.text = data.vehicle
        mView.findViewById<TextView>(R.id.station_price)?.text = data.price
        mView.findViewById<TextView>(R.id.station_detail)?.text = data.detail
        val navigate = mView.findViewById<Button>(R.id.station_navigate)
        navigate?.visibility = View.VISIBLE
        navigate?.setOnClickListener {
            openStationInMaps(mView.context, data)
        }
    }

    override fun onOpen(item: Any?) {}
    override fun onClose() {}
}
