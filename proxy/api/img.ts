import { handler } from '../lib/http.js';
import { fetchImage } from '../lib/image.js';

export const GET = handler((url) => fetchImage(url.searchParams.get('url')));
