// validate() oracle (D28, C.009): runs pinned parser-js 3.6.0 `Parser.validate` (@asyncapi/specs 6.11.1, from
// oracle/.modelina) on the D11 corpus and writes one golden per document to parser/validate-goldens/.
// usage: node parser/validate.mjs [filter]   (after `npm run build-modelina`; MODELINA_DIR / UPSTREAM_DIR as in CLAUDE.md)
// Corpus:
//   file:    oracle/inputs/asyncapi/**/asyncapi.y?ml + top-level *.y?ml, oracle/cli/fixtures/**, parser/validate-cases/**
//            (own load/ref/structure cases + copies of parser-js test/mocks)
//   rule:    every `document` of parser-js test/ruleset/rules/**/*.spec.ts (testRule scenarios, embedded in the golden)
// Golden: {parser, specs, origin, input|document, diagnostics: [{code, pointer, severity, source?, message}]}, sorted.
// Kept: D28 scope = structure rules (asyncapi-document-resolved/-unresolved), asyncapi-is-asyncapi and load/ref
// diagnostics (codes not starting with `asyncapi`: parser, invalid-ref, uncaught-error, ...); Spectral rules dropped.
// severity: 0 error, 1 warn, 2 info, 3 hint. Messages: absolute repo path → <repo>.
import { readFileSync, writeFileSync, mkdirSync, readdirSync, statSync, rmSync } from 'node:fs';
import { join, dirname, resolve, relative, basename } from 'node:path';
import { createRequire } from 'node:module';
import { fileURLToPath } from 'node:url';
import vm from 'node:vm';

const here = dirname(fileURLToPath(import.meta.url));
// base of the oracle/... paths stored in the goldens (= <repo>/testing)
const repo = resolve(here, '..', '..');
const modelinaDir = resolve(process.env.MODELINA_DIR ?? join(here, '..', '.modelina'));
const upstreamDir = resolve(process.env.UPSTREAM_DIR ?? join(repo, '..', '.upstream'));
const require = createRequire(join(modelinaDir, 'package.json'));
const { Parser } = require('@asyncapi/parser');
const { AvroSchemaParser } = require('@asyncapi/avro-schema-parser');
const { OpenAPISchemaParser } = require('@asyncapi/openapi-schema-parser');
const ts = require('typescript');
const PARSER = require('@asyncapi/parser/package.json').version;
const SPECS = require('@asyncapi/specs/package.json').version;
const { lastVersion } = require('@asyncapi/parser/cjs/constants');

const filter = process.argv[2];
const outDir = join(here, 'validate-goldens');
if (!filter) rmSync(outDir, { recursive: true, force: true });
mkdirSync(outDir, { recursive: true });

const posix = (p) => p.split('\\').join('/');
const rel = (p) => posix(relative(repo, p));
const tilde = (k) => String(k).replace(/~/g, '~0').replace(/\//g, '~1');
const slug = (s) => s.toLowerCase().replace(/[^a-z0-9]+/g, '-').replace(/^-|-$/g, '').slice(0, 80);

function walk(dir) {
  return readdirSync(dir).sort().flatMap((f) => {
    const p = join(dir, f);
    return statSync(p).isDirectory() ? walk(p) : [p];
  });
}
const isAsyncApiFile = (p) => /\.(ya?ml|json)$/.test(p) && /^\s*["']?asyncapi["']?\s*:|^\s*\{|^info:/m.test(readFileSync(p, 'utf8'));

// file cases -----------------------------------------------------------------------------------------------
const files = [
  ...walk(join(repo, 'oracle', 'inputs', 'asyncapi')).filter((p) => !p.includes('common') && /\.ya?ml$/.test(p)),
  ...walk(join(repo, 'oracle', 'cli', 'fixtures')).filter((p) => /\.ya?ml$/.test(p) && /^asyncapi:/m.test(readFileSync(p, 'utf8'))),
  ...walk(join(here, 'validate-cases')).filter(isAsyncApiFile).filter((p) => !/refs-[12]\.yaml$/.test(p)),
];
const cases = files.map((p) => ({
  name: `file-${slug(rel(p).replace(/^oracle\/(parser\/validate-cases\/)?/, ''))}`,
  origin: rel(p),
  input: rel(p),
  text: readFileSync(p, 'utf8'),
  source: p,
}));

// parser-js rule spec scenarios ----------------------------------------------------------------------------
const rulesDir = join(upstreamDir, 'parser-js', 'packages', 'parser', 'test', 'ruleset', 'rules');
for (const spec of walk(rulesDir).filter((p) => /\.(spec|test)\.ts$/.test(p))) {
  const scenarios = [];
  const js = ts.transpileModule(readFileSync(spec, 'utf8'), { compilerOptions: { module: ts.ModuleKind.CommonJS, target: ts.ScriptTarget.ES2020 } }).outputText;
  const fakeRequire = (m) => {
    if (/\/tester$/.test(m)) return { testRule: (rule, list) => list.forEach((s) => scenarios.push({ rule, ...s })), DiagnosticSeverity: { Error: 0, Warning: 1, Information: 2, Hint: 3 } };
    if (/\/src\/constants$/.test(m)) return { lastVersion };
    throw new Error(`unexpected import ${m} in ${spec}`);
  };
  const module = { exports: {} };
  vm.runInNewContext(js, { require: fakeRequire, module, exports: module.exports, console });
  const specRel = posix(relative(join(upstreamDir, 'parser-js', 'packages', 'parser'), spec));
  const seen = new Map();
  for (const s of scenarios) {
    let name = `rule-${basename(spec).replace(/\.(spec|test)\.ts$/, '')}-${slug(s.name)}`;
    const n = (seen.get(name) ?? 0) + 1;
    seen.set(name, n);
    if (n > 1) name += `-${n}`;
    cases.push({ name, origin: `parser-js:${specRel}#${s.name}`, document: s.document, text: JSON.stringify(s.document) });
  }
}

const KEPT = new Set(['asyncapi-document-resolved', 'asyncapi-document-unresolved', 'asyncapi-is-asyncapi']);
const escapeRe = (s) => s.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
const repoRe = new RegExp(repo.split(/[\\/]/).map(escapeRe).join('[\\\\/]'), 'gi');
const sanitize = (m) => m.replace(repoRe, '<repo>').replace(/<repo>[^'"\s]*/g, (p) => p.split('\\').join('/'));

// run ------------------------------------------------------------------------------------------------------
const parser = new Parser({ schemaParsers: [AvroSchemaParser(), OpenAPISchemaParser()] });
let n = 0;
for (const c of cases) {
  if (filter && !c.name.includes(filter)) continue;
  const diagnostics = await parser.validate(c.text, c.source ? { source: c.source } : {});
  const rows = diagnostics.filter((d) => KEPT.has(String(d.code)) || !String(d.code).startsWith('asyncapi')).map((d) => ({
    code: String(d.code),
    pointer: d.path.map((s) => `/${tilde(s)}`).join(''),
    severity: d.severity,
    ...(d.source && (!c.source || resolve(d.source).toLowerCase() !== resolve(c.source).toLowerCase()) ? { source: rel(resolve(d.source)) } : {}),
    message: sanitize(d.message),
  }));
  rows.sort((a, b) => (a.code + '\u0000' + a.pointer + '\u0000' + a.message).localeCompare(b.code + '\u0000' + b.pointer + '\u0000' + b.message));
  const golden = {
    parser: PARSER,
    specs: SPECS,
    origin: c.origin,
    ...(c.input ? { input: c.input } : { document: c.document }),
    diagnostics: rows,
  };
  writeFileSync(join(outDir, `${c.name}.json`), JSON.stringify(golden, null, 1) + '\n');
  n++;
}
console.log(`${n} validate goldens`);
