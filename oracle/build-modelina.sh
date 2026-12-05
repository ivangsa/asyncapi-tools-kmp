#!/usr/bin/env sh
# Build pinned upstream Modelina (unpublished commit, D10) into oracle/.modelina (gitignored).
set -eu
cd "$(dirname "$0")"
PIN=f8e205b
UP=../.upstream/modelina
[ -d "$UP/.git" ] || sh ../porting/tools/fetch-upstream.sh
if [ -f .modelina/PINNED ] && [ "$(cat .modelina/PINNED)" = "$PIN" ]; then echo "modelina $PIN already built"; exit 0; fi
rm -rf .modelina && mkdir .modelina
git -C "$UP" archive "$PIN" | tar -x -C .modelina
( cd .modelina && npm ci --ignore-scripts --no-audit --no-fund --loglevel=error && npx tsc -p tsconfig.json --outDir lib/cjs --module commonjs --declaration false --sourceMap false )
echo "$PIN" > .modelina/PINNED
echo "modelina $PIN built"
