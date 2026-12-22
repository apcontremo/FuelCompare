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

Los tickets no se reutilizan. El siguiente ticket libre es **FC-025**.

## Pendientes (por prioridad)

| Ticket | Feature | Ámbito | Notas |
|--------|---------|--------|-------|
| FC-007 | Consumos de referencia | datos | Activo `CompositeConsumptionReferenceSource` (catálogo local IDAE de 12 modelos + base embebida de 59 con revisiones del Passat y año). Falta decidir si se amplía el catálogo o se integra Spritmonitor/EPA; `EpaConsumptionReferenceSource` existe pero sigue sin conectar (lenta/bloqueante, solo EE.UU.). |
| FC-011 | Ruta: coste del desvío | UI / dominio | Parcial: los litros ya incluyen el desvío de ida. Falta mostrar el coste de ida y vuelta y calcular la distancia real por carretera (waypoint OSRM/Valhalla). |

Las funcionalidades implementadas se documentan en `HANDOFF.md`; no se mantiene aquí un historial.
