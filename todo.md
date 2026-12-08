# FuelCompare — TODO (features futuras y pendientes)

Este archivo lista las funcionalidades futuras y pendientes de implementar.
Cuando una tarea se implementa, se **borra de aquí** y se documenta en `HANDOFF.md`
(estado real del proyecto) y, si aplica, en `ARCHITECTURE.md` / `README.md`.

## Convención de tickets

Cada entrada tiene un ticket interno `FC-NNN`. El número coincide con el antiguo
`#` para no perder referencias. Al implementar un ticket:

1. Se borra la fila de este archivo.
2. Se documenta en `HANDOFF.md` con el ticket y los ficheros principales.
3. Se añade `// FC-NNN: <resumen>` en el código, junto a la clase o función principal.
4. El commit incluye `Refs: FC-NNN` en el cuerpo.

Los tickets no se reutilizan. El siguiente ticket libre es **FC-015**.

## Pendientes (por prioridad)

| Ticket | Feature | Ámbito | Notas |
|--------|---------|--------|-------|
| FC-002 | Ajustes reales con `AppSettingsDao` | UI / datos | Persistir el radio de Hoy (ya hay chips 5/10/20 km), el corredor de Ruta (2/5/10/20 km) y `km/mes` (sin uso). Hacer editable `SettingsScreen`. |
| FC-003 | Pantalla de gasolineras dedicada | UI | Decidir si se descarta: Hoy ya integra lista cercana, búsqueda, favoritas y mapa. |
| FC-006 | Home: distancia real del desvío | dominio / datos | Sustituir la distancia en línea recta (×2) por ruta real con OSRM/Valhalla. Mantener el ranking por €/km; el coste del desvío es información adicional. |
| FC-007 | Consumos de referencia | datos | Hoy usa un catálogo local IDAE de 12 modelos (`assets/coches_idae.json`). Decidir entre ampliarlo o integrar Spritmonitor/EPA; `Embedded`, `Epa` y `Composite` existen pero están sin conectar. |
| FC-009 | Resaltar cajas de gasolineras en Hoy | UI | Borde o fondo verde, ámbar o rojo según rentabilidad. Ya existen medallas y el €/km en verde; falta el resaltado de la caja. |
| FC-011 | Ruta: coste del desvío | UI / dominio | Parcial: los litros ya incluyen el desvío de ida. Falta mostrar el coste de ida y vuelta y calcular la distancia real por carretera (waypoint OSRM/Valhalla). |
| FC-013 | Caché de búsquedas cercanas y rutas | datos / rendimiento | Reutilizar el resultado si la ubicación o la ruta es la misma y no ha pasado 1 h ni se ha cruzado la medianoche (00:00), en lugar de repetir consultas al Ministerio/Valhalla. Invalidar al cambiar ubicación/ruta, al pasar la hora o al cambiar el día. |

Las funcionalidades implementadas se documentan en `HANDOFF.md`; no se mantiene aquí un historial.
