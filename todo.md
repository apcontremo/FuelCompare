# FuelCompare — TODO (features futuras y pendientes)

Versión actual de la app: **1.0** (versionCode 2).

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

Los tickets no se reutilizan. El siguiente ticket libre es **FC-039**.

## Pendientes (por prioridad)

### FC-028 — Corrección de pantallas y formularios

Revisar y corregir los problemas de UI detectados **caso por caso** (cada caso
se documenta en `HANDOFF.md` al cerrarse). Ejemplos conocidos:
- Al añadir combustibles (diálogos/forms de combustible: alta, edición, valores
  por defecto y validaciones).
- Cuando aparece más de un coche (selección de vehículo en Hoy/Ruta: preselección,
  filtros y cálculo por vehículo).

### FC-038 — Transferencia directa por Bluetooth

Añadir Bluetooth (RFCOMM) como transporte alternativo a la transferencia directa
Wi-Fi/NSD de FC-032, pensado para usar la app fuera de casa sin depender de una
red Wi-Fi ni de un punto de acceso compartido.

Alcance:
- Reutilizar el JSON v1, la validación, la deduplicación de FC-026 y la tarjeta
  de transferencia de Info, añadiendo Bluetooth como modo de envío/recepción.
- Permisos de Bluetooth (incluido Android 12+: `BLUETOOTH_SCAN`/`BLUETOOTH_CONNECT`
  y compatibilidad con versiones anteriores), activar Bluetooth y hacer
  detectable el móvil origen.
- Descubrir/seleccionar el dispositivo destino, emparejar si es necesario,
  mostrar progreso y errores claros, y manejar cancelación/desconexión.
- Mantener Wi-Fi/NSD y la dirección manual como alternativas.
- Tests del protocolo/transporte y verificación real entre dos móviles; textos
  en los 8 idiomas disponibles y documentación de limitaciones (permisos,
  emparejamiento, tamaño de la copia y velocidad).

No implementado todavía: queda apuntado para cuando haya disponibilidad para
desarrollarlo y probarlo entre dos dispositivos.

## Historial

El último ticket cerrado es **FC-032** (transferencia directa móvil a móvil por Wi-Fi local/NSD, incluida en la versión **1.0**). Las funcionalidades implementadas se documentan en `HANDOFF.md`; no se mantiene aquí un historial.
