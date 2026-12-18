import { nextMatch, PROGRAMMES } from '../lib/gazzetta.js';
import { CACHE, fetchJson, handler, json, settleSources } from '../lib/http.js';

export const GET = handler(async () => {
  const { results, complete } = await settleSources(PROGRAMMES, async (p) => ({
    match: nextMatch(await fetchJson(p.url), p.id),
  }));
  return json(
    {
      generatedAt: new Date().toISOString(),
      sources: results.map(({ source, value }) => ({ id: source.id, ok: value !== null })),
      matches: results.flatMap(({ value }) => value?.match ?? []),
    },
    CACHE.matches,
    complete,
  );
});
