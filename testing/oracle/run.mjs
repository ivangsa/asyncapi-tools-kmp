// Oracle harness (D10): runs pinned upstream Modelina on every case and writes goldens.
// usage: node run.mjs [case-glob-substring]
// Modelina = pin + oracle/patches/*.patch (quirk fixes, D19, applied by build-modelina.sh); goldens' `modelina` = .modelina/PINNED.
//   cases:   oracle/cases/<group>/<name>.json
//   goldens: oracle/goldens/<group>/<name>.json (committed; Kotlin tests read them, no Node at test time)
//
// Case format:
// {
//   "description": "...",
//   "generator": "typescript" | "java" | "csharp" | "kotlin" | "python" | "go" | "rust" | "scala" | "php" | "cplusplus" | "dart" | "javascript",
//   "generatorOptions": { ...JSON-serializable generator options... },
//   "presets": [ { "name": "TS_COMMON_PRESET", "options": { ... } } ],   // built-in presets by export name
//   "input": { ...inline document... }  |  "inputFile": "path relative to repo root (json/yaml)",
//   "inputUri": false,                    // with inputFile: pass `file://<abs path>` (upstream file-URI input; resolves relative $refs)
//   "rewrittenVersion": false,                                         // D12: asyncapi 3.N -> 3.0.0
//   "completeModels": { ...options }      // optional: generateCompleteModels(input, options) instead of generate(input)
// }
// generatorOptions is passed as-is, so it also carries processorOptions (e.g. {"processorOptions":{"interpreter":{...}}}).
import { readFileSync, writeFileSync, mkdirSync, readdirSync, statSync } from 'node:fs';
import { join, dirname, relative, resolve } from 'node:path';
import { createRequire } from 'node:module';
import { fileURLToPath, pathToFileURL } from 'node:url';

const here = dirname(fileURLToPath(import.meta.url));
const repo = resolve(here, '..');
const require = createRequire(import.meta.url);
const modelinaDir = join(here, '.modelina');
const PIN = readFileSync(join(modelinaDir, 'PINNED'), 'utf8').trim();
const modelina = require(join(modelinaDir, 'lib/cjs/index.js'));

const GENERATORS = {
  typescript: 'TypeScriptGenerator', java: 'JavaGenerator', csharp: 'CSharpGenerator', kotlin: 'KotlinGenerator',
  python: 'PythonGenerator', go: 'GoGenerator', rust: 'RustGenerator', scala: 'ScalaGenerator', php: 'PhpGenerator',
  cplusplus: 'CplusplusGenerator', dart: 'DartGenerator', javascript: 'JavaScriptGenerator',
};

const lf = (s) => (typeof s === 'string' ? s.replace(/\r\n?/g, '\n') : s);

function listCases(dir) {
  return readdirSync(dir).flatMap((f) => {
    const p = join(dir, f);
    return statSync(p).isDirectory() ? listCases(p) : f.endsWith('.json') ? [p] : [];
  });
}

function loadInput(c) {
  if (c.input !== undefined) return c.input;
  const p = join(repo, c.inputFile);
  if (c.inputUri) return pathToFileURL(p).href;
  const text = readFileSync(p, 'utf8');
  let input = /\.ya?ml$/.test(p) ? text : JSON.parse(text);
  if (c.rewrittenVersion) {
    input = typeof input === 'string'
      ? input.replace(/^asyncapi:\s*['"]?3\.\d+\.\d+['"]?/m, "asyncapi: '3.0.0'")
      : { ...input, asyncapi: '3.0.0' };
  }
  return input;
}

const filter = process.argv[2] ?? '';
const casesDir = join(here, 'cases');
let n = 0;
for (const casePath of listCases(casesDir).sort()) {
  const rel = relative(casesDir, casePath).replace(/\\/g, '/');
  if (!rel.includes(filter)) continue;
  const c = JSON.parse(readFileSync(casePath, 'utf8'));
  const Gen = modelina[GENERATORS[c.generator]];
  if (!Gen) throw new Error(`${rel}: unknown generator ${c.generator}`);
  const presets = (c.presets ?? []).map((p) => {
    const preset = modelina[p.name];
    if (!preset) throw new Error(`${rel}: unknown preset ${p.name}`);
    return p.options ? { preset, options: p.options } : preset;
  });
  const generator = new Gen({ ...(c.generatorOptions ?? {}), presets });
  const input = loadInput(c);
  const models = c.completeModels ? await generator.generateCompleteModels(input, c.completeModels) : await generator.generate(input);
  const golden = {
    case: rel,
    modelina: PIN,
    models: models.map((m) => ({ modelName: m.modelName, result: lf(m.result), dependencies: m.dependencies })),
  };
  const out = join(here, 'goldens', rel);
  mkdirSync(dirname(out), { recursive: true });
  writeFileSync(out, JSON.stringify(golden, null, 2) + '\n');
  n++;
}
console.log(`${n} goldens written (modelina ${PIN})`);
