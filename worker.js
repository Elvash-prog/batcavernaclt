// Public presentation/downloads only. The Windows and Android apps use Supabase.
import {TOKEN, handlePublicLibrary} from './public-library.js';
const presentation = new Set(['/', '/index.html', '/privacidade', '/privacidade.html', '/regras', '/regras.html', '/marketing/privacy.css', '/marketing/colecao.css', '/marketing/site.css', '/marketing/site.js', '/marketing/og.jpg', '/marketing/icon.png', '/marketing/fonts/archivo.woff2', '/marketing/fonts/plex-mono-400.woff2', '/marketing/fonts/plex-mono-600.woff2']);
const security = {
  'Strict-Transport-Security': 'max-age=31536000',
  'X-Content-Type-Options': 'nosniff',
  'Referrer-Policy': 'strict-origin-when-cross-origin',
  'X-Frame-Options': 'DENY',
  'Content-Security-Policy': "default-src 'none'; script-src 'self'; style-src 'self'; font-src 'self'; img-src 'self'; connect-src 'none'; object-src 'none'; base-uri 'none'; frame-ancestors 'none'; form-action 'none'",
};
export default {
  async fetch(request, env) {
    const url = new URL(request.url);
    if (url.protocol === 'http:') {
      url.protocol = 'https:';
      return new Response(null, {status: 308, headers: {...security, Location: url.toString()}});
    }
    // Coleção compartilhada pelo app (/c/<código>): só GET/HEAD; o resto segue a regra geral.
    const shared = TOKEN.exec(url.pathname);
    if (shared && ['GET', 'HEAD'].includes(request.method)) return handlePublicLibrary(request, env, shared[1]);
    if (!['GET', 'HEAD'].includes(request.method) || !presentation.has(url.pathname)) {
      return new Response(request.method === 'HEAD' ? null : 'O acesso à conta está disponível nos aplicativos Windows e Android. Conheça o programa na página inicial.', {
        status: 410, headers: {...security, 'Content-Type': 'text/plain; charset=utf-8', 'Cache-Control': 'no-store'},
      });
    }
    const assetUrl = new URL(request.url);
    if (assetUrl.pathname === '/') assetUrl.pathname = '/index.html';
    if (assetUrl.pathname === '/privacidade') assetUrl.pathname = '/privacidade.html';
    if (assetUrl.pathname === '/regras') assetUrl.pathname = '/regras.html';
    const asset = await env.ASSETS.fetch(new Request(assetUrl, request));
    const headers = new Headers(asset.headers);
    for (const [name, value] of Object.entries(security)) headers.set(name, value);
    headers.set('Cache-Control', /\.(jpg|woff2)$/.test(url.pathname) ? 'public, max-age=86400' : 'no-cache');
    return new Response(request.method === 'HEAD' ? null : asset.body, {status: asset.status, headers});
  },
};
