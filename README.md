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

APK compilado (debug): `app/build/outputs/apk/debug/app-debug.apk` (lo genera
`./gradlew :app:assembleDebug`). Instalar con
`adb install -r app/build/outputs/apk/debug/app-debug.apk`.

⚠️ **Dispositivo conectado obligatorio para instalar el APK:** los comandos de `adb install` y `adb shell` requieren que el móvil esté conectado por USB con depuración USB activada. Si el dispositivo no está conectado, emite un warning y no continúes con los comandos de `adb`; solo compila y prueba con `./gradlew :app:testDebugUnitTest`.

## Pantallas

- **Hoy**: recomendación (vehículo + combustible + gasolinera + €/km),
  alternativas, radio, favoritas y mapa. En eléctricos usa kWh/100 km,
  kWh y €/kWh.
- **Ruta**: origen/destino/parada intermedia, corredor configurable, ruta
  Valhalla y gasolineras del corredor con litros o kWh y €/km, lista/mapa y
  distancia desde el origen de cada estación (con paradas, sobre la ruta
  completa).
- **Vehículos**: alta, listado, favorito y detalle con combustibles y repostajes. Al crear un vehículo sin referencia elegida, se toma la primera coincidencia de la base IDAE y se crea su combustible por defecto.
- **Dctos.**: alta, edición, activación y borrado de descuentos por marca/estación. Los de estación se crean con un buscador de estaciones y, sin etiqueta, se listan como nombre de estación + id.
- **Info**: fuentes, créditos, aviso de nueva versión con novedades de usuario
  y descarga del último APK (FC-039), nota de privacidad (sin cuenta,
  servidores propios, nube ni cookies de seguimiento), copia de seguridad JSON
  (exportar/importar datos entre dispositivos vía archivo portable) y
  transferencia directa entre móviles por Wi-Fi local/NSD con código de 6
  dígitos o dirección manual (FC-032) y por Bluetooth RFCOMM sin necesidad de
  red Wi-Fi (FC-038). Las tarjetas de actualización, privacidad y aviso
  eléctrico son plegables y empiezan plegadas.

## Idiomas

La app usa el idioma del dispositivo, sin selector interno: castellano base,
inglés, catalán/valenciano, gallego, euskera, asturiano, portugués y francés,
según los locales soportados por Android (`oc-ES` se descarta porque Android
14 no incluye `oc`). Números, fechas, unidades y mensajes de copia de
seguridad se adaptan al locale sin cambiar los datos guardados; estaciones,
direcciones y contenido del usuario no se traducen (FC-033).

## Coche eléctrico

Calcula el consumo en kWh/100 km (manual o referencia IDAE), el coste/km y las
unidades en kWh/€/kWh (FC-031). El Geoportal del Ministerio no publica tarifas
de recarga eléctrica (€/kWh) ni hay una fuente abierta fiable equivalente, así
que la app no inventa precios de recarga y muestra un aviso en Info.
