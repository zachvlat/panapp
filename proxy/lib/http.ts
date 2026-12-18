export const UPSTREAM_TIMEOUT_MS = 10_000;

const USER_AGENT =
  'Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36';

/** CDN cache lifetimes, in seconds. */
export const CACHE = { news: 600, matches: 600, games: 3600, roster: 86_400 } as const;

/** A response missing one of its sources is cached briefly, so it heals quickly. */
const PARTIAL_CACHE = 60;

export class ApiError extends Error {
  constructor(
    readonly status: number,
    readonly code: string,
    message: string,
  ) {
    super(message);
  }
}

export async function fetchUpstream(url: string | URL, init: RequestInit = {}): Promise<Response> {
  return fetch(url, {
    ...init,
    headers: { 'User-Agent': USER_AGENT },
    signal: AbortSignal.timeout(UPSTREAM_TIMEOUT_MS),
  });
}

export async function fetchText(url: string): Promise<string> {
  const res = await fetchUpstream(url);
  if (!res.ok) throw new Error(`HTTP ${res.status} from ${url}`);
  return res.text();
}

export async function fetchJson(url: string): Promise<unknown> {
  return JSON.parse(await fetchText(url));
}

export function json(body: unknown, sMaxAge: number, complete = true): Response {
  return Response.json(body, {
    headers: {
      'Access-Control-Allow-Origin': '*',
      'Cache-Control': complete
        ? `public, s-maxage=${sMaxAge}, stale-while-revalidate=${Math.max(3600, sMaxAge)}`
        : `public, s-maxage=${PARTIAL_CACHE}`,
    },
  });
}

/** Wraps a handler so every failure leaves as `{ error: { code, message } }`. */
export function handler(fn: (url: URL) => Promise<Response>) {
  return async (request: Request): Promise<Response> => {
    try {
      return await fn(new URL(request.url, 'http://localhost'));
    } catch (err) {
      const known = err instanceof ApiError;
      if (!known) console.error(err);
      const { status, code, message } = known
        ? err
        : { status: 502, code: 'upstream_error', message: 'The data source is not available' };
      return Response.json(
        { error: { code, message } },
        { status, headers: { 'Access-Control-Allow-Origin': '*', 'Cache-Control': 'no-store' } },
      );
    }
  };
}

/** Runs one task per source. One failure is logged and skipped; if all fail, the request fails. */
export async function settleSources<S extends { id: string }, T>(
  sources: readonly S[],
  task: (source: S) => Promise<T>,
): Promise<{ results: { source: S; value: T | null }[]; complete: boolean }> {
  const settled = await Promise.allSettled(sources.map(task));
  const results = settled.map((r, i) => {
    const source = sources[i]!;
    if (r.status === 'rejected') console.error(`${source.id} failed:`, r.reason);
    return { source, value: r.status === 'fulfilled' ? r.value : null };
  });
  if (settled.every((r) => r.status === 'rejected')) {
    throw new ApiError(502, 'upstream_error', 'None of the data sources is available');
  }
  return { results, complete: settled.every((r) => r.status === 'fulfilled') };
}
