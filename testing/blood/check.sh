#!/usr/bin/env sh
# Generates Blood models of every document in testing/oracle (default options, then every option on) and compiles them.
# Usage: sh testing/blood/check.sh [IMAGE...]   default image: zenwave-blood-dev:0.0.28
# Needs Docker and the CLI jar: ./gradlew :asyncapi-cli:shadowJar
set -eu
cd "$(dirname "$0")/../.."
export MSYS_NO_PATHCONV=1
out=build/blood-corpus
jar=$(ls -t asyncapi-cli/build/libs/*-all.jar 2>/dev/null | head -1)
[ -n "$jar" ] || { echo "no CLI jar: run ./gradlew :asyncapi-cli:shadowJar" >&2; exit 1; }
rm -rf "$out" && mkdir -p "$out"
printf 'Package {\n    name: "corpus"\n    version: "0.1.0"\n}\n' > "$out/package.blood"
java -cp "$jar" testing/blood/Corpus.java "$out"
root=$(pwd -W 2>/dev/null || pwd)
[ $# -gt 0 ] || set -- zenwave-blood-dev:0.0.28
for image in "$@"; do
    log="$out.$(echo "$image" | tr ':/' '__').log"
    { docker run --rm -v "$root/$out:/models:ro" "$image" \
        sh -c 'cp -r /models /tmp/models && cd /tmp/models && blood check .' && echo passed || echo failed; } > "$log" 2>&1 &
done
wait
status=0
for image in "$@"; do
    log="$out.$(echo "$image" | tr ':/' '__').log"
    echo "== blood check, $image"
    cat "$log"
    [ "$(tail -1 "$log")" = passed ] || status=1
done
exit $status
