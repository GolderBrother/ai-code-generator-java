#!/usr/bin/env bash
set -euo pipefail

FRONTEND_DIR="yu-ai-code-mother-frontend"

if [ -n "${NODE_BIN:-}" ]; then
  if [[ "$OSTYPE" == "msys" || "$OSTYPE" == "win32" ]]; then
    NPM_BIN="$NODE_BIN/npm.cmd"
  else
    NPM_BIN="$NODE_BIN/npm"
  fi
else
  NPM_BIN="npm"
fi

command -v "$NPM_BIN" >/dev/null 2>&1 || { echo "npm not found"; exit 1; }

cd "$FRONTEND_DIR"

if [ -f package-lock.json ]; then
  "$NPM_BIN" ci
else
  "$NPM_BIN" install
fi

"$NPM_BIN" run build
