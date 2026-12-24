// sampleOf oracle (D39, G.009): runs pinned openapi-sampler 1.3.1 on the message payload/header schemas and
// components.schemas of the D11 corpus (oracle/inputs/asyncapi) and writes goldens.
// usage: cd oracle/sampler && npm ci && npm run sampler-goldens [-- filter]
//   goldens: oracle/sampler/goldens/<document>.json (committed; Kotlin tests read them, no Node at test time)
//   <document> = path under inputs/asyncapi with `/` -> `-`; multi-file social-media/<svc>/asyncapi.yaml -> social-media-<svc>
// Golden: {"openapi-sampler": "<version>[+Qn...]", "parser": "<parser-js version>", "document": "<corpus path>",
//          "samples": [{"pointer": "/components/schemas/X", "options": {...}, "sample": <JSON value>}]}
// Schemas come from the resolved document (parser-js `json()`): channels/*/messages/*/{payload,headers},
// components/messages/*/{payload,headers}, components/schemas/*. A schema object reachable twice is sampled once
// (first pointer in that order). Options sets: default, skipNonRequired, skipReadOnly+skipWriteOnly.
// Quirk fixes (D19): sampler/patches/<Qn>.patch on node_modules, re-applied on every run (pristine first).
// An undefined sample is written as null (JSON.stringify semantics).
import { readFileSync, writeFileSync, mkdirSync, readdirSync, existsSync, statSync } from 'node:fs';
import { join, dirname, resolve, relative, sep } from 'node:path';
import { spawnSync } from 'node:child_process';
import { createRequire } from 'node:module';
import { fileURLToPath } from 'node:url';

const here = dirname(fileURLToPath(import.meta.url));
const require = createRequire(import.meta.url);
const corpus = resolve(here, '../inputs/asyncapi');
const goldensDir = join(here, 'goldens');
const filter = process.argv[2] ?? '';

const patchDir = join(here, 'patches');
const PATCHES = existsSync(patchDir) ? readdirSync(patchDir).filter((f) => f.endsWith('.patch')).sort() : [];
const patchRun = (f, ...args) =>
  spawnSync('patch', ['-d', here, '-p1', '-s', '--no-backup-if-mismatch', '-i', join(patchDir, f), ...args], { encoding: 'utf8' });
for (const f of [...PATCHES].reverse()) {
  if (patchRun(f, '-R', '--dry-run').status === 0) patchRun(f, '-R');
}
for (const f of PATCHES) {
  const r = patchRun(f, '-N');
  if (r.status !== 0) throw new Error(`patch ${f} does not apply: ${r.stdout}${r.stderr}`);
}

const { sample } = require('openapi-sampler');
const { Parser } = require('@asyncapi/parser');
const pin = (name) => require(`${name}/package.json`).version;
const SAMPLER = pin('openapi-sampler') + PATCHES.map((f) => '+' + f.replace(/\.patch$/, '')).join('');
const PARSER = pin('@asyncapi/parser');

const OPTION_SETS = [
  {},
  { skipNonRequired: true },
  { skipReadOnly: true, skipWriteOnly: true },
];

const tilde = (k) => String(k).replace(/~/g, '~0').replace(/\//g, '~1');
const isObject = (v) => v !== null && typeof v === 'object' && !Array.isArray(v);

function schemasOf(json) {
  const found = [];
  const add = (pointer, schema) => { if (isObject(schema)) found.push([pointer, schema]); };
  const messages = (base, map) => {
    for (const [name, message] of Object.entries(map ?? {})) {
      if (!isObject(message)) continue;
      add(`${base}/${tilde(name)}/payload`, message.payload);
      add(`${base}/${tilde(name)}/headers`, message.headers);
    }
  };
  for (const [id, channel] of Object.entries(json.channels ?? {})) {
    if (isObject(channel)) messages(`/channels/${tilde(id)}/messages`, channel.messages);
  }
  messages('/components/messages', json.components?.messages);
  for (const [name, schema] of Object.entries(json.components?.schemas ?? {})) add(`/components/schemas/${tilde(name)}`, schema);
  return found;
}

const documents = [];
for (const entry of readdirSync(corpus).sort()) {
  const path = join(corpus, entry);
  if (statSync(path).isDirectory()) {
    if (entry === 'social-media') {
      for (const service of readdirSync(path).sort()) {
        const file = join(path, service, 'asyncapi.yaml');
        if (service !== 'common' && existsSync(file)) documents.push([file, `social-media-${service}`]);
      }
    }
  } else if (entry.endsWith('.yml')) {
    documents.push([path, entry.replace(/\.yml$/, '')]);
  }
}

const parser = new Parser();
mkdirSync(goldensDir, { recursive: true });
let total = 0;
for (const [file, name] of documents) {
  if (!name.includes(filter)) continue;
  const { document, diagnostics } = await parser.parse(readFileSync(file, 'utf8'), { source: file });
  if (!document) {
    console.error(name, JSON.stringify(diagnostics.filter((d) => d.severity === 0), null, 2));
    process.exit(1);
  }
  const seen = new Set();
  const samples = [];
  for (const [pointer, schema] of schemasOf(document.json())) {
    if (seen.has(schema)) continue;
    seen.add(schema);
    for (const options of OPTION_SETS) {
      const value = sample(schema, options, document.json());
      samples.push({ pointer, options, sample: value === undefined ? null : value });
    }
  }
  const document_ = relative(resolve(here, '..'), file).replaceAll(sep, '/');
  const rows = samples.map((s) => '  ' + JSON.stringify(s)).join(',\n');
  const text = `{"openapi-sampler": ${JSON.stringify(SAMPLER)}, "parser": ${JSON.stringify(PARSER)}, "document": ${JSON.stringify(document_)}, "samples": [\n${rows}\n]}\n`;
  writeFileSync(join(goldensDir, `${name}.json`), text);
  total += samples.length;
  console.log(`${name}: ${samples.length} samples`);
}
console.log(`${total} samples`);
