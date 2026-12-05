#!/usr/bin/env node
// Publishes the built jars to Modrinth, one version object per jar.
//
// All jars share a single version_number; Modrinth tells them apart by game_versions + loaders,
// so every jar becomes its own version object with exactly one entry in each of those arrays.
//
// Usage:
//   node tools/publish-modrinth.mjs                       # dry run over dist/, prints payloads
//   node tools/publish-modrinth.mjs --no-dry-run           # actually upload everything in dist/
//   node tools/publish-modrinth.mjs --only 26.3-neoforge   # one jar, for validating the token
//   node tools/publish-modrinth.mjs --dist artifacts       # any directory tree with the jars
//   node tools/publish-modrinth.mjs --rollback .modrinth-publish-1.0.8.log
//
// The token comes from MODRINTH_TOKEN (never pass it on the command line: it lands in shell history).
// A dry run needs no token at all.

import { readFile, readdir, appendFile } from 'node:fs/promises';
import { existsSync } from 'node:fs';
import path from 'node:path';
import process from 'node:process';

const API = 'https://api.modrinth.com/v2';
const PROJECT_SLUG = 'teleportplayerassist';
const USER_AGENT = 'Tinmoli/TeleportPlayerAssist-publisher (github.com/Tinmoli/TeleportPlayerAssist)';

/** teleportplayerassist-<loader>-<mc>-v<version>.jar */
const JAR_PATTERN = /^teleportplayerassist-(fabric|quilt|forge|neoforge)-(.+?)-v(.+)\.jar$/;

/** Modrinth loader tag and the readable label used in the version name. */
const LOADERS = {
  fabric: { tag: 'fabric', label: 'Fabric' },
  quilt: { tag: 'quilt', label: 'Quilt' },
  forge: { tag: 'forge', label: 'Forge' },
  neoforge: { tag: 'neoforge', label: 'NeoForge' },
};

const args = parseArgs(process.argv.slice(2));

const token = process.env.MODRINTH_TOKEN || '';

if (args.rollback) {
  await rollback(args.rollback);
  process.exit(0);
}

if (!args.dryRun && !token) {
  fail('MODRINTH_TOKEN is not set. A dry run works without it: leave --dry-run on.');
}

const jars = await collectJars(args.dist);
if (jars.length === 0) fail(`No jars matching teleportplayerassist-*-v*.jar under ${args.dist}`);

const version = args.version || jars[0].version;
const mismatched = jars.filter((jar) => jar.version !== version);
if (mismatched.length > 0) {
  fail(`Jars carry more than one version (${version} and ${mismatched[0].version}); pass --version explicitly.`);
}

const selected = args.only ? jars.filter((jar) => `${jar.gameVersion}-${jar.loader}` === args.only) : jars;
if (selected.length === 0) fail(`--only ${args.only} matched no jar. Available: ${jars.map(describe).join(', ')}`);

const changelog = await loadChangelog(version);
console.log(`${version} · ${args.dryRun ? 'DRY RUN' : 'publishing'} · ${selected.length} jar(s)`);
console.log(`Changelog: ${changelog.length} characters from CHANGELOG.md [${version}]`);

await preflight(selected);

const projectId = await resolveProjectId();
const existing = await fetchExistingVersions();
const logFile = `.modrinth-publish-${version}.log`;
const created = [];

for (const jar of selected) {
  const key = describe(jar);
  const duplicate = existing.find(
    (entry) =>
      entry.version_number === version &&
      sameSet(entry.game_versions, [jar.gameVersion]) &&
      sameSet(entry.loaders, [LOADERS[jar.loader].tag]),
  );
  if (duplicate) {
    console.log(`  skip   ${key}  already published as ${duplicate.id}`);
    continue;
  }

  const payload = {
    project_id: projectId,
    name: `${version} · ${jar.gameVersion} · ${LOADERS[jar.loader].label}`,
    version_number: version,
    changelog,
    game_versions: [jar.gameVersion],
    version_type: args.versionType,
    loaders: [LOADERS[jar.loader].tag],
    // The mod runs on both sides, so neither dedicated servers nor single-player clients are excluded.
    environment: 'client_and_server',
    featured: false,
    file_parts: [jar.fileName],
    primary_file: jar.fileName,
    // No dependencies: the mod does not need Fabric API or any other mod at runtime.
    dependencies: [],
  };

  if (args.dryRun) {
    console.log(`  would  ${key}  ${path.relative(process.cwd(), jar.absolute)}`);
    console.log(indent(JSON.stringify(payload, null, 2), '         '));
    continue;
  }

  const uploaded = await upload(jar, payload);
  created.push({ key, id: uploaded.id });
  await appendFile(logFile, `created ${uploaded.id} ${key}\n`, 'utf8');
  console.log(`  create ${key}  -> ${uploaded.id}`);
  await sleep(250);
}

if (args.dryRun) {
  console.log('\nDry run finished. Nothing was sent. Re-run with --no-dry-run to publish.');
} else {
  console.log(`\nPublished ${created.length} version(s). Rollback ids are in ${logFile}:`);
  console.log(`  node tools/publish-modrinth.mjs --rollback ${logFile}`);
}

// ---------------------------------------------------------------- helpers

function parseArgs(argv) {
  const parsed = {
    dist: 'dist',
    version: '',
    versionType: 'release',
    dryRun: true,
    only: '',
    rollback: '',
  };
  for (let i = 0; i < argv.length; i += 1) {
    const arg = argv[i];
    const next = argv[i + 1];
    if (arg === '--dist') {
      parsed.dist = next;
      i += 1;
    } else if (arg === '--version') {
      parsed.version = next;
      i += 1;
    } else if (arg === '--version-type') {
      parsed.versionType = next;
      i += 1;
    } else if (arg === '--only') {
      parsed.only = next;
      i += 1;
    } else if (arg === '--rollback') {
      parsed.rollback = next;
      i += 1;
    } else if (arg === '--dry-run') {
      parsed.dryRun = true;
    } else if (arg === '--no-dry-run') {
      parsed.dryRun = false;
    } else if (arg === '--help' || arg === '-h') {
      console.log(usage());
      process.exit(0);
    } else {
      fail(`Unknown argument: ${arg}`);
    }
  }
  if (!['release', 'beta', 'alpha'].includes(parsed.versionType)) {
    fail(`--version-type must be release, beta or alpha (got ${parsed.versionType})`);
  }
  return parsed;
}

function usage() {
  return [
    'Usage: node tools/publish-modrinth.mjs [options]',
    '',
    '  --dist <dir>          directory tree holding the jars (default: dist)',
    '  --version <ver>       mod version to publish (default: read from the jar names)',
    '  --version-type <t>    release | beta | alpha (default: release)',
    '  --only <loader-mc>    publish a single jar, e.g. 26.3-neoforge',
    '  --dry-run             print payloads only (default)',
    '  --no-dry-run          upload for real, needs MODRINTH_TOKEN',
    '  --rollback <log>      delete every version recorded in a previous publish log',
  ].join('\n');
}

async function collectJars(root) {
  const found = [];
  const walk = async (dir) => {
    let entries;
    try {
      entries = await readdir(dir, { withFileTypes: true });
    } catch {
      fail(`Cannot read ${dir}. Build first, or pass --dist <dir>.`);
    }
    for (const entry of entries.sort((a, b) => a.name.localeCompare(b.name))) {
      const full = path.join(dir, entry.name);
      if (entry.isDirectory()) {
        await walk(full);
        continue;
      }
      const match = JAR_PATTERN.exec(entry.name);
      if (!match) continue;
      found.push({
        absolute: full,
        fileName: entry.name,
        loader: match[1],
        gameVersion: match[2],
        version: match[3],
      });
    }
  };
  await walk(root);
  return found;
}

function describe(jar) {
  return `${jar.gameVersion}-${jar.loader}`;
}

async function loadChangelog(version) {
  const file = 'CHANGELOG.md';
  if (!existsSync(file)) fail(`${file} is missing; it is the source of the Modrinth changelog.`);
  const lines = (await readFile(file, 'utf8')).split(/\r?\n/);
  const start = lines.findIndex((line) => line.startsWith(`## [${version}]`));
  if (start < 0) fail(`${file} has no "## [${version}]" section.`);
  let end = lines.length;
  for (let i = start + 1; i < lines.length; i += 1) {
    if (lines[i].startsWith('## [')) {
      end = i;
      break;
    }
  }
  const body = lines
    .slice(start + 1, end)
    .join('\n')
    .replace(/\n---\s*$/, '')
    .trim();
  if (body.length === 0) fail(`The [${version}] section of ${file} is empty.`);
  return body;
}

/**
 * Rejects unknown game versions before anything is sent: a version that /v2/tag does not know
 * would be published but then filtered out of every search result.
 */
async function preflight(selection) {
  const response = await api('GET', '/tag/game_version');
  const known = new Set(response.map((entry) => entry.version));
  const unknown = [...new Set(selection.map((jar) => jar.gameVersion))].filter((mc) => !known.has(mc));
  if (unknown.length > 0) {
    fail(`Not a Modrinth game version: ${unknown.join(', ')}. Refusing to publish an unreachable release.`);
  }
}

/**
 * Resolves the project's real ID once. The creation endpoint decodes project_id as a base62
 * ID, so the slug is rejected there even though every read endpoint accepts it.
 */
async function resolveProjectId() {
  const response = await api('GET', `/project/${PROJECT_SLUG}`);
  if (!response || typeof response.id !== 'string') fail(`Could not resolve the ID of ${PROJECT_SLUG}.`);
  return response.id;
}

async function fetchExistingVersions() {
  const response = await api('GET', `/project/${PROJECT_SLUG}/version`);
  return Array.isArray(response) ? response : [];
}

async function upload(jar, payload) {
  const bytes = await readFile(jar.absolute);
  const form = new FormData();
  form.append('data', JSON.stringify(payload));
  form.append(jar.fileName, new Blob([bytes], { type: 'application/java-archive' }), jar.fileName);

  const response = await fetch(`${API}/version`, {
    method: 'POST',
    headers: authHeaders(),
    body: form,
  });
  const text = await response.text();
  if (!response.ok) fail(`Upload of ${describe(jar)} failed: HTTP ${response.status}\n${text}`);
  return JSON.parse(text);
}

async function rollback(logPath) {
  if (!token) fail('MODRINTH_TOKEN is not set.');
  if (!existsSync(logPath)) fail(`${logPath} does not exist.`);
  const lines = (await readFile(logPath, 'utf8')).split(/\r?\n/).filter(Boolean);
  for (const line of lines) {
    const [, id, key] = line.split(' ');
    if (!id) continue;
    const response = await fetch(`${API}/version/${id}`, { method: 'DELETE', headers: authHeaders() });
    console.log(`  ${response.ok ? 'deleted' : 'failed '} ${key} (${id})`);
  }
}

async function api(method, endpoint) {
  const response = await fetch(`${API}${endpoint}`, { method, headers: authHeaders() });
  const text = await response.text();
  if (!response.ok) fail(`${method} ${endpoint} failed: HTTP ${response.status}\n${text}`);
  return JSON.parse(text);
}

function authHeaders() {
  const headers = { 'User-Agent': USER_AGENT, Accept: 'application/json' };
  // Modrinth expects the bare token, not "Bearer <token>".
  if (token) headers.Authorization = token;
  return headers;
}

function sameSet(actual, expected) {
  if (!Array.isArray(actual) || actual.length !== expected.length) return false;
  return expected.every((value) => actual.includes(value));
}

function indent(text, prefix) {
  return text
    .split('\n')
    .map((line) => prefix + line)
    .join('\n');
}

function sleep(ms) {
  return new Promise((resolve) => setTimeout(resolve, ms));
}

function fail(message) {
  console.error(`error: ${message}`);
  process.exit(1);
}
