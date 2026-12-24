#!/usr/bin/env bash
# Runs one command of each kind with a packaged CLI: reads YAML, validates, bundled resources, script helpers, models.
#
# Usage: packaging/smoke-test.sh <asyncapi executable>
set -euo pipefail

cli="$(cd "$(dirname "$1")" && pwd)/$(basename "$1")"
root="$(cd "$(dirname "$0")/.." && pwd)"
work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT
cd "$work"
cp "$root/playground/spring/apis/asyncapi.yml" .
cp -r "$root/asyncapi-generator-templates/spring" set

run() { echo "+ asyncapi $*"; "$cli" "$@" > log.txt 2>&1 || { cat log.txt; exit 1; }; }
has() { [ -s "$1" ] || { echo "missing output: $1"; find . -type f | head -50; exit 1; }; }

run --version
run validate asyncapi.yml
run generate models java asyncapi.yml -o models --packageName com.example
has models/OrderCreated.java
run generate models typescript asyncapi.yml -o models-ts
has models-ts/OrderCreated.ts
run generate fromTemplate asyncapi.yml markdown -o md
has md/asyncapi.md
run generate fromTemplate asyncapi.yml html -o html
has html/index.html
run generate fromTemplate asyncapi.yml ./set -o spring -p modelPackage=com.example.model -p producerApiPackage=com.example
has spring/src/main/java/com/example/DefaultServiceEventsProducer.java
run bundle asyncapi.yml -o bundled.yml
has bundled.yml
if "$cli" validate missing.yml > /dev/null 2>&1; then echo "validate of a missing file must fail"; exit 1; fi
echo "smoke test OK"
