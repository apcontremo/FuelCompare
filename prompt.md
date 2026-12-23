# FuelCompare — Especificación funcional (prompt.md)

Este documento es la especificación completa de la aplicación. Se actualiza en cada sesión importante.
El siguiente LLM debe leerlo antes de tocar código. Tokens limitados: prioriza bases sólidas, compila y prueba antes de seguir.

---

## 1. DESCRIPCIÓN GENERAL

Desarrollar una aplicación móvil que ayude al usuario a decidir **qué vehículo y qué combustible le resulta más económico** utilizar en cada momento, basándose en:

- Precios reales de carburantes (Ministerio de Industria).
- Consumo real de cada vehículo (referencia online IDAE WLTP, manual, calculado desde repostajes).
- Descuentos aplicables en cada marca de gasolinera.
- Ubicación actual del usuario.
- Gasolineras cercanas.
- Gasolineras situadas a lo largo de una ruta.

La aplicación no está limitada a comparar dos combustibles. Debe permitir gestionar **cualquier número de vehículos** y **cualquier número de combustibles asociados a cada vehículo**.

La unidad principal de comparación será siempre el **coste por kilómetro**.

El objetivo final es que la aplicación recomiende la opción más económica de forma clara y automática.

---

## 2. ARQUITECTURA FUNCIONAL

La aplicación se organiza alrededor de tres conceptos:

1. **Vehículos**
2. **Combustibles** (varios por vehículo)
3. **Gasolineras**

Cada vehículo puede tener uno o varios combustibles.

Ejemplos:

| Vehículo | Combustibles |
|---|---|
| Citroen C-Elysée | Gasolina 95, GLP |
| Peugeot 308 | Diésel |
| Toyota Corolla | Gasolina |
| Opel Corsa | Gasolina, GLP (convertido) |

---

## 3. GESTIÓN DE VEHÍCULOS

### Alta de vehículo

Para cada vehículo almacenar:

- Nombre personalizado
- Marca
- Modelo
- Año
- Motor (opcional)
- Observaciones (opcional)

### Búsqueda por texto libre y referencia online IDAE

La aplicación debe permitir buscar vehículos mediante texto libre (ej. "Peugeot 208", "Citroen C-Elysee").

**Flujo esperado por el usuario:**
1. El usuario introduce marca y modelo (y opcionalmente año).
2. La aplicación consulta la base de datos pública online del IDAE (`coches.idae.es`, ciclo WLTP) y devuelve resultados que coincidan. No hay catálogo local de modelos.
3. El usuario elige el vehículo correcto de entre los resultados.
4. La aplicación guarda el vehículo como "coche propio" y persiste localmente la referencia elegida (consumo medio, rango, combustible).
5. Para cada combustible encontrado, se ofrece el consumo de referencia como valor inicial (editable).

### Edición y borrado de vehículos

- **Editar:** modificar nombre, marca, modelo, año, motor, observaciones de un vehículo existente.
- **Borrar:** eliminar un vehículo y todos sus combustibles y repostajes asociados (CASCADE).
- El usuario puede tener **N coches**.

---

## 4. GESTIÓN DE COMBUSTIBLES

Cada vehículo puede tener uno o varios combustibles.

Para cada combustible almacenar:

- Tipo de combustible (enum FuelType: GASOLINE_95, GASOLINE_98, DIESEL_A, DIESEL_B, GLP, GNC, HYDROGEN, ELECTRIC, OTHER) — este es el nombre del combustible, no hace falta campo de nombre separado
- Consumo de referencia (búsqueda online en IDAE; se guarda localmente la referencia elegida)
- Consumo manual (fijado por el usuario)
- Consumo calculado a partir de repostajes
- Consumo activo (fuente seleccionada: REFERENCE / MANUAL / CALCULATED)
- Capacidad del depósito (opcional)

### Consumos configurables

Todos los consumos obtenidos automáticamente deben poder modificarse.

El conductor puede conocer mejor el consumo real de su vehículo debido a: tipo de conducción, terreno, carga, uso urbano/interurbano, climatología, estado del vehículo.

Por tanto la aplicación debe permitir:

- Modificar cualquier consumo manualmente.
- Mantener visible el valor original obtenido de referencia.
- Restaurar el valor de referencia cuando el usuario lo desee.

Ejemplo:

| Campo | Valor |
|---|---|
| Consumo referencia | 8.3 L/100 km |
| Consumo manual | 7.9 L/100 km |
| Consumo utilizado | 7.9 L/100 km |

### Combustibles adicionales

Aunque la referencia no disponga de información sobre un combustible concreto, la aplicación debe permitir añadirlo manualmente.

Casos típicos: vehículos convertidos a GLP, vehículos convertidos a GNC, series especiales, versiones poco frecuentes, datos incompletos.

---

## 5. DATOS DE REFERENCIA (IDAE ONLINE)

La aplicación consulta online la base de datos pública WLTP del IDAE (`coches.idae.es`) para obtener:

- Consumo medio (L/100 km)
- Rango de consumos (mínimo/máximo)
- Combustible/motorización
- Número de usuarios (no disponible en IDAE; queda vacío)

No hay catálogo local de modelos: solo se guarda en Room la referencia elegida para los vehículos que el usuario decide guardar.

**IMPORTANTE:** Los datos obtenidos son únicamente una **referencia inicial**. Nunca deben considerarse obligatorios ni definitivos. Siempre editables y restaurables.

### Implementación actual

- `ConsumptionReferenceSource` es la interfaz de abstracción.
- `IdaeOnlineReferenceSource` consulta online la base de datos pública WLTP del IDAE (`coches.idae.es`); no hay catálogo local de modelos.
- `NoopReferenceSource` existe como fallback vacío.
- La referencia elegida se guarda en Room dentro del combustible del vehículo (`referenceConsumption`, `referenceMin`, `referenceMax`, `referenceUsers`).
- Se puede conectar otra fuente implementando `ConsumptionReferenceSource` y cambiando el binding en `di/AppModule.kt` sin tocar dominio ni UI.

---

## 6. REPOSTAJES Y CÁLCULO AUTOMÁTICO DEL CONSUMO

La aplicación debe permitir registrar repostajes.

Datos de cada repostaje:

- Fecha
- Litros repostados
- Importe (opcional)
- Kilómetros recorridos desde el último repostaje

A partir de esos datos debe calcular:

- Consumo real: `Consumo = (Litros / Kilómetros) × 100`
- Consumo medio histórico
- Consumo medio de los últimos N repostajes
- Consumo medio del último año

El usuario podrá elegir qué consumo utilizar:

- Manual
- Referencia (IDAE online)
- Calculado automáticamente

---

## 7. FUENTES DE GASOLINERAS

La aplicación utiliza tres fuentes:

1. **OpenStreetMap (Overpass):** localización de gasolineras (`amenity=fuel`).
2. **Ministerio de Industria:** precios oficiales de carburantes.
3. **Favoritas del usuario:** estaciones marcadas por el usuario.

---

## 8. GASOLINERAS CERCANAS

La app debe detectar automáticamente gasolineras cercanas utilizando OpenStreetMap.

Filtrar objetos: `amenity=fuel`.

El radio debe ser configurable (5 km, 10 km, 20 km).

La aplicación debe poder mostrar las estaciones encontradas sin necesidad de que el usuario las introduzca manualmente.

---

## 9. CRUCE CON DATOS OFICIALES

Una vez localizadas gasolineras cercanas mediante OpenStreetMap:

- Cruzar coordenadas con la base de datos del Ministerio.
- Asociar la estación oficial correspondiente.
- Obtener precios actualizados.

Si no existe correspondencia:

- Permitir precios manuales.
- Marcar la estación como no verificada.

### Implementación actual

- `StationRepositoryImpl` usa `MinistryClient` (descarga JSON a caché de disco TTL 6h, parseo streaming con Gson, filtro por caja geográfica `GeoBox`).
- No depende de Overpass para funcionar; usa el Ministerio directamente.
- Persiste estaciones y precios en bloque en Room.
- Conserva precios manuales (`isManual = true`) al actualizar precios oficiales.

---

## 10. DESCUENTOS

Cada marca puede tener uno o varios descuentos.

Tipos admitidos:

1. **Descuento lineal** (ej. 0.10 €/L, 0.06 €/L)
2. **Descuento porcentual** (ej. 10 %, 4 %)

El usuario podrá: crear, editar, activar, desactivar y eliminar descuentos.

El descuento puede aplicarse a una marca completa o a una estación concreta.

---

## 11. PRECIO EFECTIVO

Si existe descuento lineal:

```
precio_efectivo = precio - descuento
```

Si existe descuento porcentual:

```
precio_efectivo = precio × (1 - porcentaje)
```

Si existen ambos:

```
precio_efectivo = (precio × (1 - porcentaje)) - descuento_lineal
```

Varios descuentos aplicables: se suman porcentajes y lineales. Un descuento de marca aplica a todas las estaciones de esa marca.

---

## 12. CÁLCULO DEL COSTE POR KILÓMETRO

Para cada combinación vehículo + combustible + estación:

```
coste_km = (precio_efectivo / 100) × consumo_L100
```

La aplicación debe calcular:

- Coste por km.
- Coste por 100 km.
- Coste por depósito.
- Coste mensual.
- Diferencia respecto a otras opciones.

---

## 13. BÚSQUEDA DE GASOLINERAS POR NOMBRE

La aplicación debe permitir buscar gasolineras por nombre o marca en toda la base de datos local.

- Campo de texto "Buscar gasolinera por nombre" en la pantalla principal.
- Filtra por nombre, marca, dirección y población.
- Muestra hasta 10 resultados con nombre, marca/población y botón de favorito.
- Permite marcar/desmarcar favoritas desde los resultados.

### TODO: Ruta de punto A a punto B (opción b)

Permitir al usuario establecer una ruta de punto A a punto B y mostrar las gasolineras a una distancia de X kms en sus cercanías.

- Usar `StationRepository.stationsAlongRoute` (ya implementado en datos).
- Selector de corredor (metros) y cálculo de coste/km.
- OSRM para geometría de la ruta.
- Dibujar la polilínea y marcar gasolineras dentro del corredor.

---

## 14. PANTALLA PRINCIPAL ("HOY")

La pantalla principal debe responder directamente a la pregunta: **"¿Qué me sale más barato hoy?"**

### Selector de vehículo

El usuario debe poder elegir el ámbito de la consulta:

| Opción | Descripción |
|---|---|
| **Mis coches** | Muestra todos los vehículos y todos sus combustibles. |
| **Coche específico** | Muestra solo los combustibles de un coche seleccionado. |
| **Todos** | Muestra todas las estaciones y precios sin filtrar por coche (coste/km calculado con el vehículo que tenga ese combustible). |

### Lista de resultados

Para cada gasolinera cercana se muestran:

- Nombre, marca, dirección, distancia.
- Todas las opciones de combustible disponibles para el/los vehículo(s) seleccionado(s).
- Para cada opción: precio €/L, consumo L/100 km, **coste por km**.
- La opción con **menor coste/km por estación** se marca en verde (la más económica de esa estación).
- Ordenación por distancia (más cercanas primero).

### Tarjeta recomendada

La pantalla debe destacar la opción global más barata:

- Vehículo recomendado.
- Combustible recomendado.
- Gasolinera recomendada.
- Coste por km.
- Coste por 100 km.
- Ahorro respecto a la siguiente alternativa.

Ejemplo:

> "La opción más económica hoy es repostar GLP en Repsol Salcedo.
> Coste estimado: 0.081 €/km.
> Supone un ahorro del 20 % respecto a utilizar gasolina."

Si no hay ningún coche dado de alta: mostrar opción "Mis coches" que lleve a alta de vehículo.

---

## 14. PANTALLA DE GASOLINERAS

- Búsqueda cercana con radio 5 / 10 / 20 km.
- Ordenación por coste/km, precio, distancia y marca.
- Distancia, estado verificada / no verificada.
- Favoritas con estrella (persistidas en Room).
- Precio manual por tipo de combustible (para estaciones sin correspondencia).
- Cada tarjeta muestra el mejor coste/km calculado con los vehículos reales dados de alta.

---

## 15. PANTALLA DE VEHÍCULOS

- Lista de vehículos (nombre, marca, modelo, año).
- Alta de vehículo (nombre/marca/modelo/año).
- **Edición de vehículo existente.**
- **Borrado de vehículo** (con confirmación; borra combustibles y repostajes en cascada).
- Navegación al detalle de cada vehículo.

---

## 16. PANTALLA DE DETALLE DE VEHÍCULO

- Lista de combustibles del vehículo (tipo, consumo activo, fuente, depósito).
- **Añadir combustible:** nombre, tipo, consumo referencia, consumo manual, depósito.
  - Botón "Buscar referencia": consulta la base de referencia por marca+modelo del vehículo y rellena automáticamente el consumo.
- Editar consumo manual.
- Restaurar consumo de referencia.
- Cambiar fuente activa (Referencia / Manual / Calculado).
- Borrar combustible.
- Repostajes: alta (fecha/litros/importe/km) → consumo por repostaje + recálculo histórico.
- Borrar repostaje.

---

## 17. RUTAS

La aplicación debe permitir calcular gasolineras a lo largo de una ruta.

Tecnología propuesta: OpenStreetMap + OSRM.

Proceso:

1. Usuario introduce origen y destino.
2. Se obtiene la geometría de la ruta (OSRM).
3. Se genera un corredor alrededor de la ruta.
4. Se identifican gasolineras dentro de dicho corredor.
5. Se obtienen los precios oficiales.
6. Se calcula el coste por km para cada estación.

Nota (implementado, FC-027): si el Geoportal no responde (p. ej. 503 en
todas las peticiones), la identificación de estaciones usa el catálogo
local (CSV en caché) y las estaciones de la caja se muestran sin precios;
la UI avisa de que no hay precios de combustible.

Resultado: listado de estaciones útiles para repostar durante el trayecto.

### Coste del desvío

Implementado en Ruta (FC-011) con `RouteDetour` y `StationRepository.routeDetourMeters`:
se inserta la estación como waypoint en la ruta de Valhalla y la distancia
adicional respecto a la ruta base (ida y vuelta) se multiplica por el coste/km
de cada opción de combustible; la tarjeta muestra distancia extra, coste (€) y
litros consumidos en el desvío, sin alterar el orden por €/km.

### Rutas favoritas

Implementado en Ruta (FC-025): tras calcular una ruta se puede guardar con
origen, destino, parada opcional, coordenadas resueltas, corredor y vehículo en
la tabla Room `favorite_routes`. La tarjeta "Rutas favoritas" permite
recargarlas con un toque o eliminarlas; los duplicados se evitan normalizando
los textos. La exportación de datos personales (vehículos con combustibles y
repostajes, rutas favoritas y gasolineras favoritas) a un archivo portable para
cambiar de móvil (transferible de ordenador a ordenador) está planificada como
**FC-026** en `todo.md`.

---

## 18. PANTALLA DE DESCUENTOS

- Lista de descuentos existentes.
- Añadir descuento: selector de scope (Marca/Estación), campos línea €/L y porcentaje %, botón Guardar.
- Editar descuento.
- Activar/desactivar (toggle).
- Borrar descuento.
- Los descuentos se acumulan (PricingEngine ya soporta suma de % y línea).

---

## 19. PANTALLA DE AJUSTES

- Radio de búsqueda (5/10/20 km).
- Kilómetros mensuales estimados.
- Corredor de ruta (metros).
- Estado de integraciones (Ministerio, Overpass, OSRM, IDAE).
- Información del proyecto.

---

## 20. REQUISITOS TÉCNICOS

- API oficial del Ministerio de Industria para precios.
- OpenStreetMap (Overpass) para localización de gasolineras.
- OSRM para cálculo de rutas.
- Base de datos pública online del IDAE (`coches.idae.es`) para consumos de referencia WLTP; sin catálogo local de modelos.
- Posibilidad de funcionamiento sin backend propio.
- Todo el proyecto debe poder funcionar utilizando exclusivamente servicios gratuitos.
- UI en español.
- Todos los consumos auto-obtenidos deben permanecer editables y restorables.

---

## 21. ESTACK Y TOOLCHAIN

| Componente | Versión |
|---|---|
| Lenguaje | Kotlin |
| UI | Jetpack Compose + Material 3 |
| DI | Hilt |
| BD local | Room |
| Red | Retrofit + OkHttp + Gson |
| Ubicación | FusedLocation |
| Mapa | OSMDroid (dependencia, sin uso todavía) |
| Gradle wrapper | 9.3.0 |
| AGP | 8.4.2 |
| Kotlin | 1.9.24 |
| Compose compiler | 1.5.14 |
| compileSdk / targetSdk | 34 |
| minSdk | 26 |
| JVM | 17 |

---

## 22. ESTADO ACTUAL (verificado en dispositivo Xiaomi 2412DPC0AG)

### ✅ Funcionando

- **Build:** `./gradlew :app:assembleDebug :app:testDebugUnitTest` → BUILD SUCCESSFUL
- **Tests:** 10+ tests JUnit pasando (`app/src/test/java/com/fuelcompare/domain/`)
- **Instalación:** APK instalado y lanzado en dispositivo real sin crash
- **Pantalla Hoy:** recomendación por coste/km, selector de vehículo (mis coches / coche específico / todos), lista de estaciones con opciones de combustible, mejor en verde
- **Pantalla Vehículos:** lista, alta, edición, borrado
- **Pantalla Detalle vehículo:** combustibles, fuentes de consumo, repostajes, búsqueda de referencia
- **Pantalla Ajustes:** fuentes y estado de integraciones
- **APIs:** Ministerio 200 OK (~12 MB, caché 6h), Overpass 200 OK (mirror kumi)

### 🔧 Próximos pasos recomendados (por prioridad)

1. **Ajustes reales** con `AppSettingsDao`: radio, km/mes, corredor.
2. **Ruta:** pantalla origen/destino usando `StationRepository.stationsAlongRoute` + selector de corredor y coste/km.
3. **Home:** incorporar `Detour` (OSRM con waypoint) al ranking.
4. **Consumos de referencia:** integrada la búsqueda online IDAE (FC-007); mantener `ConsumptionReferenceSource` para añadir futuras fuentes si hiciera falta.
5. **Mapas:** OSMDroid ya está como dependencia; valorar visualización en mapa.
6. **Exportar/importar datos (FC-026, pendiente en `todo.md`):** archivo portable con vehículos (combustibles y repostajes), rutas favoritas y gasolineras favoritas (ampliable a descuentos/ajustes), transferible de ordenador a ordenador para cambiar de móvil.

---

## 23. COMANDOS RÁPIDOS

```bash
# 1. Compilar APK (necesita JDK 17 instalada)
export JAVA_HOME="$(/usr/libexec/java_home -v 17)"
./gradlew :app:assembleDebug :app:testDebugUnitTest --console=plain

# 2. Instalar en móvil (USB debugging activado)
~/Library/Android/sdk/platform-tools/adb install -r app/build/outputs/apk/debug/app-debug.apk

# 3. Lanzar app
~/Library/Android/sdk/platform-tools/adb shell am start -n com.fuelcompare/com.fuelcompare.MainActivity

# 4. Ver logs
~/Library/Android/sdk/platform-tools/adb logcat | grep -i fuelcompare
```

---

## 24. ARCHIVOS CLAVE

```
app/src/main/java/com/fuelcompare/
  ui/
    AppNav.kt                    (nav graph: home, vehicles, vehicle/{id}, settings)
    screens/
      HomeScreen.kt              + HomeViewModel.kt       (pantalla principal + selector coche)
      VehiclesScreen.kt          + VehiclesViewModel.kt   (lista/alta/edición/borrado vehículos)
      VehicleDetailScreen.kt     + VehicleDetailViewModel.kt (combustibles, repostajes, refs)
      SettingsScreen.kt          + ...
    theme/Theme.kt + theme/Glass.kt   (tema oscuro "cristal" + GlassCard)
app/src/main/res/drawable-nodpi/fondo_carretera.jpg  (foto de fondo)
  domain/
    PricingEngine.kt             precio efectivo / descuentos
    CostEngine.kt                coste/km, 100 km, depósito, mensual, desvío
    ConsumptionCalculator.kt     consumo real desde repostajes
    RecommendationEngine.kt      cruce vehículo+combustible+estación+precio
    GeoUtils.kt                  distancias, GeoBox, corredor de ruta
  data/
    model/Entities.kt            Room entities
    local/Daos.kt                DAOs
    local/FuelDatabase.kt        Room DB
    remote/MinistryApi.kt        DTO del Ministerio (incluye GLP/GNC corregidos)
    remote/MinistryClient.kt     descarga streaming + caché disco (nuevo)
    remote/OverpassApi.kt        OSM amenity=fuel
    remote/OsrmApi.kt            rutas
    remote/ReferenceSource.kt    interfaz consumo referencia y emparejamiento por tokens
    remote/IdaeOnlineReferenceSource.kt  búsqueda online WLTP en coches.idae.es
    remote/IdaeParsing.kt        parseo puro IDAE (marcas, modelos, listado, detalle)
    repository/FuelRepository.kt
    repository/StationRepository.kt
  di/AppModule.kt                Hilt + repos + reference source
app/src/test/java/com/fuelcompare/domain/
  CoreEngineTest.kt              tests del núcleo
  GeoAndParsingTest.kt           tests de GeoBox y parsing decimales
prompt.md                        (este archivo)
HANDOFF.md                       relevo para siguiente LLM
ARCHITECTURE.md                  bases y checklist
README.md                        resumen rápido
```

---

## 25. LIMITACIONES Y TRAMPAS CONOCIDAS

1. **No usar `@Upsert` en `StationPrice`**: el índice único `(stationId, fuelType)` no lo cubre. Usar `savePrice` (get → insert/update).
2. `fallbackToDestructiveMigration()`: válido en desarrollo; migraciones reales antes de publicar.
3. `Station.brand` / `Discount.brand` se comparan en minúsculas y `trim`; no hay normalización de nombres.
4. `HomeViewModel.refresh()` lee una foto puntual; no observa cambios en caliente.
5. Distancias no se persisten; `RecommendationEngine` recibe `distancesKm`.
6. Precio manual sobre estación verificada: `savePrice` reemplaza el oficial (`isManual = true`).
7. Favoritas no se filtran ni priorizan todavía en la lista.
8. Consumos IDAE online: requieren conexión y marca+modelo; no hay catálogo local. Solo se guarda la referencia elegida en Room; el consumo eléctrico (kWh/100 km) no se mezcla con L/100 km.
9. Sin manejo de errores de red fino (ya hay mensajes amigables básicos).
10. Fechas de repostaje por texto `dd/MM/yyyy`; si es inválida usa hoy.
11. `FuelType.OTHER` no tiene precio en el Ministerio: requiere precio manual.
12. La app solo usa precios ya guardados; no hay refresco periódico ni WorkManager.
13. Sin mapas todavía (OSMDroid en dependencias, sin uso).
14. `AppSettingsDao` existe pero no se usa aún en ajustes reales.
15. JDK 17 requerida para Gradle 9.3.0 (evitar JDK 27 / temurin-27).
