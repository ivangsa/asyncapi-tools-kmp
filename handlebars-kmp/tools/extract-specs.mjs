#!/usr/bin/env node
// H.001: converts handlebars.js `spec/*.js` (mocha) into JSON fixtures by *recording*, not parsing:
// each spec file is executed against a stub mocha + a recording `expectTemplate` test bench
// (spec/env/common.js API). No handlebars.js code runs.
//
// Usage: node extract-specs.mjs [<handlebars checkout>] [<out dir>]
//   defaults: $UPSTREAM_DIR/handlebars (or <repo>/.upstream/handlebars), handlebars-kmp/spec-fixtures
//
// Per test (`it`):
//   extracted   all calls are expectTemplate(...).toCompileTo|toThrow with JSON-plain data
//   needs-js    calls recorded, but helpers/decorators/input contain JS functions, class instances, ...
//               (fixture kept, functions as {"$fn": name, "src": source}; Kotlin registry keyed by case id)
//   skipped     no expectTemplate recording, or the test also touches the Handlebars API / chai (reason listed)
// Special JSON values: {"$js": "undefined"|"NaN"|"Infinity"|"-Infinity"}, {"$regex": src, "flags": f},
// {"$fn": name, "src": source}, {"$instance": ctor, "props": {...}}, {"$cycle": true}.
import { createRequire } from 'node:module';
import { mkdirSync, readFileSync, readdirSync, writeFileSync, rmSync } from 'node:fs';
import { dirname, join, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';

const here = dirname(fileURLToPath(import.meta.url));
const repoRoot = resolve(here, '../..');
const hbDir = resolve(process.argv[2] ?? join(process.env.UPSTREAM_DIR ?? join(repoRoot, '.upstream'), 'handlebars'));
const outDir = resolve(process.argv[3] ?? join(here, '..', 'spec-fixtures'));
const specDir = join(hbDir, 'spec');
const require = createRequire(import.meta.url);

// ---- value encoding -------------------------------------------------------------------------
function encode(v, path, needs, seen = new Set()) {
  switch (typeof v) {
    case 'undefined': return { $js: 'undefined' };
    case 'boolean': case 'string': return v;
    case 'number':
      if (Number.isNaN(v)) return { $js: 'NaN' };
      if (v === Infinity) return { $js: 'Infinity' };
      if (v === -Infinity) return { $js: '-Infinity' };
      return v;
    case 'function':
      needs.push(`${path}: function`);
      return { $fn: v.name || '', src: v.toString() };
    case 'symbol': case 'bigint':
      needs.push(`${path}: ${typeof v}`);
      return { $js: typeof v };
  }
  if (v === null) return null;
  if (v instanceof RegExp) return { $regex: v.source, flags: v.flags };
  if (seen.has(v)) { needs.push(`${path}: cyclic`); return { $cycle: true }; }
  seen.add(v);
  try {
    if (Array.isArray(v)) return v.map((x, i) => encode(x, `${path}[${i}]`, needs, seen));
    const proto = Object.getPrototypeOf(v);
    const plain = proto === Object.prototype || proto === null;
    const props = {};
    for (const k of Object.keys(v)) {
      const d = Object.getOwnPropertyDescriptor(v, k);
      if (d.get || d.set) { needs.push(`${path}.${k}: accessor`); continue; }
      props[k] = encode(d.value, `${path}.${k}`, needs, seen);
    }
    if (plain) return props;
    needs.push(`${path}: instance of ${proto?.constructor?.name ?? '?'}`);
    return { $instance: proto?.constructor?.name ?? '', props };
  } finally { seen.delete(v); }
}

// ---- stub mocha + recording bench -------------------------------------------------------------
let touchCount = 0;
const bump = () => { if (++touchCount > 20000) throw new Error('runaway loop on stubbed Handlebars API'); };
const state = { touched: null, expectUsed: false, calls: [] };
const ALLOWED = new Set(['create', 'Exception']); // Handlebars.create() in hooks; Handlebars.Exception as toThrow type

function touchProxy(name) {
  const target = function () {};
  return new Proxy(target, {
    get(_, p) {
      bump();
      if (p === Symbol.toPrimitive) return () => `[${name}]`;
      if (typeof p === 'symbol') return undefined;
      if (name === 'Handlebars' && p === 'Exception') return EXCEPTION;
      if (name === 'Handlebars' && p === 'create') return () => touchProxy('handlebarsEnv');
      state.touched ??= `${name}.${p}`;
      return touchProxy(`${name}.${p}`);
    },
    apply() { bump(); state.touched ??= `${name}()`; return touchProxy(`${name}()`); },
    construct() { state.touched ??= `new ${name}`; return touchProxy(`new ${name}`); },
    set() { state.touched ??= `${name}=`; return true; },
  });
}
const EXCEPTION = function Exception() {};
Object.defineProperty(EXCEPTION, 'name', { value: 'Handlebars.Exception' });

function chaiStub() {
  state.expectUsed = true;
  const p = new Proxy(function () {}, {
    get: (_, k) => (k === Symbol.toPrimitive ? () => '' : p),
    apply: () => p,
  });
  return p;
}

class Bench {
  constructor(template) {
    this.template = template; this.input = {}; this.helpers = {}; this.partials = {}; this.decorators = {};
    this.compileOptions = {}; this.runtimeOptions = {}; this.message = undefined;
  }
  withInput(i) { this.input = i; return this; }
  withHelper(n, f) { this.helpers[n] = f; return this; }
  withHelpers(h) { Object.assign(this.helpers, h); return this; }
  withPartial(n, p) { this.partials[n] = p; return this; }
  withPartials(p) { Object.assign(this.partials, p); return this; }
  withDecorator(n, f) { this.decorators[n] = f; return this; }
  withDecorators(d) { Object.assign(this.decorators, d); return this; }
  withCompileOptions(o) { this.compileOptions = o; return this; }
  withRuntimeOptions(o) { this.runtimeOptions = o; return this; }
  withMessage(m) { this.message = m; return this; }
  toCompileTo(out) { this.record({ output: out }); }
  toThrow(errorLike, msg) {
    this.record({ throws: { type: errorLike === undefined ? null : typeof errorLike === 'function' ? errorLike.name : encode(errorLike, 'toThrow.type', []), message: msg === undefined ? null : encode(msg, 'toThrow.message', []) } });
  }
  record(expect) {
    const needs = [];
    const c = {
      template: this.template,
      input: encode(this.input, 'input', needs),
      helpers: encode(this.helpers, 'helpers', needs),
      partials: encode(this.partials, 'partials', needs),
      decorators: encode(this.decorators, 'decorators', needs),
      compileOptions: encode(this.compileOptions, 'compileOptions', needs),
      runtimeOptions: encode(this.runtimeOptions, 'runtimeOptions', needs),
      expect: encode(expect, 'expect', needs),
    };
    if (this.message !== undefined) c.message = this.message;
    if (needs.length) c.needsJs = needs;
    state.calls.push(c);
  }
}

// ---- run spec files ---------------------------------------------------------------------------
const tests = []; // {file, suite[], name, fn, hooks[], skip}
let curFile = '', suiteStack = [], hookStack = [{ beforeEach: [] }];
const g = globalThis;
g.describe = (name, fn) => {
  suiteStack.push(name); hookStack.push({ beforeEach: [] });
  try { fn.call({ timeout() {}, slow() {} }); } finally { suiteStack.pop(); hookStack.pop(); }
};
g.describe.skip = (name) => { tests.push({ file: curFile, suite: [...suiteStack, name], name: '(describe.skip)', skipped: 'upstream describe.skip' }); };
g.it = (name, fn) => tests.push({ file: curFile, suite: [...suiteStack], name, fn, hooks: hookStack.flatMap(h => h.beforeEach) });
g.it.skip = (name) => tests.push({ file: curFile, suite: [...suiteStack], name, skipped: 'upstream it.skip' });
g.it.only = g.it;
g.xit = g.it.skip;
g.xdescribe = g.describe.skip;
g.beforeEach = (fn) => hookStack.at(-1).beforeEach.push(fn);
for (const h of ['before', 'after', 'afterEach']) g[h] = () => {};
g.expectTemplate = (t) => new Bench(t);
g.expect = () => chaiStub();
g.sinon = touchProxy('sinon');
g.Handlebars = touchProxy('Handlebars');
g.handlebarsEnv = touchProxy('handlebarsEnv');
g.CompilerContext = touchProxy('CompilerContext');
for (const f of ['equals', 'equal', 'shouldThrow', 'shouldCompileTo', 'shouldCompileToWithPartials', 'compileWithPartials']) g[f] = touchProxy(f);

// spec.js (mustache) is data-driven; require.js/source-map.js have no `it` reachable without node-only artifacts.
//  by the mustache spec suite, not extracted.
const files = (process.env.ONLY ? process.env.ONLY.split(',') : readdirSync(specDir).filter(f => f.endsWith('.js') && f !== 'spec.js')).sort();
const loadErrors = {};
for (const f of files) {
  curFile = f; suiteStack = []; hookStack = [{ beforeEach: [] }];
  try { require(join(specDir, f)); } catch (e) { loadErrors[f] = String(e.message ?? e); }
}

const fixtures = {}; // file -> cases[]
const stats = { handlebarsJs: hbDir.split(/[\\/]/).pop(), files: {}, totals: { tests: 0, extracted: 0, needsJs: 0, skipped: 0, casesExtracted: 0, casesNeedsJs: 0 }, skipped: [], needsJs: [] };

const seenIds = {};
for (const t of tests) {
  const fs_ = (stats.files[t.file] ??= { tests: 0, extracted: 0, needsJs: 0, skipped: 0 });
  fs_.tests++; stats.totals.tests++;
  const full = [...t.suite, t.name].join(' > ');
  const skip = (reason) => { fs_.skipped++; stats.totals.skipped++; stats.skipped.push({ file: t.file, test: full, reason }); };
  if (t.skipped) { skip(t.skipped); continue; }
  if (t.fn.length > 0) { skip('async (done callback)'); continue; }
  touchCount = 0; state.touched = null; state.expectUsed = false; state.calls = [];
  let err = null;
  try {
    for (const h of t.hooks) h.call({});
    const ctx = { skip() { throw new Error('mocha skip'); }, timeout() {}, slow() {} };
    t.fn.call(ctx);
  } catch (e) { err = e; }
  const calls = state.calls;
  if (err) { skip(`threw while recording: ${err.message}`); continue; }
  if (!calls.length) { skip(state.touched || state.expectUsed ? `no expectTemplate; uses ${state.touched ?? 'chai expect'}` : 'no expectTemplate'); continue; }
  if (state.touched || state.expectUsed) { skip(`also uses ${state.touched ?? 'chai expect'}`); continue; }
  const needs = [...new Set(calls.flatMap(c => c.needsJs ?? []))];
  const base = `${t.file} > ${full}`;
  const dup = (seenIds[base] = (seenIds[base] ?? 0) + 1); // upstream has duplicate test names
  const id = dup > 1 ? `${base} (${dup})` : base;
  const cases = calls.map((c, i) => ({ id: `${id} #${i + 1}`, test: full, ...c }));
  (fixtures[t.file] ??= []).push(...cases);
  if (needs.length) { fs_.needsJs++; stats.totals.needsJs++; stats.totals.casesNeedsJs += cases.length; stats.needsJs.push({ file: t.file, test: full, needs }); }
  else { fs_.extracted++; stats.totals.extracted++; stats.totals.casesExtracted += cases.length; }
}
// Files that cannot load without a built handlebars.js (dist/, node-only artifacts): count their `it(` blocks as skipped.
for (const [f, e] of Object.entries(loadErrors)) {
  const n = (readFileSync(join(specDir, f), 'utf8').match(/^\s*it\(/gm) ?? []).length;
  const first = e.split(String.fromCharCode(10))[0].trim();
  stats.files[f] = { tests: n, extracted: 0, needsJs: 0, skipped: n, loadError: first };
  stats.totals.tests += n; stats.totals.skipped += n;
  stats.skipped.push({ file: f, test: '(all)', reason: `file not loadable without built dist/: ${first}` });
}

// ---- write ------------------------------------------------------------------------------------
rmSync(outDir, { recursive: true, force: true });
mkdirSync(outDir, { recursive: true });
for (const [f, cases] of Object.entries(fixtures)) {
  writeFileSync(join(outDir, f.replace(/\.js$/, '.json')), JSON.stringify({ source: `handlebars.js spec/${f}`, cases }, null, 1) + '\n');
}
writeFileSync(join(outDir, 'stats.json'), JSON.stringify(stats, null, 1) + '\n');
const t = stats.totals;
console.log(`tests ${t.tests}: extracted ${t.extracted} (${t.casesExtracted} cases), needs-js ${t.needsJs} (${t.casesNeedsJs} cases), skipped ${t.skipped}`);
