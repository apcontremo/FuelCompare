#!/usr/bin/env bash
# Valida un mensaje de commit según la convención del equipo.
#
# Uso:
#   scripts/check-commit-msg.sh <fichero-con-el-mensaje>
#   printf '%s\n' 'fix(data): corrige el parseo' | scripts/check-commit-msg.sh
#   scripts/check-commit-msg.sh --help
#
# Salida: 0 si es válido, 1 si no lo es (con el motivo), 2 si hay error de uso.

set -euo pipefail

TYPES='feat|fix|refactor|perf|test|docs|build|ci|chore|style|revert'
MAX_SUBJECT=72
MAX_BODY=72

usage() {
    cat <<'EOF'
Valida un mensaje de commit según la convención (Conventional Commits, español).

Formato:
  <tipo>(<ámbito>): <descripción en imperativo>

Tipos: feat fix refactor perf test docs build ci chore style revert
Reglas: asunto <= 72 caracteres, sin punto final, cuerpo separado por línea en
blanco, descripción en minúscula e imperativo.

Uso:
  check-commit-msg.sh <fichero>
  ... | check-commit-msg.sh
EOF
}

if [[ ${1:-} == "-h" || ${1:-} == "--help" ]]; then
    usage
    exit 0
fi

if [[ $# -gt 0 ]]; then
    msg_file=$1
    if [[ ! -f $msg_file ]]; then
        echo "✖ No existe el fichero: $msg_file" >&2
        exit 2
    fi
    raw=$(cat "$msg_file")
elif [[ ! -t 0 ]]; then
    raw=$(cat)
else
    usage >&2
    exit 2
fi

# Normaliza CRLF, elimina comentarios de git y líneas en blanco iniciales/finales.
msg=$(printf '%s\n' "$raw" | tr -d '\r' | sed -E '/^#/d' | sed -E '/./,$!d')

# Quita líneas vacías al final.
while [[ -n $msg && ${msg: -1} == $'\n' ]]; do
    msg=${msg%$'\n'}
done

if [[ -z $msg ]]; then
    echo "✖ Mensaje vacío." >&2
    exit 1
fi

subject=$(printf '%s\n' "$msg" | sed -n '1p')
errors=()

if ! printf '%s\n' "$subject" | grep -Eq "^($TYPES)(\([a-z0-9][a-z0-9._/-]*\))?!?: [a-záéíóúüñ][^[:cntrl:]]*$"; then
    errors+=("El asunto no sigue '<tipo>(<ámbito>): <descripción>' con descripción en minúscula.")
fi

if (( ${#subject} > MAX_SUBJECT )); then
    errors+=("El asunto tiene ${#subject} caracteres; máximo $MAX_SUBJECT.")
fi

if [[ $subject == *. ]]; then
    errors+=("El asunto no debe terminar en punto.")
fi

if [[ $subject =~ $'^  ' || $subject =~ $' $' ]]; then
    errors+=("El asunto no debe empezar ni terminar con espacios.")
fi

# Si hay cuerpo, la segunda línea debe estar vacía.
line_count=$(printf '%s\n' "$msg" | wc -l | tr -d ' ')
if (( line_count > 1 )); then
    second=$(printf '%s\n' "$msg" | sed -n '2p')
    if [[ -n $second ]]; then
        errors+=("Falta la línea en blanco entre el asunto y el cuerpo.")
    fi
fi

# Ancho del cuerpo (aviso, no error).
if (( line_count > 2 )); then
    awk -v max="$MAX_BODY" 'NR > 2 && length($0) > max { printf "⚠ Línea %d del cuerpo supera %d caracteres.\n", NR, max }' \
        <(printf '%s\n' "$msg") >&2 || true
fi

if (( ${#errors[@]} > 0 )); then
    echo "✖ Mensaje de commit no válido:" >&2
    for e in "${errors[@]}"; do
        echo "  - $e" >&2
    done
    echo >&2
    echo "  Recibido: $subject" >&2
    echo "  Esperado: <tipo>(<ámbito>): <descripción>" >&2
    echo "  Ejemplo:  fix(data): corrige el parseo de precios" >&2
    exit 1
fi

echo "✔ Mensaje válido: $subject"
