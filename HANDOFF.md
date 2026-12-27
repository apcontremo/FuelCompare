# FuelCompare — HANDOFF (última actualización: 27/12/2026 · versión 1.0)

> Versión actual: **1.0** (versionCode 2) · GitHub Releases: https://github.com/apcontremo/FuelCompare/releases

> APK compilada (debug): `app/build/outputs/apk/debug/app-debug.apk`

> Datos locales y datos de prueba reales: `LOCAL.md` (ignorado por git).

> Para el siguiente LLM. Lea este documento antes de tocar código. Tokens limitados:
> prioriza bases sólidas, compila y prueba antes de seguir.

## 1. Estado actual (verificado en dispositivo)

### ✅ Build y tests

```
./gradlew :app:assembleDebug :app:testDebugUnitTest --console=plain
→ BUILD SUCCESSFUL
→ 144 tests en verde
```

### ✅ Instalación en dispositivo

**APK compilado (debug):** `app/build/outputs/apk/debug/app-debug.apk` (lo genera `./gradlew :app:assembleDebug`).

```
export JAVA_HOME="$(/usr/libexec/java_home -v 17)"
./gradlew :app:assembleDebug
~/Library/Android/sdk/platform-tools/adb install -r app/build/outputs/apk/debug/app-debug.apk
~/Library/Android/sdk/platform-tools/adb shell am start -n com.fuelcompare/com.fuelcompare.MainActivity
```

### ✅ Pantallas funcionales

| Pantalla | Estado | Qué hace |
|---|---|---|
| **Hoy** | ✅ | Recomendación **siempre por coste/km**; con el toggle "Incluir desplazamiento" (activo por defecto, litros 10/20/50) añade el coste total del repostaje (combustible + ida/vuelta), desglose por tarjeta y aviso "más barata hasta/desde X L" sin cambiar el ranking. Selector de vehículo (Mis coches / Coche específico / Todos), radio 5/10/20 km (se recuerda el último elegido, FC-002), filtro de favoritas, vista de mapa con rótulo único por estación (FC-024), buscador por nombre con precios/€/km, filtro de las N más baratas y resaltado de cajas verde/ámbar/rojo según rentabilidad (FC-009). En eléctricos muestra kWh, €/kWh y coste/km con consumo en kWh/100 km (FC-031). |
| **Vehículos** | ✅ | Lista, alta, **edición**, **borrado** y **coche favorito** (estrella). Alta/edición con **Nombre opcional** (si se deja vacío se deriva de Marca + Modelo), Marca/Modelo obligatorios y Año opcional; **Buscar referencia** con resultados que muestran la revisión y su año (p. ej. `Volkswagen Passat B8 2.0 TDI 190 CV (2017)`) y rellenan marca/modelo/año. El favorito se preselecciona al entrar en "Hoy"; el usuario puede cambiar a otro coche o a "Mis coches". Navegación a detalle. Las referencias eléctricas se muestran en kWh/100 km (FC-031). Si no se elige referencia al crear, se toma la primera coincidencia de la base IDAE y se crea su combustible por defecto (FC-035). |
| **Ruta** | ✅ | Origen/destino/parada intermedia, corredor (2 km por defecto; se recuerda el último elegido, FC-002), ruta Valhalla, lista/mapa y gasolineras del corredor con coste/km, `≈ X L · Y km desde el origen`, consumo estimado y **desvío real ida y vuelta** con su coste/litros por combustible (FC-011). Coche favorito preseleccionado. El origen puede ser la ubicación actual del móvil (FC-015). Con paradas, los metros "desde el origen" de cada estación se calculan sobre la ruta completa unida (FC-016). **Rutas favoritas (FC-025):** botón "Guardar ruta en favoritas" tras calcular y tarjeta "Rutas favoritas" para recargar con un toque (coordenadas guardadas, corredor y vehículo) o borrar. **Combustibles por vehículo (FC-029):** selector `Todos` + combustibles del vehículo igual que en Hoy; filtra estaciones/opciones, oculta estaciones sin opciones y avisa `No hay estaciones de servicio para "<combustible>"` si el filtro se queda vacío. En eléctricos usa kWh y €/kWh en estimación, desvío y precios (FC-031). |
| **Detalle vehículo** | ✅ | Combustibles (alta/edición/borrado), fuentes de consumo (Referencia/Manual/Calculado), **búsqueda de referencia** por marca+modelo, repostajes (alta/borrado), consumo calculado. En eléctricos los consumos, la batería y los repostajes se muestran en kWh/100 km, kWh y €/kWh (FC-031). |
| **Info** | ✅ | Pantalla "Información y créditos": radio de búsqueda, fuentes de precios, gasolineras, rutas, geocodificación, consumos de referencia y funcionamiento. Antes se llamaba "Ajustes" y no tenía nada editable (FC-023). FC-002 se resolvió sin pantalla de ajustes: radio y corredor se recuerdan automáticamente (`km/mes` sigue sin uso). **Copia de seguridad (FC-026):** exporta/importa vehículos con combustibles y repostajes, gasolineras favoritas, rutas favoritas, descuentos (opcional) y ajustes de radio/corredor (opcional) en JSON portable vía SAF, con resumen de lo importado o errores claros. **Aviso de coche eléctrico (FC-031):** explica que el Geoportal solo publica precios de carburantes (€/L), no tarifas de recarga (€/kWh), y que no hay fuente abierta fiable equivalente; la app calcula consumo eléctrico pero no muestra precios oficiales de recarga. **Nota de privacidad (FC-034):** tarjeta "Privacidad: tus datos son tuyos" con ausencia de cuenta, servidores propios y nube, datos solo en la BD local, copias manuales y sin cookies de seguimiento (solo sesión técnica temporal de IDAE en memoria). **Transferencia directa móvil-a-móvil (FC-032):** tarjeta para enviar/recibir la copia por Wi-Fi local (servidor HTTP temporal de una sola descarga + NSD, código de 6 dígitos, selección automática del móvil detectado y dirección manual como alternativa), reutilizando JSON v1, validación y deduplicación de FC-026. |
| **Gasolineras** | ✅ | Integrada en "Hoy", que actúa como pantalla de gasolineras: lista cercana, búsqueda por nombre, favoritas y mapa. FC-003 descartada: el buscador por nombre consulta la base local y el Ministerio sin limitarse al radio de búsqueda, para consultar precios de una estación concreta. |
| **Descuentos** | ✅ | `DiscountsScreen` + `DiscountsViewModel`: crear, **editar**, activar/desactivar y borrar descuentos de marca/estación; se aplican al coste. La pestaña inferior se llama **Dctos.** (FC-037). El descuento de estación usa un buscador de estaciones locales (FC-036) y, sin etiqueta, el listado muestra nombre de estación + id. |

### ✅ Correcciones clave de esta sesión

1. **GLP visible en gasolineras:** `MinistryApi.kt` — `@SerializedName` corregido: `"Precio Gases licuados del petróleo"` y `"Precio Gas Natural Comprimido"` (antes eran `"Precio GLP"` y `"Precio GNC"` que nunca coincidían).
2. **Fuente de referencia:** `ConsumptionReferenceSource` está conectado a `IdaeOnlineReferenceSource`, que busca online en la base de datos pública WLTP del IDAE (`coches.idae.es`) sin catálogo local de modelos. La referencia elegida (consumo medio/min/máx y combustible) se guarda en Room dentro del vehículo/combustible (FC-007).
3. **Búsqueda de referencia en detalle vehículo:** `VehicleDetailViewModel.searchReference(query)` + UI en `AddFuelDialog` (botón "Buscar referencia" que rellena consumo automático).
4. **Editar y borrar vehículos:** `VehiclesViewModel.updateVehicle`/`deleteVehicle` + `VehiclesScreen` con botones Editar/Eliminar por fila y diálogos de confirmación.
5. **Nueva pantalla "Hoy" con selector de coche:** `HomeViewModel` reescrito con `VehicleSelection` (AllVehicles / Single / AllPrices), `HomeFuelOption`, `HomeStationRow`. Marca el mejor coste/km por estación en verde.
6. **MinistryClient:** descarga JSON a caché de disco (TTL 6h), parseo streaming Gson, filtro por caja geográfica `GeoBox`. Todo en `Dispatchers.IO` (no bloquea UI).
7. **GeoBox:** nueva clase en `GeoUtils.kt` para prefiltro geográfico eficiente.
8. **Migración al Geoportal (06/12/2026):** el endpoint antiguo `sedeaplicaciones.minetur.gob.es/.../EstacionesTerrestres/` devuelve HTTP 503. `MinistryClient` usa ahora:
   - Catálogo CSV `geoportalgasolineras.es/geoportal/downloadCSVEstacionesDeServicio` (~3 MB, TTL 6 h) para nombres/direcciones/coordenadas.
   - `POST /geoportal/rest/busquedaEstacionesMapa` por producto y bbox (precios compactos; productos 1, 3, 4, 5, 17 y 18).
   - `GET /geoportal/rest/{id}/busquedaEstacionPrecio` solo para búsquedas por nombre (máx. 50 estaciones).
   - El buscador de "Hoy" tiene debounce de 350 ms para no lanzar una búsqueda por cada tecla.
9. **Coste total con desplazamiento (07/12/2026):** en "Hoy", toggle "Solo precio/L" / "Incluir desplazamiento" (activo por defecto) y litros (10/20/50). Calcula `precio_efectivo × L + ida/vuelta × coste/km` y lo muestra como información adicional. **El ranking y la recomendación siguen siendo por coste/km** (el GLP puede ser más barato por litro pero más caro por km porque se consume más). Cada tarjeta muestra siempre `€/km` y, con el modo activo, una línea `total = combustible + desplazamiento`. `BreakEven.kt` calcula la envolvente de coste por vehículo+combustible y muestra "Más barata hasta X L" / "Más barata desde X L"; las opciones con el mismo precio y un desvío casi idéntico (p. ej. gasolineras enfrentadas) comparten el mismo aviso. Cada aviso incluye la estación contraria y su distancia ("… · después, BALLENOIL (4.6 km)" / "… · antes, GVOIL (623 m)"), así se ven siempre las dos caras del punto de equilibrio. El `€/km` de la opción más económica se resalta en verde y negrita en la recomendación, en la mejor opción de cada estación y en "Otras opciones". Con el modo total activo, la opción destacada de cada combustible y la recomendación principal son las que ganan **con los litros seleccionados** (las que solo ganan a partir de más litros no se destacan); el encabezado pasa a "Otras opciones · mejor para N L".
10. **Coche favorito (07/12/2026):** `Vehicle.isFavorite` (un solo favorito, `FuelRepository.setFavoriteVehicle` limpia el anterior). En **Vehículos**, estrella por fila + etiqueta "Favorito". `HomeViewModel.selectionOrDefault` preselecciona el favorito al entrar en "Hoy" hasta que el usuario elige otro modo en la sesión. La BD sube a versión 2 con migración `MIGRATION_1_2` (`ALTER TABLE vehicles ADD COLUMN isFavorite`), sin perder datos.
11. **Ruta: valores por defecto (08/12/2026):** el corredor arranca en **2 km** (en un viaje no interesa desviarse mucho) y el coche favorito se selecciona automáticamente al entrar por primera vez; el usuario puede cambiar ambos.
12. **Ruta: combustible estimado hasta la estación (08/12/2026):** cada opción muestra `≈ X L · Y km desde el origen` y el consumo usado (`Consumo estimado 6,2 L/100 km`), calculado con la distancia recorrida sobre la ruta hasta el punto más cercano a la gasolinera más el desvío, y el consumo del combustible. No hay veredicto de "te llega": el conductor compara los litros con lo que le queda en el depósito. Las estaciones se ordenan por coste/km y, a igualdad, por cercanía a la ruta (`sortedForRoute`, con tests).
13. **Sugerencias de Ruta con respaldo (08/12/2026):** el Photon público puede estar caído (timeouts). `RouteViewModel.suggestPlaces` consulta en paralelo Photon (900 ms de preferencia) y CartoCiudad, el geocodificador oficial español; si ambos fallan, usa Nominatim. `geocodePlace` (origen/destino/parada intermedia) sigue el mismo orden. Los candidatos de CartoCiudad se reordenan para que los nombres que empiezan por la consulta salgan primero (los municipios venían al final). Nuevos `CartoCiudadApi.kt` y `NominatimApi.kt`, providers en `AppModule` y tests en `PlaceMappingTest`.
14. **Robustez del Geoportal:** `busquedaEstacionesMapa` valida el objeto completo (si falta `idProvincia` responde error). `MinistryClient` ya envía el filtro completo; se añadieron reintentos (3 intentos) ante fallos de red transitorios. Un corte de DNS del móvil puede seguir mostrando error hasta reintentar.
15. **Buscador por nombre con precios (08/12/2026, FC-012):** los resultados del buscador de "Hoy" muestran todos los combustibles con precio de cada estación y su €/km (si hay un vehículo con consumo para ese combustible). Además de la BD local se consulta el Ministerio para refrescar precios. No aplica coste de desplazamiento porque no hay distancia de referencia.
16. **Resaltar cajas en Hoy y Ruta (09/12/2026, FC-009):** cada tarjeta de gasolinera en Hoy y en Ruta tiene un borde y un fondo suave verde/ámbar/rojo según su mejor coste/km relativo a las demás estaciones mostradas (top 3 = verde, mediana = límite ámbar, por encima = rojo). Se usa el coste total con desplazamiento si el modo está activado.
17. **Distancia real del desvío en Hoy (09/12/2026, FC-006):** el coste de desplazamiento ("Incluir desplazamiento") usa ahora la distancia real por carretera desde la ubicación del usuario hasta cada estación, calculada con Valhalla, en lugar de la distancia en línea recta × 2. El ranking sigue siendo por coste/km; el coste del desvío es información adicional.
18. **Ruta con paradas: distancias desde el origen (09/12/2026, FC-016):** `RouteViewModel.mergeRouteLegs` une los tramos (origen → parada y parada → destino) y recalcula la distancia "desde el origen" de cada estación sobre la polilínea completa; una estación presente en ambos tramos se conserva una sola vez (la más cercana a la ruta). `RouteScreen` pide una ubicación fresca (`getCurrentLocation`) como origen cuando el origen es "Mi ubicación" y solo usa `lastLocation` como respaldo; no sobreescribe un origen escrito a mano.
19. **Cliente del Geoportal prioriza IPv6 (09/12/2026, FC-017):** el backend IPv4 del Geoportal devolvía 503 mientras que el IPv6 respondía con normalidad. `MinistryClient` usa `Ipv6FirstDns` para intentar IPv6 primero (OkHttp recurre a IPv4 si la red no tiene IPv6). Además, un 5xx/429 se trata como fallo transitorio (reintento) y ya no divide la caja (eso multiplicaba las peticiones y empeoraba la saturación).
20. **Formulario de vehículo alineado (21/12/2026, FC-018):** en `VehicleEditorDialog` el botón "Buscar referencia" estaba dentro de la fila de Marca/Modelo y las aplastaba. Ahora los campos ocupan el ancho del diálogo, Marca/Modelo comparten fila a partes iguales, "Buscar referencia" es un botón a ancho completo con icono, Año abre teclado numérico y el contenido tiene scroll vertical. El selector de referencias también tiene scroll y muestra hasta 20 resultados.
21. **Nombre opcional y edición de vehículo (21/12/2026, FC-019):** el formulario incluye "Nombre (opcional)"; si se deja vacío, el nombre se compone de Marca + Modelo (`derivedVehicleName`/`effectiveVehicleName` en `domain/VehicleName.kt`). Marca y Modelo son obligatorios; la vista previa muestra "Se guardará como «…»". En la lista/selector no se duplica la marca si ya está en el nombre y se muestra el año debajo. **Corregido:** pulsar Editar en la lista no abría el diálogo (solo asignaba `editingVehicle`); ahora `onEdit` carga los campos (incluido el año) y abre el diálogo, y la inicialización ya no se ejecuta al recomponer tras el selector de referencias (antes pisaba marca/modelo/año con los valores antiguos). Los vehículos con nombre derivado editan el nombre como campo vacío para seguir derivándolo; los alias propios se precargan.
22. **Buscador de referencias útil (21/12/2026, FC-020; sustituido por FC-007):** la fuente activa pasó a ser `CompositeConsumptionReferenceSource` (catálogo local IDAE + base embebida, deduplicada por etiqueta+combustible). Antes solo se usaba el catálogo IDAE (12 modelos, sin Volkswagen). Añadidas al embebido las revisiones del Volkswagen Passat. La búsqueda admite palabras en cualquier orden y sin acentos (`matchesReferenceQuery`: "volkswagen passat", "passat 2.0", "c-elysee citroen") y también por año. La fuente EPA sigue sin conectarse (lenta/bloqueante y solo mercado EE.UU.). **Desde FC-007 ya no hay catálogo local ni base embebida: todo se consulta online en `coches.idae.es`.**
23. **Año de la referencia en el vehículo (21/12/2026, FC-021):** `ConsumptionReference` tiene `year`; las revisiones del Passat se separan por generación/año (B7 2.0 TDI 140 CV 2012; B8 2.0 TDI 150 CV 2016; B8 2.0 TDI 190 CV 2017; etc.). El selector muestra `etiqueta (año) · consumo` y al elegirla se rellena el campo Año del formulario, que se guarda con el vehículo y se muestra al editar y en la lista. Si la referencia no trae año (IDAE), se respeta el año escrito a mano. También aplicado en el buscador de referencias del detalle de vehículo.
24. **Etiqueta "Ofertas" en la barra inferior (21/12/2026, FC-022):** en `AppNav.kt` la pestaña de descuentos mostraba "Descuentos" partido en dos líneas ("Descuent" / "os") porque no cabe en ~88 dp. Ahora la etiqueta es **"Ofertas"** (el título de la pantalla sigue siendo "Descuentos") y todas las etiquetas del `NavigationBar` llevan `maxLines = 1, softWrap = false`.
25. **Pantalla "Ajustes" → "Info" (21/12/2026, FC-023):** no había nada que ajustar. La pestaña pasa a **"Info"** con `Icons.Default.Info` y ruta `info`; `SettingsScreen.kt` se sustituye por `InfoScreen.kt`, titulada "Información y créditos", con las fuentes de datos (Geoportal, OSM/Overpass, Valhalla, Photon/CartoCiudad/Nominatim, consumos online del IDAE) y el radio de búsqueda como información.
26. **Radio de Hoy y corredor de Ruta persistentes (21/12/2026, FC-002):** sin pantalla de ajustes ni `km/mes`. `SettingsRepository` (`SettingsRepositoryImpl` + `AppSettingsDao`) guarda en `app_settings` el último radio elegido en Hoy (`home_radius_km`: 5/10/20, por defecto 10) y el último corredor de Ruta (`route_corridor_meters`: 2/5/10/20 km, por defecto 2000); valores ausentes/corruptos/fuera de chips caen al valor por defecto y los no permitidos no se escriben. El estado vive en `HomeUiState.radiusKm` y `RouteUiState.corridorMeters`; al pulsar un chip se actualiza, se persiste y se usa en la búsqueda/ruta. Verificado en dispositivo: 20 km en Hoy y 5 km en Ruta sobreviven a cerrar y reabrir la app. La fila de radio de Info ya no dice "no se guarda todavía".
27. **Mapa de Hoy: un solo rótulo a la vez (21/12/2026, FC-024):** cada marcador creaba su propio `StationInfoWindow`, así que al abrir otra gasolinera el rótulo anterior seguía visible debajo y quedaba tapado por el nuevo. Todos los marcadores comparten ahora un único `StationInfoWindow` (`StationMapHolder`); el rótulo se rellena con los datos del marcador pulsado (`StationInfoData` en `relatedObject`), se cierra el anterior y también se cierra al reconstruir los overlays por cambio de filtro. Se mantiene el formato de rótulo de Hoy; Ruta no cambia.
28. **FC-003 descartada (22/12/2026):** no habrá pantalla dedicada de gasolineras. "Hoy" es esa pantalla: lista cercana con radio, favoritas, mapa y buscador por nombre. `HomeViewModel.searchStationsByName` busca en todas las estaciones locales y en el Ministerio (`StationRepository.searchByName`) sin aplicar el radio de acción, así que permite consultar precios de una estación concreta fuera del radio. Decisión reflejada en `todo.md` y `ARCHITECTURE.md`; sin cambios de código.
29. **Caché de búsquedas cercanas y rutas (22/12/2026, FC-013):** `SearchCache` (`data/cache/SearchCache.kt`) guarda en disco (`cacheDir/fc_search_cache/`) las cajas de estaciones del Ministerio, las rutas de Valhalla y las distancias por carretera. Las claves (`CacheKeys`) normalizan coordenadas a 4 decimales (~11 m) e incluyen radio/caja, puntos de ruta y opciones (peajes); `CachePolicy` invalida a la hora o al cruzar la medianoche (00:00 local). `StationRepositoryImpl` reutiliza las entradas frescas en `stationsInBox`, `stationsAlongRoute` y `routeDistanceMeters`, sin cachear fallos; los precios efectivos, descuentos, vehículos y favoritas se siguen calculando desde Room. Verificado en dispositivo: segunda búsqueda tras force-stop cargó 30 gasolineras en ~4 s sin llamadas a Ministerio/Valhalla; segunda ruta en ~3 s sin llamadas; cambiar el corredor a 10 km reutilizó la ruta (0 Valhalla) y pidió solo la nueva caja del Ministerio.
30. **Consumos de referencia online en IDAE (22/12/2026, FC-007):** eliminados `LocalSpanishCatalogSource`, `EmbeddedConsumptionReferenceSource`, `CompositeConsumptionReferenceSource`, `EpaConsumptionReferenceSource` y `assets/coches_idae.json`: la app ya no lleva catálogo local de modelos. `IdaeOnlineReferenceSource` consulta `coches.idae.es` (formulario `base-datos/marca-y-modelo` + `/ajax`: token CSRF/cookies → marcas → modelos → listado WLTP → detalle de motorización y consumo medio), con caché en memoria de sesión/modelos/búsquedas (5 min) y reintento si caduca el CSRF. `IdaeParsing` separa el parseo puro y el emparejamiento de marca/modelo/versión (alias `vw`, `mercedes`, `benz`, `alfa`; tolera acentos y orden libre; "208" incluye también "Nuevo 208"). La UI de Vehículos y Detalle muestra carga, error de conexión y resultados online; al guardar el vehículo/combustible se persisten `referenceConsumption`, `referenceMin`, `referenceMax` y `referenceUsers` en Room (el consumo eléctrico en kWh/100 km no se guarda como L/100 km). Verificado en dispositivo: las búsquedas online devuelven resultados WLTP y el consumo de referencia se guarda en Room y se muestra en detalle; sin red aparece el mensaje de error sin crash (detalle en `LOCAL.md`). Tests nuevos en `IdaeParsingTest` y `VehicleReferenceTest`. Desde FC-031 el consumo eléctrico se interpreta en kWh/100 km.
31. **Ruta: coste del desvío (23/12/2026, FC-011):** `RouteDetour` (dominio puro, con `RouteDetourTest`) calcula la distancia extra entre la ruta base y la ruta con la estación insertada como waypoint, su coste (`km extra × coste/km`) y el índice de inserción según el tramo. `StationRepository.routeDetourMeters` pide a Valhalla la ruta base y la ruta con waypoint (reutilizando `routeCached`/`SearchCache`) y devuelve `via - base` en metros o `null` si falla. `RouteViewModel.ensureDetours` calcula los desvíos solo para las estaciones mostradas (máx. 25 por ruta, 4 peticiones concurrentes, cancelación por generación al cambiar de ruta) y actualiza cada fila con estados `detourLoading`/`detourFailed`/`detourMeters`; el orden por €/km no cambia. `StationRouteCard` muestra `Desvío ida y vuelta: X km` por estación y `Desvío: X € · Y L` por opción de combustible; mientras calcula muestra "Calculando desvío…" y si falla "Desvío no disponible". La ruta base directa ya estaba en caché de FC-013; con parada intermedia la inserción va antes o después de la parada según `alongRouteMeters`. Verificado con la API real de Valhalla (Madrid→Toledo: 73,155 km base vs 86,747 km con waypoint → 13,592 km extra) y tests nuevos en `RouteDetourTest`.
32. **Rediseño UI "cristal" con foto de carretera (23/12/2026):** la foto del usuario `fondo_carretera.jpg` (1440×3202) se copia a `res/drawable-nodpi/` y se dibuja a pantalla completa con `ContentScale.Crop` en `FuelCompareTheme` (`Theme.kt`), sobre un velo oscuro en degradado para garantizar contraste. El esquema pasa a ser siempre oscuro con superficies translúcidas; `GlassCard` (`ui/theme/Glass.kt`) sustituye a `Card` en Hoy (búsqueda, recomendación, cercanas con tinte/borde verde-ámbar-rojo, info, error), Ruta (error y estaciones), Vehículos, Detalle, Descuentos e Info. La barra inferior y los diálogos usan fondos oscuros semitransparentes; `themes.xml` pasa a `Theme.Material.NoActionBar` oscuro con `windowBackground` `#0B1116` para evitar destellos claros. `RouteScreen` añade padding lateral de 16 dp. Compilado, tests en verde y verificado en dispositivo (Hoy, Vehículos, Ruta, Ofertas + diálogo, Info y búsqueda real con tarjetas tintadas).
33. **Rutas favoritas (23/12/2026, FC-025):** nueva entidad Room `FavoriteRoute` / tabla `favorite_routes` (BD versión 3, migración `MIGRATION_2_3` sin pérdida de datos). Guarda origen, destino y parada con sus textos y coordenadas resueltas, corredor y vehículo asociado. `FavoriteRouteRepository` (`FavoriteRouteDao` → `FavoriteRouteRepositoryImpl`, bind en `AppModule`) expone `observeAll/getAll/add/delete`; `favoriteRouteName` genera "Origen → Destino" y `matchesRoute` evita duplicados normalizando mayúsculas/espacios. En Ruta, tras calcular aparece "Guardar ruta en favoritas" y la tarjeta "Rutas favoritas" (GlassCard) lista las guardadas para recargarlas con un toque (reutiliza coordenadas sin geocodificar, aplica corredor y vehículo válido, colapsa formulario y recalcula) o eliminarlas; feedback por Toast (`favoriteNotice`). Al cargar una ruta fallida se reabre el formulario. Si una parada intermedia no se geocodifica, el cálculo ahora muestra error en vez de ignorarla. Tests nuevos en `FavoriteRouteRepositoryTest`. Verificado en dispositivo: la migración v2→v3 conserva vehículos y datos; con una ruta en caché de `SearchCache` se comprobó la UI completa (tarjeta "Rutas favoritas" con nombre, cargar una favorita y recalcular con su corredor, "Guardar ruta en favoritas" con Toast de duplicado y de ruta guardada, y borrado con Toast). El Geoportal devolvió 503 durante la sesión, así que la descarga de precios en vivo no se pudo probar; si falla el cálculo o la carga, el formulario de búsqueda se reabre para reintentar. El ticket **FC-026** (exportar/importar rutas favoritas, gasolineras favoritas y vehículos con sus combustibles/repostajes mediante archivo portable PC-a-PC) queda apuntado en `todo.md`.

34. **Geoportal caído: fallback a catálogo local (FC-027):** el Geoportal de MITECO está 503 de forma global (todos los endpoints REST, CSV y de precios), así que la creación de ruta fallaba con "Error de red: No se pudieron descargar los precios del Geoportal". Ahora `MinistryClient.stationsInBox` no aborta la caja: si falla la descarga de precios, usa las estaciones del catálogo local (CSV en caché, estaciones y coordenadas) dentro de la caja, sin precios. `StationRepositoryImpl.stationsInBoxCached` solo cachea resultados que traen precios (no cachea el fallback sin precios). `RouteViewModel` muestra el aviso "Sin precios de combustible para las estaciones de la ruta (Geoportal no disponible)." cuando la ruta se calcula pero ninguna estación tiene opciones (RouteScreen ya muestra `state.status`). Si el catálogo local tampoco existe, la caja queda vacía (sin estaciones) pero la ruta se calcula. Build y tests en verde (incluidos los tests del fallback en `CatalogStationsInBoxTest`); la verificación en dispositivo de la ruta con catálogo sin precios queda pendiente mientras el Geoportal siga 503.

35. **Ruta: selección de combustibles por vehículo y precios parciales (24/12/2026, FC-029):** `FuelFilter.kt` centraliza `fuelTypesForVehicle` y `FuelTypeSelector` (selector único `Todos` / combustible, como en Hoy) y lo comparten Hoy y Ruta. En Ruta, `RouteUiState` incorpora `fuels` y `selectedFuelType`; `setFuelTypeFilter` cambia el filtro, `filterRouteStationsByFuel` conserva solo las opciones del combustible elegido y `withFuelOptionsOnly` oculta estaciones sin opciones; al cargar una ruta favorita o cambiar de vehículo se resetea a `Todos`. Si el filtro no deja estaciones se muestra `No hay estaciones de servicio para "<combustible>"`. **Causa del fallo de estaciones en una ruta de prueba:** el Geoportal devolvía HTTP 503 parcial por producto (p. ej. gasolina 95/98/GNC fallan y diésel/GLP responden); la app cacheaba la caja parcial como completa y `persistOfficials` borraba los precios de los combustibles no recibidos. Ahora `MinistryClient.stationsInBox` devuelve `StationsInBoxResult(stations, pricesComplete)`; `fetchBoxPrices` marca `complete = false` si falla algún producto; `SearchCache` guarda `complete = true` en cajas nuevas y considera incompletas las antiguas sin ese campo; `stationsInBoxCached` no cachea cajas incompletas y completa las parciales con la caché anterior (`getStationsInBoxFallback` + `mergeOfficialStationsWithCache`, prefiriendo lo recibido en vivo); `persistOfficials` actualiza/inserta solo los precios recibidos por tipo sin borrar los ausentes ni los manuales. Tests nuevos `RouteFuelFilterTest` y `StationPriceMergeTest`; build y 87 tests en verde. Verificado en dispositivo con una ruta favorita y un vehículo GLP+Gasolina 95: `GLP` muestra 2 estaciones, `Gasolina 95` 35 y `Todos` 35 (detalle en `LOCAL.md`).

36. **Ruta/Hoy: sin vehículo ni combustible válido (24/12/2026, FC-030):** si no hay vehículos activos o ninguno tiene combustible con consumo efectivo > 0, la selección efectiva pasa a "Todos": se muestran todas las estaciones (de la ruta/cercanas) y todos los precios, sin coste/km. En Ruta, en ese modo tampoco se ocultan las estaciones sin opciones. La UI omite el coste/km cuando no hay (no muestra `0.0000 €/km` ni tiñe las tarjetas de verde/ámbar/rojo). Sin permiso de ubicación no rompe la obtención de ubicación: se acepta también el permiso aproximado (COARSE) y la llamada a FusedLocationProviderClient se protege con try/catch de SecurityException; sin permiso solo falla el origen "Mi ubicación" (el origen se escribe a mano). Tests nuevos `EffectiveVehicleSelectionTest` (10); build y 98 tests en verde.

37. **Copia de seguridad portable PC-a-PC (26/12/2026, FC-026):** paquete nuevo `data/backup/` con `BackupModels.kt` (modelo portable), `BackupDto.kt` y `BackupCodec.kt` (JSON legible con cabecera `format: "fuelcompare-backup"`, `version: 1`, validación acumulada con mensajes en español de enums, coordenadas, rangos y referencias). `BackupRepositoryImpl` (+ `TransactionRunner`/`RoomTransactionRunner`) exporta vehículos con combustibles (referencia/manual/calculado y fuente activa) y repostajes, gasolineras favoritas más las referenciadas por descuentos de estación, rutas favoritas con índice de vehículo, descuentos y ajustes; importa en una transacción Room deduplicando vehículos por nombre/marca/modelo/año/motor, combustibles por nombre/tipo, repostajes por fecha/litros/importe/km/notas, estaciones por `ministryId` → `osmId` → nombre+coordenadas, rutas por origen/destino/parada normalizados y descuentos por ámbito/objetivo/etiqueta; conserva datos existentes (rellena huecos y mantiene favoritos) y remapea referencias vehículo→ruta y estación→descuento. `InfoScreen`/`InfoViewModel` añaden checkboxes de descuentos y ajustes, botones Exportar/Importar con `CreateDocument`/`OpenDocument` (SAF), lectura limitada a 10 MB y resumen de importación; sin cambios de esquema (BD sigue en v3). Tests nuevos `BackupCodecTest` (7) y `BackupRepositoryTest` (4, incluido flujo completo por archivo en disco y reimportación deduplicada); 109 tests y `assembleDebug` en verde. Verificado en dispositivo: exportar a Descargas, sacar el archivo al PC, copiarlo de vuelta y reimportarlo mostró 0 nuevos y todos los elementos existentes (2 vehículos, 3 combustibles, 16 estaciones, 2 rutas, 3 descuentos) con ajustes aplicados. La transferencia directa móvil a móvil queda apuntada como **FC-032** en `todo.md`.

38. **Coche eléctrico: consumo en kWh/100 km y coste/km (26/12/2026, FC-031):** `Entities.kt` documenta que los campos numéricos existentes de `Fuel`, `StationPrice` y `Refuel` se interpretan en kWh/€/kWh cuando el combustible es `FuelType.ELECTRIC` y en L/€/L en el resto, sin cambiar el esquema (BD sigue en v3). `ReferenceSource.kt`, `IdaeParsing.kt` e `IdaeOnlineReferenceSource.kt` renombran los consumos a `averageConsumption`/`minConsumption`/`maxConsumption`; para eléctricos solo se acepta el campo IDAE `Consumo eléctrico` si el texto contiene `kWh` (se guarda en kWh/100 km y el listado WLTP no aporta rango), y para no eléctricos solo `Consumo medio mixto` (no se mezclan unidades). El consumo eléctrico puede introducirse manualmente y calcularse desde repostajes. `CostEngine.costPerKm` centraliza la fórmula en `HomeViewModel` y `RouteViewModel`, de modo que desvío, ranking y desempate usan el coste/km eléctrico correcto; `HomeFuelOption.fuelType` y los helpers de `Format.kt` (`energyUnit`, `consumptionUnit`, `priceUnit`, `pricePerUnit`, `consumption`, `energy`) muestran L/€/L o kWh/€/kWh en Hoy, Ruta, Vehículos y Detalle. `InfoScreen` añade la tarjeta "Aviso: coche eléctrico": el Geoportal solo publica precios de carburantes (€/L), no tarifas de recarga (€/kWh), y no existe una fuente abierta fiable equivalente; se descartaron por ahora OpenChargeMap y el precio manual, así que la app calcula consumos eléctricos pero no inventa precios de recarga. Tests nuevos/actualizados en `IdaeParsingTest`, `VehicleReferenceTest`, `CoreEngineTest`, `FormatTest`, `EffectiveVehicleSelectionTest`, `RouteFuelFilterTest` y `RouteSortingTest`; 121 tests y `assembleDebug` en verde. Verificado en dispositivo: APK debug reinstalada conservando datos, arranque sin fallos y aviso visible en Info.

39. **Info: nota de privacidad (26/12/2026, FC-034):** `InfoScreen` añade la tarjeta "Privacidad: tus datos son tuyos" (acento `primary`) que indica que no se requiere cuenta ni hay servidores propios, que vehículos, combustibles, repostajes, favoritos, rutas, descuentos y ajustes se guardan solo en la base de datos local sin réplica en ninguna nube, y que las copias de seguridad son archivos que el usuario exporta/importa manualmente (SAF). Aclara que no se usan cookies, cakes ni cucos de seguimiento o publicidad ni cookies persistentes de terceros, y que las únicas cookies técnicas son la sesión temporal de IDAE, mantenida solo en memoria y sin rastrear al usuario. Compilado, tests en verde (121) y verificado en dispositivo: APK instalada conservando datos, tarjeta visible al desplazar Info y textos accesibles en la jerarquía de UI.

40. **Creación de vehículo desde referencia con combustible por defecto (26/12/2026, FC-035):** `VehiclesViewModel.addVehicle` resuelve la referencia por marca/modelo/año (`findReferenceByFields`) cuando no se pasa una `ConsumptionReference` concreta; si existe, el vehículo se crea desde ella (usa `brand`, `model` y `year` de la referencia) y se añade el combustible por defecto con `fuelFromReference`: nombre del tipo, `type`, `referenceConsumption`, `referenceMin`, `referenceMax`, `referenceUsers` y `activeSource = REFERENCE`. Si no hay coincidencia, el vehículo se crea igualmente sin combustible. Tests nuevos en `VehiclesViewModelTest` (combustible por defecto y selección de la primera referencia). 123 tests y `assembleDebug` en verde.

41. **Descuento de estación con buscador y título con nombre + id (27/12/2026, FC-036):** en Ofertas, `AddDiscountDialog` sustituye el campo manual de "ID de estación" por un buscador sobre `StationRepository.allStations()` (cargado en `DiscountsViewModel.loadStations`), con filtro local `filterStationsByName` por nombre, marca, población o dirección y hasta 5 resultados visibles con sus detalles. Al elegir una estación, `discountStationId` rellena `stationId` con su id real; `buildDiscount` rechaza un descuento `STATION` sin estación y `canSaveDiscount` deshabilita Guardar hasta que haya estación y algún descuento > 0. El ámbito `BRAND` no cambia. En el listado, `discountTitle` usa la etiqueta si existe y, si no, para estación muestra el nombre + id (p. ej. `REPSOL #1376`), sin población, con fallback `Estación #id` mientras no se han cargado las estaciones; se omite la línea secundaria duplicada de estación. Tests nuevos en `DiscountsViewModelTest` (7 del selector/alta y 4 del título); 134 tests y `assembleDebug` en verde. Verificado en dispositivo: búsqueda de "Repsol", selección de estación, Guardar habilitado con descuento y listado mostrando `REPSOL #1376`; descuento de prueba borrado después.

42. **Edición de descuentos y pestaña "Dctos." (27/12/2026, FC-037):** en `DiscountsScreen`, cada tarjeta de descuento añade un botón de lápiz (`Icons.Default.Edit`) que abre el diálogo `DiscountEditorDialog` en modo edición con el ámbito, marca o estación (buscador FC-036 con la estación ya seleccionada), etiqueta y valores lineal/porcentual precargados; al guardar se conserva `id` y el estado `active` del descuento existente y se actualiza la misma fila en lugar de crear otra. `buildDiscount` acepta `id`/`active` opcionales, `saveDiscount` distingue alta y actualización ("Descuento actualizado") y `formatDiscountInput` formatea los valores precargados (p. ej. 10 cts/L → `10`, 5.5 % → `5.5`). En `AppNav.kt` la pestaña de descuentos pasa de "Ofertas" a **"Dctos."** para evitar confusiones con otra pantalla; el título de la pantalla sigue siendo "Descuentos". Tests nuevos en `DiscountsViewModelTest` (edición conserva id/estado y formato de valores); 136 tests y `assembleDebug` en verde. Verificado en dispositivo: crear descuento de estación de 10 cts/L, abrir edición, cambiarlo a 5 cts/L y comprobar que la misma tarjeta se actualiza sin duplicarse; pestaña "Dctos." visible; descuento de prueba borrado después.
43. **Multiidioma según el idioma del dispositivo (27/12/2026, FC-033):** sin selector de idioma dentro de la app. Todos los textos visibles (pantallas, diálogos, navegación, rótulos del mapa, accesibilidad, Toasts, errores/avisos y mensajes de ViewModels) se extraen a recursos Android con castellano base en `res/values/strings.xml` (358 recursos: 354 cadenas + 4 plurales) y traducciones en `values-en`, `values-ca` (catalán/valenciano), `values-gl`, `values-eu`, `values-b+ast`, `values-pt` (portugués) y `values-fr` (francés). Comprobado sobre `locale_config.xml` de Android 14 (`android-14.0.0_r1`): soporta `ast-ES`, `ca-*`, `gl-ES`, `eu-ES`, `es-*`, `en-*`, `pt-*` y `fr-*`, pero no incluye `oc`; por eso se descarta occitan/aranés (`oc-ES`) y no se añade traducción. `Localization.kt` centraliza etiquetas localizadas de tipos de combustible, fuentes de consumo y ámbitos; `FuelType.labelEs()`, `ConsumptionSource.labelEs()` y `DiscountScope.labelEs()` siguen siendo las etiquetas estables para filtros, orden, agrupación y persistencia (los nombres automáticos se traducen solo al pintar con `fuelTypeLabel`/`displayFuelName`, conservando alias personalizados). `Format.kt` usa `Locale.getDefault()` para números, fechas y unidades, con edición de fechas y parseo de coma/punto según el locale; los datos guardados no cambian. `BackupTextProvider` (con `SpanishBackupTextProvider` por defecto y `AndroidBackupTextProvider` en la app) localiza los mensajes de validación y resumen de la copia JSON v1 sin alterar el formato, los nombres persistidos de enums ni el esquema de BD (v3). `PricingEngine.effectivePrice`, `PhotonApi`/`OverpassApi` y `FavoriteRouteRepository` reciben mensajes/fallbacks localizados; los errores remotos crudos se sustituyen por avisos genéricos localizados en `HomeViewModel`/`RouteViewModel`. Tests actualizados a locale `es-ES` en `FormatTest` y `DiscountsViewModelTest`; 136 tests y `assembleDebug` en verde. Pendiente: revisión visual en dispositivo con español, inglés, las cuatro lenguas locales, portugués y francés cuando el móvil vuelva a estar conectado (ADB no detectaba dispositivo al cerrar).

44. **Transferencia directa móvil a móvil (27/12/2026, FC-032; versión 1.0):** paquete `data/transfer/` con `BackupTransferProtocol.kt` (servicio `_fuelcompare._tcp`, código de 6 dígitos, URL manual `http://host:puerto/backup/<token>` y límite compartido de 10 MB), `BackupTransferHttp.kt` (servidor HTTP temporal de una sola descarga con `ServerSocket` y cliente raw con `Socket`, sin cleartext global) y `BackupNsd.kt` (anuncio/descubrimiento NSD + multicast lock). `InfoViewModel`/`InfoScreen`/`BackupTransferCard` añaden la tarjeta de transferencia: envío con código y URL manual, recepción por dispositivo detectado (con selección automática del primero y campo de código) o dirección manual, estados separados, limpieza del servidor/NSD al salir de Info y textos en todos los idiomas disponibles (6 entonces, 8 con portugués y francés); manifiesto con `ACCESS_WIFI_STATE` y `CHANGE_WIFI_MULTICAST_STATE`. Reutiliza JSON v1, validación y deduplicación de FC-026; tests nuevos `BackupTransferTest` y caso de transferencia + importación deduplicada en `BackupRepositoryTest`. También corregido en `HomeScreen` el argumento numérico de `pluralStringResource` que mostraba `%d` en el resumen y en los resultados de búsqueda (FC-033). 144 tests y `assembleDebug` en verde. Verificado en dos móviles reales en la Wi-Fi "Constancia": el destino detectó el móvil, recibió e importó la copia; en una Wi-Fi con aislamiento de clientes ("Rogelio TP") no hay conectividad y se documenta como limitación; Bluetooth queda apuntado como FC-038.

45. **Traducciones al portugués y francés (27/12/2026):** nuevos recursos `values-pt/strings.xml` y `values-fr/strings.xml` con los 358 recursos (354 cadenas + 4 plurales) traducidos, mismas claves, orden y placeholders que la base; plurales adaptados (one/other). La app pasa a 8 idiomas: español base, inglés, catalán/valenciano, gallego, euskera, asturiano, portugués y francés. Sin cambios de código Kotlin ni de formato: la selección sigue siendo automática según el idioma del dispositivo. 144 tests y `assembleDebug` en verde. Pendiente: revisión visual en dispositivo en portugués y francés.

### 🎫 Tickets

Cada pendiente de `todo.md` tiene un ticket `FC-NNN` (el número coincide con el antiguo `#`). No se reutilizan; el siguiente libre es **FC-039**.

Al cerrar un ticket (solo con confirmación explícita del usuario; si no se
valida, la entrada debe permanecer en `todo.md`):
1. Se borra de `todo.md`.
2. Se documenta aquí con el ticket y los ficheros principales.
3. Se añade `// FC-NNN: <resumen>` en el código, junto a la clase o función principal.
4. El commit incluye `Refs: FC-NNN` en el cuerpo.

Tickets cerrados:

| Ticket | Feature | Dónde está |
|---|---|---|
| FC-002 | Ajustes persistentes: radio de Hoy y corredor de Ruta | `SettingsRepository.kt`, `AppSettingsDao` (`Daos.kt`), `AppModule.kt`, `HomeViewModel.kt`, `HomeScreen.kt`, `RouteViewModel.kt`, `RouteScreen.kt`, `InfoScreen.kt` |
| FC-004 | Descuentos en UI | `DiscountsScreen.kt`, `DiscountsViewModel.kt`, `AppNav.kt` |
| FC-005 | Pantalla de Ruta | `RouteScreen.kt`, `RouteViewModel.kt`, `StationRepository.kt` |
| FC-006 | Home: distancia real del desvío | `StationRepository.kt` (routeDistanceMeters), `HomeViewModel.kt` |
| FC-007 | Consumos de referencia online en IDAE (sin catálogo local) | `IdaeOnlineReferenceSource.kt`, `IdaeParsing.kt`, `ReferenceSource.kt`, `AppModule.kt`, `VehiclesScreen.kt`, `VehiclesViewModel.kt`, `VehicleDetailScreen.kt`, `VehicleDetailViewModel.kt`, `InfoScreen.kt` |
| FC-008 | Mapas en Hoy y Ruta | `HomeScreen.kt`, `RouteScreen.kt` |
| FC-009 | Resaltar cajas de gasolineras en Hoy y Ruta | `HomeScreen.kt` (NearbyStationCard), `RouteScreen.kt` (StationRouteCard) |
| FC-010 | Coche favorito | `VehiclesScreen.kt`, `HomeViewModel.kt`, `FuelDatabase.kt` |
| FC-011 | Ruta: coste del desvío (waypoint Valhalla ida y vuelta) | `domain/RouteDetour.kt`, `StationRepository.kt` (`routeDetourMeters`), `RouteViewModel.kt` (`ensureDetours`), `RouteScreen.kt` (`StationRouteCard`), `RouteDetourTest.kt` |
| FC-012 | Buscador por nombre con precio y €/km | `HomeScreen.kt`, `HomeViewModel.kt` |
| FC-014 | Logger persistente para fallos de recuperación | `FuelCompareApp.kt`, `AppLogger.kt`, `MinistryClient.kt`, `HomeViewModel.kt` |
| FC-015 | Ruta: origen desde ubicación actual | `RouteScreen.kt`, `RouteViewModel.kt` |
| FC-016 | Ruta: distancias de estaciones con paradas desde el origen | `RouteViewModel.kt` (`mergeRouteLegs`), `RouteScreen.kt`, `RouteLegsMergeTest.kt` |
| FC-017 | Cliente del Geoportal prioriza IPv6 | `MinistryClient.kt` (`Ipv6FirstDns`, manejo de 5xx/429) |
| FC-018 | Formulario de vehículo alineado | `VehiclesScreen.kt` (`VehicleEditorDialog`, `ReferencePicker`) |
| FC-019 | Nombre opcional (derivado de marca+modelo) y edición de vehículo | `VehiclesScreen.kt`, `VehiclesViewModel.kt`, `domain/VehicleName.kt`, `HomeScreen.kt` |
| FC-020 | Buscador de referencias: búsqueda por palabras en cualquier orden | `ReferenceSource.kt`, `IdaeOnlineReferenceSource.kt` (sustituido por FC-007) |
| FC-021 | Año de la referencia mostrado al editar | `ReferenceSource.kt`, `VehiclesScreen.kt`, `VehicleDetailScreen.kt` (sustituido por FC-007 para la fuente IDAE) |
| FC-022 | Etiqueta "Ofertas" en la barra inferior | `AppNav.kt` |
| FC-023 | "Ajustes" → "Info" (información y créditos) | `AppNav.kt`, `InfoScreen.kt` |
| FC-024 | Mapa de Hoy: rótulo único compartido entre marcadores | `HomeScreen.kt` (`StationMapView`, `StationInfoWindow`, `StationMapHolder`) |
| FC-025 | Rutas favoritas (guardar/cargar/borrar) | `Entities.kt` (`FavoriteRoute`), `Daos.kt` (`FavoriteRouteDao`), `FuelDatabase.kt` (`MIGRATION_2_3`), `FavoriteRouteRepository.kt`, `AppModule.kt`, `RouteViewModel.kt`, `RouteScreen.kt` (`FavoriteRoutesCard`), `FavoriteRouteRepositoryTest.kt` |
| FC-026 | Copia de seguridad JSON portable PC-a-PC (exportar/importar) | `data/backup/BackupModels.kt`, `BackupDto.kt`, `BackupCodec.kt`, `BackupRepository.kt`, `TransactionRunner.kt`, `Daos.kt` (`DiscountDao.getAll`), `AppModule.kt`, `InfoViewModel.kt`, `InfoScreen.kt`, `BackupCodecTest.kt`, `BackupRepositoryTest.kt` |
| FC-027 | Geoportal caído: fallback a catálogo local (caja sin precios) | `MinistryClient.kt` (`stationsInBox`, `catalogStationsInBox`), `StationRepository.kt` (`stationsInBoxCached`), `RouteViewModel.kt` (aviso sin precios), `RouteScreen.kt` (muestra `state.status`), `CatalogStationsInBoxTest.kt` |
| FC-029 | Ruta: selección de combustibles por vehículo y precios parciales del Geoportal | `FuelFilter.kt` (`FuelTypeSelector`, `fuelTypesForVehicle`), `HomeScreen.kt`, `RouteScreen.kt`, `RouteViewModel.kt` (`filterRouteStationsByFuel`, `withFuelOptionsOnly`), `MinistryApi.kt` (`StationsInBoxResult`), `MinistryClient.kt` (`pricesComplete`), `SearchCache.kt` (`complete`, `getStationsInBoxFallback`), `StationRepository.kt` (`mergeOfficialStationsWithCache`, `persistOfficials`), `Daos.kt` (`getByStations`, `updateAll`), `RouteFuelFilterTest.kt`, `StationPriceMergeTest.kt` |
| FC-030 | Sin vehículo ni combustible válido: todas las estaciones y precios; permiso de ubicación sin precisión | `FuelFilter.kt` (`effectiveVehicleSelection`), `HomeViewModel.kt`, `RouteViewModel.kt`, `HomeScreen.kt`, `RouteScreen.kt`, `EffectiveVehicleSelectionTest.kt` |
| FC-031 | Coche eléctrico: consumo kWh/100 km, coste/km y unidades kWh/€/kWh | `Entities.kt`, `ReferenceSource.kt`, `IdaeParsing.kt`, `IdaeOnlineReferenceSource.kt`, `Format.kt`, `VehiclesViewModel.kt`, `VehiclesScreen.kt`, `HomeViewModel.kt`, `HomeScreen.kt`, `RouteViewModel.kt`, `RouteScreen.kt`, `VehicleDetailScreen.kt`, `InfoScreen.kt`, `IdaeParsingTest.kt`, `VehicleReferenceTest.kt`, `CoreEngineTest.kt`, `FormatTest.kt`, `EffectiveVehicleSelectionTest.kt`, `RouteFuelFilterTest.kt`, `RouteSortingTest.kt` |
| FC-034 | Info: nota de privacidad (sin cuenta, servidores propios ni nube; sin cookies de seguimiento) | `InfoScreen.kt` |
| FC-035 | Creación de vehículo desde referencia con combustible por defecto | `VehiclesViewModel.kt` (`fuelFromReference`, `defaultReference`, `findReferenceByFields`), `VehiclesViewModelTest.kt` |
| FC-036 | Descuento de estación: buscador de estaciones y título nombre + id en el listado | `DiscountsScreen.kt`, `DiscountsViewModel.kt` (`filterStationsByName`, `discountStationId`, `buildDiscount`, `canSaveDiscount`, `discountTitle`), `DiscountsViewModelTest.kt` |
| FC-037 | Edición de descuentos desde el listado y pestaña "Dctos." | `DiscountsScreen.kt` (`DiscountEditorDialog`, `DiscountCard`), `DiscountsViewModel.kt` (`buildDiscount`, `saveDiscount`, `formatDiscountInput`), `AppNav.kt`, `DiscountsViewModelTest.kt` |
| FC-032 | Transferencia directa móvil a móvil por Wi-Fi local/NSD con servidor HTTP temporal | `data/transfer/BackupTransferProtocol.kt`, `BackupTransferHttp.kt`, `BackupNsd.kt`, `ui/screens/BackupTransferCard.kt`, `InfoViewModel.kt`, `InfoScreen.kt`, `AndroidManifest.xml`, `res/values*/strings.xml`, `BackupTransferTest.kt`, `BackupRepositoryTest.kt` |
| FC-033 | Multiidioma según el idioma del dispositivo (es base, en, ca, gl, eu, ast, pt, fr) | `res/values/strings.xml`, `values-en/`, `values-ca/`, `values-gl/`, `values-eu/`, `values-b+ast/`, `values-pt/`, `values-fr/`, `Localization.kt`, `BackupTextProvider.kt`, `Format.kt`, pantallas (`HomeScreen`, `RouteScreen`, `VehiclesScreen`, `VehicleDetailScreen`, `DiscountsScreen`, `InfoScreen`, `AppNav`, `FuelFilter`, `VehicleSelector`) y ViewModels (`Home`, `Route`, `Vehicles`, `VehicleDetail`, `Discounts`, `Info`), `BackupCodec.kt`, `BackupModels.kt`, `PricingEngine.kt`, `PhotonApi.kt`, `OverpassApi.kt`, `FavoriteRouteRepository.kt` |

---

## 2. Entorno de build

**⚠️ JDK 17 obligatoria.** Gradle 9.3.0 no acepta JDK 27 (temurin-27 falla con jlink/core-for-system-modules). El JBR de Android Studio tampoco sirve.

```bash
export JAVA_HOME="$(/usr/libexec/java_home -v 17)"
java -version  # debe ser openjdk 17.x Temurin
```

**Comandos de éxito:**
```bash
export JAVA_HOME="$(/usr/libexec/java_home -v 17)"
./gradlew :app:assembleDebug :app:testDebugUnitTest --console=plain
# → BUILD SUCCESSFUL en ~5-10s
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n com.fuelcompare/com.fuelcompare.MainActivity
```

⚠️ **Dispositivo conectado obligatorio para `adb`:** los comandos de `adb install` y `adb shell am start` requieren que el móvil esté conectado por USB y depuración USB activada. Si el dispositivo no está conectado, emite un warning y no continúes con los comandos de `adb`; solo compila y prueba con `./gradlew :app:testDebugUnitTest`.

**Nota:** El proyecto es un repositorio git en `main`. El árbol de trabajo debe quedar limpio: no incluir artefactos en commits nuevos (`app/build/` está versionado por error histórico; no añadir cambios suyos). `.opencode/skills/handoff-workflow/` es local y se deja sin trackear.

---

## 3. Próximos pasos recomendados (por prioridad)

La lista detallada de pendientes vive en **`todo.md`**. Cuando una tarea se implementa, se borra de ahí y se documenta aquí (`HANDOFF.md`) y en `ARCHITECTURE.md` / `README.md` si procede.

1. **FC-028 y FC-038 (pendientes en `todo.md`):** revisar/corregir los problemas de UI detectados caso por caso (formularios de combustibles y selección de vehículo con varios coches) y añadir transferencia directa por Bluetooth (RFCOMM) como alternativa sin Wi-Fi ni hotspot. Siguiente número libre de ticket: **FC-039**.
2. **Pendiente puntual de FC-033:** revisión visual en dispositivo con español, inglés, catalán/valenciano, gallego, euskera, asturiano, portugués y francés cuando haya móvil conectado por ADB (el APK compila y los tests pasan).

---

## 4. Archivos clave (últimos cambios)

```
app/src/main/java/com/fuelcompare/ui/
  Format.kt                    (FC-031: unidades L/kWh, consumo L/100 km o kWh/100 km, €/L o €/kWh y energía; FC-033: formato con Locale del dispositivo y fechas/edición numérica localizadas)
  Localization.kt              (FC-033: etiquetas localizadas de combustible, fuente de consumo y ámbito; conserva labelEs() como etiqueta estable)
app/src/main/res/
  values/strings.xml           (FC-033: castellano base, 358 recursos)
  values-en/strings.xml        (FC-033: inglés)
  values-ca/strings.xml        (FC-033: catalán/valenciano)
  values-gl/strings.xml        (FC-033: gallego)
  values-eu/strings.xml        (FC-033: euskera)
  values-b+ast/strings.xml     (FC-033: asturiano; oc-ES descartado por no tener locale en Android 14)
  values-pt/strings.xml        (portugués)
  values-fr/strings.xml        (francés)
app/src/main/java/com/fuelcompare/ui/screens/
  HomeScreen.kt                + HomeViewModel.kt       (selector coche, opciones combustible, mapa, favoritas; FC-031: unidades y coste/km eléctrico)
  FuelFilter.kt                (FC-029: FuelTypeSelector y fuelTypesForVehicle compartidos Hoy/Ruta; FC-030: effectiveVehicleSelection y fallback a Todos)
  RouteScreen.kt               + RouteViewModel.kt      (ruta origen/destino, corredor, lista/mapa, orden, filtro de combustible FC-029; FC-030: permisos de ubicación y modo Todos sin vehículo; FC-031: unidades y desvío eléctrico)
  DiscountsScreen.kt           + DiscountsViewModel.kt  (alta/edición/activación/borrado de descuentos; FC-036: buscador de estaciones y título con nombre + id; FC-037: edición)
  VehiclesScreen.kt            + VehiclesViewModel.kt   (alta/edición/borrado vehículos; FC-031: referencias eléctricas en kWh/100 km)
  VehicleDetailScreen.kt       + VehicleDetailViewModel.kt (combustibles, repostajes, búsqueda referencia; FC-031: batería, consumos y repostajes kWh)
  InfoScreen.kt                + InfoViewModel.kt      (FC-023: informativa y créditos; FC-026: copia de seguridad JSON vía SAF; FC-032: transferencia directa móvil-a-móvil; FC-031: aviso de precios de recarga eléctrica; FC-034: nota de privacidad)
  BackupTransferCard.kt        (FC-032: tarjeta de envío/recepción, selección automática de móvil y dirección manual)
  AppNav.kt                    (barra inferior: Hoy, Vehículos, Ruta, Dctos., Info; FC-037: renombrada desde Ofertas)
app/src/main/java/com/fuelcompare/ui/theme/
  Theme.kt                     (tema oscuro "cristal" + foto de fondo y velo)
  Glass.kt                     (GlassCard reutilizable con tinte opcional)
app/src/main/res/drawable-nodpi/
  fondo_carretera.jpg          (foto de fondo del usuario)
app/src/main/java/com/fuelcompare/domain/
  PricingEngine.kt             CostEngine.kt        ConsumptionCalculator.kt
  RecommendationEngine.kt      GeoUtils.kt          (incluye GeoBox y distancia a polilínea)
  BreakEven.kt                 (envolvente precio × litros + desvío; punto de equilibrio)
  RouteDetour.kt               (FC-011: distancia extra, coste del desvío e inserción de waypoint)
app/src/main/java/com/fuelcompare/data/remote/
  MinistryApi.kt               (OfficialStation + parseSpanishDouble; sin API antigua)
  MinistryClient.kt            (Geoportal REST + catálogo CSV cacheado + reintentos; DNS IPv6 primero FC-017)
  MinistryParsing.kt           (DTOs del Geoportal, parser CSV, PRODUCT_FUELS)
  OverpassApi.kt               ValhallaApi.kt        (router activo)
  OsrmApi.kt                   (existe pero sin uso en el flujo actual)
  ReferenceSource.kt           (modelo ConsumptionReference con consumo L/100 km o kWh/100 km según combustible, normalización y búsqueda por tokens)
  IdaeOnlineReferenceSource.kt (activo: búsqueda online WLTP en coches.idae.es, sesión/CSRF y cachés en memoria; FC-031: electrico en kWh/100 km)
  IdaeParsing.kt               (parseo puro de marcas/modelos/listado/detalle IDAE y mapeo de combustible; FC-031: separa Consumo eléctrico en kWh y Consumo medio mixto)
  PhotonApi.kt                 CartoCiudadApi.kt   NominatimApi.kt (geocodificación con respaldo)
app/src/main/java/com/fuelcompare/data/cache/
  SearchCache.kt               (FC-013: caché en disco de cajas Ministerio, rutas y distancias Valhalla; TTL 1 h y corte a medianoche; FC-029: solo cachea cajas completas y ofrece fallback de precios anteriores)
app/src/main/java/com/fuelcompare/data/backup/
  BackupModels.kt              (FC-026: modelo portable de copia de seguridad; FC-033: resumen localizado con BackupTextProvider)
  BackupDto.kt                 (FC-026: DTOs JSON con @SerializedName)
  BackupCodec.kt               (FC-026: encode/decode JSON v1 y validación con errores claros; FC-033: mensajes vía BackupTextProvider con defaults españoles)
  BackupTextProvider.kt        (FC-033: claves de mensajes de backup, proveedor español por defecto y proveedor Android con recursos)
app/src/main/java/com/fuelcompare/data/transfer/
  BackupTransferProtocol.kt    (FC-032: protocolo, servicio NSD, código de 6 dígitos, URL manual y límite de 10 MB)
  BackupTransferHttp.kt        (FC-032: servidor HTTP temporal de una sola descarga y cliente raw)
  BackupNsd.kt                 (FC-032: registro/descubrimiento NSD y multicast lock)
app/src/main/java/com/fuelcompare/data/repository/
  FuelRepository.kt            StationRepository.kt (usa MinistryClient + GeoBox + Valhalla + SearchCache)
  BackupRepository.kt          (FC-026: export/import con deduplicación, remapeo y resumen)
  SettingsRepository.kt        (FC-002: radio de Hoy y corredor de Ruta en app_settings)
  FavoriteRouteRepository.kt   (FC-025: rutas favoritas en Room, nombre y detección de duplicados)
app/src/main/java/com/fuelcompare/di/AppModule.kt   (Hilt; SettingsRepository + IdaeOnlineReferenceSource + FC-026 BackupRepository/TransactionRunner)
app/src/test/java/com/fuelcompare/
  data/remote/IdaeParsingTest.kt (FC-007/FC-031: parseo, emparejamiento y consumo eléctrico kWh)
  domain/CoreEngineTest.kt     (FC-031: coste/km, desvío, ranking y recomendación eléctricos)
  domain/GeoAndParsingTest.kt  BreakEvenTest.kt (geo/parsing y punto de equilibrio)
  ui/FormatTest.kt             (FC-031: unidades kWh/L y formato de consumo, energía y precio)
  data/remote/PlaceMappingTest.kt (mapeo CartoCiudad/Nominatim)
  data/repository/SettingsRepositoryTest.kt (FC-002: persistencia de radio y corredor)
  data/repository/FavoriteRouteRepositoryTest.kt (FC-025: nombre, duplicados, alta/borrado)
  data/backup/BackupCodecTest.kt (FC-026: formato JSON v1, validación y errores)
  data/repository/BackupRepositoryTest.kt (FC-026: deduplicación, remapeo y flujo por archivo en disco; FC-032: transferencia + importación deduplicada)
  data/transfer/BackupTransferTest.kt (FC-032: protocolo, servidor HTTP temporal y cliente raw)
  data/cache/CachePolicyTest.kt (FC-013: caducidad 1 h/medianoche e invalidación de claves)
  ui/screens/RouteSortingTest.kt  (orden por €/km y cercanía; FC-031: desempate eléctrico)
  ui/screens/RouteFuelFilterTest.kt (FC-029: filtro por combustible, ocultar sin opciones y combustibles por vehículo; FC-031: eléctrico)
  ui/screens/EffectiveVehicleSelectionTest.kt (FC-030: effectiveVehicleSelection y fallback a Todos; FC-031: eléctrico con kWh válido)
  ui/screens/RouteLegsMergeTest.kt (mergeRouteLegs: distancias desde el origen)
  data/repository/StationPriceMergeTest.kt (FC-029: merge de precios parciales con caché anterior)
  domain/RouteDetourTest.kt (FC-011: coste del desvío e inserción de waypoint)
  domain/VehicleReferenceTest.kt (nombre derivado/opcional y búsqueda de referencias por tokens/año; FC-031: campos de consumo)
prompt.md                      (especificación completa, actualizada)
HANDOFF.md                     (este archivo)
todo.md                        (features futuras y pendientes con tickets FC-NNN)
ARCHITECTURE.md                (bases y checklist)
README.md                      (resumen rápido)
```

---

## 5. Limitaciones y trampas conocidas

1. **No usar `@Upsert` en `StationPrice`**: índice único `(stationId, fuelType)` no lo cubre. Usar `savePrice` (get → insert/update).
2. `fallbackToDestructiveMigration()`: desarrollo solo; migraciones reales antes de publicar.
3. `Station.brand` / `Discount.brand`: comparar en minúsculas y `trim`.
4. `HomeViewModel.refresh()`: foto puntual, no observa cambios en caliente.
5. Distancias no se persisten; `RecommendationEngine` recibe `distancesKm`.
6. Precio manual sobre estación verificada: `savePrice` reemplaza oficial (`isManual = true`).
7. Favoritas: se pueden marcar y filtrar en Hoy, pero no se priorizan en el ranking.
8. Consumos de referencia: fuente activa `IdaeOnlineReferenceSource` (búsqueda online WLTP en `coches.idae.es`; sin catálogo local de modelos). Requiere conexión y marca+modelo en la consulta; la referencia elegida se guarda en Room dentro del combustible del vehículo. Caché en memoria de 5 min para búsquedas y de sesión/modelos; errores de red muestran mensaje y no cachean fallos. Los campos de consumo se interpretan en L/100 km para carburantes y en kWh/100 km para `FuelType.ELECTRIC` (FC-031); en eléctricos `IdaeParsing` solo acepta `Consumo eléctrico` si el texto está en kWh/100 km y el rango WLTP del listado queda vacío.
9. Errores de red: mensajes amigables básicos (timeout, sin conexión, IOException).
10. Fechas repostaje: `dd/MM/yyyy`; inválida → hoy.
11. `FuelType.OTHER`: sin precio en Ministerio; requiere precio manual.
12. Sin refresco periódico ni WorkManager.
13. Mapas integrados en Hoy y Ruta con OSMDroid; no hay ubicación en segundo plano.
14. `AppSettingsDao` se usa solo para recordar el último radio de Hoy y el último corredor de Ruta (FC-002, `SettingsRepository`); `km/mes` sigue sin uso y no hay pantalla de ajustes.
15. JDK 17 requerida (evitar JDK 27 / temurin-27).
16. El punto de equilibrio usa la distancia en línea recta que ya calcula `StationRepository.nearby` (no ruta real por carretera); el coste del desvío usa el coste/km del combustible de cada opción.
17. En Hoy, el coste del desplazamiento usa la distancia real por carretera hasta cada estación (FC-006); el punto de equilibrio sigue usando la distancia en línea recta.
18. El Geoportal puede devolver 503 desde la red (p. ej. en algunas redes; el endpoint IPv6 responde con 200). La app lo detecta como fallo transitorio; en ese caso muestra "Error de red: No se pudieron descargar los precios del Geoportal" y sigue funcionando con lo que haya cacheado o local (las distancias de ruta no dependen de precios).
19. Desvío en Ruta (FC-011): el cálculo es perezoso para las estaciones mostradas y se limita a 25 estaciones por ruta (4 waypoints Valhalla simultáneos). Si el router falla o no hay red, la tarjeta muestra "Desvío no disponible" sin bloquear la lista; las rutas con waypoint se cachean por `SearchCache` (TTL 1 h/medianoche). No se reordena la lista con el coste del desvío (se mantiene el orden por €/km).
20. Rutas favoritas (FC-025): guardan texto y coordenadas resueltas además de corredor y vehículo; si el vehículo guardado ya no existe se ignora y se usa el actual. Los duplicados se detectan comparando origen/destino/parada normalizados (sin distinguir mayúsculas ni espacios), no por coordenadas; no hay edición inline ni nombre personalizado todavía. Al cargar una favorita con coordenadas no se vuelve a geocodificar, aunque el texto ya no se resuelva igual. La migración v2→v3 conserva los datos existentes (verificado en dispositivo).
21. Geoportal con 503 parcial (FC-029): puede responder 503 en algunos productos y 200 en otros. La app no cachea cajas incompletas, conserva los precios por tipo que ya tenía en Room (sin borrar los no recibidos) y completa los huecos con la caché anterior de la zona; un 503 total sigue cayendo al catálogo local sin precios (FC-027). Los precios completados desde caché pueden tener hasta la antigüedad de esa entrada (no se refrescan hasta que el Geoportal responda todos los productos).
22. Copia de seguridad (FC-026): el formato JSON v1 es legible y portable PC-a-PC; no incluye precios de estaciones ni cachés, solo datos personales (vehículos/combustibles/repostajes, estaciones favoritas o referenciadas por descuentos, rutas favoritas, descuentos y ajustes). Al importar no se borra nada: los vehículos/combustibles/repostajes/rutas/descuentos ya existentes se reutilizan o saltan como duplicados y solo se completan campos vacíos o se marcan favoritos. Las estaciones sin `ministryId`/`osmId` se reconocen por nombre y coordenadas (tolerancia 1e-5). Las rutas guardan el índice del vehículo dentro del archivo, no el ID local. La transferencia directa móvil a móvil (FC-032) usa Wi-Fi local/NSD + servidor HTTP temporal de una sola descarga y código de 6 dígitos o URL manual; requiere ambos móviles en la misma red sin aislamiento de clientes o en un punto de acceso compartido, y no funciona en redes con client isolation. Bluetooth directo queda apuntado como FC-038.
23. Precios de recarga eléctrica (FC-031): el soporte eléctrico reutiliza los campos numéricos existentes (`referenceConsumption`, `manualConsumption`, `calculatedConsumption`, `tankCapacityLiters`, `pricePerLiter`, `liters`, `discountLinear`) interpretados como kWh/€/kWh cuando el combustible es `FuelType.ELECTRIC` y L/€/L en el resto; la BD sigue en v3. El Geoportal del Ministerio solo publica precios de carburantes (€/L): no ofrece tarifas de recarga (€/kWh) ni existe una fuente abierta fiable equivalente; por ahora no se integra OpenChargeMap ni precio manual, así que no se muestran precios oficiales de recarga y `InfoScreen` lo explica. No mezclar unidades al interpretar los campos.
24. Privacidad (FC-034): sin cuenta ni backend/nube propias; los datos viven en Room en el dispositivo y las copias se exportan/importan manualmente. La nota de Info aclara que no hay cookies de seguimiento/publicidad; las cookies técnicas de sesión con IDAE son temporales y solo en memoria (`IdaeOnlineReferenceSource`).

---

## Log persistente para depuración

Cuando falle la recuperación de gasolineras (cercanas o por nombre), el error queda registrado en:

```
<filesDir>/logs/fuelcompare_errors.log
```

Se puede extraer con el teléfono conectado:

```bash
adb pull /data/user/0/com.fuelcompare/files/logs/fuelcompare_errors.log
# o, si el dispositivo tiene root/debuggable:
adb shell run-as com.fuelcompare cat files/logs/fuelcompare_errors.log
```

El log mantiene las últimas 500 líneas y descarta entradas con más de 24 h.
