#!/usr/bin/env node

// Writes assets/roster.json in the shape the app reads, from the two roster files.
// A GitHub Action commits the file; the app never calls the sources itself.
import { readFile, mkdir, writeFile } from 'node:fs/promises';
import { fileURLToPath } from 'node:url';
import path from 'node:path';
import { GREEK_NAMES } from './lib/greek-names.mjs';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..');
const OUT = path.join(ROOT, 'assets', 'roster.json');
const SOURCES = [
  { id: 'football', url: 'https://various-files.vercel.app/footballroster.json' },
  { id: 'basketball', url: 'https://various-files.vercel.app/basketballRoster.json' },
];
const USER_AGENT = 'Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 Chrome/131.0.0.0 Safari/537.36';
const regionNames = new Intl.DisplayNames('en', { type: 'region' });
const slug = (s) => String(s).normalize('NFD').replace(/\p{M}/gu, '').toLowerCase().replace(/[^\p{L}\d]+/gu, '-').replace(/^-|-$/g, '');

async function load(source) {
  const res = await fetch(source.url, {
    headers: { 'User-Agent': USER_AGENT },
    signal: AbortSignal.timeout(10_000),
  });
  if (!res.ok) throw new Error(`HTTP ${res.status}`);
  return normalize(await res.json(), source.id);
}

function normalize(payload, sport) {
  if (!Array.isArray(payload) || !payload.length) throw new Error(`${sport} roster is empty`);
  return payload.map((p) => {
    const nationality = countryName(p.country || p.nationality);
    return {
      id: [sport, p.number, slug(p.name)].filter(Boolean).join('-'),
      sport,
      name: p.name,
      nameEl: GREEK_NAMES[slug(p.name)] ?? null,
      number: positive(p.number),
      position: positionGroup(p.position, sport),
      positionDetail: p.position || null,
      nationality,
      isGreek: /Greece/.test(nationality ?? ''),
      age: positive(p.age),
      heightCm: heightCm(p.height),
      foot: p.foot || null,
      marketValue: p.value || null,
      contractEnds: isoDate(p.contractEnds),
      photoUrl: p.imageUrl || null,
    };
  });
}

// The basketball source has flag emoji, which the web app's font cannot draw.
function countryName(value) {
  if (!value) return null;
  if (!/^\p{Regional_Indicator}{2}$/u.test(value)) return value;
  const code = [...value].map((c) => String.fromCharCode(c.codePointAt(0) - 0x1f1e6 + 65)).join('');
  return regionNames.of(code) ?? code;
}

function positionGroup(position, sport) {
  if (!position) return null;
  if (sport === 'basketball') return position.match(/[GFC]/)?.[0] ?? null;
  if (/keeper/i.test(position)) return 'GK';
  if (/back|defender|sweeper/i.test(position)) return 'DF';
  if (/midfield/i.test(position)) return 'MF';
  if (/winger|forward|striker/i.test(position)) return 'FW';
  return null;
}

function positive(value) {
  const n = Number.parseInt(String(value), 10);
  return n >= 0 ? n : null;
}

function heightCm(height) {
  if (typeof height === 'object') return positive(height?.cm);
  const m = height?.match(/^(\d)[,.](\d{2})/);
  return m ? Number(m[1] + m[2]) : null;
}

function isoDate(dayFirst) {
  const m = dayFirst?.match(/^(\d{2})\/(\d{2})\/(\d{4})$/);
  return m ? `${m[3]}-${m[2]}-${m[1]}` : null;
}

async function previousPlayers() {
  try {
    return JSON.parse(await readFile(OUT, 'utf8')).players ?? [];
  } catch (err) {
    if (err.code === 'ENOENT') return [];
    throw err;
  }
}

async function main() {
  const dry = process.argv.includes('--dry');
  console.log('Παναθηναϊκός — roster generator\n');

  const settled = await Promise.allSettled(SOURCES.map(load));
  const old = await previousPlayers();
  const keep = (sport) => old.filter((p) => p.sport === sport);
  const results = settled.map((r, i) => {
    const source = SOURCES[i];
    if (r.status === 'rejected') {
      console.error(`  ${source.id} failed: ${r.reason.message}`);
      return { source, players: keep(source.id), ok: false };
    }
    console.log(`  ${source.id}: ${r.value.length} players`);
    return { source, players: r.value, ok: true };
  });
  if (!results.some((r) => r.ok)) throw new Error('none of the rosters is available');

  const players = results.flatMap((r) => r.players);
  if (!players.length) throw new Error('no players in either roster');

  const payload = {
    generatedAt: new Date().toISOString(),
    generator: 'scripts/build-roster.mjs',
    notice: 'Generated file. Do not edit by hand; run the build:roster npm script to refresh.',
    sources: results.map((r) => ({ id: r.source.id, count: r.players.length, ok: r.ok })),
    players,
  };

  console.log(`\n  → ${players.length} players from ${results.filter((r) => r.ok).length}/${SOURCES.length} sources\n`);
  if (!dry) {
    await mkdir(path.dirname(OUT), { recursive: true });
    await writeFile(OUT, `${JSON.stringify(payload, null, 2)}\n`, 'utf8');
  }
}

main().catch((err) => {
  console.error('\nroster generator failed:', err);
  process.exit(1);
});
