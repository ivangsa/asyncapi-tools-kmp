#!/usr/bin/env sh
# Build pinned upstream Modelina (unpublished commit, D10) into testing/oracle/.modelina (gitignored).
# Applies testing/oracle/patches/*.patch (sorted) on top: minimal upstream fixes for quirks fixed in the port (D19).
# Patches whose paths start with node_modules/ (parser-js, schema parsers) are applied after `npm ci`.
set -eu
cd "$(dirname "$0")"
PIN=f8e205b
# UPSTREAM_DIR: pinned upstream sources outside this checkout (e.g. the main checkout when running from a worktree).
UP=${UPSTREAM_DIR:-../../.upstream}/modelina
[ -d "$UP/.git" ] || sh ../../docs/porting/tools/fetch-upstream.sh
PATCHES=$(ls patches/*.patch 2>/dev/null | LC_ALL=C sort || true)
STAMP=$PIN
for p in $PATCHES; do STAMP="$STAMP+$(basename "$p" .patch)"; done
if [ -f .modelina/PINNED ] && [ "$(cat .modelina/PINNED)" = "$STAMP" ]; then echo "modelina $STAMP already built"; exit 0; fi
rm -rf .modelina && mkdir .modelina
git -C "$UP" -c core.autocrlf=false archive "$PIN" | tar -x -C .modelina
DEP_PATCHES=""
for p in $PATCHES; do
  if grep -q '^--- a/node_modules/' "$p"; then DEP_PATCHES="$DEP_PATCHES $p"; continue; fi
  # patch(1), not git apply: .modelina sits inside this repo, where git apply would resolve paths from the repo root.
  patch -d .modelina -p1 -N -s --no-backup-if-mismatch -r - < "$p" || { echo "ERROR: patch $p does not apply to modelina $PIN" >&2; exit 1; }
  echo "applied $p"
done
( cd .modelina && npm ci --ignore-scripts --no-audit --no-fund --loglevel=error )
for p in $DEP_PATCHES; do
  patch -d .modelina -p1 -N -s --no-backup-if-mismatch -r - < "$p" || { echo "ERROR: patch $p does not apply to modelina $PIN dependencies" >&2; exit 1; }
  echo "applied $p"
done
( cd .modelina && npx tsc -p tsconfig.json --outDir lib/cjs --module commonjs --declaration false --sourceMap false )
echo "$STAMP" > .modelina/PINNED
echo "modelina $STAMP built"
