// Generates expected values for asyncapi-modelina jscompat tests (D15) from real JS semantics.
// usage: node jscompat/generate.mjs <outDir>
import { writeFileSync, mkdirSync } from 'node:fs';
import { join } from 'node:path';
import { camelCase, pascalCase, paramCase, constantCase, snakeCase, pascalCaseTransformMerge } from 'change-case';
import { noCase } from 'no-case';
import { dotCase } from 'dot-case';

const out = process.argv[2];
mkdirSync(out, { recursive: true });

// deterministic PRNG (mulberry32)
let seed = 0x5eed;
const rnd = () => { seed |= 0; seed = (seed + 0x6d2b79f5) | 0; let t = Math.imul(seed ^ (seed >>> 15), 1 | seed); t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t; return ((t ^ (t >>> 14)) >>> 0) / 4294967296; };
const pick = (s) => s[Math.floor(rnd() * s.length)];

// ---- change-case
const curated = [
  '', ' ', '_', '__a__', 'a', 'A', 'test', 'TEST', 'test string', 'Test String', 'TestV2', 'testV2', 'version 1.2.10',
  'version 1.21.0', 'camelCase', 'PascalCase', 'snake_case', 'kebab-case', 'CONSTANT_CASE', 'dot.case', 'path/case',
  'XMLHttpRequest', 'IOStream', 'iOS', 'ABCdef', 'aBC', 'a1B2c3', '1a', 'a 1', 'a 1b', 'some 2nd thing', '123', '1 2 3',
  'foo_bar-baz qux.quux', '  leading', 'trailing  ', 'with\ttab', 'new\nline', 'ümlaut Ärger', 'ñandú', 'straße',
  'İstanbul', 'KELVIN\u212Asign', 'long\u017Fs', 'emoji 😀 test', 'Δέλτα Alpha', '$ref', '#/components/schemas/Foo',
  'x-parser-schema-id', '<anonymous-schema-1>', 'anonymous_schema_1', 'Address.street_name', 'ReservedEnum', 'enum',
  'RESERVED_class', 'Number_1', 'number1', 'number_1', 'is-1-ok', 'A1B', 'AB1C', 'a_B', 'A__B', 'a--b', 'HTTPServer2Go',
];
const charset = 'aAbBzZ09_- .$/#@Ä é😀\u212A\u017F';
const random = Array.from({ length: 400 }, () => Array.from({ length: 1 + Math.floor(rnd() * 12) }, () => pick(charset)).join(''));
const inputs = [...curated, ...random];
const caseCases = inputs.map((input) => ({
  input,
  noCase: noCase(input),
  camelCase: camelCase(input),
  pascalCase: pascalCase(input),
  paramCase: paramCase(input),
  constantCase: constantCase(input),
  snakeCase: snakeCase(input),
  dotCase: dotCase(input),
  pascalCaseMerge: pascalCase(input, { transform: pascalCaseTransformMerge }),
}));
writeFileSync(join(out, 'change-case.json'), JSON.stringify(caseCases, null, 1) + '\n');

// ---- numbers: bits (hex, IEEE-754) -> String(n)
const bitsOf = (d) => { const v = new DataView(new ArrayBuffer(8)); v.setFloat64(0, d); return v.getBigUint64(0).toString(16).padStart(16, '0'); };
const fromBits = (h) => { const v = new DataView(new ArrayBuffer(8)); v.setBigUint64(0, BigInt('0x' + h)); return v.getFloat64(0); };
const curatedNums = [0, -0, 1, -1, 0.1, 0.2, 0.30000000000000004, 1.5, 100, 1e21, 1e20, 123456789012345680000, 1e-6, 1e-7, 1.234e-7,
  5e-324, 1.7976931348623157e308, 2 ** 53, 2 ** 53 + 2, 9007199254740993, 0.000001, 0.0000012345, 123.456, -987.654e10, 1 / 3, 2 / 3,
  NaN, Infinity, -Infinity, 4.35, 0.5, 2.5, 1e300 * 10, 5e-7, 1.0000000000000002, 9.999999999999999e22, 100000000000000000000, 1e22];
const randNums = Array.from({ length: 600 }, (_, i) => {
  if (i % 3 === 0) { // random bit patterns
    const h = Array.from({ length: 16 }, () => pick('0123456789abcdef')).join('');
    return fromBits(h);
  }
  if (i % 3 === 1) return Math.round((rnd() - 0.5) * 10 ** Math.floor(rnd() * 25)) / 10 ** Math.floor(rnd() * 12);
  return (rnd() - 0.5) * 10 ** Math.floor(rnd() * 60 - 30);
});
const nums = [...curatedNums, ...randNums].map((d) => ({ bits: bitsOf(d), string: String(d), json: JSON.stringify(d) }));
writeFileSync(join(out, 'numbers.json'), JSON.stringify(nums, null, 1) + '\n');

// ---- JSON.stringify of strings (escaping) and structures
const strs = ['', 'plain', 'quote"', 'back\slash', '\b\f\n\r\t', '\u0000\u0001\u001f', '\u007f\u0080', 'é😀', '\ud800', '\udc00x', 'a\ud83dz', '\u2028\u2029', '</script>'];
const structs = [
  {}, [], [1, 'a', true, null], { a: 1, b: [1, 2, { c: 'd' }], e: null, f: false },
  { 'quo"te': 'v', 'z': 1, 'a': 2 }, [[[]]], { nested: { deeper: { n: 1.5e-7 } } }, [1e21, -0, 0.1],
];
writeFileSync(join(out, 'json-stringify.json'), JSON.stringify({
  strings: strs.map((s) => ({ input: s, json: JSON.stringify(s) })),
  structures: structs.map((v) => ({ input: v, json: JSON.stringify(v) })),
}, null, 1) + '\n');
console.log(`change-case: ${caseCases.length}, numbers: ${nums.length}, strings: ${strs.length}, structures: ${structs.length}`);
