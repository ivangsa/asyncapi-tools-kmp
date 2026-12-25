#!/usr/bin/env bash
# Native `asyncapi` executable (D26) from the CLI fat jar, packed as a release archive.
#
# Usage: packaging/native.sh <asyncapi-cli-<version>-all.jar> <target> <out dir>
#   target: linux-x64 | linux-arm64 | macos-arm64 | windows-x64. native-image does not cross-compile: run it on that platform.
# Needs GraalVM 25 (`native-image` on PATH) and the C toolchain (gcc + zlib headers, Xcode tools, or MSVC).
# NATIVE_IMAGE_ARGS: extra options, e.g. "--parallelism=4 -J-Xmx7g" on a small machine.
set -euo pipefail

jar="$1"; target="$2"; out="$3"
root="$(cd "$(dirname "$0")/.." && pwd)"
name="$(basename "$jar" -all.jar)-$target"
work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT
mkdir -p "$out"

args=(--no-fallback --enable-url-protocols=http,https -march=compatibility)
exe=asyncapi
case "$target" in
  linux-*)
    args+=(--static-nolibc)  # only glibc stays dynamic: no zlib needed at runtime
    export LC_ALL=C.UTF-8 ;; # the executable keeps the file name encoding of the build
  windows-*)
    exe=asyncapi.exe
    # The Visual C++ runtime goes inside: a clean Windows has no VCRUNTIME140.dll. The manifest makes the arguments UTF-8.
    args+=(-H:+UnlockExperimentalVMOptions)
    for option in /NODEFAULTLIB:{msvcrt,vcruntime,libucrt}.lib {libcmt,libvcruntime,ucrt}.lib \
      /MANIFEST:EMBED "/MANIFESTINPUT:$(cygpath -ma "$root/packaging/windows.manifest")"; do
      args+=("-H:NativeLinkerOption=$option")
    done
    export MSYS2_ARG_CONV_EXCL='-H:' # Git Bash must not take /MANIFEST for a path
    ;;
esac
native_image=native-image
command -v native-image.cmd > /dev/null && native_image=native-image.cmd

# shellcheck disable=SC2086
"$native_image" "${args[@]}" ${NATIVE_IMAGE_ARGS:-} -jar "$jar" -o "$work/asyncapi"
bash "$root/packaging/smoke-test.sh" "$work/$exe"
mkdir "$work/ñ 中"
cp "$root/playground/spring/apis/asyncapi.yml" "$work/ñ 中/"
"$work/$exe" validate "$work/ñ 中/asyncapi.yml" > /dev/null || { echo "non-ASCII path not found"; exit 1; }

mkdir "$work/pkg"
cp "$work/$exe" "$root/LICENSE" "$work/pkg/"
if [[ "$target" == windows-* ]]; then
  (cd "$work/pkg" && jar cMf "$work/$name.zip" "$exe" LICENSE) # GraalVM has jar; Git Bash has no zip
  mv "$work/$name.zip" "$out/"
else
  tar -czf "$out/$name.tar.gz" -C "$work/pkg" "$exe" LICENSE
fi
ls -l "$out"
