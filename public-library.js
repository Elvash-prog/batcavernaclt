// Página pública da biblioteca (/c/<código>): só existe para quem ligou o link no app.
// Renderizada no servidor, sem JavaScript na página; os dados vêm de uma função pública
// do Supabase que devolve apenas campos de vitrine.
export const SUPABASE_URL = 'https://luoqlhgfmixvfqbfcdoc.supabase.co';
// A chave publicável (a mesma dos apps) vem da variável SUPABASE_PUBLISHABLE_KEY do Worker,
// configurada no painel da Cloudflare; sem ela a página responde 503.
export const TOKEN = /^\/c\/([0-9a-f]{32})\/?$/;

export const pageSecurity = {
  'Strict-Transport-Security': 'max-age=31536000',
  'X-Content-Type-Options': 'nosniff',
  'Referrer-Policy': 'no-referrer',
  'X-Frame-Options': 'DENY',
  'X-Robots-Tag': 'noindex, nofollow',
  'Cache-Control': 'no-store',
  'Content-Security-Policy': "default-src 'none'; style-src 'self'; font-src 'self'; img-src https: 'self'; object-src 'none'; base-uri 'none'; frame-ancestors 'none'; form-action 'none'",
};

const esc = v => String(v ?? '').replace(/[&<>"']/g, c => ({'&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;'}[c]));
/** Tira o emoji do começo ("🎮 Em Progresso" → "Em Progresso"). */
export const plain = v => { const s = String(v ?? '').trim(), out = s.replace(/^[^\p{L}\d]+\s*/u, '').trim(); return out || s; };
/** Só https; caminhos do TMDB viram URL completa; o resto é descartado. */
export function cover(value) {
  let u = String(value || '').trim();
  if (u.startsWith('//')) u = 'https:' + u;
  if (u.startsWith('http://')) u = 'https://' + u.slice(7);
  if (/^\/[^/]+\.(jpg|png|webp)$/i.test(u)) u = 'https://image.tmdb.org/t/p/w500' + u;
  return /^https:\/\/[^\s"'<>]+$/i.test(u) ? u : '';
}
export function section(item) {
  if ((item.categoria || 'jogos') === 'jogos') return 'jogos';
  const t = String(item.tipo || '').toLowerCase();
  return t.includes('anime') ? 'animes' : /s[ée]rie/.test(t) ? 'series' : 'filmes';
}
export function group(status) {
  const s = plain(status).toLowerCase();
  if (/progresso|assistindo|jogando/.test(s)) return 'Em andamento';
  if (/zerado|platina|100%|conclu|favorito/.test(s)) return 'Concluídos';
  if (/backlog|para assistir|quero/.test(s)) return 'Na fila';
  if (/pausado/.test(s)) return 'Pausados';
  if (/abandon/.test(s)) return 'Abandonados';
  return 'Outros';
}
const SECTIONS = [['jogos', 'Jogos'], ['filmes', 'Filmes'], ['series', 'Séries'], ['animes', 'Animes']];
const GROUPS = ['Em andamento', 'Concluídos', 'Na fila', 'Pausados', 'Abandonados', 'Outros'];
const hours = h => { const n = Number(h); return Number.isFinite(n) && n > 0 ? `${(Math.round(n * 10) / 10).toLocaleString('pt-BR')} h` : ''; };

function card(item) {
  const src = cover(item.capa), meta = [item.plataforma && plain(item.plataforma), item.ano, hours(item.horas)].filter(Boolean).join(' · ');
  const nota = item.nota ? plain(item.nota) : '';
  return `<li class="pl-card"><div class="pl-cover">${src ? `<img src="${esc(src)}" alt="" loading="lazy" decoding="async" referrerpolicy="no-referrer">` : ''}<span>${esc(String(item.nome || '').slice(0, 1).toUpperCase())}</span></div>`
    + `<div class="pl-body"><b>${esc(item.nome)}</b>${meta ? `<small>${esc(meta)}</small>` : ''}<em>${esc(plain(item.status))}</em>${nota ? `<small class="pl-note">${esc(nota)}</small>` : ''}</div></li>`;
}

export function renderPage(data) {
  const name = String(data?.nome || 'Coleção').slice(0, 80), items = Array.isArray(data?.itens) ? data.itens : [];
  const buckets = new Map(SECTIONS.map(([k]) => [k, []]));
  for (const item of items) if (item && item.nome) buckets.get(section(item)).push(item);
  const present = SECTIONS.filter(([k]) => buckets.get(k).length);
  const nav = present.length > 1 ? `<nav class="pl-nav" aria-label="Categorias">${present.map(([k, l]) => `<a href="#${k}">${l} <small>${buckets.get(k).length}</small></a>`).join('')}</nav>` : '';
  const body = present.length ? present.map(([k, label]) => {
    const rows = buckets.get(k), byGroup = new Map(GROUPS.map(g => [g, []]));
    for (const item of rows) byGroup.get(group(item.status)).push(item);
    return `<section id="${k}" class="pl-section"><h2>${label} <small>${rows.length}</small></h2>`
      + GROUPS.filter(g => byGroup.get(g).length).map(g => `<h3>${g} <small>${byGroup.get(g).length}</small></h3><ul class="pl-grid">${byGroup.get(g).map(card).join('')}</ul>`).join('')
      + '</section>';
  }).join('') : '<p class="pl-empty">Esta coleção ainda está vazia.</p>';
  return page(`Coleção de ${name}`, `<header class="pl-hero"><p class="pl-kicker">Coleção na Caverna dos CLTs</p><h1>${esc(name)}</h1><p>${items.length === 1 ? '1 título' : `${items.length.toLocaleString('pt-BR')} títulos`}</p>${nav}</header>${body}`);
}
export function notFoundPage() {
  return page('Coleção não encontrada', '<header class="pl-hero"><p class="pl-kicker">Coleção na Caverna dos CLTs</p><h1>Link indisponível</h1><p>Este link não existe ou foi desligado por quem o compartilhou.</p></header>');
}
function page(title, content) {
  return `<!doctype html><html lang="pt-BR"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><meta name="robots" content="noindex,nofollow"><meta name="referrer" content="no-referrer"><title>${esc(title)} — Caverna dos CLTs</title><link rel="stylesheet" href="/marketing/site.css"><link rel="stylesheet" href="/marketing/colecao.css"></head><body><header class="header"><div class="container header-inner"><a class="brand" href="/"><img src="/marketing/icon.png" width="32" height="32" alt=""><span>Caverna dos CLTs</span></a><a href="/">Conheça o app</a></div></header><main class="pl">${content}</main></body></html>`;
}

/** Busca a coleção pelo código; null quando o link não existe ou foi desligado. */
export async function fetchLibrary(token, publishable, fetchImpl = fetch) {
  if (!/^sb_publishable_[A-Za-z0-9_-]{10,}$/.test(String(publishable || ''))) throw new Error('missing publishable key');
  const response = await fetchImpl(`${SUPABASE_URL}/rest/v1/rpc/clt_public_library`, {
    method: 'POST',
    headers: {'Content-Type': 'application/json', apikey: publishable, Authorization: `Bearer ${publishable}`},
    body: JSON.stringify({p_token: token}),
  });
  if (!response.ok) throw new Error(`HTTP ${response.status}`);
  const data = await response.json();
  return data && typeof data === 'object' ? data : null;
}

export async function handlePublicLibrary(request, env, token, fetchImpl = fetch) {
  const html = (body, status) => new Response(request.method === 'HEAD' ? null : body, {status, headers: {...pageSecurity, 'Content-Type': 'text/html; charset=utf-8'}});
  if (env?.API_RATE_LIMITER) {
    const ip = request.headers.get('CF-Connecting-IP') || 'anon';
    const {success} = await env.API_RATE_LIMITER.limit({key: 'public-library:' + ip});
    if (!success) return html(page('Muitas visitas', '<header class="pl-hero"><h1>Muitas visitas agora</h1><p>Tente de novo em um minuto.</p></header>'), 429);
  }
  try {
    const data = await fetchLibrary(token, env?.SUPABASE_PUBLISHABLE_KEY, fetchImpl);
    return data ? html(renderPage(data), 200) : html(notFoundPage(), 404);
  } catch {
    return html(page('Indisponível', '<header class="pl-hero"><h1>Coleção indisponível</h1><p>Não foi possível carregar agora. Tente de novo em instantes.</p></header>'), 503);
  }
}
