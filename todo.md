# FuelCompare — TODO (features futuras y pendientes)

Versión actual de la app: **1.2** (versionCode 5).

Este archivo lista las funcionalidades futuras y pendientes de implementar.
Cuando una tarea se implementa, se **borra de aquí** y se documenta en `HANDOFF.md`
(estado real del proyecto) y, si aplica, en `ARCHITECTURE.md` / `README.md`.
Nunca se borra una entrada de `todo.md` sin confirmación explícita del
usuario; si no se valida, la entrada debe permanecer.

## Convención de tickets

Cada entrada tiene un ticket interno `FC-NNN`. El número coincide con el antiguo
`#` para no perder referencias. Al implementar un ticket:

1. Se borra la fila de este archivo.
2. Se documenta en `HANDOFF.md` con el ticket y los ficheros principales.
3. Se añade `// FC-NNN: <resumen>` en el código, junto a la clase o función principal.
4. El commit incluye `Refs: FC-NNN` en el cuerpo.

Los tickets no se reutilizan. El siguiente ticket libre es **FC-045**.

## Pendientes (por prioridad)

Sin pendientes abiertos por ahora. El siguiente ticket libre es **FC-045**.

## Historial

El último ticket cerrado es **FC-028** (revisión de pantallas y formularios; cerrado por validación del usuario tras la versión **1.2**, sin cambios de código pendientes). Las funcionalidades implementadas se documentan en `HANDOFF.md`; no se mantiene aquí un historial.
