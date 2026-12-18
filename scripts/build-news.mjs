#!/usr/bin/env node

// Writes assets/news.json from the same RSS feeds the old proxy read.
// A GitHub Action commits the file; the app only ever fetches the JSON.
import { createHash } from 'node:crypto';
import { mkdir, writeFile } from 'node:fs/promises';
import { fileURLToPath } from 'node:url';
import path from 'node:path';
import { XMLParser } from 'fast-xml-parser';
import { decode } from 'html-entities';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..');
const OUT = path.join(ROOT, 'assets', 'news.json');

const SOURCES = [
  { id: 'gazzetta', name: 'Gazzetta', url: 'https://www.gazzetta.gr', feedUrl: 'https://www.gazzetta.gr/teams/panathinaikos/rss' },
  { id: 'sdna', name: 'SDNA', url: 'https://www.sdna.gr', feedUrl: 'https://www.sdna.gr/latest.xml' },
  { id: 'athletiko', name: 'Athletiko', url: 'https://www.athletiko.gr', feedUrl: 'https://www.athletiko.gr/feed' },
  { id: 'monobala', name: 'Monobala', url: 'https://monobala.gr', feedUrl: 'https://monobala.gr/category/teams/sl1/panathinaikos/feed/' },
  { id: 'prasinoforos', name: 'Prasinoforos', url: 'https://prasinoforos.gr', feedUrl: 'https://prasinoforos.gr/feed/' },
];

const KEYWORDS = ['παναθηναϊκός', 'παναθηναϊκού', 'παναθηναϊκό'];
const SUMMARY_MAX = 300;
const USER_AGENT = 'Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 Chrome/131.0.0.0 Safari/537.36';

const parser = new XMLParser({
  ignoreAttributes: false,
  attributeNamePrefix: '@_',
  parseTagValue: false,
  processEntities: false,
  isArray: (name) => name === 'item',
});

async function feed(source) {
  const res = await fetch(source.feedUrl, {
    headers: { 'User-Agent': USER_AGENT },
    signal: AbortSignal.timeout(10_000),
  });
  if (!res.ok) throw new Error(`HTTP ${res.status}`);
  return parseFeed(await res.text(), source.id);
}

function parseFeed(xml, sourceId) {
  const channel = parser.parse(xml)?.rss?.channel;
  if (!channel) throw new Error('response is not an RSS feed');
  const raw = channel.item ?? [];
  return {
    iconUrl: httpUrl(decode(text(channel.image?.url)), { https: true }),
    items: raw.map((item) => toItem(item, sourceId)).filter(Boolean),
  };
}

function toItem(item, sourceId) {
  const title = plainText(text(item.title));
  const description = text(item.description);
  const haystack = `${title} ${plainText(description)}`.toLowerCase();
  if (!KEYWORDS.some((k) => haystack.includes(k))) return null;

  const url = httpUrl(decode(text(item.link)));
  const published = new Date(text(item.pubDate) || text(item['dc:date']) || NaN);
  if (!title || !url || Number.isNaN(published.getTime())) return null;

  const content = text(item['content:encoded']);
  return {
    id: createHash('sha256').update(url).digest('hex').slice(0, 16),
    sourceId,
    title,
    summary: summarize(description) ?? summarize(content),
    url,
    imageUrl: findImage(item, description + content, url),
    publishedAt: published.toISOString(),
  };
}

function text(node) {
  const first = Array.isArray(node) ? node[0] : node;
  if (typeof first === 'string') return first.trim();
  return typeof first?.['#text'] === 'string' ? first['#text'].trim() : '';
}

function plainText(html) {
  const withoutTags = decode(html)
    .replace(/<(script|style)\b[\s\S]*?<\/\1\s*>/gi, ' ')
    .replace(/<\/?[a-z!][^>]*>/gi, ' ');
  return decode(withoutTags).replace(/\s+/g, ' ').trim();
}

function summarize(html) {
  const paragraphs = [...decode(html).matchAll(/<p\b[^>]*>([\s\S]*?)<\/p>/gi)].map((m) => plainText(m[1]));
  const full = paragraphs.find(Boolean) ?? plainText(html);
  if (full.length <= SUMMARY_MAX) return full || null;
  const cut = full.slice(0, SUMMARY_MAX - 1);
  return `${cut.slice(0, cut.lastIndexOf(' ') > 0 ? cut.lastIndexOf(' ') : undefined)}…`;
}

function findImage(item, html, base) {
  const fromTag = (name) => {
    for (const node of Array.isArray(item[name]) ? item[name] : [item[name]]) {
      if (typeof node !== 'object' || node === null) continue;
      const kind = node['@_type'] ?? node['@_medium'];
      const url = node['@_url'];
      if (typeof url === 'string' && typeof kind === 'string' && kind.startsWith('image')) return url;
    }
    return undefined;
  };
  const candidate =
    fromTag('enclosure') ??
    fromTag('media:content') ??
    decode(html).match(/<img\b[^>]*?\ssrc\s*=\s*["']([^"']+)["']/i)?.[1];
  return candidate ? httpUrl(decode(candidate), { base, https: true }) : null;
}

/** Valid links only, without tracking parameters, so the same article keeps the same id. */
function httpUrl(raw, { base, https = false } = {}) {
  if (!raw) return null;
  let url;
  try {
    url = new URL(raw, base);
  } catch {
    return null;
  }
  if (url.protocol !== 'https:' && url.protocol !== 'http:') return null;
  if (https) url.protocol = 'https:';
  for (const key of [...url.searchParams.keys()]) if (key.startsWith('utm_')) url.searchParams.delete(key);
  url.hash = '';
  return url.href;
}

async function main() {
  const dry = process.argv.includes('--dry');
  console.log('Παναθηναϊκός — news generator\n');

  const settled = await Promise.allSettled(SOURCES.map(feed));
  const results = settled.map((r, i) => {
    const source = SOURCES[i];
    if (r.status === 'rejected') console.error(`  ${source.id} failed: ${r.reason.message}`);
    else console.log(`  ${source.id}: ${r.value.items.length} articles`);
    return { source, value: r.status === 'fulfilled' ? r.value : null };
  });
  if (results.every((r) => !r.value)) throw new Error('none of the feeds is available');

  const byId = new Map();
  for (const item of results.flatMap(({ value }) => value?.items ?? [])) if (!byId.has(item.id)) byId.set(item.id, item);
  const items = [...byId.values()].sort((a, b) => b.publishedAt.localeCompare(a.publishedAt)).slice(0, 200);
  if (!items.length) throw new Error('no Panathinaikos articles in any feed');

  const payload = {
    generatedAt: new Date().toISOString(),
    generator: 'scripts/build-news.mjs',
    notice: 'Generated file. Do not edit by hand; run the build:news npm script to refresh.',
    sources: results.map(({ source, value }) => ({
      id: source.id,
      name: source.name,
      url: source.url,
      items: value?.items.length ?? 0,
      ok: value !== null,
    })),
    items,
  };

  console.log(`\n  → ${items.length} articles from ${results.filter((r) => r.value).length}/${SOURCES.length} feeds\n`);
  if (!dry) {
    await mkdir(path.dirname(OUT), { recursive: true });
    await writeFile(OUT, `${JSON.stringify(payload, null, 2)}\n`, 'utf8');
  }
}

main().catch((err) => {
  console.error('\nnews generator failed:', err);
  process.exit(1);
});
