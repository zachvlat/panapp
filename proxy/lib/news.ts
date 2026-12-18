import { createHash } from 'node:crypto';
import { XMLParser } from 'fast-xml-parser';
import { decode } from 'html-entities';

export interface NewsSource {
  id: string;
  name: string;
  url: string;
  feedUrl: string;
}

export interface NewsItem {
  id: string;
  sourceId: string;
  title: string;
  summary: string | null;
  url: string;
  imageUrl: string | null;
  publishedAt: string;
}

export const NEWS_SOURCES: readonly NewsSource[] = [
  {
    id: 'gazzetta',
    name: 'Gazzetta',
    url: 'https://www.gazzetta.gr',
    feedUrl: 'https://www.gazzetta.gr/teams/panathinaikos/rss',
  },
  { id: 'sdna', name: 'SDNA', url: 'https://www.sdna.gr', feedUrl: 'https://www.sdna.gr/latest.xml' },
  {
    id: 'athletiko',
    name: 'Athletiko',
    url: 'https://www.athletiko.gr',
    feedUrl: 'https://www.athletiko.gr/feed',
  },
  {
    id: 'monobala',
    name: 'Monobala',
    url: 'https://monobala.gr',
    feedUrl: 'https://monobala.gr/category/teams/sl1/panathinaikos/feed/',
  },
  {
    id: 'prasinoforos',
    name: 'Prasinoforos',
    url: 'https://prasinoforos.gr',
    feedUrl: 'https://prasinoforos.gr/feed/',
  },
];

// Some feeds cover all sports, so every feed is filtered, as in the Expo app.
const KEYWORDS = ['παναθηναϊκός', 'παναθηναϊκού', 'παναθηναϊκό'];

const SUMMARY_MAX = 300;

// Entities are decoded by us: the parser handles only some of them and rejects entity-heavy feeds.
const parser = new XMLParser({
  ignoreAttributes: false,
  attributeNamePrefix: '@_',
  parseTagValue: false,
  processEntities: false,
  isArray: (name) => name === 'item',
});

type Node = string | { [key: string]: Node | Node[] | undefined } | undefined;
type RawItem = Record<string, Node | Node[]>;

export function parseFeed(xml: string, sourceId: string): { iconUrl: string | null; items: NewsItem[] } {
  const channel = parser.parse(xml)?.rss?.channel;
  if (!channel) throw new Error(`${sourceId}: response is not an RSS feed`);
  const raw: RawItem[] = channel.item ?? [];
  return {
    iconUrl: httpUrl(decode(text(channel.image?.url)), { https: true }),
    items: raw.map((item) => toNewsItem(item, sourceId)).filter((item) => item !== null),
  };
}

function toNewsItem(item: RawItem, sourceId: string): NewsItem | null {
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

/** Newest first, one item per link. */
export function mergeItems(items: NewsItem[]): NewsItem[] {
  const byId = new Map<string, NewsItem>();
  for (const item of items) if (!byId.has(item.id)) byId.set(item.id, item);
  return [...byId.values()].sort((a, b) => b.publishedAt.localeCompare(a.publishedAt));
}

function text(node: Node | Node[]): string {
  const first = Array.isArray(node) ? node[0] : node;
  if (typeof first === 'string') return first.trim();
  return typeof first?.['#text'] === 'string' ? first['#text'].trim() : '';
}

function plainText(html: string): string {
  const withoutTags = decode(html)
    .replace(/<(script|style)\b[\s\S]*?<\/\1\s*>/gi, ' ')
    .replace(/<\/?[a-z!][^>]*>/gi, ' ');
  return decode(withoutTags).replace(/\s+/g, ' ').trim();
}

function summarize(html: string): string | null {
  // WordPress appends a "The post … appeared first on …" paragraph, so prefer the first one with text.
  const paragraphs = [...decode(html).matchAll(/<p\b[^>]*>([\s\S]*?)<\/p>/gi)].map((m) => plainText(m[1]!));
  const full = paragraphs.find(Boolean) ?? plainText(html);
  if (full.length <= SUMMARY_MAX) return full || null;
  const cut = full.slice(0, SUMMARY_MAX - 1);
  return `${cut.slice(0, cut.lastIndexOf(' ') > 0 ? cut.lastIndexOf(' ') : undefined)}…`;
}

function findImage(item: RawItem, html: string, base: string): string | null {
  const fromTag = (name: string): string | undefined => {
    const nodes = item[name];
    for (const node of Array.isArray(nodes) ? nodes : [nodes]) {
      if (typeof node !== 'object') continue;
      // Must be declared an image: WordPress lists embedded videos here without a type.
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

/** Validates a link and drops tracking parameters, so the same article always has the same id. */
function httpUrl(raw: string, { base, https = false }: { base?: string; https?: boolean } = {}): string | null {
  if (!raw) return null;
  let url: URL;
  try {
    url = new URL(raw, base);
  } catch {
    return null;
  }
  if (url.protocol !== 'https:' && url.protocol !== 'http:') return null;
  if (https) url.protocol = 'https:'; // Android blocks plain http images
  for (const key of [...url.searchParams.keys()]) if (key.startsWith('utm_')) url.searchParams.delete(key);
  url.hash = '';
  return url.href;
}
