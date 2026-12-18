const ORIGIN = 'https://www.gazzetta.gr';

export type Sport = 'football' | 'basketball';

export const PROGRAMMES: readonly { id: Sport; url: string }[] = [
  { id: 'football', url: `${ORIGIN}/gztfeeds/program/team/557/sport/4` },
  { id: 'basketball', url: `${ORIGIN}/gztfeeds/program/team/557/sport/6` },
];

export const LEAGUES: readonly { id: string; sport: Sport; name: string; url: string }[] = [
  { id: 'super-league', sport: 'football', name: 'Super League', url: `${ORIGIN}/gztfeeds/standings/league/2186` },
  { id: 'euroleague', sport: 'basketball', name: 'EuroLeague', url: `${ORIGIN}/gztfeeds/standings/league/151` },
];

/** A match stays "next" until it should be over. */
const MATCH_LENGTH_MS = 3 * 3_600_000;

const absolute = (path: string | null | undefined) => (path ? new URL(path, ORIGIN).href : null);

interface RawMatch {
  home_team_name: string;
  home_team_logo?: string;
  away_team_name: string;
  away_team_logo?: string;
  match_tm: string;
  match_url?: string;
  league?: { name?: string; logo?: string };
}

export function nextMatch(payload: unknown, sport: Sport, now = Date.now()) {
  const match = Object.entries(payload as Record<string, RawMatch>)
    .filter(([key]) => /^match_\d+$/.test(key))
    .map(([, m]) => ({ ...m, kickoff: Number(m.match_tm) * 1000 }))
    .filter((m) => m.kickoff > now - MATCH_LENGTH_MS)
    .sort((a, b) => a.kickoff - b.kickoff)[0];
  if (!match) return null;
  return {
    sport,
    competition: match.league?.name ?? null,
    competitionLogoUrl: absolute(match.league?.logo),
    home: { name: match.home_team_name, logoUrl: absolute(match.home_team_logo) },
    away: { name: match.away_team_name, logoUrl: absolute(match.away_team_logo) },
    kickoff: new Date(match.kickoff).toISOString(),
    url: absolute(match.match_url),
  };
}

interface RawParticipant {
  rank: number;
  team_name: string;
  team_logo?: string;
  columns: Record<string, unknown>[];
}

export function standingsRows(payload: unknown) {
  const participants = (payload as { body?: { participant?: RawParticipant[] } }[])[0]?.body?.participant;
  if (!participants?.length) throw new Error('standings payload has no participants');
  return participants.map((p) => {
    const col = Object.assign({}, ...p.columns) as Record<string, unknown>;
    const num = (key: string) => (col[key] == null ? null : Number(col[key]));
    return {
      rank: p.rank,
      team: p.team_name,
      logoUrl: absolute(p.team_logo),
      isPanathinaikos: /Παναθηναϊκ|Panathinaikos/i.test(p.team_name),
      played: num('MP'),
      won: num('W'),
      drawn: num('D'),
      lost: num('L'),
      points: num('Pts'),
    };
  });
}
