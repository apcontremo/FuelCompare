#!/usr/bin/env bash
# Instala (o desinstala) el validador de mensajes como hook commit-msg local.
#
# Uso:
#   scripts/install-hook.sh            # instala
#   scripts/install-hook.sh --uninstall

set -euo pipefail

root=$(git rev-parse --show-toplevel 2>/dev/null) || {
    echo "✖ No estás dentro de un repositorio git." >&2
    exit 1
}
git_dir=$(git rev-parse --git-dir)
hook="$git_dir/hooks/commit-msg"
validator="$root/.opencode/skills/commit-convention/scripts/check-commit-msg.sh"

if [[ ${1:-} == "--uninstall" ]]; then
    if [[ -f $hook ]] && grep -q "check-commit-msg.sh" "$hook"; then
        rm -f "$hook"
        echo "✔ Hook commit-msg eliminado."
    else
        echo "ℹ No hay hook de esta skill instalado."
    fi
    exit 0
fi

[[ -x $validator ]] || {
    echo "✖ No se encuentra el validador: $validator" >&2
    exit 1
}

mkdir -p "$git_dir/hooks"

if [[ -f $hook ]] && ! grep -q "check-commit-msg.sh" "$hook"; then
    backup="$hook.bak.$(date +%Y%m%d%H%M%S)"
    cp "$hook" "$backup"
    echo "ℹ Hook existente guardado en $backup"
fi

cat > "$hook" <<'EOF'
#!/usr/bin/env bash
# Instalado por .opencode/skills/commit-convention
root=$(git rev-parse --show-toplevel)
exec "$root/.opencode/skills/commit-convention/scripts/check-commit-msg.sh" "$1"
EOF

chmod +x "$hook"
echo "✔ Hook commit-msg instalado en $hook"
