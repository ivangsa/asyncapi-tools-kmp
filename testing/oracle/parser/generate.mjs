// Parser oracle (D2, D4, D10): runs pinned parser-js (+ avro/openapi schema parsers, via Modelina's
// @asyncapi/multi-parser in oracle/.modelina) on every oracle/parser/cases/*.yaml and writes goldens.
// usage: node parser/generate.mjs   (after `npm run build-modelina`)
// Golden = every leaf of the parsed document (tree walk, ancestors cycle-guarded) as [pointer, tag, value]:
//   tag s|n|b = string|number|boolean, z = null, o|a = empty object|array.
// Top-level x-parser-spec-parsed / x-parser-api-version are dropped (parser-js bookkeeping).
import { readFileSync, writeFileSync, mkdirSync, readdirSync } from 'node:fs';
import { join, dirname, resolve } from 'node:path';
import { createRequire } from 'node:module';
import { fileURLToPath } from 'node:url';

const here = dirname(fileURLToPath(import.meta.url));
// MODELINA_DIR: an oracle/.modelina built elsewhere (e.g. the main checkout when running from a worktree).
const modelinaDir = resolve(process.env.MODELINA_DIR ?? join(here, '..', '.modelina'));
const require = createRequire(join(modelinaDir, 'package.json'));
const { NewParser } = require('@asyncapi/multi-parser');
const PARSER = require('@asyncapi/parser/package.json').version;

const casesDir = join(here, 'cases');
const goldensDir = join(here, 'goldens');
mkdirSync(goldensDir, { recursive: true });

const DROPPED = new Set(['x-parser-spec-parsed', 'x-parser-api-version']);
const tilde = (k) => String(k).replace(/~/g, '~0').replace(/\//g, '~1');

function leaves(value, pointer, ancestors, out) {
  if (value === null) return out.push([pointer, 'z']);
  if (Array.isArray(value)) {
    if (ancestors.has(value)) throw new Error(`cycle at ${pointer}`);
    if (value.length === 0) return out.push([pointer, 'a']);
    ancestors.add(value);
    value.forEach((v, i) => leaves(v, `${pointer}/${i}`, ancestors, out));
    ancestors.delete(value);
    return;
  }
  if (typeof value === 'object') {
    if (ancestors.has(value)) throw new Error(`cycle at ${pointer}`);
    const keys = Object.keys(value).filter((k) => value[k] !== undefined && !(pointer === '' && DROPPED.has(k)));
    if (keys.length === 0) return out.push([pointer, 'o']);
    ancestors.add(value);
    keys.forEach((k) => leaves(value[k], `${pointer}/${tilde(k)}`, ancestors, out));
    ancestors.delete(value);
    return;
  }
  const tag = { string: 's', number: 'n', boolean: 'b' }[typeof value];
  out.push([pointer, tag, value]);
}

for (const file of readdirSync(casesDir).filter((f) => /\.ya?ml$/.test(f)).sort()) {
  const parser = NewParser(3, { includeSchemaParsers: true });
  const { document, diagnostics } = await parser.parse(readFileSync(join(casesDir, file), 'utf8'));
  if (!document) {
    console.error(file, JSON.stringify(diagnostics.filter((d) => d.severity === 0), null, 2));
    process.exit(1);
  }
  const out = [];
  leaves(document.json(), '', new Set(), out);
  const name = file.replace(/\.ya?ml$/, '.json');
  const rows = out.map((l) => JSON.stringify(l)).join(',\n');
  const text = `{"parser": ${JSON.stringify(PARSER)}, "leaves": [\n${rows}\n]}\n`;
  writeFileSync(join(goldensDir, name), text);
  console.log(`${name}: ${out.length} leaves`);
}
