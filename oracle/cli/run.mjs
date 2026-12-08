// CLI oracle harness (D31): runs pinned @asyncapi/cli 6.3.1 on every case and writes goldens.
// usage: npm run cli-goldens [-- case-path-substring]   (Node >= 24.11, `npm ci` first)
//   cases:    oracle/cli/cases/<group>/<name>.json
//   goldens:  oracle/cli/goldens/<group>/<name>.json (committed; Kotlin tests read them, no Node at test time)
//   fixtures: oracle/cli/fixtures/** or oracle/inputs/** (never .upstream: goldens must not depend on it)
//
// Case format:
// {
//   "description": "...",
//   "args": ["generate", "models", "typescript", "doc.yml", "-o", "out"],   // argv after `asyncapi`
//   "fixtures": ["oracle/inputs/asyncapi/x.yml",                            // copied into cwd by basename
//                {"from": "oracle/cli/fixtures/bundle", "to": "bundle"}],  // file or dir, `to` relative to cwd
//   "env": {"K": "v"},          // optional, added to the isolated env
//   "stdin": "..."              // optional, piped to the process (default: closed/empty)
// }
// Each case runs in a fresh temp dir: `<tmp>/work` = cwd, `<tmp>/home` = HOME/USERPROFILE (context/auth files
// never touch the real ~). Telemetry off: CI=true + ASYNCAPI_METRICS_CONFIG_PATH -> analyticsEnabled "false".
// Golden: exit code, stdout, stderr, `json` (parsed stdout when args has --json; replaces `stdout` unless it is
// several lines = array), `files` (new/changed files in
// cwd, path -> content), `homeFiles` (same for HOME, minus the analytics file and Windows noise). Normalized: temp dirs -> <cwd>/<home>,
// this harness dir -> <oracle-cli> (stack traces), CRLF -> LF. Nothing else.
import { readFileSync, writeFileSync, mkdirSync, readdirSync, statSync, cpSync, mkdtempSync, rmSync, existsSync } from 'node:fs';
import { join, dirname, relative, resolve, basename, sep } from 'node:path';
import { spawnSync } from 'node:child_process';
import { tmpdir } from 'node:os';
import { fileURLToPath, pathToFileURL } from 'node:url';

const here = dirname(fileURLToPath(import.meta.url));
const repo = resolve(here, '../..');
const nm = join(here, 'node_modules');
const pkgVersion = (name) => JSON.parse(readFileSync(join(nm, name, 'package.json'), 'utf8')).version;
// Quirk fixes (D19) for pinned deps: cli/patches/<Qn>.patch, paths `a/node_modules/...`, re-applied on every run (pristine first) after `npm ci`.
const patchDir = join(here, 'patches');
const PATCHES = existsSync(patchDir) ? readdirSync(patchDir).filter((f) => f.endsWith('.patch')).sort() : [];
const patchRun = (f, ...args) =>
  spawnSync('patch', ['-d', here, '-p1', '-s', '--no-backup-if-mismatch', '-i', join(patchDir, f), ...args], { encoding: 'utf8' });
// Start from pristine deps (patches may touch the same file): undo what is applied (last first), then apply in order.
for (const f of [...PATCHES].reverse()) {
  if (patchRun(f, '-R', '--dry-run').status === 0) patchRun(f, '-R');
}
for (const f of PATCHES) {
  const r = patchRun(f, '-N');
  if (r.status !== 0) throw new Error(`patch ${f} does not apply: ${r.stdout}${r.stderr}`);
}
const PINS = Object.fromEntries(
  ['@asyncapi/cli', '@asyncapi/parser', '@asyncapi/specs', '@asyncapi/bundler', '@asyncapi/optimizer', '@asyncapi/diff', '@asyncapi/modelina']
    .map((n) => [n.replace('@asyncapi/', ''), pkgVersion(n)]),
);
if (PATCHES.length) PINS.optimizer += `+${PATCHES.map((f) => f.replace(/\.patch$/, '')).join('+')}`;
const BIN = join(nm, '@asyncapi/cli/bin/run_bin');
const ANALYTICS = '.asyncapi-analytics';
// Windows noise in the isolated HOME (PowerShell startup cache written by a child process), not CLI state.
const HOME_NOISE = (k) => k === ANALYTICS || k.startsWith('AppData/Local/Microsoft/');
const FIXTURE_ROOTS = ['oracle/cli/fixtures/', 'oracle/inputs/'];

const lf = (s) => s.replace(/\r\n?/g, '\n');

function listFiles(dir, base = dir) {
  if (!existsSync(dir)) return [];
  return readdirSync(dir).flatMap((f) => {
    const p = join(dir, f);
    return statSync(p).isDirectory() ? listFiles(p, base) : [relative(base, p).split(sep).join('/')];
  });
}

function snapshot(dir) {
  return Object.fromEntries(listFiles(dir).sort().map((f) => [f, readFileSync(join(dir, f), 'utf8')]));
}

// Every spelling of a path that can show up in output: native, forward slashes, JSON-escaped, file URL.
function pathVariants(p) {
  const fwd = p.split(sep).join('/');
  const v = [p, fwd, p.replace(/\\/g, '\\\\'), pathToFileURL(p).href];
  return [...new Set(v)].sort((a, b) => b.length - a.length);
}

function normalizer(replacements) {
  const pairs = replacements.flatMap(([p, token]) => pathVariants(p).map((v) => [v, token]))
    .sort((a, b) => b[0].length - a[0].length);
  return (s) => {
    let out = lf(s);
    for (const [v, token] of pairs) out = out.split(v).join(token);
    // Windows drive letter casing (c:\ vs C:\) in some outputs
    for (const [v, token] of pairs) if (/^[A-Za-z]:/.test(v)) out = out.split(v[0].toLowerCase() + v.slice(1)).join(token);
    // Windows separators after a token (`<cwd>\x`, JSON-escaped `<cwd>\\x`) -> `/`, so goldens are OS-independent
    return out.replace(/(<cwd>|<home>|<tmp>|<oracle-cli>)((?:\\\\|\\)[^\s"'`:*?<>|]*)/g,
      (_, t, rest) => t + rest.replace(/\\\\|\\/g, '/'));
  };
}

function copyFixture(fx, work, rel) {
  const spec = typeof fx === 'string' ? { from: fx } : fx;
  const from = spec.from.replace(/\\/g, '/');
  if (!FIXTURE_ROOTS.some((r) => from.startsWith(r))) throw new Error(`${rel}: fixture outside ${FIXTURE_ROOTS}: ${from}`);
  const src = join(repo, from);
  if (!existsSync(src)) throw new Error(`${rel}: missing fixture ${from}`);
  const dst = join(work, spec.to ?? basename(src));
  mkdirSync(dirname(dst), { recursive: true });
  cpSync(src, dst, { recursive: true });
}

function isolatedEnv(home, extra) {
  const keep = ['PATH', 'Path', 'SystemRoot', 'SYSTEMROOT', 'ComSpec', 'PATHEXT', 'WINDIR', 'TEMP', 'TMP', 'TMPDIR'];
  const env = Object.fromEntries(keep.filter((k) => process.env[k] !== undefined).map((k) => [k, process.env[k]]));
  return {
    ...env,
    HOME: home,
    USERPROFILE: home,
    APPDATA: join(home, 'AppData', 'Roaming'),
    LOCALAPPDATA: join(home, 'AppData', 'Local'),
    XDG_CONFIG_HOME: join(home, '.config'),
    CI: 'true',
    ASYNCAPI_METRICS_CONFIG_PATH: join(home, ANALYTICS),
    NO_COLOR: '1',
    FORCE_COLOR: '0',
    ...extra,
  };
}

function runCase(c, rel) {
  const tmp = mkdtempSync(join(tmpdir(), 'asyncapi-cli-oracle-'));
  const work = join(tmp, 'work');
  const home = join(tmp, 'home');
  mkdirSync(work);
  mkdirSync(home);
  try {
    writeFileSync(join(home, ANALYTICS), JSON.stringify({ analyticsEnabled: 'false', infoMessageShown: 'true', userID: 'oracle' }));
    for (const fx of c.fixtures ?? []) copyFixture(fx, work, rel);
    const before = snapshot(work);
    const homeBefore = snapshot(home);
    const r = spawnSync(process.execPath, [BIN, ...c.args], {
      cwd: work,
      env: isolatedEnv(home, c.env ?? {}),
      input: c.stdin ?? '',
      encoding: 'utf8',
      timeout: 300_000,
      maxBuffer: 64 * 1024 * 1024,
    });
    if (r.error) throw new Error(`${rel}: ${r.error.message}`);
    const norm = normalizer([[work, '<cwd>'], [home, '<home>'], [tmp, '<tmp>'], [here, '<oracle-cli>']]);
    const changed = (now, was, skip = () => false) =>
      Object.fromEntries(Object.entries(now).filter(([k, v]) => was[k] !== v && !skip(k)).map(([k, v]) => [k, norm(v)]));
    const stdout = norm(r.stdout);
    let json;
    if (c.args.includes('--json')) {
      const text = stdout.trim();
      try { json = JSON.parse(text); } catch {
        json = text.split('\n').filter((l) => l.trim()).map((l) => { try { return JSON.parse(l); } catch { return l; } });
      }
    }
    return {
      exitCode: r.status,
      ...(r.signal ? { signal: r.signal } : {}),
      ...(json === undefined || Array.isArray(json) ? { stdout } : {}), // --json: parsed `json` replaces raw stdout
      stderr: norm(r.stderr),
      ...(json !== undefined ? { json } : {}),
      files: changed(snapshot(work), before),
      homeFiles: changed(snapshot(home), homeBefore, HOME_NOISE),
    };
  } finally {
    rmSync(tmp, { recursive: true, force: true });
  }
}

const filter = process.argv[2] ?? '';
const casesDir = join(here, 'cases');
let n = 0;
for (const casePath of listFiles(casesDir).filter((f) => f.endsWith('.json')).sort()) {
  if (!casePath.includes(filter)) continue;
  const c = JSON.parse(readFileSync(join(casesDir, casePath), 'utf8'));
  if (!Array.isArray(c.args)) throw new Error(`${casePath}: args must be an array`);
  const result = runCase(c, casePath);
  const golden = { case: casePath, pins: PINS, args: c.args, ...result };
  const out = join(here, 'goldens', casePath);
  mkdirSync(dirname(out), { recursive: true });
  writeFileSync(out, JSON.stringify(golden, null, 2) + '\n');
  console.log(`${casePath}: exit ${result.exitCode}`);
  n++;
}
console.log(`${n} goldens written (cli ${PINS.cli})`);
