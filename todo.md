# FuelCompare — TODO (features futuras y pendientes)

Versión actual de la app: **1.1** (versionCode 3).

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

Los tickets no se reutilizan. El siguiente ticket libre es **FC-043**.

## Pendientes (por prioridad)

### FC-040 — Desvío: indicar desde cuántos litros es la opción más barata

En la pantalla **Ruta**, cuando aparece el desvío (FC-011), hay que usar su
coste para saber **desde cuántos litros** la opción con desvío es la más
barata o deja de serlo, tal como se hace en la pantalla **Hoy** (sin añadir
un campo para introducir los litros). El desvío ya se muestra con su coste;
falta que la comparación de opciones (con y sin desvío) tenga en cuenta ese
coste y muestre el punto de equilibrio (más barata hasta/desde X L).

### FC-041 — Mapa en Ruta: colores de los marcadores según ranking

En la vista de mapa de **Ruta**, pintar los marcadores de la siguiente manera:
el más barato (verde), segundo más barato (verde más amarillento), tercer más
barato (amarillo) y a partir de ahí el código de colores pasa a naranja y rojo
como hasta ahora.

### FC-042 — Globo en el mapa de Hoy y Ruta: mismo aspecto y botón de navegación

En la vista de mapa, el globo (información de la gasolinera seleccionada) en
**Hoy** y en **Ruta** debe tener el mismo aspecto entre sí y debe incluir un
botón para navegar a esa gasolinera, sin tener que salir de la vista de mapa
y volver a la de lista.

### FC-039 — Aviso de nueva versión en Info

Al detectar que hay una versión más reciente del APK (por ejemplo comparando
`versionName` con una versión remota o con la versión del build que lo genera),
la pantalla **Info** debe mostrar una tarjeta/aviso que indique que hay una
nueva versión y liste las nuevas funcionalidades de esa versión.

### FC-028 — Corrección de pantallas y formularios

Revisar y corregir los problemas de UI detectados **caso por caso** (cada caso
se documenta en `HANDOFF.md` al cerrarse). Ejemplos conocidos:
- Al añadir combustibles (diálogos/forms de combustible: alta, edición, valores
  por defecto y validaciones).
- Cuando aparece más de un coche (selección de vehículo en Hoy/Ruta: preselección,
  filtros y cálculo por vehículo).

## Historial

El último ticket cerrado es **FC-038** (transferencia directa móvil a móvil por Bluetooth RFCOMM, incluida en la versión **1.0**). Las funcionalidades implementadas se documentan en `HANDOFF.md`; no se mantiene aquí un historial.
