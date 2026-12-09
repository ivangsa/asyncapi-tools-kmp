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
fetch_sparse() { # name repo sha paths... (big repos: blobless, sparse, single commit)
  name=$1 repo=$2 sha=$3; shift 3
  dir=".upstream/$name"
  [ -d "$dir/.git" ] || git clone -q --filter=blob:none --no-checkout --sparse "$repo" "$dir"
  git -C "$dir" sparse-checkout set "$@"
  git -C "$dir" fetch -q --depth 1 origin "$sha"
  git -C "$dir" -c advice.detachedHead=false checkout -q "$sha"
  echo "$name @ $sha ($(git -C "$dir" rev-parse --short HEAD))"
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
# js-interpreter-kmp (D38, J.001): karate-v2 = karatelabs/karate v2.x (karate-js, karate-js-test262);
# v2.1.4 = d90cc1b; test262 SHA = karate-js-test262/etc/fetch-test262.sh at that tag.
fetch karate                https://github.com/karatelabs/karate.git              v2.1.4
fetch_sparse test262        https://github.com/tc39/test262.git                   d5e73fc8d2c663554fb72e2380a8c2bc1a318a33 harness test/language test/built-ins
# handlebars-kmp (D37, H.001): handlebars.js latest 4.x (spec/*.js mocha tests) + mustache spec (specs/*.json|yml).
fetch handlebars            https://github.com/handlebars-lang/handlebars.js.git  v4.7.10
fetch mustache-spec         https://github.com/mustache/spec.git                  v1.4.3
# openapi-sampler (G.009, D39): 1.3.1 (commit d143da1 "chore: v1.3.1", untagged) = markdown-template 2.0.0 package-lock.json (`^1.3.0`).
fetch openapi-sampler       https://github.com/Redocly/openapi-sampler.git         d143da1
# html template (G.011, D39): 3.5.6; locks @asyncapi/react-component (see porting/cli-port.md).
fetch html-template         https://github.com/asyncapi/html-template.git          v3.5.6
# markdown-template (G.010, D39): v2.0.0 = 814fbe5; oracle/markdown runs it with @asyncapi/generator 3.5.2.
fetch markdown-template     https://github.com/asyncapi/markdown-template.git     v2.0.0
