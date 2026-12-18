import { ApiError, fetchUpstream } from './http.js';

const ALLOWED_HOSTS = new Set([
  'www.gazzetta.gr',
  'www.sdna.gr',
  'cdn.athletiko.gr',
  'www.athletiko.gr',
  'monobala.gr',
  'prasinoforos.gr',
  'img.a.transfermarkt.technology',
]);

const MAX_REDIRECTS = 3;

export function checkImageUrl(raw: string | null, base?: URL): URL {
  let url: URL;
  try {
    url = new URL(raw ?? '', base);
  } catch {
    throw new ApiError(400, 'bad_url', 'Parameter "url" must be an absolute URL');
  }
  if (url.protocol !== 'https:' || url.port || !ALLOWED_HOSTS.has(url.hostname)) {
    throw new ApiError(403, 'host_not_allowed', 'Images from this address are not allowed');
  }
  return url;
}

/** Redirects are followed by hand so each hop is checked against the allow-list. */
export async function fetchImage(raw: string | null): Promise<Response> {
  let url = checkImageUrl(raw);
  for (let hop = 0; hop <= MAX_REDIRECTS; hop += 1) {
    const res = await fetchUpstream(url, { redirect: 'manual' });
    const location = res.headers.get('location');
    if (res.status >= 300 && res.status < 400 && location) {
      await res.body?.cancel();
      url = checkImageUrl(location, url);
      continue;
    }
    const type = res.headers.get('content-type') ?? '';
    if (!res.ok || !type.startsWith('image/')) {
      await res.body?.cancel();
      throw new ApiError(res.status === 404 ? 404 : 502, 'image_unavailable', 'The image could not be loaded');
    }
    return new Response(res.body, {
      headers: {
        'Content-Type': type,
        'Access-Control-Allow-Origin': '*',
        'Cache-Control': 'public, max-age=86400, s-maxage=604800',
        // We serve these from the app's own origin, so an SVG must not be able to run scripts.
        'Content-Security-Policy': "default-src 'none'; style-src 'unsafe-inline'; sandbox",
        'X-Content-Type-Options': 'nosniff',
      },
    });
  }
  throw new ApiError(502, 'image_unavailable', 'Too many redirects');
}
