import { CACHE, fetchJson, handler, json, settleSources } from '../lib/http.js';
import { normalizeRoster, ROSTERS } from '../lib/roster.js';

export const GET = handler(async () => {
  const { results, complete } = await settleSources(ROSTERS, async (r) => normalizeRoster(await fetchJson(r.url), r.id));
  return json(
    {
      generatedAt: new Date().toISOString(),
      sources: results.map(({ source, value }) => ({ id: source.id, ok: value !== null })),
      players: results.flatMap(({ value }) => value ?? []),
    },
    CACHE.roster,
    complete,
  );
});
