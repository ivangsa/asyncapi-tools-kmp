#!/usr/bin/env sh
# Fetch pinned upstream sources (read-only porting reference) into .upstream/ (gitignored).
# Pins = what Modelina f8e205b actually runs (its package-lock.json), so the oracle matches.
# spec v3.0.0: AsyncAPI 3.0 examples for the oracle corpus (D11 layer 3).
# CLI pins (C.001) = what @asyncapi/cli 6.3.1 locks (its package-lock.json), matching oracle/cli overrides.
set -eu
cd "$(dirname "$0")/../.."
fetch() { # name repo ref
  dir=".upstream/$1"
  [ -d "$dir/.git" ] || git clone -q --filter=blob:none "$2" "$dir"
  git -C "$dir" fetch -q --tags origin
  git -C "$dir" -c advice.detachedHead=false checkout -q "$3"
  echo "$1 @ $3 ($(git -C "$dir" rev-parse --short HEAD))"
}
fetch modelina              https://github.com/asyncapi/modelina.git              f8e205b
fetch parser-js             https://github.com/asyncapi/parser-js.git             @asyncapi/parser@3.6.0
fetch avro-schema-parser    https://github.com/asyncapi/avro-schema-parser.git    v3.0.24
fetch openapi-schema-parser https://github.com/asyncapi/openapi-schema-parser.git v3.0.24
fetch spec                  https://github.com/asyncapi/spec.git                  v3.0.0
fetch cli                   https://github.com/asyncapi/cli.git                   v6.3.1
fetch generator             https://github.com/asyncapi/generator.git             @asyncapi/generator@3.5.2
# @asyncapi/specs 6.11.1 = cli 6.3.1 lockfile (also parser-js 3.6.x). bundler 1.1.1, optimizer 2.0.1, diff 0.6.1
# live in the cli monorepo (cli/packages/*, same sources as their npm gitHead 4348318): no separate fetch.
fetch spec-json-schemas     https://github.com/asyncapi/spec-json-schemas.git     v6.11.1
