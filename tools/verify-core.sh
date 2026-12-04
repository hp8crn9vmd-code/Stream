#!/usr/bin/env bash
# Proves the CarLife core in core/ is the headswap code, unchanged apart from the
# documented mechanical edits (package/import names, Stream log tag, extracted slices).
# Usage: tools/verify-core.sh [path-to-headswap-checkout]
set -euo pipefail
UPSTREAM_REPO="https://github.com/YegorkaPomidorka/headswap.git"
UPSTREAM_COMMIT="248db6baedcf70531115d5008d04598f4f74d402"
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
SRC="${1:-}"
if [ -z "$SRC" ]; then
  SRC="$(mktemp -d)/headswap"
  git clone -q --filter=blob:none "$UPSTREAM_REPO" "$SRC"
fi
git -C "$SRC" -c advice.detachedHead=false checkout -q "$UPSTREAM_COMMIT"
python3 -I "$ROOT/tools/verify_core.py" "$SRC" "$ROOT"
