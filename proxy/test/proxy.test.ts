import assert from 'node:assert/strict';
import { afterEach, mock, test } from 'node:test';
import { GET as getImage } from '../api/img.js';
import { GET as getNews } from '../api/news.js';
import { nextMatch, standingsRows } from '../lib/gazzetta.js';
import { mergeItems, parseFeed } from '../lib/news.js';
import { normalizeRoster } from '../lib/roster.js';

afterEach(() => mock.restoreAll());

const DATE = '<pubDate>Thu, 17 Dec 2026 13:12:13 +0200</pubDate>';
const item = (parts: { title?: string; link?: string; rest?: string; date?: string }) =>
  `<item><title>${parts.title ?? 'Παναθηναϊκός'}</title><link>${parts.link ?? 'https://x.gr/a'}</link>${parts.date ?? DATE}${parts.rest ?? ''}</item>`;
const feed = (...items: string[]) => `<?xml version="1.0"?><rss><channel>${items.join('')}</channel></rss>`;
const parse = (...items: string[]) => parseFeed(feed(...items), 'test').items;
const mockFetch = (impl: (url: string) => Response) =>
  mock.method(globalThis, 'fetch', async (url: string | URL) => impl(String(url)));

test('publishes dates as UTC and drops items without a usable one', () => {
  const items = parse(
    item({}),
    item({ link: 'https://x.gr/b', date: '<pubDate>χθες</pubDate>' }),
    item({ link: 'https://x.gr/c', date: '' }),
    item({ link: 'https://x.gr/d', date: '<dc:date>2026-12-17T09:00:00+02:00</dc:date>' }),
  );
  assert.deepEqual(
    items.map((i) => i.publishedAt),
    ['2026-12-17T11:12:13.000Z', '2026-12-17T07:00:00.000Z'],
  );
});

test('cleans HTML and entities out of titles', () => {
  const [a, b] = parse(
    item({ title: '<![CDATA[<b>Παναθηναϊκός</b>&#33; &laquo;Νίκη&raquo;]]>' }),
    item({ title: 'Παναθηναϊκός &#8211; ΑΕΚ &amp;amp; 3 &lt; 4', link: 'https://x.gr/b' }),
  );
  assert.equal(a?.title, 'Παναθηναϊκός ! «Νίκη»');
  assert.equal(b?.title, 'Παναθηναϊκός – ΑΕΚ & 3 < 4');
});

test('keeps only Panathinaikos items, matching title or description', () => {
  const items = parse(
    item({ title: 'Άσχετο' }),
    item({ title: 'Νίκη', link: 'https://x.gr/b', rest: '<description>για τον ΠΑΝΑΘΗΝΑΪΚΌ</description>' }),
  );
  assert.deepEqual(items.map((i) => i.title), ['Νίκη']);
});

test('finds the image in enclosure, then media:content, then <img>', () => {
  const enclosure = '<enclosure url="http://x.gr/1.jpg?a=1&amp;b=2" type="image/jpeg"/>';
  const audio = '<enclosure url="https://x.gr/a.mp3" type="audio/mpeg"/>';
  const media = '<media:content url="https://x.gr/2.jpg" medium="image"/>';
  const html = `<description><![CDATA[<p><img class="c" src='/3.jpg'></p><p>Κείμενο</p>]]></description>`;
  const image = (rest: string) => parse(item({ rest }))[0]?.imageUrl;
  assert.equal(image(enclosure + media + html), 'https://x.gr/1.jpg?a=1&b=2');
  assert.equal(image(audio + media + html), 'https://x.gr/2.jpg');
  assert.equal(image(html), 'https://x.gr/3.jpg');
  assert.equal(image('<media:content url="https://www.youtube.com/embed/x" duration="41"/>'), null);
  assert.equal(image(''), null);
});

test('summary is the first paragraph with text, at most 300 characters', () => {
  const summary = (html: string) =>
    parse(item({ rest: `<description><![CDATA[${html}]]></description>` }))[0]?.summary;
  assert.equal(summary('<p><img src="a"></p><p>Πρώτη <em>μέρα</em></p><p>The post appeared first</p>'), 'Πρώτη μέρα');
  assert.equal(summary(''), null);
  const long = summary(`<p>${'λέξη '.repeat(100)}</p>`)!;
  assert.ok(long.length <= 300 && long.endsWith('λέξη…'));
});

test('dedupes by link ignoring tracking parameters, newest first', () => {
  const older = '<pubDate>Wed, 16 Dec 2026 10:00:00 +0200</pubDate>';
  const items = mergeItems(
    parse(
      item({ link: 'https://x.gr/old', date: older }),
      item({ link: 'https://x.gr/a?utm_source=rss&#038;utm_medium=rss' }),
      item({ link: 'https://x.gr/a' }),
    ),
  );
  assert.deepEqual(items.map((i) => i.url), ['https://x.gr/a', 'https://x.gr/old']);
});

test('rejects unsafe links and responses that are not RSS', () => {
  assert.equal(parse(item({ link: 'javascript:alert(1)' })).length, 0);
  assert.throws(() => parseFeed('<html><body>hi</body></html>', 'test'));
});

test('/api/news survives a dead feed and caches the partial answer briefly', async () => {
  mock.method(console, 'error', () => {});
  mockFetch((url) => (url.includes('gazzetta') ? new Response(feed(item({}))) : new Response('', { status: 500 })));
  const res = await getNews(new Request('http://localhost/api/news'));
  const body = (await res.json()) as { sources: { id: string; ok: boolean }[]; items: unknown[] };
  assert.equal(res.status, 200);
  assert.equal(body.items.length, 1);
  assert.deepEqual(body.sources.filter((s) => s.ok).map((s) => s.id), ['gazzetta']);
  assert.equal(res.headers.get('cache-control'), 'public, s-maxage=60');
});

test('/api/news reports errors in the agreed shape', async () => {
  mock.method(console, 'error', () => {});
  mockFetch(() => new Response('', { status: 500 }));
  const code = async (query: string) => {
    const res = await getNews(new Request(`http://localhost/api/news${query}`));
    assert.equal(res.headers.get('access-control-allow-origin'), '*');
    return [res.status, ((await res.json()) as { error: { code: string } }).error.code];
  };
  assert.deepEqual(await code(''), [502, 'upstream_error']);
  assert.deepEqual(await code('?source=nope'), [400, 'unknown_source']);
  assert.deepEqual(await code('?limit=0'), [400, 'bad_limit']);
});

test('/api/img only reaches allowed hosts, including after a redirect', async () => {
  const calls = mockFetch((url) =>
    url.endsWith('/redirect')
      ? new Response(null, { status: 302, headers: { location: 'https://169.254.169.254/' } })
      : new Response('x', { headers: { 'content-type': url.endsWith('.svg') ? 'image/svg+xml' : 'text/html' } }),
  );
  const get = (url: string) => getImage(new Request(`http://localhost/api/img?url=${encodeURIComponent(url)}`));
  for (const bad of ['http://www.gazzetta.gr/a.png', 'https://evil.gr/a.png', 'https://www.gazzetta.gr@evil.gr/a', 'https://www.gazzetta.gr:8443/a']) {
    assert.equal((await get(bad)).status, 403, bad);
  }
  assert.equal((await get('')).status, 400);
  assert.equal(calls.mock.callCount(), 0);
  assert.equal((await get('https://www.gazzetta.gr/redirect')).status, 403);
  assert.equal((await get('https://www.gazzetta.gr/page')).status, 502);
  const svg = await get('https://www.gazzetta.gr/a.svg');
  assert.equal(svg.status, 200);
  assert.match(svg.headers.get('content-security-policy') ?? '', /sandbox/);
});

test('next match skips finished games', () => {
  const now = Date.parse('2026-12-17T12:00:00Z');
  const match = (tm: string, away: string) => ({ home_team_name: 'Παναθηναϊκός', away_team_name: away, match_tm: tm });
  const payload = { match_1: match('1797000000', 'Παλιός'), match_2: match('1797620400', 'Επόμενος') };
  const next = nextMatch(payload, 'basketball', now);
  assert.equal(next?.away.name, 'Επόμενος');
  assert.equal(next?.kickoff, '2026-12-18T19:00:00.000Z');
  assert.equal(nextMatch({}, 'football', now), null);
});

test('standings merge their columns and highlight Panathinaikos', () => {
  const row = (team_name: string, columns: object[]) => ({ rank: 1, team_name, team_logo: '/l.svg', columns });
  const rows = standingsRows([
    { body: { participant: [
      row('Παναθηναϊκός', [{ MP: 14 }, { W: 13 }, { D: 0 }, { L: 1 }, { Pts: 39 }]),
      row('Panathinaikos AKTOR Athens', [{ MP: 17 }, { W: 12 }, { L: 5 }]),
      row('ΑΕΚ', [{ MP: 13 }]),
    ] } },
  ]);
  assert.deepEqual(rows.map((r) => r.isPanathinaikos), [true, true, false]);
  assert.deepEqual([rows[0]?.drawn, rows[0]?.points, rows[1]?.drawn], [0, 39, null]);
  assert.equal(rows[0]?.logoUrl, 'https://www.gazzetta.gr/l.svg');
});

test('roster normalizes both source formats', () => {
  const [f] = normalizeRoster(
    [{ number: '1', name: 'Iñaki Peña', position: 'Goalkeeper', country: 'Spain', height: '1,84m', contractEnds: '30/06/2029', age: 27 }],
    'football',
  );
  assert.deepEqual(
    [f?.id, f?.nameEl, f?.number, f?.position, f?.heightCm, f?.contractEnds, f?.isGreek],
    ['football-1-inaki-pena', 'Ινιάκι Πένια', 1, 'GK', 184, '2029-06-30', false],
  );
  const [b] = normalizeRoster([{ number: '0', name: 'A B', position: 'PF', nationality: '🇬🇷', height: { cm: '203' }, age: '31' }], 'basketball');
  assert.deepEqual(
    [b?.nameEl, b?.number, b?.position, b?.heightCm, b?.age, b?.nationality, b?.isGreek],
    [null, 0, 'F', 203, 31, 'Greece', true],
  );
});
