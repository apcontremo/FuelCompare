---
name: Convención de commits
description: Patrón unificado de mensajes de commit (Conventional Commits, en español) para preparar, dividir, redactar y validar commits en este y otros proyectos.
---

# Convención de commits

Patrón único para todos los commits del equipo. Se basa en
[Conventional Commits](https://www.conventionalcommits.org/es/v1.0.0/) con las
decisiones de estilo de abajo. Si algo no encaja, se propone un cambio en esta
skill antes de improvisar.

## 1. Formato

```text
<tipo>(<ámbito>): <descripción>

[<cuerpo opcional>]

[<pies opcionales>]
```

- **Asunto obligatorio**, una sola línea, ≤ 72 caracteres.
- **Ámbito opcional** entre paréntesis.
- **Dos puntos y espacio** después del ámbito (o del tipo).
- **Descripción en imperativo y en español**: `añade`, `corrige`, `elimina`,
  `actualiza`, `evita`, `mueve`, `documenta`. No `añadido`, `añadiendo`,
  `añade funcionalidad que...`.
- Sin punto final en el asunto.
- Si hay cuerpo, **línea en blanco** entre asunto y cuerpo.
- Cuerpo envuelto a ≤ 72 columnas; explica **por qué**, no repitas el diff.
- Un commit = una intención. Si el diff mezcla cosas, **divídelo**.

## 2. Tipos permitidos

| Tipo | Cuándo |
|---|---|
| `feat` | Nueva funcionalidad visible para el usuario |
| `fix` | Corrección de un fallo |
| `refactor` | Cambio interno sin alterar comportamiento |
| `perf` | Mejora de rendimiento |
| `test` | Tests nuevos o corregidos (sin tocar producción) |
| `docs` | Documentación (`*.md`, comentarios de API, `HANDOFF`) |
| `build` | Sistema de build, Gradle, dependencias de compilación |
| `ci` | Pipelines y automatización |
| `chore` | Mantenimiento que no encaja arriba (scripts, tareas) |
| `style` | Formato, espacios, imports; sin cambio lógico |
| `revert` | Revertir un commit anterior |

No se inventan tipos nuevos sin actualizar esta lista.

## 3. Ámbitos

El ámbito indica la parte tocada, no el fichero. Sugeridos:

- `data` — fuentes, clientes de red, repositorios, persistencia
- `ui` — pantallas, componentes, navegación
- `domain` — motores de cálculo, modelos, reglas
- `db` — Room, esquema, migraciones
- `di` — inyección de dependencias
- `deps` — dependencias
- `docs` — documentación
- `release` — versión, empaquetado, firma

Si un commit toca varias áreas con una sola intención, se puede omitir el
ámbito. Si toca varias intenciones, se divide.

## 4. Cuerpo y pies

- Cuerpo: contexto del problema y decisión tomada. Útil cuando el asunto no
  basta (`por qué`, alternativas descartadas, impacto).
- Referencias: `Refs: #123`, `Closes: #123`.
- Cambio incompatible: sufijo `!` en el asunto **y** pie
  `BREAKING CHANGE: <qué rompe y cómo migrar>`.

## 5. Cómo debe actuar el agente

Antes de cada commit:

1. **Inspeccionar** `git status` y `git diff` / `git diff --staged`. Entender
   qué cambió y por qué.
2. **Separar por intención**. Si hay cambios no relacionados (p. ej. el fix de
   red y un rediseño de pantalla), preparar commits distintos.
3. **Escoger el tipo y ámbito** según las tablas anteriores.
4. **Redactar** el asunto en imperativo español y, si aporta, el cuerpo.
5. **Validar** el mensaje con `scripts/check-commit-msg.sh`.
6. **Commitear solo lo previsto**:
   - `git add <rutas explícitas>`, nunca `git add -A` a ciegas.
   - Revisar `git diff --staged` antes de confirmar.
   - No incluir artefactos: `build/`, `*.apk`, `.gradle/`, `local.properties`,
     cachés, bases de datos locales, ficheros de IDE.
   - No revertir ni descartar cambios ajenos sin permiso explícito.
7. **Idioma**: español. Nombres propios, APIs, tipos y siglas se dejan tal cual
   (`Geoportal`, `Room`, `HTTP 503`).

Si el usuario pide commitear todo junto y hay varias intenciones, proponer el
desglose antes de ejecutar.

## 6. Ejemplos

Bien:

```text
fix(data): migra el cliente al Geoportal tras el 503 del Ministerio
```

```text
feat(ui): añade debounce de 350 ms al buscador de estaciones

Evita lanzar una petición por cada tecla y saturar el Geoportal.
```

```text
test(data): cubre el parser CSV y el mapeo de productos
```

```text
docs: actualiza HANDOFF con los nuevos endpoints
```

```text
refactor(domain)!: unifica el cálculo de coste por kilómetro

BREAKING CHANGE: RecommendationEngine recibe ahora FuelType en lugar de String.
```

Mal:

```text
Fix bug                      # sin tipo, sin ámbito, vago
feat: cambios                 # no describe nada
feat(ui): Añadido buscador.   # participio, mayúscula y punto final
update stuff                  # inglés, sin tipo
feat(ui): añade buscador, arregla precios, sube versión y toca el mapa
                              # varias intenciones en un commit
```

## 7. Ficheros de apoyo

- `scripts/check-commit-msg.sh` — valida un mensaje y devuelve un error legible.
- `scripts/install-hook.sh` — instala el validador como hook `commit-msg`
  (opcional; solo si el usuario quiere forzarlo en local).

Uso del validador:

```bash
# Desde el mensaje en un fichero
scripts/check-commit-msg.sh .git/COMMIT_EDITMSG

# Desde una cadena
printf '%s\n' 'fix(data): corrige el parseo de precios' | scripts/check-commit-msg.sh
```

## 8. Compatibilidad

Si un proyecto concreto necesita otro idioma o alcance, se documenta aquí como
excepción explícita y se mantiene el resto del patrón. Para usar la skill en
todos los proyectos del usuario, se copia a `~/.config/opencode/skills/`.
