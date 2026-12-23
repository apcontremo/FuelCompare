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

Los tickets no se reutilizan. El siguiente ticket libre es **FC-030**.

## Pendientes (por prioridad)

### FC-026 — Exportar/importar datos para cambiar de móvil (rutas y gasolineras favoritas)

Permitir exportar los datos personales del usuario a un archivo portable y volver a
importarlos en otro dispositivo (móvil nuevo), **con transferencia válida de
ordenador a ordenador**: el archivo debe poder guardarse/copiarse en un PC
(por ejemplo, descarga directa o compartir por correo/Drive/USB) y luego
seleccionarse en el móvil nuevo, sin depender de conexión directa entre móviles
ni de servicios exclusivos de Android.

Alcance mínimo:
- **Gasolineras favoritas** (IDs de estación y datos necesarios para reconocerlas).
- **Rutas favoritas** (origen, destino, parada intermedia, coordenadas resueltas,
  corredor y vehículo asociado).
- **Vehículos** completos: datos del vehículo (incluido el favorito), sus
  combustibles, consumos de referencia/manuales/calculados y repostajes.
- Formato de archivo versionado (JSON, posiblemente comprimido) con validación y
  mensajes de error claros; deduplicar al importar y remapear referencias a
  vehículos (rutas favoritas → vehículo importado/existente) sin duplicar.
- Pantalla o sección en **Info** para exportar (selector de guardado compartible,
  p. ej. SAF `CreateDocument` o compartir archivo) e importar (`OpenDocument`),
  mostrando resumen de lo importado.
- Considerar incluir también descuentos y ajustes (radio/corredor) como opciones
  del mismo export, y no perder datos existentes al importar.
- Tests unitarios del formato/serialización y de la deduplicación; verificar el
  flujo completo guardando el archivo en un PC y leyéndolo después.

### FC-028 — Corrección de pantallas y formularios

Revisar y corregir los problemas de UI detectados **caso por caso** (cada caso
se documenta en `HANDOFF.md` al cerrarse). Ejemplos conocidos:
- Al añadir combustibles (diálogos/forms de combustible: alta, edición, valores
  por defecto y validaciones).
- Cuando aparece más de un coche (selección de vehículo en Hoy/Ruta: preselección,
  filtros y cálculo por vehículo).

### FC-029 — Ruta: selección de combustibles por vehículo

En la vista de Ruta, si un vehículo tiene más de un combustible, debe poder
elegirse cualquiera de ellos o ambos a la vez (multi-selección de combustibles
del vehículo seleccionado), igual que en el buscador de "Hoy". Ejemplo: con un
vehículo con glp y gasolina, puede mostrarse solo la opción de gasolina si la
gasolinera barata solo ofrece ese combustible.

## Historial

El último ticket cerrado es **FC-027** (fallback ante caída del Geoportal). Las
funcionalidades implementadas se documentan en `HANDOFF.md`; no se mantiene aquí
un historial.
