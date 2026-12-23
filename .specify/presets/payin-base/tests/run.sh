#!/usr/bin/env bash
# Instala o preset num repositório vazio e confere cada artefato resolvido (texto central + acréscimo).
# PRESET_URL: instala pela URL; sem ela, usa esta pasta.
set -euo pipefail
here="$(cd "$(dirname "$0")/.." && pwd)"; tmp="$(mktemp -d)"; trap 'rm -rf "$tmp"' EXIT
cd "$tmp"
git init -q .
specify init --here --force --non-interactive --ignore-agent-tools --integration claude --script sh \
  --integration-options="--no-model-invocation" >/dev/null
if [ -n "${PRESET_URL:-}" ]; then specify preset add --from "$PRESET_URL" >/dev/null
else specify preset add --dev "$here" >/dev/null; fi
rc=0
check() { # <arquivo> <texto central> <texto do preset>
  if grep -qF "$2" "$1" && grep -qF "$3" "$1"; then echo "✔ $4"; else echo "✘ $4"; rc=1; fi
}
# O script oficial compõe as camadas, como os comandos fazem.
compose() { bash .specify/scripts/bash/resolve-template.sh "$1" > "$1.out" 2>"$1.err" || { cat "$1.err"; return 1; }; }
for t in constitution spec plan tasks; do compose "$t-template" || rc=1; done
check constitution-template.out "Governance" "P2. Escrita idempotente" constituição
check spec-template.out "Functional Requirements" "Matriz de casos de borda" spec
check plan-template.out "Constitution Check" "Plano de testes" plano
check tasks-template.out "Foundational" "Regras da organização" tarefas
check .claude/skills/speckit-checklist/SKILL.md "Unit Tests for English" "Foco padrão da organização" checklist
exit $rc
