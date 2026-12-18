import { CACHE, fetchJson, handler, json } from '../lib/http.js';

// Refreshed daily by .github/workflows/refresh-games.yml.
const GAMES_URL = 'https://raw.githubusercontent.com/zachvlat/panapp/master/assets/games.json';

export const GET = handler(async () => {
  const data = (await fetchJson(GAMES_URL)) as { games?: unknown[] };
  if (!data.games?.length) throw new Error('games.json has no games');
  return json(data, CACHE.games);
});
