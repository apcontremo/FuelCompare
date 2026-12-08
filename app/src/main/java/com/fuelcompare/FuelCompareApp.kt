package com.fuelcompare

import android.app.Application
import android.util.Log
import com.fuelcompare.utils.AppLogger
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class FuelCompareApp : Application() {
    override fun onCreate() {
        super.onCreate()
        AppLogger.init(this)
        // Workaround para bug de Compose en MIUI/Xiaomi: "The ACTION_HOVER_EXIT event was not cleared."
        // Este crash ocurre en AndroidComposeView.dispatchHoverEvent y no es un error de la app.
        // Se ignora para evitar cierres inesperados durante el scroll.
        val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            if (throwable is IllegalStateException &&
                throwable.message?.contains("ACTION_HOVER_EXIT") == true
            ) {
                Log.w("FuelCompare", "Ignorando crash de hover de Compose en MIUI", throwable)
                // No re-lanzar: la app continúa funcionando
            } else {
                defaultHandler?.uncaughtException(thread, throwable)
            }
        }
    }
}
