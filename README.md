# FuelCompare

App Android para decidir **qué vehículo y combustible es más económico** en cada
momento, usando precios reales, consumos reales y descuentos.

Especificación completa: [`prompt.md`](prompt.md)
Arquitectura y estado: [`ARCHITECTURE.md`](ARCHITECTURE.md)
Relevo para el siguiente LLM: [`HANDOFF.md`](HANDOFF.md)

## Stack

Kotlin · Jetpack Compose · Material 3 · Hilt · Room · Retrofit · OSMDroid ·
FusedLocation · APIs gratuitas (Ministerio/Geoportal, Overpass/OSM, Valhalla,
Photon/CartoCiudad/Nominatim).

## Compilar

```bash
export JAVA_HOME="$(/usr/libexec/java_home -v 17)"
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
```

APK: `app/build/outputs/apk/debug/app-debug.apk`

## Pantallas

- **Hoy**: recomendación (vehículo + combustible + gasolinera + €/km),
  alternativas, radio, favoritas y mapa.
- **Ruta**: origen/destino/parada intermedia, corredor configurable, ruta
  Valhalla y gasolineras del corredor con litros y €/km, lista/mapa.
- **Vehículos**: alta, listado, favorito y detalle con combustibles y repostajes.
- **Descuentos**: alta, activación y borrado de descuentos por marca/estación.
- **Ajustes**: fuentes y estado de integraciones (informativa por ahora).
