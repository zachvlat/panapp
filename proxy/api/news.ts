import { ApiError, CACHE, fetchText, handler, json, settleSources } from '../lib/http.js';
import { mergeItems, NEWS_SOURCES, parseFeed } from '../lib/news.js';

const DEFAULT_LIMIT = 100;
const MAX_LIMIT = 200;

export const GET = handler(async (url) => {
  const sourceId = url.searchParams.get('source');
  const wanted = sourceId ? NEWS_SOURCES.filter((s) => s.id === sourceId) : NEWS_SOURCES;
  if (!wanted.length) throw new ApiError(400, 'unknown_source', `Unknown news source "${sourceId}"`);

  const limit = Number(url.searchParams.get('limit') ?? DEFAULT_LIMIT);
  if (!Number.isInteger(limit) || limit < 1) {
    throw new ApiError(400, 'bad_limit', 'Parameter "limit" must be a positive whole number');
  }

  const { results, complete } = await settleSources(wanted, async (s) => parseFeed(await fetchText(s.feedUrl), s.id));

  return json(
    {
      generatedAt: new Date().toISOString(),
      sources: results.map(({ source, value }) => ({
        id: source.id,
        name: source.name,
        url: source.url,
        iconUrl: value?.iconUrl ?? null,
        ok: value !== null,
      })),
      items: mergeItems(results.flatMap(({ value }) => value?.items ?? [])).slice(0, Math.min(limit, MAX_LIMIT)),
    },
    CACHE.news,
    complete,
  );
});
