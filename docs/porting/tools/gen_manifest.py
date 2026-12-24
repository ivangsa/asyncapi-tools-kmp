"""Generate docs/porting/port-manifest.md from upstream/modelina src + test layout.

usage: python -I docs/porting/tools/gen_manifest.py <modelina_dir> <out_md>

Only regenerate before any task is started; afterwards the manifest is edited by hand
(status column), so regeneration would lose state.
"""
import os
import re
import sys
from collections import defaultdict

root, out = sys.argv[1], sys.argv[2]
src = os.path.join(root, 'src')

EXCLUDED = {
    'processors/XsdInputProcessor.ts': 'D3 XSD',
    'helpers/XsdToMetaModel.ts': 'D3 XSD',
    'models/XsdSchema.ts': 'D3 XSD',
    'processors/TypeScriptInputProcessor.ts': 'D3 TypeScript input',
    'processors/TemplateInputProcessor.ts': 'scaffold, not ported (D6)',
    'generators/typescript/presets/JsonBinPackPreset.ts': 'D8 async / Node-only',
}
EXCLUDED_DIRS = {'generators/template/': 'scaffold, not ported (D6)'}
EXCLUDED_SPECS = {
    'Xsd': 'D3 XSD', 'TypeScriptInputProcessor': 'D3 TypeScript input',
    'TemplateInputProcessor': 'D6', 'JsonBinPack': 'D8', '/template/': 'D6',
    'test/runtime/': 'compiles/runs generated code with real toolchains; parity covered by oracle goldens (D10)',
}

# spec -> src file it exercises (names that don't match 1:1)
SPEC_ASSIGN = {
    'test/interpreter/Intepreter.spec.ts': 'interpreter/Interpreter.ts',
    'test/interpreter/unit/interpretOneOfWithProperties.spec.ts': 'interpreter/InterpretOneOfWithProperties.ts',
    'test/interpreter/unit/interpretPatternProperties.spec.ts': 'interpreter/InterpretPatternProperties.ts',
    'test/models/OpenAPIV3Schema.spec.ts': 'models/OpenapiV3Schema.ts',
    'test/generators/FileGenerators.spec.ts': 'helpers/FileHelpers.ts',
    'test/generators/dart/presets/JsonPreset.spec.ts': 'generators/dart/presets/JsonSerializablePreset.ts',
    'test/generators/javascript/preset/ExamplePreset.spec.ts': 'generators/javascript/presets/CommonPreset.ts',
    'test/generators/javascript/preset/MarshallingPreset.spec.ts': 'generators/javascript/presets/CommonPreset.ts',
    'test/generators/javascript/preset/utils/ExampleFunctions.spec.ts': 'generators/javascript/presets/utils/ExampleFunction.ts',
    'test/generators/typescript/preset/ExamplePreset.spec.ts': 'generators/typescript/presets/CommonPreset.ts',
    'test/generators/typescript/preset/MarshallingPreset.spec.ts': 'generators/typescript/presets/CommonPreset.ts',
    'test/generators/typescript/preset/utils/ExampleFunctions.spec.ts': 'generators/typescript/presets/utils/ExampleFunction.ts',
}

PHASE3 = {'processors/AsyncAPIInputProcessor.ts', 'processors/OpenAPIInputProcessor.ts',
          'processors/SwaggerInputProcessor.ts', 'processors/AvroSchemaInputProcessor.ts',
          'helpers/AvroToMetaModel.ts', 'models/AvroSchema.ts', 'models/OpenapiV3Schema.ts',
          'models/SwaggerV2Schema.ts', 'models/AsyncapiV2Schema.ts'}
P4 = {'java', 'csharp', 'kotlin'}
P5 = {'python', 'go', 'rust', 'scala', 'php', 'cplusplus', 'dart', 'javascript'}
TITLES = {1: 'Phase 1: core', 2: 'Phase 2: TypeScript generator', 3: 'Phase 3: input processors',
          4: 'Phase 4: Java, C#, Kotlin', 5: 'Phase 5: remaining languages',
          6: 'Phase 6: file output (expect/actual)'}


def phase(rel):
    if rel == 'helpers/FileHelpers.ts' or rel.endswith('FileGenerator.ts'):
        return 6
    if rel in PHASE3:
        return 3
    m = re.match(r'generators/([^/]+)/', rel)
    if m:
        lang = m.group(1)
        if lang == 'typescript':
            return 2
        if lang in P4:
            return 4
        if lang in P5:
            return 5
    return 1


def group_key(rel):
    m = re.match(r'(generators/[^/]+/(constrainer|presets/utils))/', rel)
    return m.group(1) + '/*' if m else rel


def norm(p):
    return os.path.normpath(p).replace('\\', '/')


# ---- read sources
files, texts, loc, exports = [], {}, {}, defaultdict(set)
for d, _, fs in os.walk(src):
    for f in fs:
        if f.endswith('.ts') and f != 'index.ts':
            files.append(norm(os.path.relpath(os.path.join(d, f), src)))
files.sort()
EXPORT_RE = re.compile(r'export\s+(?:default\s+)?(?:abstract\s+)?(?:declare\s+)?(?:async\s+)?'
                       r'(?:class|interface|type|enum|function|const|let|var)\s+(\w+)')
for rel in files:
    texts[rel] = open(os.path.join(src, rel), encoding='utf-8').read()
    loc[rel] = texts[rel].count('\n') + 1
    exports[rel] = set(EXPORT_RE.findall(texts[rel]))

IMPORT_RE = re.compile(r"import\s+(?:type\s+)?([^;]*?)\s+from\s+'(\.[^']*)'", re.S)


def resolve_symbol(dirp, sym):
    cands = [f for f in files if f.startswith(dirp + '/') and sym in exports[f]]
    cands.sort(key=lambda f: f.count('/'))
    return cands[0] if cands else None


imports = {}
for rel in files:
    deps = set()
    for clause, target in IMPORT_RE.findall(texts[rel]):
        p = norm(os.path.join(os.path.dirname(rel), target))
        if os.path.exists(os.path.join(src, p + '.ts')):
            deps.add(p + '.ts')
            continue
        if not os.path.exists(os.path.join(src, p, 'index.ts')):
            continue
        syms = re.findall(r'\b(\w+)\b(?:\s+as\s+\w+)?', re.sub(r'\btype\b', '', clause.replace('{', ' ').replace('}', ' ')))
        for sy in syms:
            if sy == 'as':
                continue
            f = resolve_symbol(p, sy)
            if f:
                deps.add(f)
    deps.discard(rel)
    imports[rel] = deps

# ---- specs
ALLSPECS = []
for d, _, fs in os.walk(os.path.join(root, 'test')):
    for f in fs:
        if f.endswith('.spec.ts'):
            ALLSPECS.append(norm(os.path.relpath(os.path.join(d, f), root)))
ALLSPECS.sort()


def spec_for(rel):
    base = rel[:-3]
    direct = 'test/' + base + '.spec.ts'
    specs = [direct] if direct in ALLSPECS else [s for s in ALLSPECS if os.path.basename(s) == os.path.basename(base) + '.spec.ts']
    specs += sorted(s for s, f in SPEC_ASSIGN.items() if f == rel and s not in specs)
    snaps = []
    for s in specs:
        snap = os.path.join(root, os.path.dirname(s), '__snapshots__', os.path.basename(s) + '.snap')
        if os.path.exists(snap):
            snaps.append(norm(os.path.relpath(snap, root)))
    return specs, snaps


# ---- groups
excluded, groups = [], defaultdict(list)
for rel in files:
    reason = EXCLUDED.get(rel) or next((r for d, r in EXCLUDED_DIRS.items() if rel.startswith(d)), None)
    if reason:
        excluded.append((rel, reason))
    else:
        groups[group_key(rel)].append(rel)
member = {f: g for g, fs in groups.items() for f in fs}
gdeps = {g: {member[d] for f in fs for d in imports[f] if d in member and member[d] != g} for g, fs in groups.items()}

# ---- SCCs (Tarjan) for cycles, then topological order of condensation
index, low, stack, onstack, sccs, counter = {}, {}, [], set(), [], [0]
sys.setrecursionlimit(10000)


def strong(v):
    index[v] = low[v] = counter[0]
    counter[0] += 1
    stack.append(v)
    onstack.add(v)
    for w in sorted(gdeps[v]):
        if w not in index:
            strong(w)
            low[v] = min(low[v], low[w])
        elif w in onstack:
            low[v] = min(low[v], index[w])
    if low[v] == index[v]:
        comp = []
        while True:
            w = stack.pop()
            onstack.discard(w)
            comp.append(w)
            if w == v:
                break
        sccs.append(sorted(comp))


for g in sorted(groups):
    if g not in index:
        strong(g)
# Tarjan emits SCCs in reverse topological order of the dependency graph => deps first.
# Each SCC (import cycle) becomes ONE task: Kotlin compiles a task only if its cycle is complete.
merged = {}
for comp in sccs:
    key = comp[0] if len(comp) == 1 else 'cycle:' + comp[0]
    merged[key] = [f for g in comp for f in groups[g]]
    for g in comp:
        member_g = g
newmember = {f: k for k, fs in merged.items() for f in fs}
groups = merged
gdeps = {k: {newmember[d] for f in fs for d in imports[f] if d in newmember and newmember[d] != k} for k, fs in groups.items()}
order = [('cycle:' + c[0]) if len(c) > 1 else c[0] for c in sccs]
sccs = [[k] for k in order]
scc_of = {k: i for i, k in enumerate(order)}

by_phase = defaultdict(list)
for g in order:
    by_phase[phase(groups[g][0])].append(g)
ids, n = {}, defaultdict(int)
for p in sorted(by_phase):
    for g in by_phase[p]:
        n[p] += 1
        ids[g] = f'M{p}.{n[p]:03d}'

# ---- render
mapped_specs = set()
L = ['# Port manifest: Modelina', '',
     'Generated from `.upstream/modelina` @ `f8e205b` (5.10.1+139) by `docs/porting/tools/gen_manifest.py`; '
     'from now on edited by hand (status, assignments, splits).', '',
     '- Status: `todo` | `wip` | `done` | `blocked`. One task = one commit `port(<id>): <summary>`.',
     '- Order inside a phase = dependency order. `deps` = tasks of the same phase that must be `done` first; '
     'earlier phases are implicitly required.',
     '- Files that import each other upstream (TS allows import cycles) are merged into one task.',
     '- `index.ts` re-export files are not tasks.', '',
     '## Phase 0: infra', '',
     '| id | task | status |', '|---|---|---|']
for i, t in enumerate([
    'package skeleton `com.asyncapi.kmp.modelina.{input,interpreter,metamodel,split,constrain,render,generators}` + test source layout',
    '`IdentityMap` / `IdentitySet` (identity-keyed, insertion-ordered), common',
    '`jscompat`: literal port of `change-case` ^4.1.2',
    '`jscompat`: `jsonStringify` + JS number formatting',
    '`.snap` reader (jest snapshot format), usable from `commonTest` on JVM + JS',
    'upstream test fixtures + `.snap` files pinned into the repo; resource path helper for JVM + JS tests',
    '`testing/oracle/` Node harness pinned to `f8e205b`, golden format, first case + Kotlin golden reader',
], 1):
    L.append(f'| M0.{i:03d} | {t} | todo |')
L += ['', '## Parser tasks (prereq of phase 3, independent of Modelina)', '',
      '| id | task | upstream | status |', '|---|---|---|---|',
      '| P.001 | `assignParserIds()` (D2) | parser-js `src/custom-operations/anonymous-naming.ts` | todo |',
      '| P.002 | `convertSchemaFormats()` Avro (D4) | `asyncapi/avro-schema-parser` | todo |',
      '| P.003 | `convertSchemaFormats()` OpenAPI (D4) | `asyncapi/openapi-schema-parser` | todo |',
      '| P.004 | map-contract conformance test (D13) | `docs/map-contract.md` | todo |', '']
for p in sorted(by_phase):
    L += [f'## {TITLES[p]}', '', '| id | upstream src | loc | specs | snapshots | deps | status |',
          '|---|---|---|---|---|---|---|']
    for g in by_phase[p]:
        fs = groups[g]
        sp, sn = [], []
        for f in fs:
            a, b = spec_for(f)
            sp += a
            sn += b
        mapped_specs.update(sp)
        deps = sorted(ids[d] for d in gdeps[g] if phase(groups[d][0]) == p and scc_of[d] != scc_of[g])
        cyc = sorted(ids[x] for x in sccs[scc_of[g]] if x != g)
        src_cell = '<br>'.join(f'`{f}`' for f in fs)
        L.append(f"| {ids[g]} | {src_cell} | {sum(loc[f] for f in fs)} | "
                 f"{'<br>'.join('`' + s + '`' for s in sp) or '-'} | "
                 f"{'<br>'.join('`' + os.path.basename(s) + '`' for s in sn) or '-'} | "
                 f"{', '.join(deps) or '-'} | todo |")
    L.append('')
L += ['## Phase 7: native', '', 'TBD (OQ3).', '',
      '## Excluded src', '', '| upstream src | reason |', '|---|---|']
L += [f'| `{f}` | {r} |' for f, r in excluded]
L += ['', '## Specs not mapped 1:1 to a src file', '',
      'Assign to the task they exercise (or a dedicated task), or exclude with a reason.', '',
      '| spec | assigned to |', '|---|---|']
for s in ALLSPECS:
    if s in mapped_specs:
        continue
    reason = next((r for k, r in EXCLUDED_SPECS.items() if k in s), None)
    L.append(f'| `{s}` | {"excluded: " + reason if reason else "?"} |')
L.append('')
open(out, 'w', encoding='utf-8', newline='\n').write('\n'.join(L))
big = sorted(((sum(loc[f] for f in fs), k) for k, fs in groups.items()), reverse=True)[:8]
print(f'{len(order)} tasks; {len(excluded)} excluded; {len(ALLSPECS) - len(mapped_specs)} unmapped specs; biggest: {big}')
