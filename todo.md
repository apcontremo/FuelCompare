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

Los tickets no se reutilizan. El siguiente ticket libre es **FC-035**.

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

### FC-034 — Info: nota de privacidad (sin cuenta, servidores ni nube)

Añadir en la pantalla Info una nota informativa, visible y fácil de entender,
que indique que la app no requiere cuenta, no tiene servidores propios y los
datos son propios de la app en el dispositivo, sin replicarse en ninguna nube.
Debe indicar también que no se usan cookies, cakes ni cucos.

Alcance mínimo:
- Añadir una tarjeta o nota en `InfoScreen` con ese mensaje, en tono
  informativo y coherente con el estilo visual existente.
- Aclarar que vehículos, combustibles, repostajes, favoritos, rutas,
  descuentos y ajustes viven solo en la base de datos local, que las copias de
  seguridad son archivos que el usuario exporta/importa manualmente y que no
  hay sincronización ni backend propio.
- Precisar que las cookies, cakes y cucos son de seguimiento/publicidad: no
  existen cookies persistentes ni de terceros; las cookies técnicas de sesión
  con IDAE son temporales, solo en memoria y no rastrean al usuario.
- Mantener el texto preparado para su extracción a recursos en FC-033 y
  verificar compilación y visualización en dispositivo.

## Historial

El último ticket cerrado es **FC-031** (coche eléctrico: consumo en kWh/100 km desde IDAE o manual, coste/km en desvío, ranking y desempate, unidades kWh/€/kWh y aviso en Info sobre la ausencia de precios oficiales de recarga). Las funcionalidades implementadas se documentan en `HANDOFF.md`; no se mantiene aquí un historial.
