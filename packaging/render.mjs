// Package manager manifests of one release, from templates/ and the archives of that release.
//
// Usage: node packaging/render.mjs <version> <dist dir> <out dir>
// Writes <dist dir>/checksums.txt and the filled templates to <out dir>/<channel>/...
// Placeholders: {{version}}, {{date}}, {{url:<target>}}, {{sha256:<target>}}, {{SHA256:<target>}} (upper case, winget).
import { createHash } from 'node:crypto';
import { mkdirSync, readFileSync, readdirSync, writeFileSync } from 'node:fs';
import { dirname, join, relative } from 'node:path';
import { fileURLToPath } from 'node:url';

const REPOSITORY = 'https://github.com/asyncapi/asyncapi-tools-kmp';

const [version, dist, out] = process.argv.slice(2);
if (!version || !dist || !out) throw new Error('usage: render.mjs <version> <dist dir> <out dir>');
const templates = join(dirname(fileURLToPath(import.meta.url)), 'templates');

const archives = {
  'linux-x64': `asyncapi-cli-${version}-linux-x64.tar.gz`,
  'linux-arm64': `asyncapi-cli-${version}-linux-arm64.tar.gz`,
  'macos-arm64': `asyncapi-cli-${version}-macos-arm64.tar.gz`,
  'windows-x64': `asyncapi-cli-${version}-windows-x64.zip`,
  jvm: `asyncapi-cli-${version}.zip`,
};
const sha256 = (file) => createHash('sha256').update(readFileSync(join(dist, file))).digest('hex');

function value(name, target) {
  if (name === 'version') return version;
  if (name === 'date') return new Date().toISOString().slice(0, 10);
  const file = archives[target];
  if (!file) throw new Error(`unknown target '${target}'`);
  if (name === 'url') return `${REPOSITORY}/releases/download/v${version}/${file}`;
  return name === 'SHA256' ? sha256(file).toUpperCase() : sha256(file);
}

const files = readdirSync(dist).filter((name) => name.startsWith('asyncapi-cli-')).sort();
writeFileSync(join(dist, 'checksums.txt'), files.map((file) => `${sha256(file)}  ${file}\n`).join(''));

for (const entry of readdirSync(templates, { recursive: true, withFileTypes: true })) {
  if (!entry.isFile()) continue;
  const source = join(entry.parentPath, entry.name);
  const target = join(out, relative(templates, source));
  mkdirSync(dirname(target), { recursive: true });
  writeFileSync(target, readFileSync(source, 'utf8')
    .replace(/\{\{(version|date|url|sha256|SHA256)(?::([\w-]+))?\}\}/g, (_, name, archive) => value(name, archive)));
  console.log(target);
}
