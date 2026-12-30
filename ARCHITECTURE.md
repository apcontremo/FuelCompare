# FuelCompare — Arquitectura

## Capas

```
ui/            Compose (pantallas + ViewModels Hilt)
domain/        Lógica pura y testeable (sin Android)
  ├─ PricingEngine          precio efectivo / descuentos
  ├─ CostEngine             coste/km, 100 km, depósito, mensual, desvío
  ├─ ConsumptionCalculator  consumo real desde repostajes
  ├─ RecommendationEngine   cruce vehículo+combustible+estación+precio
  ├─ RouteDetour            distancia extra y coste del desvío de una estación
  └─ GeoUtils               distancias y corredor de ruta
data/
  ├─ model/     entidades Room
  ├─ local/     DAOs + FuelDatabase + TransactionRunner (importación atómica, FC-026)
  ├─ cache/     SearchCache (FC-013: cajas Ministerio para Hoy y Ruta, rutas y distancias en disco, TTL 2 h/medianoche; FC-029: solo cachea cajas completas y permite completar precios con cachés anteriores)
  ├─ backup/    BackupModels, BackupDto, BackupCodec y BackupTextProvider (FC-026: modelo portable, DTOs JSON y validación de copia de seguridad; FC-033: mensajes localizados con proveedor español por defecto y Android por recursos)
  ├─ transfer/  BackupTransferProtocol, BackupTransferHttp y BackupNsd (FC-032: transferencia directa móvil a móvil por Wi-Fi local/NSD, servidor HTTP temporal y cliente raw); BackupBluetoothProtocol y BackupBluetooth (FC-038: RFCOMM, permisos, descubrimiento y sockets)
  ├─ remote/    Ministerio/Geoportal, Overpass (OSM), Valhalla (rutas), geocodificadores (Photon/CartoCiudad/Nominatim), ReferenceSource (búsqueda online IDAE)
  └─ repository/ FuelRepository, StationRepository (con SearchCache), SettingsRepository, FavoriteRouteRepository, BackupRepository (FC-026)
di/            módulos Hilt
```

La regla es: **domain no depende de Android ni de Retrofit**. Toda la lógica
económica se puede probar con JUnit (`app/src/test`).

## Modelo de datos

| Entidad | Relación |
|---|---|
| `Vehicle` | 1 → N `Fuel` (CASCADE) |
| `Fuel` | 1 → N `Refuel` (CASCADE) |
| `Station` | 1 → N `StationPrice` (CASCADE) |
| `Discount` | marca (`BRAND`) o estación (`STATION`) |
| `AppSetting` | clave-valor para ajustes |
| `FavoriteRoute` | ruta favorita (FC-025): origen/destino/parada con textos y coordenadas, corredor y vehículo asociado |

Consumo activo: `Fuel.activeConsumption` según `activeSource`
(REFERENCE / MANUAL / CALCULATED). `effectiveConsumption` hace fallback ordenado.

## Cálculos

```
precio_efectivo = (precio × (1 - %)) - descuento_lineal  (€/L o €/kWh)
coste_km        = (precio_efectivo / 100) × consumo_100km (L/100 km o kWh/100 km)
coste_depósito  = precio_efectivo × capacidad            (L o kWh)
coste_mensual   = coste_km × km_mes
```

La misma fórmula sirve para carburantes y eléctricos: con `FuelType.ELECTRIC`
el precio se interpreta en €/kWh y el consumo en kWh/100 km, y el resultado es
€/km (FC-031). `CostEngine.costPerKm` centraliza el cálculo y `Format.kt` las
unidades mostradas (L/€/L o kWh/€/kWh).

Varios descuentos aplicables: se suman porcentajes y lineales (documentado en
`PricingEngine`). Un descuento de marca aplica a todas las estaciones de esa marca.

## Fuentes externas (todas gratuitas, sin backend propio)

| Fuente | Uso | Endpoint |
|---|---|---|
| Ministerio / Geoportal | precios oficiales | `geoportalgasolineras.es/geoportal/...` (REST + CSV, TTL 6 h; el cliente intenta IPv6 antes que IPv4) |
| Overpass | gasolineras OSM `amenity=fuel` | `overpass-api.de/api/interpreter` |
| Valhalla | geometría de rutas | router público de Valhalla |
| Photon / CartoCiudad / Nominatim | geocodificación con respaldo | APIs públicas |
| IDAE (`coches.idae.es`) | consumo de referencia WLTP L/100 km o kWh/100 km (búsqueda online) | formulario `/base-datos/marca-y-modelo` + `/ajax` (marcas, modelos, listado y detalle) |

El Geoportal del Ministerio solo publica precios de carburantes (€/L): no
ofrece tarifas de recarga eléctrica (€/kWh) ni existe una fuente abierta
fiable equivalente. La app calcula consumos eléctricos, pero no inventa
precios de recarga y lo explica en Info (FC-031).

### Flujo gasolineras cercanas
1. Overpass devuelve nodos/ways `amenity=fuel` en el radio.
2. Se cruzan por distancia (≤ 300 m) con la lista del Ministerio (caché 6 h).
3. Si hay correspondencia → `verified = true` + precios oficiales.
4. Si no → estación no verificada; se permiten precios manuales.

### Flujo ruta
1. Valhalla devuelve la ruta origen/destino (con parada intermedia opcional).
2. Se unen los tramos (origen → parada, parada → destino) en una sola
   polilínea y se calcula la distancia de cada estación oficial a lo
   largo de esa polilínea completa, de modo que los metros "desde el
   origen" son correctos también para las etapas posteriores (FC-016).
3. Se quedan las que están dentro del corredor configurable (2 km por defecto).
4. Se ordenan por €/km y, a igualdad, por cercanía a la ruta.
5. La lista/mapa muestra el top global por €/km y, además, la mejor estación
   de cada vehículo + combustible (FC-043) para que no se oculte un combustible
   (p. ej. GLP) cuando otro domina el ranking global. Para las estaciones
   mostradas y hasta 3 mejores alternativas por combustible se calcula el
   desvío real por carretera (FC-011/FC-043): se inserta la estación como
   waypoint en la ruta base (antes o después de la parada intermedia según
   `alongRouteMeters`) y se compara la distancia de Valhalla con la ruta base;
   la diferencia es el desvío de ida y vuelta. En cada estación se muestra
   `Desvío ida y vuelta` y por opción de combustible su coste (`km extra ×
   €/km`) y litros. Los cálculos son perezosos, acotados (25 por ruta, 4 en
   paralelo) y se cancelan al calcular otra ruta. Con el coste del desvío se
   calcula el punto de equilibrio independiente por vehículo + combustible
   (`BreakEven`, FC-040/FC-043): cada opción muestra "Más barata hasta/desde
   X L" con la estación contraria y su municipio, y debajo, en otro color, la
   comparación interna de su combustible ("Para GLP, es la más barata
   desde/hasta X L"; o «es la más barata» si es la única de ese combustible),
   sin reordenar por €/km. Listas y mapas de Hoy y Ruta comparten el ranking de
   colores por coste (FC-041): verde, verde amarillento, amarillo y después
   naranja/rojo; gris sin coste. Al pulsar una estación, Hoy y Ruta abren el
   mismo globo (`StationInfoWindow`, FC-042) con botón «Navegar» a la ubicación
   en la app de mapas.
6. Rutas favoritas (FC-025): al calcular una ruta se puede guardar en
   `favorite_routes` con sus coordenadas resueltas, corredor y vehículo. La
   tarjeta "Rutas favoritas" de Ruta permite recargarla con un toque (evita
   geocodificar si hay coordenadas, restaura corredor/vehículo y recalcula) o
   borrarla. Los duplicados se detectan normalizando los textos de
   origen/destino/parada.
7. Selección de combustible en Ruta (FC-029): `FuelTypeSelector`/`fuelTypesForVehicle`
   (`FuelFilter.kt`) ofrecen el mismo selector `Todos` + combustibles del
   vehículo que en Hoy. `RouteViewModel` filtra las opciones con
   `filterRouteStationsByFuel` y elimina las estaciones sin opciones
   (`withFuelOptionsOnly`); si el filtro queda vacío se muestra
   `No hay estaciones de servicio para "<combustible>"`. Al cargar una ruta
   favorita o cambiar de vehículo se vuelve a `Todos`.
   Nota: si el Geoportal no responde (p. ej. 503 en todas las peticiones),
   las estaciones de la caja se toman del catálogo local (CSV en caché,
   estaciones y coordenadas) sin precios (FC-027). Si responde 503 solo en
   algunos productos, `MinistryClient` marca la caja como incompleta, no se
   cachea, `persistOfficials` conserva los precios por tipo que ya hubiera y
   los huecos se completan con cachés anteriores (`mergeOfficialStationsWithCache`).

### Consumos de referencia
`IdaeOnlineReferenceSource` busca online en la base de datos pública WLTP del
IDAE (`coches.idae.es`) cuando el usuario pulsa "Buscar referencia" (marca y
modelo obligatorios). No hay catálogo local de modelos: la consulta obtiene
token/cookies, marcas, modelos, listado WLTP y detalle de cada resultado
(`IdaeParsing` contiene el parseo puro y el emparejamiento por tokens).
La referencia elegida se persiste en Room dentro del combustible del vehículo
(`referenceConsumption`, `referenceMin`, `referenceMax`, `referenceUsers`),
interpretados en L/100 km para carburantes y en kWh/100 km para
`FuelType.ELECTRIC` (FC-031); no se añade un campo ni cambia el esquema (BD
v3). `IdaeParsing` toma `Consumo medio mixto` para no eléctricos y `Consumo
eléctrico` solo si está en kWh para eléctricos (sin rango WLTP del listado); el
consumo eléctrico también puede introducirse manualmente o calcularse desde
repostajes. La interfaz `ConsumptionReferenceSource` permite sustituir la
fuente sin tocar dominio ni UI, y hay cachés en memoria (búsquedas 5 min,
sesión y modelos) para no repetir peticiones. Si se crea un vehículo sin
elegir una referencia, `VehiclesViewModel.addVehicle` toma la primera
coincidencia por marca/modelo/año y crea el vehículo desde ella, añadiendo el
combustible por defecto con `fuelFromReference`.

## Interfaz

El tema (`ui/theme/Theme.kt`) usa siempre el esquema oscuro y dibuja la foto
`res/drawable-nodpi/fondo_carretera.jpg` a pantalla completa con un velo
degradado oscuro encima. Las tarjetas usan `GlassCard` (`ui/theme/Glass.kt`):
paneles oscuros translúcidos con borde claro y esquinas redondeadas; el
parámetro opcional `accent` los tiñe y colorea el borde (verde/ámbar/rojo para
las gasolineras de Hoy y Ruta). La barra inferior, los diálogos y los campos
mantienen fondos oscuros semitransparentes para que el texto sea legible sobre
la foto.

### Idiomas (FC-033)
La app sigue el idioma del dispositivo sin selector interno. El castellano es
el idioma base (`res/values/strings.xml`) y las traducciones están en
`values-en`, `values-ca` (catalán/valenciano), `values-gl`, `values-eu`,
`values-b+ast`, `values-pt` (portugués) y `values-fr` (francés). La
comprobación de `locale_config.xml` de Android 14 (`android-14.0.0_r1`)
confirma soporte para `ast-ES`, `ca-*`, `gl-ES`, `eu-ES`, `es-*`, `en-*`,
`pt-*` y `fr-*`, pero no para `oc`; por eso occitan/aranés (`oc-ES`) se
descarta sin traducción. Todos los textos visibles (Compose, diálogos,
navegación, mapa, accesibilidad, Toasts y avisos de ViewModels/dominio/
repositorios) usan recursos; `Localization.kt` traduce etiquetas automáticas al
pintar, mientras `FuelType.labelEs()`, `ConsumptionSource.labelEs()` y
`DiscountScope.labelEs()` siguen siendo etiquetas estables para filtros,
ordenación y persistencia. `Format.kt` adapta números, fechas y unidades con
`Locale.getDefault()` sin modificar los datos guardados; los errores remotos
crudos se sustituyen por avisos genéricos localizados. `BackupTextProvider`
localiza los mensajes de la copia JSON v1 manteniendo intactos el formato, los
nombres persistidos de enums y el esquema de BD.

### Descuentos (FC-036 y FC-037)
La pestaña inferior se llama **Dctos.** (título de pantalla "Descuentos"). El
diálogo de alta/edición de un descuento `STATION` usa un buscador sobre las
estaciones locales (`StationRepository.allStations()`), con filtro por nombre,
marca, población o dirección, y guarda en `Discount.stationId` el id real de la
estación elegida; no se puede guardar un descuento `STATION` sin estación
seleccionada. Cada tarjeta tiene un botón de edición que abre el mismo diálogo
con los campos precargados y conserva `id` y `active` al guardar (FC-037). En el
listado, si el descuento no tiene etiqueta, el título muestra el nombre de la
estación seguido de su id (p. ej. `REPSOL #1376`), sin población para no
repetir nombres de municipio.

### Copia de seguridad (FC-026)
En **Info** (con `InfoViewModel`) se exporta/importa un JSON legible con cabecera
`format: "fuelcompare-backup"`, `version: 1` y `exported_at` usando Storage
Access Framework (`CreateDocument`/`OpenDocument`, `application/json`).

- **Exporta**: vehículos completos (con combustibles y repostajes), gasolineras
  favoritas y las referenciadas por descuentos `STATION`, rutas favoritas (con
  índice de vehículo), y opcionalmente descuentos y ajustes de radio/corredor.
  No incluye precios ni cachés.
- **Valida** en `BackupCodec`: formato, versión, enums, coordenadas, rangos,
  referencias de índice y valores de ajustes, acumulando errores claros.
- **Importa** en una transacción Room (`TransactionRunner`) sin borrar datos:
  deduplica vehículos, combustibles, repostajes, estaciones, rutas y descuentos;
  conserva lo existente (completa huecos y favoritos) y remapea las referencias
  vehículo→ruta y estación→descuento. La lectura del archivo se limita a 10 MB.

### Transferencia directa móvil a móvil (FC-032 y FC-038)
En **Info** (con `InfoViewModel` y `BackupTransferCard`) se envía/recibe la copia
sin ordenador entre dos móviles con FuelCompare, eligiendo **Wi-Fi** o
**Bluetooth**:

- **Wi-Fi (FC-032):** el emisor publica un servicio NSD `_fuelcompare._tcp`
  (`BackupNsdRegistrar`) y abre un servidor HTTP temporal de una sola descarga
  (`BackupTransferServer`) con un código aleatorio de 6 dígitos; muestra también
  la URL manual `http://host:puerto/backup/<código>`. El receptor descubre
  móviles con `NsdManager` + multicast lock (`BackupNsdDiscovery`), selecciona
  automáticamente el primero (o el que elija el usuario), pide el código de 6
  dígitos y descarga la copia con un cliente `Socket` raw
  (`BackupTransferClient`), evitando abrir cleartext global. Requiere ambos
  móviles en la misma Wi-Fi sin aislamiento de clientes o en un punto de acceso
  compartido.
- **Bluetooth (FC-038):** alternativa RFCOMM sin Wi-Fi ni hotspot. El emisor
  abre un `BluetoothServerSocket` seguro con el UUID fijo de la app
  (`listenUsingRfcommWithServiceRecord`) y se hace visible durante 300 s; el
  receptor descubre emparejados y dispositivos cercanos con `startDiscovery()`
  y un `BroadcastReceiver`, selecciona el móvil origen, introduce el código de
  6 dígitos y conecta con `createRfcommSocketToServiceRecord` (Android pide el
  emparejamiento la primera vez). `BackupBluetoothProtocol` usa un protocolo
  de líneas `FCBT1 <código>` / `FCOK1 <longitud>` + bytes con progreso, y
  reutiliza el límite de 10 MB, el JSON v1, la validación y la deduplicación de
  FC-026. Permisos: `BLUETOOTH`/`BLUETOOTH_ADMIN` hasta Android 11,
  `BLUETOOTH_SCAN`/`BLUETOOTH_CONNECT`/`BLUETOOTH_ADVERTISE` en Android 12+ y
  ubicación en Android 11 o inferior para el descubrimiento. Se solicita
  activar Bluetooth y aceptar la visibilidad desde la tarjeta; la cancelación y
  la desconexión cierran sockets y vuelven a estado inactivo. Limitaciones:
  ambos móviles deben estar cerca y con la pantalla de Info abierta, el emparejamiento
  puede requerir confirmación en ambos, la visibilidad caduca a los ~5 minutos y
  la velocidad RFCOMM es menor que Wi-Fi.
- La descarga reutiliza el JSON v1, la validación y la deduplicación de FC-026
  vía `BackupRepository`. Límite compartido de 10 MB
  (`BackupTransferProtocol.MAX_BACKUP_BYTES`).
- El servidor, NSD, sockets Bluetooth y búsquedas se detienen al salir de Info
  (`DisposableEffect` + `onScreenDisposed`). La dirección manual Wi-Fi se
  mantiene como alternativa.

### Privacidad (FC-034)
La pantalla **Info** incluye la tarjeta "Privacidad: tus datos son tuyos": la
app no requiere cuenta ni tiene backend/servidores propios; vehículos,
combustibles, repostajes, favoritos, rutas, descuentos y ajustes viven solo en
la base de datos Room del dispositivo y no se replican en ninguna nube. Las
copias de seguridad son archivos que el usuario exporta/importa manualmente
(SAF). No hay cookies, cakes ni cucos de seguimiento o publicidad ni cookies
persistentes de terceros; las únicas cookies técnicas son la sesión temporal
que IDAE necesita para sus búsquedas, mantenida solo en memoria.

### Aviso de versión y novedades (FC-039)
La tarjeta superior de **Info** (plegable y plegada por defecto) consulta las
releases públicas de GitHub con `GitHubReleaseNotesSource` (`ReleaseNotesClient.kt`):
ignora borradores y prereleases, ordena por versión semántica y toma el primer
asset `.apk`. `VersionUpdate.kt` (`buildUpdateNotice`) decide si hay una versión
más reciente que `BuildConfig.VERSION_NAME`; si la hay, agrupa por versión las
novedades de todas las releases posteriores hasta la última y muestra el botón
«Descargar APK»; si ya está al día, indica la versión instalada y muestra solo
sus novedades. Las novedades se redactan para usuarios en
`app/src/main/assets/release-notes.json` por idioma (`es`, `en`, `ca`, `gl`,
`eu`, `ast`, `pt`, `fr`, con caída a `es`); la app intenta leer el mismo fichero
desde `raw.githubusercontent.com` y lo fusiona con la copia local embebida como
respaldo. Si una versión no tiene notas curadas no se usa el cuerpo técnico de
GitHub. Las tarjetas de privacidad, aviso eléctrico y actualización comparten
`CollapsibleInfoCard` y empiezan plegadas.

## Estado actual (esqueleto funcional)

- [x] Proyecto Gradle + Hilt + Room + Compose compilando
- [x] Entidades y DAOs completos
- [x] Motor de precios, costes, consumos, ranking y desvío
- [x] Clientes Ministerio/Geoportal / Overpass / Valhalla con mapeo y normalización
- [x] Repositorios de vehículos, repostajes, estaciones y precios
- [x] Pantalla principal con recomendación + navegación + selector de vehículo (Mis coches / Coche específico / Todos)
- [x] Alta, edición y borrado de vehículos + coche favorito
- [x] Detalle de vehículo: combustibles, fuentes de consumo, búsqueda de referencia, repostajes
- [x] Gasolineras cercanas integradas en "Hoy" con opciones de combustible por coche y coste/km
- [x] Hoy: filtro de las N más baratas visible en lista y mapa (3/5/10/Todas, por defecto 5; FC-044)
- [x] Pantalla de ruta origen/destino + corredor (Valhalla)
- [x] Rutas favoritas: guardar, recargar y borrar desde Ruta (FC-025)
- [x] Ruta: selección de combustibles por vehículo y precios resistentes a 503 parcial (FC-029)
- [x] Gestión de descuentos en UI (FC-036: buscador de estaciones para descuentos de estación y título con nombre + id; FC-037: edición y pestaña Dctos.)
- [x] Mapas en Hoy y Ruta (OSMDroid)
- [x] Búsqueda online de consumos de referencia en IDAE (FC-007), sin catálogo local; la referencia elegida se guarda en Room con el vehículo
- [x] Coche eléctrico: consumo en kWh/100 km (IDAE o manual), coste/km, desvío, ranking, unidades kWh/€/kWh y aviso de ausencia de precios oficiales de recarga en Info (FC-031)
- [x] Nota de privacidad en Info: sin cuenta, servidores propios ni nube; datos locales y sin cookies de seguimiento (FC-034)
- [x] Aviso de nueva versión en Info: novedades de usuario por idioma (locales y remotas), versiones intermedias agrupadas, descarga del último APK y tarjetas plegables (FC-039)
- [x] Interfaz "cristal": foto de carretera de fondo, tema oscuro translúcido y tarjetas `GlassCard`
- [x] Multiidioma según el idioma del dispositivo: castellano base, inglés, catalán/valenciano, gallego, euskera, asturiano, portugués y francés con recursos Android; formato numérico/fechas y mensajes de backup localizados (FC-033)
- [x] Transferencia directa móvil a móvil por Wi-Fi local/NSD: servidor HTTP temporal, código de 6 dígitos, selección automática y dirección manual, reutilizando JSON v1/validación/deduplicación (FC-032)
- [x] Transferencia directa móvil a móvil por Bluetooth RFCOMM: visibilidad, descubrimiento/emparejamiento, código de 6 dígitos, progreso, cancelación y textos en 8 idiomas (FC-038)
- [x] Tests JUnit del núcleo (+ GeoBox, parsing decimales, ordenación de ruta)
- [x] Gasolineras integradas en "Hoy" como pantalla de gasolineras (FC-003 descartada como pantalla dedicada; el buscador por nombre también consulta estaciones fuera del radio)
- [ ] Ajustes persistentes (radio, km/mes, corredor) (FC-002)
- [x] Home: distancia real del desvío con router (FC-006)
- [x] Ruta: coste de ida y vuelta del desvío con waypoint real (FC-011)
- [x] Ruta: punto de equilibrio del desvío ("más barata hasta/desde X L", FC-040)
- [x] Mapa de Ruta: marcadores coloreados por ranking de coste/km (FC-041)
- [x] Globo de estación compartido en Hoy y Ruta con botón de navegación (FC-042)
- [x] Ruta: comparación interna por combustible con mejor estación y pista propia (FC-043)
- [x] Resaltar cajas de gasolineras en Hoy y Ruta (FC-009)
- [x] Ruta: distancias "desde el origen" en rutas con paradas (FC-016)
- [x] Cliente del Geoportal prioriza IPv6 (FC-017)
- [x] Caché de búsquedas cercanas y rutas con TTL 2 h y corte a medianoche (FC-013)
- [ ] Ubicación en segundo plano / refresco periódico
- [x] Exportar/importar datos (vehículos, rutas y gasolineras favoritas, descuentos y ajustes opcionales) en JSON portable PC-a-PC vía SAF (FC-026)

## Decisiones pendientes

- Mapa: OSMDroid ya está integrado en Hoy y Ruta; valorar MapLibre si se necesita más.
- `fallbackToDestructiveMigration` es aceptable en desarrollo; sustituir por
  migraciones reales antes de publicar.
- El coste del desvío en Hoy usa distancia real por carretera (Valhalla) para
  el cálculo del coste total con desplazamiento (FC-006). `Detour`,
  `CostOption.detourCost` y `OsrmApi` siguen disponibles pero `routeDistanceMeters`
  en `StationRepository` es la implementación activa.
- `AppSettingsDao` existe pero ninguna pantalla lo usa: radio, corredor y km/mes
  no se persisten (FC-002).
