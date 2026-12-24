import {test} from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import vm from 'node:vm';
const read = path => fs.readFileSync(new URL('../'+path, import.meta.url), 'utf8');

test('logout mostra falha de revogação e só abre login após sucesso', async () => {
  const script=read('src/app.js');
  const handler=script.match(/\$\('#logoutButton'\)\?\.addEventListener\('click',(async\(\)=>\{try\{await api\.logout\(\);showLogin\(\)\}catch\(err\)\{toast\(failure\(err\)\)\}\})\)/)?.[1];
  assert.ok(handler,'logout precisa tratar falha de rede');
  for(const rejected of [false,true]){
    const events=[];
    const run=vm.runInNewContext('('+handler+')',{
      api:{logout:async()=>{events.push('revoke');if(rejected)throw Error('offline')}},
      showLogin:()=>events.push('login'),failure:e=>e.message,toast:text=>events.push(text)
    });
    await run();
    assert.deepEqual(events,rejected?['revoke','offline']:['revoke','login']);
  }
});

test('desktop e APK só apagam credenciais após revogação confirmada', () => {
  const rust=read('src-tauri/src/main.rs');
  const logout=rust.slice(rust.indexOf('async fn logout('),rust.indexOf('async fn dashboard('));
  assert.match(logout,/revoke_session\(&state.client,&session.access_token,"local"\)\.await\?;[\s\S]*clear_keyring\(\)/);
  const password=rust.slice(rust.indexOf('async fn change_password('),rust.indexOf('struct EmailInput'));
  assert.match(password,/current_password/);
  assert.doesNotMatch(password,/password_session\(/);
  assert.match(password,/revoke_session\(&state.client,&session.access_token,"others"\)/);
  const android=fs.readFileSync(new URL('../../android-native/app/src/main/java/dev/gamersclt/batcaverna/nativeapp/SupabaseAuthClient.java',import.meta.url),'utf8');
  assert.match(android,/synchronized\(AuthSession.class\)[\s\S]*AuthRevocation.revoke\(config\[0\],config\[1\],token,"local"\);\s*SessionPreferences.get\(context\).edit\(\).clear\(\).apply\(\)/);
  assert.match(read('src-tauri/src/native_auth.rs'),/logout\?scope=global/);
});

test('interface desktop é própria e não carrega o site', () => {
  const html = fs.readFileSync(new URL('../index.html', import.meta.url),'utf8'),shell=read('src/AppShell.tsx');
  assert.match(shell, /BATCAVERNA DOS CLTs/);
  assert.match(shell, /\['library','▦','Biblioteca'\]/);
  assert.doesNotMatch(html, /iframe|workers\.dev|config\.js/i);
});

test('login e aplicativo respeitam o estado oculto', () => {
  const html = read('src/main.tsx');
  const css = read('src/visibility.css');
  assert.match(html, /import '\.\/visibility\.css'/);
  assert.match(html, /import '\.\/phase03\.css'/);
  assert.match(css, /\[hidden\]\s*\{\s*display\s*:\s*none\s*!important\s*;?\s*\}/i);
});

test('camada visual profissional preserva temas, foco acessível e movimento reduzido', () => {
  const shell=read('src/main.tsx'),css=read('src/professional.css');
  assert.match(shell,/import '\.\/professional\.css'/);
  assert.match(css,/color-mix\(in srgb, var\(--accent\)/);
  assert.match(css,/\.reference-ui button:focus-visible/);
  assert.match(css,/@media \(prefers-reduced-motion: reduce\)/);
  assert.match(css,/\.reference-ui \.sidebar nav button\.active/);
  assert.match(css,/\.reference-ui \.complete-profile/);
  assert.match(css,/::-webkit-progress-value/);
});

test('início Neon Underground mantém conteúdo real e cards responsivos', () => {
  const shell=read('src/main.tsx'),script=read('src/reference.js'),css=read('src/cavern-home.css');
  assert.match(shell,/import '\.\/cavern-home\.css'/);
  assert.match(script,/classList\.add\('reference-home','cavern-home'\)/);
  assert.match(script,/createHomeAchievementProgress/);
  assert.match(script,/Recomendados para você/);
  assert.match(script,/Continuar jogando/);
  assert.match(css,/grid-template-columns:\s*minmax\(0, 1fr\) clamp\(280px, 20vw, 330px\)/);
  assert.match(css,/object-fit:\s*cover/);
  assert.match(css,/@media \(max-width: 1120px\)/);
  assert.match(css,/@media \(prefers-reduced-motion: reduce\)/);
});

test('cards preservam formato vertical ou horizontal e tamanho definido em Aparência', () => {
  const home=read('src/cavern-home.css'),library=read('src/cavern-library.css'),alignment=read('src/alignment.css');
  for(const css of [home,library]){
    assert.match(css,/var\(--reference-card-width,\s*300px\)/);
    assert.match(css,/data-card-format="poster"[\s\S]*?aspect-ratio:\s*2\s*\/\s*3/);
    assert.match(css,/data-card-format="landscape"[\s\S]*?aspect-ratio:\s*16\s*\/\s*9/);
  }
  assert.doesNotMatch(home,/nth-child\(n \+\s*[35]\)\s*\{\s*display:\s*none/);
  assert.match(alignment,/var\(--reference-card-width,\s*300px\)/);
});

test('biblioteca cinematográfica separa o tema e preenche capas horizontais', () => {
  const shell=read('src/main.tsx'),script=read('src/reference.js'),css=read('src/cavern-library.css');
  assert.match(shell,/import '\.\/cavern-library\.css'/);
  assert.match(script,/classList\.add\('cavern-library'\)/);
  assert.match(css,/\.cavern-library \.collection-overview/);
  assert.match(css,/aspect-ratio:\s*16 \/ 9/);
  assert.match(css,/object-fit:\s*cover/);
  assert.match(css,/@media \(max-width: 850px\)/);
});

test('perfil Neon Underground preserva capa, progressão e responsividade', () => {
  const shell=read('src/main.tsx'),script=read('src/alignment.js'),css=read('src/cavern-profile.css');
  assert.match(shell,/import '\.\/cavern-profile\.css'/);
  assert.match(script,/classList\.add\('cavern-profile'\)/);
  assert.match(css,/\.cavern-profile \.complete-profile::after/);
  assert.match(css,/background-size:\s*cover/);
  assert.match(css,/\.cavern-profile \.level-card progress/);
  assert.match(css,/\.cavern-profile \.achievement\.earned/);
  assert.match(css,/@media \(max-width: 620px\)/);
});

test('central social compartilha o visual entre Amigos e Chat', () => {
  const shell=read('src/main.tsx'),script=read('src/reference.js'),css=read('src/cavern-social.css');
  assert.match(shell,/import '\.\/cavern-social\.css'/);
  assert.match(script,/classList\.add\('reference-friends'\)/);
  assert.match(script,/classList\.add\('reference-chat-page'\)/);
  assert.match(css,/\.reference-friends \.friends-heading/);
  assert.match(css,/\.reference-chat-page \.modern-chat/);
  assert.match(css,/\.reference-chat-page \.chat-compose-panel/);
  assert.match(css,/\.reference-friends \.search-people/);
  assert.match(css,/@media \(max-width: 820px\)/);
});

test('Comunidade Neon Underground preserva publicação, reações e comentários', () => {
  const shell=read('src/main.tsx'),alignment=read('src/alignment.js'),css=read('src/cavern-community.css');
  assert.match(shell,/import '\.\/cavern-community\.css'/);
  assert.match(alignment,/community-reference-layout/);
  assert.match(css,/\.community-reference-center \.composer/);
  assert.match(css,/\.community-reference-center \.post-actions/);
  assert.match(css,/form\[data-comment\]/);
  assert.match(css,/\.community-reference-right > article/);
  assert.match(css,/@media \(max-width: 900px\)/);
});

test('desktop 0.17.38 integra RetroAchievements, IGDB e perfis de amigos', () => {
  const shell=read('src/main.tsx'),retro=read('src/retro.js'),rust=read('src-tauri/src/main.rs'),edge=read('../supabase/functions/bright-api/index.ts'),sql=read('../supabase/patch-1.47-retro-social.sql');
  assert.match(shell,/Integração RetroAchievements/);
  assert.match(retro,/dataset\.discoverKind='retro'/);
  assert.match(retro,/dataset\.discoverKind='steam'/);
  assert.match(retro,/dataset\.discoverKind='steam'/);
  assert.match(retro,/dataset\.discoverKind='retro'/);
  assert.match(retro,/nav\?\.querySelector\('\[data-view="discover"\]'\)/);
  assert.match(retro,/retroachievements_user\|\|profile\?\.retroachievements_ulid/);
  assert.match(retro,/provider:'igdb'/);
  assert.match(retro,/data-retro-detail/);
  assert.match(retro,/aria-modal/);
  assert.match(retro,/retro-achievements-overlay/);
  assert.match(retro,/data-profile-section="retro"/);
  assert.match(retro,/readOnly:true/);
  assert.match(retro,/link_retroachievements/);
  assert.match(retro,/raPerfil/);
  assert.match(retro,/raJogos/);
  assert.match(retro,/raConquistas/);
  assert.match(retro,/Jogados recentemente/);
  assert.match(retro,/Tentar novamente/);
  assert.match(retro,/RetroAchievements conectado/);
  assert.match(retro,/settingsNav\.querySelector\('\[data-settings-tab="integrations"\]'\)/);
  assert.match(retro,/panel\.insertAdjacentHTML\('beforeend',markup\)/);
  assert.doesNotMatch(retro,/RETROACHIEVEMENTS_KEY/);
  assert.match(rust,/async fn link_retroachievements/);
  assert.match(rust,/retroachievements_ulid/);
  assert.match(rust,/"retroachievements_user","retroachievements_ulid"/);
  assert.match(edge,/Deno\.env\.get\("RETROACHIEVEMENTS_KEY"\)/);
  assert.match(edge,/function raMedia/);
  assert.match(edge,/API_GetUserCompletionProgress\.php/);
  assert.match(edge,/API_GetGameInfoAndUserProgress\.php/);
  assert.match(sql,/retroachievements_user/);
  assert.match(sql,/retroachievements_ulid/);
  assert.match(sql,/clt_private\.friends\(auth\.uid\(\),p_perfil_id\)/);
  assert.match(sql,/grant execute on function public\.perfil_detalhes_autorizado\(uuid\) to authenticated/);
});

test('layout conceitual separa mídias, remove atalhos redundantes e usa capas verticais na Steam', () => {
  const shell=read('src/cavern-shell.js'),css=read('src/cavern-shell.css'),redesign=read('src/redesign.js');
  const mainNavigation=shell.match(/const main=\[([\s\S]*?)\];\n const more=/)?.[1]||'';
  const extraNavigation=shell.match(/const more=\[([\s\S]*?)\];\n const button=/)?.[1]||'';
  assert.doesNotMatch(mainNavigation,/\['friends','Amigos'/);
  assert.doesNotMatch(mainNavigation,/\['chat','Chat'/);
  assert.doesNotMatch(mainNavigation,/\['profile','Perfil'/);
  assert.match(mainNavigation,/\['anime','Animes'/);
  assert.match(mainNavigation,/\['media','Filmes e Séries'/);
  assert.match(mainNavigation,/\['achievements','Conquistas','trophy'\]/);
  assert.doesNotMatch(extraNavigation,/\['statistics','Estatísticas'/);
  assert.doesNotMatch(shell,/rail-all/);
  assert.match(redesign,/library_600x900\.jpg/);
  assert.match(redesign,/steam-portrait-library/);
  assert.match(css,/0\.17\.35 — linguagem visual unificada/);
  assert.match(css,/\.steam-portrait-library \.steam-library-grid/);
  assert.match(css,/\.library-toolbar:has\(\.media-kind-tabs\)/);
  assert.doesNotMatch(extraNavigation,/Jogos grátis/);
  assert.match(css,/> main > \.topbar \{ display: none/);
});

test('desktop mostra atualizações e detalhes do Retro em diálogos próprios e acessíveis', () => {
  const app=read('src/app.js'),retro=read('src/retro.js'),css=read('src/cavern-library.css');
  const updateFlow=app.slice(app.indexOf('async function checkForUpdates'),app.indexOf('\nfunction openPassword'));
  assert.doesNotMatch(updateFlow,/confirm\s*\(/);
  assert.match(app,/confirmUpdate\(update\)/);
  assert.match(app,/update-confirm-modal/);
  assert.match(app,/window\.batcavernaPopup/);
  assert.match(read('src/redesign.js'),/window\.batcavernaPopup=popup/);
  assert.match(read('src/redesign.js'),/window\.batcavernaOpenDetails=.*openDetails/);
  assert.match(app,/data-update-install/);
  assert.match(retro,/Carregando conquistas/);
  assert.match(retro,/Não foi possível carregar as conquistas/);
  assert.match(retro,/data-retry/);
  assert.match(css,/data-card-format="poster"\] \.retro-library-grid/);
  assert.match(css,/data-card-format="landscape"\] \.retro-library-grid/);
  assert.match(css,/#toast\{z-index:250\}/);
});

test('instalador NSIS usa identidade BatCaverna (nome técnico) e atalhos por usuário em português', () => {
  const config=JSON.parse(read('src-tauri/tauri.conf.json')),nsis=config.bundle.windows.nsis;
  assert.equal(nsis.installMode,'currentUser');
  assert.equal(nsis.languages[0],'PortugueseBR');
  assert.equal(nsis.displayLanguageSelector,false);
  assert.equal(nsis.startMenuFolder,'BatCaverna CLT');
  // Faixa lateral 164x314 e cabeçalho 150x57 com a marca (BMP 24 bits, como o NSIS exige).
  for(const [key,w,h] of [['sidebarImage',164,314],['headerImage',150,57]]){const bmp=fs.readFileSync(new URL('../src-tauri/'+nsis[key],import.meta.url));assert.equal(bmp.subarray(0,2).toString(),'BM',key);assert.equal(bmp.readInt32LE(18),w,key);assert.equal(Math.abs(bmp.readInt32LE(22)),h,key);assert.equal(bmp.readUInt16LE(28),24,key);}
  const ico=fs.readFileSync(new URL('../src-tauri/'+nsis.installerIcon,import.meta.url));assert.equal(ico.readUInt16LE(2),1);

});

test('capas escolhidas manualmente permanecem fixas e ofertas preservam imagens oficiais', () => {
  const app=read('src/app.js'),redesign=read('src/redesign.js'),refinement=read('src/refinement.js'),reference=read('src/reference.js');
  assert.match(app,/function isPinnedCover\(value\)/);
  const pin=vm.runInNewContext('('+app.match(/function isPinnedCover\(value\)\{[^\n]+/)[0]+')',{coverUrl:value=>String(value||'').startsWith('https://')?value:''});
  for(const url of ['https://images.igdb.com/igdb/image/upload/t_cover_big/a.jpg','https://cdn2.steamgriddb.com/grid/a.png','https://example.test/custom.jpg'])assert.equal(pin(url),true);
  assert.equal(pin(''),false);
  assert.match(redesign,/image\.dataset\.steamAppid&&!image\.dataset\.cover/);
  assert.match(refinement,/genericGameCover/);
  assert.match(refinement,/!isPinnedCover\(url\)/);
  assert.match(reference,/if\(isPinnedCover\(url\)\)continue/);
  assert.match(app,/\$\{cover\?'':'data-auto-format="1"'\}/);
});

test('carregamento usa capas persistidas e Steam CDN antes de consultar catálogos', () => {
  const refinement=read('src/refinement.js');
  const chooser=refinement.slice(refinement.indexOf('async function chooseCover'),refinement.indexOf('const pendingCovers'));
  assert.ok(chooser.indexOf('shared.cloudflare.steamstatic.com')<chooser.indexOf('batchGridCover'));
  assert.doesNotMatch(chooser,/op:'capas'/);
  assert.doesNotMatch(refinement,/else if\(!game&&name&&year/);
  assert.match(refinement,/else if\(url\)\{coverMetric\('direct'\);setSource\(url\)\}/);
});

test('capas ausentes são agrupadas, priorizadas e observáveis no diagnóstico', () => {
  const app=read('src/app.js'),refinement=read('src/refinement.js');
  assert.match(app,/queueCover\(work,priority=0\)/);
  assert.match(app,/b\.priority-a\.priority/);
  assert.match(refinement,/batch\.rows\.splice\(0,20\)/);
  assert.match(refinement,/op:'capas',nomes:rows\.map/);
  assert.match(refinement,/stage:'COVER_PIPELINE'/);
  assert.match(refinement,/Capa cancelada/);
});

test('desktop 0.17.77 mantém capas públicas no disco e repara somente falhas', () => {
  const refinement=read('src/refinement.js'),cache=read('src-tauri/src/catalog_disk_cache.rs'),rust=read('src-tauri/src/main.rs');
  assert.match(cache,/const TTL:u64=30\*24\*3600/);
  assert.match(cache,/public-covers-v2/);
  for(const host of ['cdn2.steamgriddb.com','shared.cloudflare.steamstatic.com','image.tmdb.org','s4.anilist.co'])assert.match(cache,new RegExp(host.replaceAll('.','\\.')));
  assert.match(cache,/private_or_ambiguous_media_never_cached/);
  assert.match(rust,/catalog_disk_cache::write\(&root,&url,&data\)/);
  assert.match(refinement,/id='repairCovers'/);
  assert.match(refinement,/!isPinnedCover\(item\.capa\)/);
  assert.match(refinement,/progressiveObserver=new IntersectionObserver/);
});

test('login informa andamento e nunca falha silenciosamente', () => {
  const html = read('src/AppShell.tsx');
  const script = read('src/app.js');
  assert.match(html, /data-idle-label="Entrar"/);
  assert.match(script, /Entrando…/);
  assert.match(script, /failureMessage\(failure\)/);
  assert.match(script, /new FormData\(form\)/);
});

test('tela de login não apresenta referência à versão desktop', () => {
  const html = read('src/AppShell.tsx');
  const login = html.match(/<section id="loginScreen"[\s\S]*?<\/section>/)?.[0] || '';
  assert.doesNotMatch(login, /Windows|desktop|aplicativo instalado/i);
});

test('renderer usa somente comandos Tauri', () => {
  const script = read('src/app.js');
  new vm.Script(script);
  assert.match(script, /call\('dashboard'\)/);
  assert.match(script, /call\('library'/);
  assert.match(script, /call\('chat_messages'/);
  assert.match(script, /call\('save_item'/);
  assert.match(script, /call\('toggle_like'/);
  assert.match(script, /command!=='cover_image'/);
  assert.match(script, /if\(!url\)\{n\.src='icon\.png'/);
  assert.match(script, /stage:'SLOW_VIEW'/);
  assert.match(script, /stage:'SLOW_COMMAND'/);
  assert.match(script, /now-last>=60000/);
  assert.match(read('src/refinement.js'), /COVER_RETRY_MS=300000/);
  assert.doesNotMatch(script, /fetch\(|workers\.dev|supabase\.co/);
});

test('Rust usa Supabase também para o catálogo e mídia', () => {
  const rust = read('src-tauri/src/main.rs');
  assert.match(rust, /\.supabase\.co/);
  assert.match(rust, /email_login_por_usuario/);
  assert.doesNotMatch(rust, /WebviewUrl::External/);
  assert.match(rust, /CATALOG_ORIGIN}\/api\/catalog/);
  assert.match(rust, /WebviewUrl::App/);
  assert.match(rust, /timeout\(Duration::from_secs\(25\)\)/);
  assert.match(rust, /send_message/);
  assert.match(rust, /respond_friend_invite/);
});

test('login por usuário usa função segura do Supabase', () => {
  const edge = fs.readFileSync(new URL('../../supabase/functions/login-username/index.ts', import.meta.url), 'utf8');
  const rust = read('src-tauri/src/main.rs');
  assert.match(edge, /backendKeys/);
  assert.match(edge, /SB_SERVICE = apiKeys\.secretKey/);
  assert.doesNotMatch(edge, /SUPABASE_SERVICE_ROLE_KEY/);
  assert.match(edge, /email_login_por_usuario/);
  assert.match(rust, /\/functions\/v1\/login-username/);
  assert.doesNotMatch(rust, /service_role/);
});

test('versão 0.4 inclui autenticação completa e perfil', () => {
  const html=read('src/AppShell.tsx'),script=read('src/app.js'),rust=read('src-tauri/src/main.rs');
  assert.match(html,/id="registerForm"/);
  assert.match(html,/id="recoverForm"/);
  assert.match(html,/\['profile','◎','Meu perfil'\]/);
  assert.match(script,/call\('register'/);
  assert.match(script,/call\('recover_password'/);
  assert.match(rust,/async fn update_profile/);
});

test('chat é limitado à área útil e mantém o compositor na grade', () => {
  const css=read('src/styles.css');
  assert.match(css,/\.content\{[^}]*min-height:0[^}]*overflow:auto/);
  assert.match(css,/\.chat-layout\{[^}]*height:100%[^}]*min-height:0/);
  assert.match(css,/\.conversation\{[^}]*grid-template-rows:auto minmax\(0,1fr\) auto/);
});

test('feed renderiza mídia e catálogo usa Supabase', () => {
  const script=read('src/app.js'),rust=read('src-tauri/src/main.rs');
  assert.match(script,/Foto ou vídeo/);
  assert.match(script,/data-private-src/);
  assert.doesNotMatch(script,/op:'gratis'/);
  assert.match(rust,/functions\/v1\/media-upload/);
  assert.match(rust,/functions\/v1\/bright-api/);
});

function rendererHelpers(){const source=read('src/app.js').split("$('#mainNav').onclick")[0];const ctx={window:{},document:{},URL,URLSearchParams,Date,Intl,Map,console};vm.createContext(ctx);vm.runInContext(read('src/screen-cache.js'),ctx);ctx.window.createScreenCache=ctx.createScreenCache;vm.runInContext(source,ctx);return ctx}
test('categoriza os status existentes sem misturar platinas e zerados',()=>{const c=rendererHelpers();for(const [input,expected] of [['🏆 100% (Platina)','platinum'],['🎮 Em Progresso','progress'],['✅ Zerado','finished'],['✅ Assistido','finished'],['🟦 Biblioteca Steam','steam'],['⏸️ Pausado','paused'],['⭐ Favorito','favorite']])assert.equal(c.normalizedStatus(input),expected)});
test('estatísticas usam data de conclusão e horas reais sem inventar meses',()=>{const c=rendererHelpers(),today=new Date().toISOString().slice(0,10),rows=[{categoria:'jogos',status:'🏆 Platina',horas:12,data:today},{categoria:'filmes',tipo:'anime',status:'✅ Concluído'},{categoria:'jogos',status:'Backlog',horas:3}];const s=c.statsFromRows(rows);assert.equal(s.total,3);assert.equal(s.concluidos,2);assert.equal(s.horas,15);assert.equal(s.animes,1);assert.equal(s.sem_data,1);assert.equal(s.months.reduce((a,m)=>a+m.jogos+m.midias,0),1)});
test('banner preserva posição e zoom no formato usado pelo site',()=>{const c=rendererHelpers();const url=c.bannerSave('https://example.com/banner.jpg',20,80,150),data=c.bannerData(url);assert.equal(data.url,'https://example.com/banner.jpg');assert.equal(data.x,20);assert.equal(data.y,80);assert.equal(data.z,150);assert.equal(c.coverUrl('/poster.jpg'),'https://image.tmdb.org/t/p/w500/poster.jpg')});

test('conquistas usam os mesmos 32 critérios do site com a biblioteca do perfil',()=>{
 const script=read('src/redesign.js'),start=script.indexOf('function siteAchievements('),end=script.indexOf('function cltTitle(',start),ctx={Set};vm.createContext(ctx);vm.runInContext(script.slice(start,end),ctx);
 const empty=ctx.siteAchievements([],[],[],0,0,0);assert.equal(empty.length,32);assert.equal(empty.filter(a=>a[3]).length,0);
 const games=Array.from({length:25},(_,i)=>({nome:'Jogo '+i,nota:9,plataforma:'PC',generos:'Ação',status:'Zerado',conquistas:i<5?100:0}));const result=ctx.siteAchievements(games,games,[],1000,25,5);assert.equal(result.find(a=>a[1]==='Mil horas')[3],true);assert.equal(result.find(a=>a[1]==='Biblioteca lendária')[3],false);assert.equal(result.find(a=>a[1]==='Caçador de 100%')[3],true);
});
test('SQL do desktop restringe limpeza à conta e personalização às amizades',()=>{
 const sql=fs.readFileSync(new URL('../../supabase/patch-1.44-desktop-0.6.sql',import.meta.url),'utf8');assert.match(sql,/delete from public\.notificacoes where destinatario_id=auth\.uid\(\)/i);assert.match(sql,/u=p_id or clt_private\.friends\(u,p_id\)/i);assert.doesNotMatch(sql,/disable row level security|grant.*to anon/i);assert.match(sql,/alter publication supabase_realtime add table/);
});


test('gêneros preservam listas da API e convertem campos do editor para arrays',()=>{
 const source=read('src/app.js').match(/function normalizeGenres\(value\)\{[^\n]+/)[0];
 const parse=vm.runInNewContext('('+source+')');
 assert.deepEqual(JSON.parse(JSON.stringify(parse('Ação • Aventura • RPG • Ação'))),['Ação','Aventura','RPG']);
 assert.deepEqual(JSON.parse(JSON.stringify(parse([{description:'Ação'},{name:'RPG'}]))),['Ação','RPG']);
 assert.deepEqual(JSON.parse(JSON.stringify(parse(null))),[]);
});


test('histórico mantém datas de calendário sem deslocamento de fuso',()=>{
 const source=read('src/reference.js').match(/function referenceDate\(value\)\{[^\n]+/)[0];
 const format=vm.runInNewContext('('+source+')',{date:()=> 'timestamp formatado'});
 assert.equal(format('2026-10-11'),'11/10/2026');
 assert.equal(format('2026-10-11T20:00:00Z'),'timestamp formatado');
});


test('fundo global vincula a conta Elvash ao UUID e impede acesso direto',()=>{const sql=fs.readFileSync(new URL('../../supabase/patch-1.45-desktop-0.9.sql',import.meta.url),'utf8');assert.match(sql,/insert into public.clt_launcher_admins\(user_id\) values\(owner_id\)/);assert.match(sql,/revoke all on public.clt_launcher_admins from anon, authenticated/);assert.match(sql,/user_id=auth.uid\(\)/);assert.match(sql,/if not public.clt_launcher_can_edit\(\)/);assert.match(sql,/grant execute on function public.clt_launcher_public\(\) to anon,authenticated/);});

test('detalhes não confundem sequências, edições ou remakes',()=>{
 const source=read('src/app.js'),start=source.indexOf('function catalogTitleKey'),end=source.indexOf('async function searchCatalog',start),context=vm.createContext({});vm.runInContext(source.slice(start,end),context);
 const match=(rows,item)=>context.matchCatalogTitle(rows,item);
 assert.equal(match([{id:1,name:'Dark Souls II'},{id:2,name:'Dark Souls III'}],{nome:'Dark Souls III'}).id,2);
 assert.equal(match([{id:1,name:'Dark Souls III Deluxe Edition'}],{nome:'Dark Souls III'}),null);
 assert.equal(match([{id:1,title:'Duna',release_date:'1984-01-01'},{id:2,title:'Duna',release_date:'2021-01-01'}],{nome:'Duna',ano:2021}).id,2);
 assert.equal(match([{id:1,title:'Duna'},{id:2,title:'Duna'}],{nome:'Duna'}),null);
 assert.equal(match([{id:1,title:{english:'Anime de teste'}}],{nome:'Anime de teste'}).id,1);
});

test('desktop 0.10 expõe os recursos compartilhados do site e do APK',()=>{
 const html=read('src/main.tsx'),journey=read('src/journey.js'),rust=read('src-tauri/src/v06.rs'),css=read('src/journey.css');
 new vm.Script(journey);
 assert.match(html,/journey\.css/);assert.match(html,/journey\.js/);
 for(const action of ['lists','recommendations','preferences','save_preferences'])assert.match(rust,new RegExp('"'+action+'"'));
 for(const action of ['stats','progress','save_progress','next_episode','next_season'])assert.match(rust,new RegExp('"'+action+'"'));
 for(const view of ['lists','recommendations','statistics','preferences'])assert.match(journey,new RegExp("view==='"+view+"'"));
 assert.match(journey,/bc-desktop-draft:/);assert.match(journey,/batcaverna:item-details/);
 assert.match(css,/\.sidebar-account/);assert.match(css,/\.statistics-layout/);assert.doesNotMatch(journey,/fetch\(/);
});

test('desktop 0.11 alinha perfil, biblioteca, comunidade, chat e presença',()=>{
 const html=read('src/main.tsx'),script=read('src/alignment.js'),css=read('src/alignment.css'),rust=read('src-tauri/src/main.rs'),realtime=read('src-tauri/src/v06.rs');
 new vm.Script(script);
 assert.match(html,/alignment\.css/);assert.match(html,/alignment\.js/);
 assert.doesNotMatch(script,/category-library-card|renderCollectionHub|initialPatchNotes|Novidades da versão/);assert.match(script,/friends-compact/);assert.match(script,/community-reference-layout/);assert.match(script,/data-account-status/);assert.match(script,/unifiedAddFriend/);
 assert.match(script,/data-profile-section="library"/);assert.match(script,/state\.settingsTab!==['"]appearance['"]/);
 assert.match(css,/grid-template-columns:\s*210px minmax\(420px,\s*760px\) 260px/);assert.match(css,/grid-template-columns:\s*230px minmax\(0,\s*1fr\)\s*!important/);
 const chatQuery=rust.match(/async fn chat_messages[\s\S]*?(?=async fn send_message)/)?.[0]||'';
 assert.doesNotMatch(chatQuery,/select=[^"\n]*updated_at/);assert.match(chatQuery,/created_at,lida/);
 assert.match(realtime,/interval\(Duration::from_secs\(5\)\)/);
});

test('desktop 0.12.1 envia indicação da biblioteca e mantém atividades à direita',()=>{
 const journey=read('src/journey.js'),css=read('src/catalog-library.css');
 const sql=fs.readFileSync(new URL('../../supabase/ativar-desktop-0.12.1.sql',import.meta.url),'utf8');
 assert.match(journey,/item_name:selected\.nome/);
 assert.match(journey,/item_category:selected\.categoria/);
 assert.match(journey,/Atualize a biblioteca e escolha o título novamente/);
 assert.match(sql,/i\.user_id=u and lower\(trim\(i\.nome\)\)=lower\(trim\(p_data->>'item_name'\)\)/);
 assert.match(sql,/referencia_id,read\) values\(target,'friend_recommendation',[\s\S]*?,r\.id,false\)/);
 assert.doesNotMatch(sql,/r\.id::text,false/);
 assert.match(css,/dashboard-columns>\.hero-activity\{grid-column:2;justify-self:end/);
 assert.match(css,/@media\(max-width:1050px\)\{\.reference-ui \.reference-home>\.dashboard-columns>\.hero-activity\{grid-column:1/);
});

test('desktop 0.13 usa React e respeita redução de movimento',()=>{
 const main=read('src/main.tsx'),shell=read('src/AppShell.tsx'),motion=read('src/react-motion.css');
 const config=fs.readFileSync(new URL('../vite.config.ts',import.meta.url),'utf8');
 const tauri=JSON.parse(read('src-tauri/tauri.conf.json'));
 assert.match(main,/createRoot/);assert.match(main,/flushSync\(\(\)=>root\.render/);assert.match(main,/void start\(\)/);
 assert.match(read('src/app.js'),/batcaverna:legacy-ready/);
 assert.match(main,/dispatchEvent\(new Event\('batcaverna:legacy-ready'\)\)/);
 assert.doesNotMatch(shell,/MutationObserver|button-pop/);assert.match(read('src/navigation-feedback.js'),/createNavigationMotion/);
 assert.match(motion,/@media\(prefers-reduced-motion:reduce\)/);
 assert.match(motion,/@keyframes dialog-in/);assert.match(config,/@vitejs\/plugin-react/);
 assert.equal(tauri.build.frontendDist,'../dist');assert.equal(tauri.version,JSON.parse(read('package.json')).version);
});

test('desktop 0.13.1 diagnostica a etapa de boot e valida o bundle do instalador',()=>{
 const main=read('src/main.tsx'),motion=read('src/react-motion.css'),verify=read('scripts/verify-bundle.mjs'),pkg=JSON.parse(fs.readFileSync(new URL('../package.json',import.meta.url),'utf8'));
 assert.match(main,/type BootFailure/);assert.match(main,/Copiar diagnóstico/);assert.match(main,/Tentar novamente/);assert.match(main,/stage=module\.name/);
 assert.match(motion,/\.fatal-error-panel/);assert.match(verify,/data:\(\?:text\|application\)/);assert.match(verify,/desktop-fixes/);
 assert.match(pkg.scripts['build:web'],/verify-bundle\.mjs/);assert.equal(pkg.version,JSON.parse(read('src-tauri/tauri.conf.json')).version);
});

test('SQL base e APK recuperam indicações por nome e preservam UUID',()=>{
 const sql=fs.readFileSync(new URL('../../supabase/patch-1.1.0-listas-indicacoes.sql',import.meta.url),'utf8');
 const android=fs.readFileSync(new URL('../../android-native/app/src/main/java/dev/gamersclt/batcaverna/nativeapp/RecommendationInput.java',import.meta.url),'utf8');
 assert.match(sql,/p_data->>'item_name'/);assert.match(sql,/p_data->>'item_category'/);assert.match(sql,/u,r\.id,false/);assert.doesNotMatch(sql,/r\.id::text,false/);
 assert.match(android,/"item_name"/);assert.match(android,/"item_category"/);
});

test('indicações resolvidas somem e não podem ser respondidas novamente',()=>{
 const journey=read('src/journey.js');
 const sql=fs.readFileSync(new URL('../../supabase/patch-1.1.0-listas-indicacoes.sql',import.meta.url),'utf8');
 const migration=fs.readFileSync(new URL('../../supabase/patch-1.3.2-indicacoes-resolvidas.sql',import.meta.url),'utf8');
 assert.match(journey,/function pendingRecommendation/);
 assert.match(journey,/allRows\.filter\(pendingRecommendation\)/);
 assert.match(journey,/rows\.splice\(index,1\)/);
 assert.match(sql,/recipient_id=u and estado='pendente'/);
 assert.match(sql,/c\.recipient_id=u and c\.estado='pendente'/);
 assert.match(migration,/pg_get_functiondef/);
});

test('estabilidade exporta diagnóstico e o pipeline abre o Tauri real',()=>{
 const main=read('src/main.tsx'),runtime=read('src-tauri/src/desktop_runtime.rs');
 const workflow=fs.readFileSync(new URL('../../.github/workflows/desktop-windows.yml',import.meta.url),'utf8');
 for(const marker of ['BOOT_MODULE','BOOT_READY','BOOT_FAILURE'])assert.match(main,new RegExp(marker));
 for(const command of ['client_log','diagnostic_status','diagnostic_clear','diagnostic_export'])assert.match(runtime,new RegExp('fn '+command));
 assert.match(runtime,/DIAGNOSTIC_LIMIT/);assert.match(runtime,/\[dado-protegido\]/);
 const logger=runtime.slice(runtime.indexOf('fn clean_log'),runtime.indexOf('#[derive(Clone',runtime.indexOf('fn clean_log')));
 assert.doesNotMatch(logger,/access_token|refresh_token|password/);
 assert.match(workflow,/Smoke test do Tauri real/);assert.match(workflow,/batcaverna-clt-desktop\.exe/);assert.match(workflow,/BOOT_READY/);assert.match(workflow,/BOOT_FAILURE/);
});

test('início mantém atividades à direita e não mostra novidades da versão',()=>{
 const alignment=read('src/alignment.js'),styles=read('src/alignment.css');
 assert.doesNotMatch(alignment,/initialPatchNotes|Novidades da versão/);
 assert.doesNotMatch(styles,/initial-patch-notes|initialPatchNotes/);
 assert.match(styles,/grid-template-columns:\s*minmax\(0,\s*1fr\) clamp\(280px,\s*22vw,\s*340px\)/);
 assert.match(styles,/\.reference-home \.home-hero[^}]*min-height:\s*300px/);
});

test('desktop 0.15 entrega notificação realtime sem duplicar o polling',()=>{
 const runtime=read('src-tauri/src/desktop_runtime.rs'),realtime=read('src-tauri/src/v06.rs');
 assert.match(runtime,/NOTIFICATION_MEMORY/);assert.match(runtime,/pub fn realtime_notification/);
 assert.match(runtime,/register_notification\(&owner, notice\)/);assert.match(runtime,/fingerprints\.retain/);
 assert.match(realtime,/data\["table"\]=="notificacoes"&&data\["type"\]=="INSERT"/);
 assert.match(realtime,/desktop_runtime::realtime_notification\(&app,&owner,&data\["record"\]\)/);
});

test('presença mantém o último estado durante reconexões curtas',()=>{
 const script=read('src/redesign.js');
 assert.match(script,/presenceReady:false/);
 assert.match(script,/ui\.presenceReady=true/);
 assert.doesNotMatch(script,/p\.status!==['"]connected['"]\)ui\.presence=\{\}/);
 assert.doesNotMatch(script,/Presença indisponível/);
});

test('desktop restaura pela bandeja e mantém perfil e status sem gaveta duplicada',()=>{
 const rust=read('src-tauri/src/main.rs'),alignment=read('src/alignment.js'),css=read('src/alignment.css');
 assert.match(rust,/on_tray_icon_event/);assert.match(rust,/MouseButton::Left/);assert.match(rust,/desktop_runtime::show_main\(tray\.app_handle\(\)\)/);
 assert.match(alignment,/chatNav\?\.remove\(\)/);assert.doesNotMatch(alignment,/id='friendsDock'/);assert.match(alignment,/accountStatusToggle/);assert.match(alignment,/data-account-profile/);
 assert.match(css,/\.friends-dock\s*\{/);assert.match(css,/profile-cover-complete \.profile-cover-art[^{]*\{[^}]*opacity:\s*1\s*!important/);assert.match(alignment,/Abrir meu perfil/);assert.match(alignment,/data-account-status/);
});

test('desktop 0.17 mantém XP, diversifica missões e combina ofertas Steam',()=>{
 const fixes=read('src/desktop-fixes.js'),alignment=read('src/alignment.js'),rust=read('src-tauri/src/main.rs'),community=read('src-tauri/src/v06.rs'),worker=fs.readFileSync(new URL('../../supabase/functions/native-api/routes.js',import.meta.url),'utf8'),sql=fs.readFileSync(new URL('../../supabase/patch-1.47-progressao-missoes.sql',import.meta.url),'utf8');
 assert.match(fixes,/missions_v2/);assert.match(fixes,/\+\$\{Number\(m\.xp\)/);assert.match(fixes,/library-collection-hero/);
 assert.match(fixes,/collection-overview['"]\)\?\.remove\(\)/);assert.doesNotMatch(alignment,/sidebarCommunity['"]\)\?\.remove\(\)/);
 assert.match(community,/clt_progression_v2/);assert.match(community,/clt_claim_mission_v2/);assert.doesNotMatch(rust,/\/api\/steam-free/);
 assert.doesNotMatch(worker,/store\.steampowered\.com\/api\//);assert.match(sql,/clt_xp_events/);assert.match(sql,/watch_episode/);assert.match(sql,/revoke all on function clt_private\.ensure_missions/);assert.doesNotMatch(sql,/delete from public\.clt_xp_events/i);
 assert.match(read('src/redesign.js'),/now-friendRefreshAt>\(awake\?\(live\?300000:60000\):1800000\)/);
});

test('perfil desktop centraliza conteúdo e inicia dados independentes em paralelo',()=>{
 const script=read('src/app.js'),styles=read('src/desktop-fixes.css'),refinement=read('src/refinement.css'),profile=script.slice(script.indexOf('async function renderProfile'),script.indexOf('\nfunction fileData')),redesign=read('src/redesign.js'),rust=read('src-tauri/src/v06.rs'),android=fs.readFileSync(new URL('../../android-native/app/src/main/java/dev/gamersclt/batcaverna/nativeapp/AccountRepository.java',import.meta.url),'utf8');
 assert.match(profile,/profile-page/);assert.match(styles,/\.profile-page\s*\{[^}]*width:\s*min\(100%,\s*1800px\)[^}]*margin-inline:\s*auto/s);
 assert.match(styles,/\.complete-profile,\s*\.profile-tabs,\s*\[data-profile-page\]\s*\{[^}]*width:\s*min\(100%,\s*1800px\)[^}]*margin-inline:\s*auto/s);
 assert.match(styles,/\.reference-ui \.profile-overview-columns\s*\{[^}]*grid-template-columns:\s*minmax\(240px,\s*300px\)\s+minmax\(0,\s*1fr\)/s);
 assert.match(styles,/@media\s*\(max-width:\s*1000px\)[\s\S]*\.reference-ui \.profile-overview-columns\s*\{[^}]*grid-template-columns:\s*minmax\(0,\s*1fr\)/);
 assert.match(styles,/@media\s*\(max-width:\s*820px\)[\s\S]*\.reference-ui\s*\{\s*--sidebar:\s*68px/);
 assert.match(styles,/@media\s*\(max-width:\s*1100px\)[\s\S]*\.complete-profile \.profile-body\s*\{[^}]*grid-template-columns:\s*80px minmax\(0,\s*1fr\)/);
 assert.match(refinement,/\.reference-ui #content\.screen-pending\{visibility:hidden!important;opacity:0;pointer-events:none\}/);
 assert.ok(profile.indexOf('Promise.all([loadStats(),api.library')<profile.indexOf('await api.profile'));
 assert.match(profile,/error=>\(\{error\}\)/);assert.match(profile,/Estatísticas indisponíveis/);
 assert.match(redesign,/Promise\.all\(\[own\?api\.profileView/);assert.match(redesign,/own-profile-bundle/);
 assert.match(rust,/tokio::try_join!\([\s\S]*clt_desktop_profile[\s\S]*perfil_detalhes_autorizado/);
 assert.match(rust,/tokio::try_join!\([\s\S]*let mut items=Vec::new\(\)[\s\S]*clt_progression_v2/);
 assert.doesNotMatch(rust,/ranking_clt"\),token\)\.await\.unwrap_or\(json!\(\[\]\)\)/);
 assert.match(android,/Executors\.newFixedThreadPool\(4\)/);
});

test('updater Windows verifica releases, exige confirmação e publica bundles assinados',()=>{
 const script=read('src/app.js'),guide=fs.readFileSync(new URL('../../docs/ATUALIZACOES-IN-APP.md',import.meta.url),'utf8');
 const rust=read('src-tauri/src/main.rs'),config=JSON.parse(read('src-tauri/tauri.conf.json'));
 const workflow=fs.readFileSync(new URL('../../.github/workflows/desktop-release.yml',import.meta.url),'utf8');
 assert.match(script,/Verificar atualizações/);assert.match(script,/Baixar e instalar/);assert.match(script,/check_for_updates/);assert.match(script,/install_update/);
 assert.match(rust,/UpdaterExt/);assert.match(rust,/download_and_install/);assert.match(rust,/A atualização mudou ou não está mais disponível/);
 assert.equal(config.plugins.updater.endpoints[0],'https://github.com/Elvash-prog/batcavernaclt/releases/latest/download/latest.json');
 assert.ok(config.plugins.updater.pubkey);
 assert.match(workflow,/desktop-v\*/);assert.match(workflow,/TAURI_SIGNING_PRIVATE_KEY/);assert.match(workflow,/latest\.json/);assert.match(workflow,/windows-x86_64/);assert.match(workflow,/softprops\/action-gh-release/);assert.match(workflow,/RELEASE_TAG: \$\{\{ (?:github\.ref_name|needs\.release-metadata\.outputs\.tag) \}\}/);assert.match(workflow,/package-lock\.json/);assert.match(workflow,/Windows-setup\.exe\.sig/);assert.doesNotMatch(workflow,/nsis\.zip/);
 assert.match(guide,/Conferir downloads oficiais/);assert.match(guide,/versionCode/);assert.match(guide,/assinatura/);
});

test('leituras de catálogo/Steam usam cache e navegação marca só a aba ativa', () => {
  const app=read('src/app.js');
  assert.match(app,/function cachedRead/);
  assert.match(app,/cachedRead\('catalog'/);
  assert.match(app,/b\.dataset\.discoverKind\?view==='discover'/);
  assert.match(read('src/reference.js'),/b\.dataset\.discoverKind\?state\.current==='discover'/);
});

test('presença tolera saída transitória, expira offline e cancela por nova sessão',()=>{
 const source=read('src/redesign.js'),start=source.indexOf('const presenceDepartures=new Map();'),end=source.indexOf('\nfunction renderSidebarFriends()',start),timers=new Map();let seq=0;
 const context={ui:{presence:{},presenceReady:false},state:{userId:'owner'},setTimeout:fn=>{timers.set(++seq,fn);return seq},clearTimeout:id=>timers.delete(id),renderSidebarFriends:()=>{}};
 context.window={};vm.createContext(context);vm.runInContext(read('src/friend-presence.js'),context);vm.runInContext(source.slice(start,end),context);
 const send=(event,data)=>context.receivePresence({event,data}),meta=(ref,status='online')=>({phx_ref:ref,status,jogo:'Hades'});
 send('presence_state',{friend:{metas:[meta('a')]}});
 send('presence_diff',{leaves:{friend:{metas:[meta('a')]}}});assert.equal(context.ui.presence.friend.status,'online');assert.equal(timers.size,1);
 send('presence_diff',{joins:{friend:{metas:[meta('b')]}}});assert.equal(timers.size,0);assert.equal(context.ui.presence.friend.phx_ref,'b');
 send('presence_state',{});assert.equal(context.ui.presence.friend.status,'online');send('presence_diff',{joins:{friend:{metas:[meta('reconnected')]}}});send('presence_diff',{leaves:{friend:{metas:[meta('reconnected')]}}});assert.equal(timers.size,1);for(const fn of timers.values())fn();timers.clear();assert.equal(context.ui.presence.friend,undefined);
 send('presence_state',{friend:{metas:[meta('c','invisivel')]}});assert.equal(context.ui.presence.friend.status,'invisivel');
 send('presence_state',{});context.state.userId='another';context.ui.presence={friend:{status:'online'}};for(const fn of timers.values())fn();assert.equal(context.ui.presence.friend.status,'online');
});

test('jogos em destaque saem do bloco oculto',()=>{
 const s=read('src/cavern-shell.js');assert.match(s,/querySelector\('#profile-featured'\)/);assert.match(s,/overview\.append\(favorites\)/);
});


test('notificações unem consultas em andamento e recuam após falha de conexão',async()=>{
 const source=read('src/redesign.js'),start=source.indexOf('let notificationTask='),end=source.indexOf('\nasync function routeNotification',start);let now=1000,calls=0,resolve,reject;
 const context={Date:{now:()=>now},state:{userId:'test'},ui:{notifications:[]},api:{notifications:()=>{calls++;return new Promise((yes,no)=>{resolve=yes;reject=no})}},$:()=>({})};vm.createContext(context);vm.runInContext(source.slice(start,end),context);
 const a=context.refreshNotifications().catch(()=>{}),b=context.refreshNotifications().catch(()=>{});assert.equal(calls,1);reject(Error('offline'));await Promise.all([a,b]);await context.refreshNotifications();assert.equal(calls,1);now+=6000;const next=context.refreshNotifications();assert.equal(calls,2);resolve([{id:'one',read:false}]);await next;assert.equal(context.ui.notifications.length,1);
});


test('horas mantêm o valor numérico e exibem uma casa decimal em português',()=>{
 const source=read('src/app.js'),start=source.indexOf('function playtimeHours'),end=source.indexOf('function statsFromRows',start),context=vm.createContext({});vm.runInContext(source.slice(start,end),context);
 assert.equal(context.playtimeHours('3184.233'),3184.233);
 assert.equal(context.formatPlaytime('3184.233'),'3.184,2');
 assert.equal(context.formatPlaytime(0.00833333333333),'0');
 for(const value of [NaN,Infinity,-4,'inválido'])assert.equal(context.formatPlaytime(value),'0');
 const stats=source.slice(end,source.indexOf('\nfunction ',end+10));
 vm.runInContext(stats,context);vm.runInContext("function normalizedStatus(s){return s||'backlog'}",context);
 const total=context.statsFromRows([{categoria:'jogos',horas:'10.233'},{categoria:'jogos',horas:5.1},{categoria:'filmes',horas:100},{categoria:'jogos',horas:Infinity}]);
 assert.ok(Math.abs(total.horas-15.333)<1e-8);assert.equal(context.formatPlaytime(total.horas),'15,3');
});

test('Meu Retrô agrupa estados por conta e exibe a atribuição exigida pela IGDB',()=>{
 const retro=read('src/retro.js'),css=read('src/cavern-library.css'),credits=read('src/cavern-shell.js');
 const edge=fs.readFileSync(new URL('../../supabase/functions/bright-api/index.ts',import.meta.url),'utf8');
 const migration=fs.readFileSync(new URL('../../supabase/migrations/20261019171000_retro_collection_statuses.sql',import.meta.url),'utf8');
 for(const status of ['backlog','progress','finished','platinum','paused','abandoned']){
  assert.match(retro,new RegExp("['\"]"+status+"['\"]"));
  assert.match(edge,new RegExp("['\"]"+status+"['\"]"));
 }
 assert.match(retro,/data-retro-status-choice/);
 assert.match(retro,/statusGameId/);
 assert.match(retro,/data-retro-remove/);
 assert.match(retro,/Game data and media provided by IGDB\.com|Dados e mídia do jogo por/);
 assert.match(css,/\.retro-status-section/);
 assert.match(css,/\.retro-detail-controls/);
 assert.match(credits,/Game data and media provided by IGDB\.com/);
 assert.match(edge,/p_status_game:b\.statusGameId/);
 assert.match(edge,/select=cover_url,game_ids,hidden_game_ids,statuses/);
 assert.match(migration,/add column if not exists statuses jsonb/);
 assert.match(migration,/drop function if exists public\.clt_retro_mutate\(uuid,integer,integer,text\)/);
 assert.match(migration,/revoke execute on function public\.clt_retro_mutate[\s\S]*from public, anon, authenticated/);
});


test('tempo detalhado arredonda minutos sem alterar as horas originais',()=>{
 const source=read('src/app.js'),start=source.indexOf('function detailedPlaytime'),end=source.indexOf('function playtimeBadge',start),context=vm.createContext({});vm.runInContext(source.slice(start,end),context);
 assert.equal(context.detailedPlaytime(3.717),'3 h 43 min');assert.equal(context.detailedPlaytime(1.999),'2 h');assert.equal(context.detailedPlaytime(0),'0 min');assert.equal(context.detailedPlaytime(.001),'Menos de 1 min');
 for(const value of [null,'',NaN,Infinity,-1])assert.equal(context.detailedPlaytime(value),'Sem tempo registrado');
});

test('cards omitem tempo ausente ou zero e mantêm duração positiva',()=>{
 const s=read('src/app.js'),a=s.indexOf('function detailedPlaytime'),b=s.indexOf('// Attribution',a),c=vm.createContext({esc:String});vm.runInContext(s.slice(a,b),c);
 for(const v of [null,undefined,'',0,'0',NaN,-1,Infinity])assert.equal(c.playtimeBadge(v),'');
 assert.match(c.playtimeBadge(3.717),/3 h 43 min/);
});
test('associação automática aprende apenas correspondências confiáveis e preserva escolhas existentes',()=>{
 const s=read('src/cavern-shell.js'),a=s.indexOf('function learnPcExecutable'),b=s.indexOf('// Cumulative sessions',a),c=vm.createContext({});vm.runInContext(s.slice(a,b),c);
 const learned=c.learnPcExecutable([],{nome:'Red Dead Redemption 2'},{source:'automatic',confidence:100,process:'RDR2.exe'});
 assert.deepEqual(JSON.parse(JSON.stringify(learned)),[{name:'Red Dead Redemption 2',process:'RDR2',automatic:true}]);
 assert.equal(c.learnPcExecutable(learned,{nome:'Red Dead Redemption 2'},{source:'automatic',confidence:100,process:'other'}),learned);
 const compatible=c.learnPcExecutable(learned,{nome:'Control'},{source:'automatic',confidence:82,process:'Control_DX12'});
 assert.equal(compatible.length,2);assert.equal(compatible[1].name,'Control');
 assert.equal(c.learnPcExecutable(compatible,{nome:'Outro jogo'},{source:'automatic',confidence:100,process:'rdr2'}),compatible);
});
test('sessões fecham na troca de jogo e repetem o mesmo identificador após falha',async()=>{
 const s=read('src/cavern-shell.js'),a=s.indexOf('function createPcPlayTracker'),b=s.indexOf('\n(()=>{let owner=',a),c=vm.createContext({});vm.runInContext(s.slice(a,b),c);
 let clock=0,seq=0,fail=false;const calls=[];
 const tracker=c.createPcPlayTracker({now:()=>clock,uuid:()=>String(++seq),onProgress:()=>{},send:async x=>{calls.push({...x});if(fail)throw Error('offline');return x.seconds/3600;}});
 await tracker.update({id:1});clock=30000;await tracker.update({id:1});assert.equal(calls.at(-1).seconds,30);
 clock=60000;fail=true;await assert.rejects(tracker.update({id:2}));assert.equal(calls.at(-1).item_id,1);assert.equal(calls.at(-1).seconds,60);
 clock=90000;fail=false;await tracker.update({id:2});assert.equal(calls.at(-2).seconds,60);assert.equal(calls.at(-2).session,'1');assert.equal(calls.at(-1).item_id,2);assert.equal(calls.at(-1).seconds,30);
 clock=120000;await tracker.update(null);assert.equal(calls.at(-1).seconds,60);
 tracker.reset();await tracker.update({id:1});assert.equal(calls.at(-1).seconds,0);assert.equal(calls.at(-1).session,'3');
});


test('desktop, Android and website share the canonical application PNG',()=>{const canonical=fs.readFileSync(new URL('../src/icon.png',import.meta.url));assert.equal(canonical.subarray(1,4).toString(),'PNG');for(const path of ['../../android-native/app/src/main/res/drawable-nodpi/app_icon.png','../../public/marketing/icon.png'])assert.deepEqual(fs.readFileSync(new URL(path,import.meta.url)),canonical);});

test('desktop 2.2.14: sino do início abre notificações e chat abre direto nas conversas',()=>{
 const redesign=read('src/redesign.js'),home=read('src/home-v3.js'),chat=read('src/chat-v4.js'),journey=read('src/journey.js');
 assert.match(redesign,/closest\('#notificationPopup,#notificationBell,\.home-v4-bell'\)/,'clique no sino do início não pode fechar o popup que ele abriu');
 assert.match(home,/new MutationObserver\(/,'contador do sino do início acompanha as notificações');
 for(const marker of ["view==='chat'&&target()==='lobby'",'batcavernaChooseChat','chat-v4-info','data-chat-recommend','data-chat-find',"op:'profile_bundle'"])assert.ok(chat.includes(marker),marker);
 assert.match(journey,/window\.batcavernaRecommend=/);
 assert.match(journey,/for\(const target of targets\)await feature\('recommend'/,'indicação para vários amigos');
});

test('desktop 2.2.15: capas completas na indicação e trocas de aba sem esperas desnecessárias',()=>{
 const journey=read('src/journey.js'),chat=read('src/chat-v4.js'),fixes=read('src/desktop-fixes.js'),redesign=read('src/redesign.js'),polish=read('src/polish.js'),home=read('src/home-v3.js');
 assert.match(journey,/function cardCover\(t\)\{[^\n]*data-cover-format="poster" data-steam-appid=/,'capas da indicação usam o mesmo caminho da biblioteca');
 assert.match(chat,/data-cover-format="poster" data-steam-appid=/);
 assert.match(fixes,/missionsTask=ownProfile\?call\('community',\{input:\{op:'missions_v2'\}\}\)/,'missões v2 pedidas junto com o perfil');
 assert.match(redesign,/if\(own&&localStorage\.getItem\('bc-missions-v2'\)!=='1'\)\{try\{const periods=await prepareMissions\(\)/,'cadeia antiga só roda sem missões v2');
 assert.match(polish,/void xapi\(\{op:'ranking'\}\)/,'ranking não segura a troca de aba');
 assert.match(home,/void call\('play_summary'\)/,'meta do ano não segura a troca de aba');
});

test('desktop 2.2.16: avatar do parceiro da retrospectiva usa URL assinada (bucket privado)',()=>{
 const retro=read('src/retrospective.js');
 assert.match(retro,/retro-partner"><img alt="" src="icon\.png" data-private-src=/);
 assert.match(retro,/hydrateMedia\(content\)/);
 assert.doesNotMatch(retro,/ src="\$\{esc\(data\.social\.partner\.avatar/);
});

test('desktop 2.2.17: sorteio na biblioteca, selo da capa sem pílula repetida e detalhes sem desfoque de fundo',()=>{
 const lib=read('src/library-v4.js'),libCss=read('src/library-v4.css'),rhythm=read('src/rhythm.js'),details=read('src/details-v4.css');
 assert.doesNotMatch(rhythm,/\$\{raffleCard\(options\(list\)\)\}/,'sorteio saiu do início');
 for(const marker of ['data-v4-raffle-form','data-pick-again','data-pick-clear','library-v4-unpicked','library-v4-raffle-chips'])assert.ok(lib.includes(marker),marker);
 assert.doesNotMatch(lib,/<select name="(genre|platform|duration)"/,'filtros do sorteio em chips (2.3.9)');
 assert.match(lib,/opts\.platforms\.map/,'só plataformas que existem no backlog');
 assert.match(lib,/classList\.toggle\('v4-badged',!!b\)/);
 assert.match(libCss,/\.v4-badged \.card-status/);
 assert.match(details,/body \.editor-overlay \{ backdrop-filter: none !important;/,'desfoque atrás do modal travava a rolagem');
 assert.doesNotMatch(details,/blur\(6px\)|blur\(10px\)/);
});

test('desktop 2.2.18: configurações numa página só, com índice, busca e selos de onde a opção vale',()=>{
 const v4=read('src/settings-v4.js'),css=read('src/settings-page.css'),main=read('src/main.tsx');
 assert.match(main,/import settingsV4 from '\.\/settings-v4\.js\?url'/);
 assert.match(main,/import '\.\/settings-page\.css';/);
 for(const tab of ['account','appearance','notifications','privacy','integrations','app','credits'])assert.ok(v4.includes(`['${tab}',`),tab);
 for(const marker of ['data-v4-search','data-v4-link','settings-v4-scope','Na conta','Neste PC','settings-v4-freeze',"features('save_preferences'"])assert.ok(v4.includes(marker),marker);
 assert.match(v4,/stale=\(\)=>my!==generation\|\|state\.current!=='settings'/,'chamada nova cancela a anterior sem mexer em outra tela');
 assert.match(css,/\.settings-v4-index \{ position: sticky;/);
});
test('desktop 2.3.0: configurações por abas e apoio pelo Ko-fi só na página oficial',()=>{
 const v4=read('src/settings-v4.js'),rust=read('src-tauri/src/main.rs');
 assert.ok(v4.includes("['support',"),'aba Apoie');
 assert.match(v4,/s\.hidden=s\.dataset\.v4Tab!==tab/,'só a aba escolhida aparece');
 assert.ok(v4.includes("KOFI='https://ko-fi.com/elvash'"));
 assert.match(rust,/host == "ko-fi\.com" \{ return matches!\(url\.path\(\), "\/elvash" \| "\/elvash\/"\)/);
});

test('1.1.11: janela parada espera a pessoa voltar para consultar o servidor',()=>{
 const listeners={},c=vm.createContext({window:{addEventListener:(name,fn)=>{listeners[name]=fn},dispatchEvent(){}},document:{hasFocus:()=>true,hidden:false},Date,Event});vm.runInContext(read('src/activity-state.js'),c);
 let clock=0,focus=true,hidden=false,woke=0;const a=c.window.BatActivity.create({now:()=>clock,hasFocus:()=>focus,hidden:()=>hidden,woke:()=>woke++});
 assert.equal(a.awake(),true);focus=false;a.blurred();clock=60000;assert.equal(a.awake(),true,'troca rápida de janela');
 clock=121000;assert.equal(a.awake(),false,'atrás do jogo');focus=true;a.focused();assert.equal(woke,1);assert.equal(a.awake(),true);
 focus=false;a.blurred();clock+=5000;focus=true;a.focused();assert.equal(woke,1,'volta rápida não recarrega tudo');hidden=true;assert.equal(a.awake(),false,'bandeja');
 assert.match(read('src/main.tsx'),/import '\.\/activity-state\.js'/);
});
test('1.1.11: horas de jogo ficam no PC e o total vai ao fechar o jogo',async()=>{
 const s=read('src/cavern-shell.js'),a=s.indexOf('function createPcPlayTracker'),b=s.indexOf('\n(()=>{let owner=',a),c=vm.createContext({});vm.runInContext(s.slice(a,b),c);
 let clock=0;const calls=[];const tracker=c.createPcPlayTracker({now:()=>clock,uuid:()=>'s',onProgress:()=>{},send:async x=>{calls.push({...x})}});
 for(;clock<=3600000;clock+=30000)await tracker.update({id:1});
 assert.ok(calls.every(x=>x.close===false));assert.equal(calls.at(-1).seconds,3600);
 clock=3610000;await tracker.update(null);assert.equal(calls.at(-1).close,true);assert.equal(calls.at(-1).seconds,3610);
 assert.match(s,/defer:!close/);assert.match(read('src-tauri/src/progress_outbox.rs'),/input\["defer"\]!=true/);
});

test('1.1.12: lista de amigos usa uma consulta e não abre o perfil de ninguém',()=>{
 const s=read('src/redesign.js'),a=s.indexOf('async function refreshFriends'),body=s.slice(a,s.indexOf('\n',a));
 assert.doesNotMatch(body,/profile_bundle|Promise\.all/);assert.match(body,/api\.friends\(\)/);
 const rust=read('src-tauri/src/main.rs'),f=rust.slice(rust.indexOf('async fn friends('));assert.match(f.slice(0,f.indexOf('\n}\n')),/"clt_friends_list"/);
 assert.match(s,/noticePollAt\|\|0\)>=\(awake\?\(live\?600000:15000\)/);
});
