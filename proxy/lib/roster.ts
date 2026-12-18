import type { Sport } from './gazzetta.js';
import { GREEK_NAMES } from './greek-names.js';

export const ROSTERS: readonly { id: Sport; url: string }[] = [
  { id: 'football', url: 'https://various-files.vercel.app/footballroster.json' },
  { id: 'basketball', url: 'https://various-files.vercel.app/basketballRoster.json' },
];

export interface Player {
  id: string;
  sport: Sport;
  name: string;
  /** The name in Greek letters, when we know it. */
  nameEl: string | null;
  number: number | null;
  /** Football: GK, DF, MF, FW. Basketball: G, F, C. */
  position: string | null;
  /** The position exactly as the source spells it. */
  positionDetail: string | null;
  nationality: string | null;
  isGreek: boolean;
  age: number | null;
  heightCm: number | null;
  foot: string | null;
  marketValue: string | null;
  contractEnds: string | null;
  photoUrl: string | null;
}

interface RawPlayer {
  number?: string;
  name: string;
  position?: string;
  country?: string;
  nationality?: string;
  height?: string | { cm?: string };
  age?: number | string;
  foot?: string;
  value?: string;
  contractEnds?: string;
  imageUrl?: string;
}

export function normalizeRoster(payload: unknown, sport: Sport): Player[] {
  if (!Array.isArray(payload) || !payload.length) throw new Error(`${sport} roster is empty`);
  return (payload as RawPlayer[]).map((p) => {
    const nationality = countryName(p.country || p.nationality);
    return {
      id: [sport, p.number, slug(p.name)].filter(Boolean).join('-'),
      sport,
      name: p.name,
      nameEl: GREEK_NAMES[slug(p.name)] ?? null,
      number: positive(p.number),
      position: positionGroup(p.position, sport),
      positionDetail: p.position || null,
      nationality,
      isGreek: /Greece/.test(nationality ?? ''),
      age: positive(p.age),
      heightCm: heightCm(p.height),
      foot: p.foot || null,
      marketValue: p.value || null,
      contractEnds: isoDate(p.contractEnds),
      photoUrl: p.imageUrl || null,
    };
  });
}

const regionNames = new Intl.DisplayNames('en', { type: 'region' });

/** The basketball source has flag emoji, which the web app's font cannot draw. */
function countryName(value: string | undefined): string | null {
  if (!value) return null;
  if (!/^\p{Regional_Indicator}{2}$/u.test(value)) return value;
  const code = [...value].map((c) => String.fromCharCode(c.codePointAt(0)! - 0x1f1e6 + 65)).join('');
  return regionNames.of(code) ?? code;
}

function positionGroup(position: string | undefined, sport: Sport): string | null {
  if (!position) return null;
  if (sport === 'basketball') return position.match(/[GFC]/)?.[0] ?? null;
  if (/keeper/i.test(position)) return 'GK';
  if (/back|defender|sweeper/i.test(position)) return 'DF';
  if (/midfield/i.test(position)) return 'MF';
  if (/winger|forward|striker/i.test(position)) return 'FW';
  return null;
}

function positive(value: string | number | undefined): number | null {
  const n = Number.parseInt(String(value), 10);
  return n >= 0 ? n : null;
}

function heightCm(height: RawPlayer['height']): number | null {
  if (typeof height === 'object') return positive(height.cm);
  const m = height?.match(/^(\d)[,.](\d{2})/);
  return m ? Number(m[1]! + m[2]!) : null;
}

function isoDate(dayFirst: string | undefined): string | null {
  const m = dayFirst?.match(/^(\d{2})\/(\d{2})\/(\d{4})$/);
  return m ? `${m[3]}-${m[2]}-${m[1]}` : null;
}

const slug = (s: string) =>
  s.normalize('NFD').replace(/\p{M}/gu, '').toLowerCase().replace(/[^\p{L}\d]+/gu, '-').replace(/^-|-$/g, '');
