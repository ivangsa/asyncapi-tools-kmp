#!/usr/bin/env sh
# Copy upstream Modelina test fixtures (+ jest .snap files) into asyncapi-modelina test resources (D17, M0.006).
# Excludes what is out of scope (D3, D6, D8) and runtime toolchain tests. Re-run after re-pinning upstream.
set -eu
cd "$(dirname "$0")/../../.."
SRC=.upstream/modelina/test
DST=asyncapi-modelina/src/commonTest/resources/upstream/test
[ -d "$SRC" ] || { echo "run docs/porting/tools/fetch-upstream.sh first"; exit 1; }
rm -rf "$DST"
( cd "$SRC" && find . -type f ! -name '*.ts' \
    ! -path './runtime/*' ! -path './generators/template/*' \
    ! -path '*XsdInputProcessor*' ! -path '*TypeScriptInputProcessor*' ! -path '*TemplateInputProcessor*' \
    ! -name 'JsonBinPackPreset.spec.ts.snap' ) | while read -r f; do
  mkdir -p "$DST/$(dirname "$f")"
  cp "$SRC/$f" "$DST/$f"
done
echo "upstream modelina $(git -C .upstream/modelina rev-parse --short HEAD)" > "$DST/PINNED"
find "$DST" -type f | wc -l
