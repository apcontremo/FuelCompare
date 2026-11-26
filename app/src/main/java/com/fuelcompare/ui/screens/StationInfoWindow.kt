package com.fuelcompare.ui.screens

import com.fuelcompare.R
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.infowindow.InfoWindow

class StationInfoWindow(mapView: MapView) : InfoWindow(R.layout.station_info_window, mapView) {
    fun setData(title: String, fuelType: String, vehicle: String, price: String, detail: String) {
        mView.findViewById<android.widget.TextView>(R.id.station_title)?.text = title
        mView.findViewById<android.widget.TextView>(R.id.station_fuel_type)?.text = fuelType
        mView.findViewById<android.widget.TextView>(R.id.station_vehicle)?.text = vehicle
        mView.findViewById<android.widget.TextView>(R.id.station_price)?.text = price
        mView.findViewById<android.widget.TextView>(R.id.station_detail)?.text = detail
    }

    override fun onOpen(item: Any?) {}
    override fun onClose() {}
}