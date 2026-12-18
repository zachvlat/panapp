import { inCurrentSeason, isoToday } from './time.mjs';

// A past game listed again within this window was postponed, not played twice.
// Wider would swallow play-off games that repeat a regular-season pairing.
const POSTPONED_WINDOW_DAYS = 21;

export function dedupeKey(g) {
  return [g.start.slice(0, 10), g.home ? 'H' : 'A', competitionFamily(g.competition)].join('|');
}

function competitionFamily(name) {
  const s = String(name || '').toLowerCase();
  if (s.includes('conference')) return 'conference';
  if (s.includes('europa')) return 'europa';
  if (s.includes('champions')) return 'champions';
  if (s.includes('super league') || s.includes('slgr')) return 'slgr';
  if (s.includes('κυπελλο')) return 'greekcup';
  if (s.includes('euroleague')) return 'euroleague';
  return s;
}

/**
 * Gazzetta only lists upcoming matches, so a played game disappears from it.
 * Returns the past games of the previous file that the fresh data no longer has.
 */
export function carryOverPast(previous, fresh, now = new Date()) {
  const today = isoToday(now);
  const known = new Set(fresh.map(dedupeKey));

  return previous
    .filter((g) => g.start.slice(0, 10) < today && inCurrentSeason(g.start, now))
    .filter((g) => !known.has(dedupeKey(g)))
    .filter((g) => !fresh.some((f) => isPostponed(g, f)))
    .map(({ id, order, conflict, source, ...g }) => ({
      ...g,
      sourceId: source.id,
      sourceUrl: source.url,
    }));
}

function isPostponed(old, fresh) {
  const days = (Date.parse(`${fresh.start}Z`) - Date.parse(`${old.start}Z`)) / 86_400_000;
  return (
    days > 0 &&
    days <= POSTPONED_WINDOW_DAYS &&
    old.home === fresh.home &&
    old.opponent === fresh.opponent &&
    competitionFamily(old.competition) === competitionFamily(fresh.competition)
  );
}
