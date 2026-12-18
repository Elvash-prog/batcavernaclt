import {test} from 'node:test';
import assert from 'node:assert/strict';
import worker from '../worker.js';
import {renderPage, handlePublicLibrary, cover, section, group, plain} from '../public-library.js';

const token='0a'.repeat(16);
const keyEnv={SUPABASE_PUBLISHABLE_KEY:'sb_publishable_'+'x'.repeat(20)};
const sample={nome:'Ana <script>',itens:[
 {nome:'Hades <b>II</b>',categoria:'jogos',status:'🎮 Em Progresso',nota:'⭐⭐⭐⭐⭐ Obra-prima',plataforma:'💻 PC',ano:2025,horas:18.5,capa:'https://cdn.example/x.jpg'},
 {nome:'Celeste',categoria:'jogos',status:'✅ Zerado',capa:'javascript:alert(1)'},
 {nome:'Duna',categoria:'filmes',tipo:'Filme',status:'⏳ Para Assistir',capa:'/abc.jpg'},
 {nome:'Frieren',categoria:'filmes',tipo:'Anime',status:'▶️ Assistindo'},
]};

test('render escapes text, drops unsafe covers and strips emoji labels',()=>{
  const html=renderPage(sample);
  assert.doesNotMatch(html,/<script>|<b>II<\/b>/);
  assert.match(html,/Ana &lt;script&gt;/);
  assert.doesNotMatch(html,/javascript:/);
  assert.match(html,/https:\/\/image\.tmdb\.org\/t\/p\/w500\/abc\.jpg/);
  assert.match(html,/Em Progresso/);assert.doesNotMatch(html,/🎮/);
  assert.match(html,/18,5 h/);
  assert.match(html,/id="jogos"/);assert.match(html,/id="animes"/);assert.doesNotMatch(html,/id="series"/);
  assert.match(html,/noindex/);assert.doesNotMatch(html,/<script/);
});
test('helpers',()=>{
  assert.equal(cover('http://a.b/c.png'),'https://a.b/c.png');assert.equal(cover('data:image/png;base64,xx'),'');
  assert.equal(section({categoria:'filmes',tipo:'Série'}),'series');assert.equal(section({}),'jogos');
  assert.equal(group('⏳ Para Assistir'),'Na fila');assert.equal(group('▶️ Assistindo'),'Em andamento');assert.equal(group('🏆 100% (Platina)'),'Concluídos');
  assert.equal(plain('💎 Lenda (GOTY)'),'Lenda (GOTY)');
});
test('worker routes /c/<código> and keeps other paths retired',async()=>{
  const calls=[];const fake=async(url,init)=>{calls.push(JSON.parse(init.body));return new Response('null',{status:200});};
  const missing=await handlePublicLibrary(new Request('https://x.test/c/'+token),keyEnv,token,fake);
  assert.equal(missing.status,404);assert.equal(calls[0].p_token,token);
  assert.equal(missing.headers.get('X-Robots-Tag'),'noindex, nofollow');assert.equal(missing.headers.get('Referrer-Policy'),'no-referrer');
  assert.equal(missing.headers.get('Cache-Control'),'no-store');
  const ok=await handlePublicLibrary(new Request('https://x.test/c/'+token),keyEnv,token,async()=>new Response(JSON.stringify(sample)));
  assert.equal(ok.status,200);assert.match(await ok.text(),/Celeste/);
  const down=await handlePublicLibrary(new Request('https://x.test/c/'+token),keyEnv,token,async()=>new Response('x',{status:500}));
  assert.equal(down.status,503);
  const limited=await handlePublicLibrary(new Request('https://x.test/c/'+token),{...keyEnv,API_RATE_LIMITER:{limit:async()=>({success:false})}},token,fake);
  assert.equal(limited.status,429);
  const nokey=await handlePublicLibrary(new Request('https://x.test/c/'+token),{},token,fake);
  assert.equal(nokey.status,503,'sem a variável da chave a página fica indisponível');
  const env={ASSETS:{async fetch(){return new Response('asset');}}};
  for(const path of ['/c/abc','/c/'+token.toUpperCase(),'/c/'+token+'/x'])assert.equal((await worker.fetch(new Request('https://x.test'+path),env)).status,410,path);
  assert.equal((await worker.fetch(new Request('https://x.test/c/'+token,{method:'POST'}),env)).status,410);
  assert.equal((await worker.fetch(new Request('https://x.test/marketing/colecao.css'),env)).status,200);
});
