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
  ├─ remote/    Ministerio, MinistryClient (streaming+caché), Overpass (OSM), OSRM, ReferenceSource (Spritmonitor/embebido)
  └─ repository/ FuelRepository, StationRepository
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
| Ministerio | precios oficiales | `sedeaplicaciones.minetur.gob.es/ServiciosRESTCarburantes/...` |
| Overpass | gasolineras OSM `amenity=fuel` | `overpass-api.de/api/interpreter` |
| OSRM | geometría de rutas | `router.project-osrm.org/route/v1/driving/...` |
| Spritmonitor | consumo de referencia | interfaz `ConsumptionReferenceSource` (sin API pública estable) |

### Flujo gasolineras cercanas
1. Overpass devuelve nodos/ways `amenity=fuel` en el radio.
2. Se cruzan por distancia (≤ 300 m) con la lista del Ministerio (caché 6 h).
3. Si hay correspondencia → `verified = true` + precios oficiales.
4. Si no → estación no verificada; se permiten precios manuales.

### Flujo ruta
1. OSRM devuelve geometría (GeoJSON).
2. Se calcula la distancia de cada estación oficial a la polilínea.
3. Se quedan las que están dentro del corredor configurable.

### Spritmonitor
No hay API pública documentada. Se deja tras `ConsumptionReferenceSource` para
poder añadir scraping/API key/CSV más adelante sin tocar dominio ni UI.
Por defecto `NoopReferenceSource`: la app funciona solo con consumos manuales
y calculados.

## Estado actual (esqueleto funcional)

- [x] Proyecto Gradle + Hilt + Room + Compose compilando
- [x] Entidades y DAOs completos
- [x] Motor de precios, costes, consumos, ranking y desvío
- [x] Clientes Ministerio / Overpass / OSRM con mapeo y normalización
- [x] Repositorios de vehículos, repostajes, estaciones y precios
- [x] Pantalla principal con recomendación + navegación + selector de vehículo (Mis coches / Coche específico / Todos)
- [x] Alta, edición y borrado de vehículos
- [x] Detalle de vehículo: combustibles, fuentes de consumo, búsqueda de referencia, repostajes
- [x] Gasolineras cercanas integradas en "Hoy" con opciones de combustible por coche y coste/km
- [x] Fuente de referencia embebida (~45 modelos españoles) en lugar de Noop
- [x] Tests JUnit del núcleo (+ GeoBox y parsing decimales)
- [ ] Pantalla de gasolineras dedicada (StationsScreen eliminado temporalmente por bugs de estado)
- [ ] Pantalla de ruta (origen/destino + corredor)
- [ ] Gestión de descuentos en UI
- [ ] Ajustes reales (radio, km/mes, corredor)
- [ ] Integración real de Spritmonitor
- [ ] Ubicación en segundo plano / mapa

## Decisiones pendientes

- Mapa: OSMDroid ya está como dependencia; valorar MapLibre.
- `fallbackToDestructiveMigration` es aceptable en desarrollo; sustituir por
  migraciones reales antes de publicar.
- El coste de desvío ya está modelado (`Detour`, `CostOption.detourCost`) pero
  todavía no se calcula el `extraDistanceKm` real (requiere OSRM con waypoint).
