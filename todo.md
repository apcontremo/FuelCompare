# FuelCompare — TODO (features futuras y pendientes)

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

Los tickets no se reutilizan. El siguiente ticket libre es **FC-033**.

## Pendientes (por prioridad)

### FC-028 — Corrección de pantallas y formularios

Revisar y corregir los problemas de UI detectados **caso por caso** (cada caso
se documenta en `HANDOFF.md` al cerrarse). Ejemplos conocidos:
- Al añadir combustibles (diálogos/forms de combustible: alta, edición, valores
  por defecto y validaciones).
- Cuando aparece más de un coche (selección de vehículo en Hoy/Ruta: preselección,
  filtros y cálculo por vehículo).

### FC-032 — Exportación directa de móvil a móvil

Permitir transferir la copia de seguridad directamente entre dos móviles que
tengan la app instalada, sin ordenador ni servicios exclusivos de Android.

Alcance mínimo:
- Enviar la copia desde el móvil origen mediante conexión directa o red local
  (Wi-Fi Direct / Nearby Connections, Quick Share / Bluetooth, punto de acceso
  local o servidor HTTP temporal), mostrando progreso y errores claros.
- Recibir en el móvil destino con detección del dispositivo, selección de archivo
  o código/QR, reutilizando el formato JSON versionado, la validación y la
  deduplicación de FC-026.
- Mantener la exportación/importación PC-a-PC actual como alternativa.
- Tests de transferencia/deduplicación y verificación entre dos dispositivos.

## Historial

El último ticket cerrado es **FC-031** (coche eléctrico: consumo en kWh/100 km desde IDAE o manual, coste/km en desvío, ranking y desempate, unidades kWh/€/kWh y aviso en Info sobre la ausencia de precios oficiales de recarga). Las funcionalidades implementadas se documentan en `HANDOFF.md`; no se mantiene aquí un historial.
