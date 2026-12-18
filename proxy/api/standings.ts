import { LEAGUES, standingsRows } from '../lib/gazzetta.js';
import { CACHE, fetchJson, handler, json, settleSources } from '../lib/http.js';

export const GET = handler(async () => {
  const { results, complete } = await settleSources(LEAGUES, async (l) => standingsRows(await fetchJson(l.url)));
  return json(
    {
      generatedAt: new Date().toISOString(),
      tables: results.map(({ source, value }) => ({
        id: source.id,
        sport: source.sport,
        name: source.name,
        ok: value !== null,
        rows: value ?? [],
      })),
    },
    CACHE.matches,
    complete,
  );
});
