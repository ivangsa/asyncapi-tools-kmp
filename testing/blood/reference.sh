#!/usr/bin/env sh
# Runs `blood check` and `blood test` on the reference models (asyncapi-modelina/src/commonTest/resources/blood/reference).
# Usage: sh testing/blood/reference.sh [IMAGE...]   default image: zenwave-blood-dev:0.0.28
set -eu
cd "$(dirname "$0")/../.."
export MSYS_NO_PATHCONV=1
root=$(pwd -W 2>/dev/null || pwd)
status=0
for image in "${@:-zenwave-blood-dev:0.0.28}"; do
    echo "== blood check and test, $image"
    # Without the toolchain pin, so that other versions run it too.
    docker run --rm -v "$root/asyncapi-modelina/src/commonTest/resources/blood/reference:/reference:ro" "$image" \
        sh -c 'cp -r /reference /tmp/reference && cd /tmp/reference && sed -i "/toolchain:/d" package.blood && blood check . && blood test' || status=1
done
exit $status
