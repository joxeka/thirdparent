#!/usr/bin/env bash
# Arranca ThirdParent en perfil dev cargando las variables de .env.
# Perfiles extra como argumento (p. ej. `./run-dev.sh otro`).
set -euo pipefail
cd "$(dirname "$0")"

if [[ -f .env ]]; then
  set -a
  # shellcheck disable=SC1091
  source .env
  set +a
  echo "Variables de .env cargadas."
else
  echo "AVISO: no existe .env (copia .env.example a .env y rellena los valores)."
fi

PERFILES="dev${1:+,$1}"
exec ./gradlew bootRun --args="--spring.profiles.active=${PERFILES}"
