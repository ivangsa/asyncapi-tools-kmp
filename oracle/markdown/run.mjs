// markdown set oracle (D39, G.010): runs pinned @asyncapi/generator 3.5.2 with @asyncapi/markdown-template 2.0.0 on
// the AsyncAPI 3.x documents of the D11 corpus and writes goldens.
// usage: cd oracle/markdown && npm ci && npm run markdown-goldens [-- filter]   (Node >= 24.11)
//   goldens: oracle/markdown/goldens/<case>.md (the generated file) + goldens/index.json (committed; Kotlin tests read
//   them, no Node at test time).
// Documents: oracle/inputs/asyncapi/*.yml, social-media/<svc>/asyncapi.yaml (-> social-media-<svc>) and the 3.x
// oracle/cli/fixtures except validate/ (invalid on purpose) (-> cli-<dir>-<name>). Every document runs with default params (case = document name); a few
// add param cases (`<document>--<variant>`): toc=false, frontMatter (frontmatter.yaml), version, outFilename.
// index.json: {"generator", "markdown-template", "parser", "openapi-sampler", "cases": [{"case", "document",
//   "params", "file"}]}; `params` as given to the generator (frontMatter relative to oracle/markdown), `file` = output
//   file name.
// Quirk fixes (D19): markdown/patches/<Qn>.patch on node_modules (markdown-template sources are transpiled by the
// generator on every run), re-applied on every run (pristine first); the pin shows them (`2.0.0+Qn`).
// ../sampler/patches are applied too: the template samples payloads with the same openapi-sampler 1.3.1 (G.009).
import { readFileSync, writeFileSync, mkdirSync, readdirSync, existsSync, statSync, rmSync, mkdtempSync } from 'node:fs';
import { join, dirname, resolve, relative, sep } from 'node:path';
import { tmpdir } from 'node:os';
import { spawnSync } from 'node:child_process';
import { createRequire } from 'node:module';
import { fileURLToPath } from 'node:url';

const here = dirname(fileURLToPath(import.meta.url));
const require = createRequire(import.meta.url);
const oracle = resolve(here, '..');
const corpus = join(oracle, 'inputs/asyncapi');
const goldensDir = join(here, 'goldens');
const filter = process.argv[2] ?? '';

function applyPatches(dir) {
  const files = existsSync(dir) ? readdirSync(dir).filter((f) => f.endsWith('.patch')).sort() : [];
  const run = (f, ...args) =>
    spawnSync('patch', ['-d', here, '-p1', '-s', '--no-backup-if-mismatch', '-i', join(dir, f), ...args], { encoding: 'utf8' });
  for (const f of [...files].reverse()) {
    if (run(f, '-R', '--dry-run').status === 0) run(f, '-R');
  }
  for (const f of files) {
    const r = run(f, '-N');
    if (r.status !== 0) throw new Error(`patch ${f} does not apply: ${r.stdout}${r.stderr}`);
  }
  return files.map((f) => '+' + f.replace(/\.patch$/, '')).join('');
}
const SAMPLER_PATCHES = applyPatches(join(oracle, 'sampler/patches'));
const TEMPLATE_PATCHES = applyPatches(join(here, 'patches'));
// stale transpiled template from a previous (differently patched) run
rmSync(join(here, 'node_modules/@asyncapi/markdown-template/__transpiled'), { recursive: true, force: true });

const Generator = require('@asyncapi/generator');
const pin = (name) => require(`${name}/package.json`).version;
const PINS = {
  generator: pin('@asyncapi/generator'),
  'markdown-template': pin('@asyncapi/markdown-template') + TEMPLATE_PATCHES,
  parser: pin('@asyncapi/parser'),
  'openapi-sampler': pin('openapi-sampler') + SAMPLER_PATCHES,
};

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
const fixtures = join(oracle, 'cli/fixtures');
for (const dir of readdirSync(fixtures).sort()) {
  if (dir === 'validate') continue; // invalid on purpose
  for (const entry of readdirSync(join(fixtures, dir)).sort()) {
    const file = join(fixtures, dir, entry);
    if (!/\.ya?ml$/.test(entry)) continue;
    if (!/^asyncapi:\s*['"]?3\./m.test(readFileSync(file, 'utf8'))) continue;
    documents.push([file, `cli-${dir}-${entry.replace(/\.ya?ml$/, '')}`]);
  }
}

const VARIANTS = {
  'streetlights-kafka': [
    ['toc-false', { toc: 'false' }],
    ['front-matter', { frontMatter: 'frontmatter.yaml' }],
    ['front-matter-version', { frontMatter: 'frontmatter.yaml', version: '9.9.9' }],
    ['out-filename', { outFilename: 'streetlights.md' }],
  ],
  'kraken-websocket-request-reply-multiple-channels': [['toc-false', { toc: 'false' }]],
  simple: [['version', { version: '2.0.0-beta' }]],
};

const cases = [];
for (const [file, name] of documents) {
  cases.push({ case: name, file, params: {} });
  for (const [variant, params] of VARIANTS[name] ?? []) cases.push({ case: `${name}--${variant}`, file, params });
}

mkdirSync(goldensDir, { recursive: true });
const indexFile = join(goldensDir, 'index.json');
const previous = existsSync(indexFile) ? JSON.parse(readFileSync(indexFile, 'utf8')).cases : [];
const index = new Map(previous.map((c) => [c.case, c]));
let count = 0;
for (const c of cases) {
  if (!c.case.includes(filter)) continue;
  const out = mkdtempSync(join(tmpdir(), 'markdown-oracle-'));
  const templateParams = { ...c.params };
  if (templateParams.frontMatter) templateParams.frontMatter = join(here, templateParams.frontMatter);
  try {
    const generator = new Generator('@asyncapi/markdown-template', out, { templateParams, forceWrite: true });
    await generator.generateFromFile(c.file);
  } catch (e) {
    console.error(`${c.case}: generation failed: ${e.message}`, e.diagnostics ? JSON.stringify(e.diagnostics.filter((d) => d.severity === 0), null, 2) : '');
    process.exit(1);
  }
  const produced = readdirSync(out);
  if (produced.length !== 1) throw new Error(`${c.case}: expected one file, got ${produced}`);
  const text = readFileSync(join(out, produced[0]), 'utf8');
  rmSync(out, { recursive: true, force: true });
  writeFileSync(join(goldensDir, `${c.case}.md`), text);
  index.set(c.case, {
    case: c.case,
    document: relative(oracle, c.file).replaceAll(sep, '/'),
    params: c.params,
    file: produced[0],
  });
  count++;
  console.log(`${c.case}: ${produced[0]} (${text.length} chars)`);
}
const ordered = cases.map((c) => index.get(c.case)).filter(Boolean);
const rows = ordered.map((c) => '  ' + JSON.stringify(c)).join(',\n');
writeFileSync(indexFile, `{${Object.entries(PINS).map(([k, v]) => `${JSON.stringify(k)}: ${JSON.stringify(v)}`).join(', ')}, "cases": [\n${rows}\n]}\n`);
console.log(`${count} goldens`);
