// Local stand-in for Vercel: `npm run dev`, then http://localhost:3000/api/news
import { createServer } from 'node:http';
import { Readable } from 'node:stream';
import type { ReadableStream } from 'node:stream/web';

const ROUTES = ['news', 'img', 'roster', 'games', 'standings', 'next-matches'];
const port = Number(process.env.PORT ?? 3000);

createServer(async (req, res) => {
  const url = new URL(req.url ?? '/', `http://localhost:${port}`);
  const route = ROUTES.find((r) => url.pathname === `/api/${r}`);
  if (!route) {
    res.writeHead(404).end();
    return;
  }
  const { GET } = (await import(`./api/${route}.js`)) as { GET: (r: Request) => Promise<Response> };
  const response = await GET(new Request(url));
  res.writeHead(response.status, Object.fromEntries(response.headers));
  if (response.body) Readable.fromWeb(response.body as ReadableStream).on('error', () => res.destroy()).pipe(res);
  else res.end();
}).listen(port, '127.0.0.1', () => console.log(`http://localhost:${port}/api/news`));
