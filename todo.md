# FuelCompare — TODO (features futuras y pendientes)

Este archivo lista las funcionalidades futuras y pendientes de implementar.
Cuando una tarea se implementa, se **borra de aquí** y se documenta en `HANDOFF.md`
(estado real del proyecto) y, si aplica, en `ARCHITECTURE.md` / `README.md`.

## Pendientes (por prioridad)

| # | Feature | Ámbito | Notas |
|---|---------|--------|-------|
| 2 | Ajustes reales con `AppSettingsDao` | UI / datos | Radio (5/10/20 km), km/mes, corredor. Conectar con Home/Stations. |
| 3 | Pantalla de gasolineras dedicada | UI | Restaurar `StationsScreen`/`StationsViewModel` con el nuevo flujo de `HomeViewModel`. |
| 4 | Pantalla de descuentos dedicada | UI | `DiscountsScreen` + CRUD en `DiscountsViewModel` + ruta en `AppNav.kt`. |
| 5 | Ruta origen/destino con corredor | UI / dominio | Usar `StationRepository.stationsAlongRoute` + selector de corredor y coste/km. |
| 6 | Home: incorporar `Detour` (OSRM waypoint) al ranking | dominio | Añadir coste del desvío al ranking de coste/km. |
| 7 | Spritmonitor real | datos | `ConsumptionReferenceSource` real (CSV/API/scraping controlado) sin tocar dominio ni UI. |
| 8 | Mapas en pantalla | UI | OSMDroid ya es dependencia; integrar visualización en mapa. |
| 9 | Resaltar cajas de gasolineras más baratas en `Hoy` | UI | Usar los mismos colores del mapa (verde, ámbar, rojo) para expresar rentabilidad del precio. Un borde es suficiente; si se colorea toda la caja, cuidar la legibilidad del texto. Se aplica al filtro de las N más baratas ya implementado. |
| 10 | Poder designar un coche como favorito | UI | De esta forma el coche favorito ya está marcado por defecto y se cargan sus combustibles. Se puede seleccionar el otro, pero es para evitar tener que seleccionarlo cada vez que se entra en la app |

## Hecho (borrar de esta lista al implementar)

- Coste total con desplazamiento en `Hoy` (toggle, litros, desglose combustible/desplazamiento y punto de equilibrio) — implementado 07/12/2026.
- Migración al Geoportal (endpoint viejo 503) — implementado 06/12/2026.
- Filtro de las N más baratas en pantalla Hoy — implementado.
- Editor/borrado de vehículos — implementado.
- Selector de combustible y mejor opción en verde — implementado.
