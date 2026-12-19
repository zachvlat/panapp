#!/usr/bin/env node

// Small guard for the generated files: the app trusts their shape.
import { readFile } from 'node:fs/promises';
import { fileURLToPath } from 'node:url';
import path from 'node:path';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..');
const read = (name) => readFile(path.join(ROOT, 'assets', name), 'utf8').then(JSON.parse);
const problems = [];
const check = (ok, message) => { if (!ok) problems.push(message); };

const news = await read('news.json');
check(news.items?.length >= 20, `news.json has only ${news.items?.length} articles`);
check(new Set(news.items?.map((i) => i.sourceId)).size >= 3, 'news.json covers fewer than 3 feeds');
check(news.sources?.length === 5, 'news.json does not list all 5 feeds');

// Strip accents/diacritics so ΠΑΝΑΘΗΝΑΪΚΟΣ, Παναθηναϊκοί, etc. all match the same stem.
const norm = (s) => s.normalize('NFD').replace(/\p{M}/gu, '').toLowerCase();
const ON_TOPIC = /παναθηναικ|panathinaik|τριφυλλ|(?<!\p{L})παο(?!\p{L})|\bpao\b/u;
const offTopic = [];

for (const item of news.items ?? []) {
  check(typeof item.id === 'string' && item.id.length === 16, `bad news id ${item.id}`);
  check(/^https?:\/\//.test(item.url ?? ''), `bad news url ${item.url}`);
  check(!Number.isNaN(Date.parse(item.publishedAt ?? '')), `bad news date ${item.publishedAt}`);
  const haystack = norm(`${item.title ?? ''} ${item.summary ?? ''}`);
  if (!ON_TOPIC.test(haystack)) offTopic.push(`${item.id} (${item.title})`);
}

// One stray article shouldn't block the refresh; many means a feed is broken.
if (offTopic.length) console.warn(`warning: ${offTopic.length} off-topic article(s):\n  ${offTopic.join('\n  ')}`);
check(offTopic.length <= (news.items?.length ?? 0) * 0.2, `too many off-topic articles: ${offTopic.length}`);

const roster = await read('roster.json');
check(roster.players?.length >= 40, `roster.json has only ${roster.players?.length} players`);
for (const sport of ['football', 'basketball']) {
  check(roster.players?.some((p) => p.sport === sport), `roster.json has no ${sport} players`);
}
check(new Set(roster.players?.map((p) => p.id)).size === roster.players?.length, 'roster.json has duplicate player ids');
for (const player of roster.players ?? []) {
  check(typeof player.name === 'string' && player.name.length > 0, `player with no name: ${player.id}`);
  check(!/\p{Regional_Indicator}/u.test(player.nationality ?? ''), `flag emoji left in nationality: ${player.id}`);
  if (player.contractEnds) check(/^\d{4}-\d{2}-\d{2}$/.test(player.contractEnds), `bad contract date: ${player.id}`);
}

if (problems.length) {
  console.error(`\n${problems.length} problem(s):\n  ${problems.slice(0, 10).join('\n  ')}\n`);
  process.exit(1);
}
console.log(`OK: ${news.items.length} articles, ${roster.players.length} players`);
