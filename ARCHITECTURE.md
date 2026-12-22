# FuelCompare — Arquitectura

## Capas

```
ui/            Compose (pantallas + ViewModels Hilt)
domain/        Lógica pura y testeable (sin Android)
  ├─ PricingEngine          precio efectivo / descuentos
  ├─ CostEngine             coste/km, 100 km, depósito, mensual, desvío
  ├─ ConsumptionCalculator  consumo real desde repostajes
  ├─ RecommendationEngine   cruce vehículo+combustible+estación+precio
  └─ GeoUtils               distancias y corredor de ruta
data/
  ├─ model/     entidades Room
  ├─ local/     DAOs + FuelDatabase
  ├─ cache/     SearchCache (FC-013: cajas Ministerio, rutas y distancias en disco, TTL 1 h/medianoche)
  ├─ remote/    Ministerio/Geoportal, Overpass (OSM), Valhalla (rutas), geocodificadores (Photon/CartoCiudad/Nominatim), ReferenceSource (catálogo IDAE local)
  └─ repository/ FuelRepository, StationRepository (con SearchCache)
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

Consumo activo: `Fuel.activeConsumption` según `activeSource`
(REFERENCE / MANUAL / CALCULATED). `effectiveConsumption` hace fallback ordenado.

## Cálculos

```
precio_efectivo = (precio × (1 - %)) - descuento_lineal
coste_km        = (precio_efectivo / 100) × consumo_L100
coste_depósito  = precio_efectivo × capacidad
coste_mensual   = coste_km × km_mes
```

Varios descuentos aplicables: se suman porcentajes y lineales (documentado en
`PricingEngine`). Un descuento de marca aplica a todas las estaciones de esa marca.

## Fuentes externas (todas gratuitas, sin backend propio)

| Fuente | Uso | Endpoint |
|---|---|---|
| Ministerio / Geoportal | precios oficiales | `geoportalgasolineras.es/geoportal/...` (REST + CSV, TTL 6 h; el cliente intenta IPv6 antes que IPv4) |
| Overpass | gasolineras OSM `amenity=fuel` | `overpass-api.de/api/interpreter` |
| Valhalla | geometría de rutas | router público de Valhalla |
| Photon / CartoCiudad / Nominatim | geocodificación con respaldo | APIs públicas |
| Catálogo IDAE | consumo de referencia | `assets/coches_idae.json` (12 modelos) |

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

### Consumos de referencia
Actualmente se usa `LocalSpanishCatalogSource`, un catálogo local IDAE
(`assets/coches_idae.json`, 12 modelos). La interfaz `ConsumptionReferenceSource`
permite añadir Spritmonitor/EPA más adelante sin tocar dominio ni UI
(`Embedded`, `Epa` y `Composite` existen pero no están conectados: FC-007).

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
- [x] Pantalla de ruta origen/destino + corredor (Valhalla)
- [x] Gestión de descuentos en UI
- [x] Mapas en Hoy y Ruta (OSMDroid)
- [x] Catálogo local IDAE (12 modelos) como fuente de referencia
- [x] Tests JUnit del núcleo (+ GeoBox, parsing decimales, ordenación de ruta)
- [x] Gasolineras integradas en "Hoy" como pantalla de gasolineras (FC-003 descartada como pantalla dedicada; el buscador por nombre también consulta estaciones fuera del radio)
- [ ] Ajustes persistentes (radio, km/mes, corredor) (FC-002)
- [ ] Integración real de Spritmonitor/EPA o ampliación del catálogo (FC-007)
- [x] Home: distancia real del desvío con router (FC-006)
- [ ] Ruta: coste de ida y vuelta del desvío (FC-011)
- [x] Resaltar cajas de gasolineras en Hoy y Ruta (FC-009)
- [x] Ruta: distancias "desde el origen" en rutas con paradas (FC-016)
- [x] Cliente del Geoportal prioriza IPv6 (FC-017)
- [x] Caché de búsquedas cercanas y rutas con TTL 1 h y corte a medianoche (FC-013)
- [ ] Ubicación en segundo plano / refresco periódico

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
