#!/usr/bin/env bash
# JVM distribution for SDKMAN!: asyncapi-cli-<version>.zip with bin/asyncapi(.bat) and lib/, any platform, Java 17+.
#
# Usage: packaging/jvm.sh <asyncapi-cli-<version>-all.jar> <out dir>
set -euo pipefail

jar="$1"
mkdir -p "$2"
out="$(cd "$2" && pwd)"
root="$(cd "$(dirname "$0")/.." && pwd)"
name="$(basename "$jar" -all.jar)"
work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT

mkdir -p "$work/$name/lib"
cp -r "$root/packaging/jvm/bin" "$root/LICENSE" "$work/$name/"
cp "$jar" "$work/$name/lib/asyncapi-cli.jar"
chmod +x "$work/$name/bin/asyncapi"
bash "$root/packaging/smoke-test.sh" "$work/$name/bin/asyncapi"
rm -f "$out/$name.zip"
(cd "$work" && zip -qr "$out/$name.zip" "$name")
ls -l "$out"
