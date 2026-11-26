# FuelCompare

App Android para decidir **qué vehículo y combustible es más económico** en cada
momento, usando precios reales, consumos reales y descuentos.

Especificación completa: [`prompt.md`](prompt.md)
Arquitectura y estado: [`ARCHITECTURE.md`](ARCHITECTURE.md)
Relevo para el siguiente LLM: [`HANDOFF.md`](HANDOFF.md)

## Stack

Kotlin · Jetpack Compose · Material 3 · Hilt · Room · Retrofit · OSMDroid ·
FusedLocation · APIs gratuitas (Ministerio, Overpass/OSM, OSRM).

## Compilar

```bash
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
```

APK: `app/build/outputs/apk/debug/app-debug.apk`

## Pantallas

- **Hoy**: recomendación (vehículo + combustible + gasolinera + €/km) y alternativas.
- **Gasolineras**: cercanas, favoritas, precio manual, orden por coste/km, precio,
  distancia o marca.
- **Vehículos**: alta, listado y detalle con combustibles y repostajes.
- **Ajustes**: fuentes y estado de integraciones.
