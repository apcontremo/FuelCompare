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

Los tickets no se reutilizan. El siguiente ticket libre es **FC-037**.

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

### FC-033 — Multiidioma siguiendo el idioma del dispositivo

Permitir que la interfaz use el idioma del dispositivo, sin selector de idioma
dentro de la app. El castellano es el idioma base, el inglés la primera
traducción y deben incluirse las lenguas locales de España para las que Android
tenga locale/traducción (como mínimo catalán/valenciano `ca`, gallego `gl` y
vasco `eu`; comprobar antes del cierre si la versión de Android soporta también
asturiano `ast` y occitan/aranés `oc-ES`). No añadir traducciones para lenguas
sin locale soportado por Android.

Alcance mínimo:
- Extraer a recursos de Android (`strings.xml`, plurales y formatos) los textos
  visibles de Compose: pantallas, diálogos, navegación, rótulos del mapa,
  accesibilidad, Toasts y mensajes de error/aviso.
- Incluir traducciones para castellano, inglés y las lenguas locales de España
  con locale disponible en Android, comprobando el listado de locales de la
  versión objetivo antes de cerrar el alcance.
- Traducir también los mensajes visibles generados en ViewModels, dominio y
  repositorios, sin cambiar el formato JSON de backup, los nombres persistidos
  de enums ni el esquema de la base de datos.
- Adaptar el formato de números, fechas y unidades al idioma del dispositivo,
  manteniendo los datos y valores guardados intactos. Los nombres de
  estaciones/direcciones y el contenido del usuario no se traducen.
- Mantener los tests unitarios actuales sobre la versión en castellano, sin
  cambiarlos por otros idiomas; verificar compilación, tests en castellano y
  revisión visual en el dispositivo con al menos español e inglés y las lenguas
  locales incluidas.

### FC-036 — Descuento de estación concreta en Ofertas

En la pantalla Ofertas (descuentos), al crear/activar un descuento de ámbito
`STATION` se necesita el id de la estación concreta, pero el diálogo actual
solo permite escribir ese id. Cambiar el campo por un buscador de estaciones
de servicio, similar a los POI usados como origen/destino: buscar la estación
por nombre entre las existentes en la BD local (`StationRepository.allStations()`)
y seleccionarla, de modo que `Discount.stationId` se rellena con el id real.

Alcance mínimo:
- En `AddDiscountDialog`, cuando el ámbito sea `Estación`, sustituir el campo
  "ID de estación" por un selector de búsqueda de estaciones (lista de
  estaciones con nombre).
- Usar `StationRepository.allStations()` para obtener las estaciones; si se
  añade filtro por texto, filtrar por nombre.
- Al elegir una estación, rellenar `stationId` con `station.id`.
- Validar que el ámbito `STATION` tiene una estación seleccionada antes de
  guardar.
- Mantener el ámbito `BRAND` sin cambio.
- Tests del selector y de la creación del descuento.

## Historial

El último ticket cerrado es **FC-035** (creación de vehículo desde referencia con combustible por defecto). Las funcionalidades implementadas se documentan en `HANDOFF.md`; no se mantiene aquí un historial.
