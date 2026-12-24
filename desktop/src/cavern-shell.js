'use strict';
(()=>{
 const shell=$('#appShell'),nav=$('#mainNav'),sidebar=$('.sidebar');
 if(!shell||!nav||!sidebar)return;
 const svg=body=>`<svg viewBox="0 0 24 24" aria-hidden="true" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round">${body}</svg>`;
 const icons={
  home:'<path d="M3 11.5 12 4l9 7.5"/><path d="M5.5 10v10h13V10"/><path d="M10 20v-6h4v6"/>',
  library:'<path d="M7 8h10a4 4 0 0 1 3.9 4.9l-.7 3.2a2.4 2.4 0 0 1-4 1.2L14 15.5h-4l-2.2 1.8a2.4 2.4 0 0 1-4-1.2l-.7-3.2A4 4 0 0 1 7 8z"/><path d="M8 10.5v3M6.5 12h3"/><circle cx="15.5" cy="11" r=".6"/><circle cx="17.5" cy="13" r=".6"/>',
  social:'<circle cx="9" cy="8" r="3.2"/><path d="M3 19c.6-3.3 3-5 6-5s5.4 1.7 6 5"/><circle cx="17" cy="9" r="2.4"/><path d="M16.5 14c2.6 0 4.1 1.3 4.5 4"/>',
  user:'<circle cx="12" cy="8" r="3.6"/><path d="M5 20c.7-3.8 3.4-6 7-6s6.3 2.2 7 6"/>',
  friends:'<circle cx="10" cy="8" r="3.4"/><path d="M3.5 20c.6-3.6 3.2-5.6 6.5-5.6s5.9 2 6.5 5.6"/><path d="M19 7v6M16 10h6"/>',
  chat:'<path d="M5 5h14a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2h-8l-5 4v-4H5a2 2 0 0 1-2-2V7a2 2 0 0 1 2-2z"/>',
  trophy:'<path d="M8 4h8v5a4 4 0 0 1-8 0z"/><path d="M8 6H4v2a4 4 0 0 0 4 4M16 6h4v2a4 4 0 0 1-4 4M12 13v4M8 21h8M9 17h6"/>',
  settings:'<circle cx="12" cy="12" r="3"/><path d="M12 3v2.5M12 18.5V21M3 12h2.5M18.5 12H21M5.6 5.6l1.8 1.8M16.6 16.6l1.8 1.8M18.4 5.6l-1.8 1.8M7.4 16.6l-1.8 1.8"/>',
  film:'<rect x="4" y="5" width="16" height="14" rx="2"/><path d="M8 5v14M16 5v14M4 9h4M4 15h4M16 9h4M16 15h4"/>',
  anime:'<path d="m12 3 2.6 5.6 6.1.7-4.5 4.2 1.2 6L12 16.5 6.6 19.5l1.2-6L3.3 9.3l6.1-.7z"/>',
  lists:'<path d="M8 6h12M8 12h12M8 18h12"/><circle cx="4" cy="6" r=".8"/><circle cx="4" cy="12" r=".8"/><circle cx="4" cy="18" r=".8"/>',
  recommend:'<path d="M7 17 17 7M9 7h8v8"/>',
  stats:'<path d="M4 20V10M10 20V4M16 20v-7M21 20H3"/>',
  gift:'<rect x="3" y="9" width="18" height="11" rx="1.5"/><path d="M12 9v11M3 13h18"/><path d="M12 9c-1-4-5-4-5-1.5S10 9 12 9zM12 9c1-4 5-4 5-1.5S14 9 12 9z"/>',
  steam:'<circle cx="12" cy="12" r="9"/><circle cx="15" cy="9.5" r="2.5"/><path d="M4.5 14l4 1.6M8 17.5a2 2 0 1 0 1.4-3.7"/>',
  retro:'<rect x="4" y="15" width="16" height="5" rx="2"/><path d="M12 15V9"/><circle cx="12" cy="6.5" r="2.5"/>',
  club:'<path d="M7 9h10a4 4 0 0 1 4 4v2.5a2.5 2.5 0 0 1-4.6 1.4L15 15H9l-1.4 1.9A2.5 2.5 0 0 1 3 15.5V13a4 4 0 0 1 4-4z"/><path d="M8 11.5v2M7 12.5h2"/><circle cx="16" cy="12" r=".6"/>',
  search:'<circle cx="11" cy="11" r="6.5"/><path d="m20 20-4-4"/>'
 };
 // Repaginada 3.0: as áreas principais no topo (o Perfil fica no cartão da conta), a coleção agrupada em "Biblioteca" e o resto em "Mais".
 const main=[
  ['home','Início','home'],['library','Biblioteca','library',{collection:'jogos'}],['achievements','Conquistas','trophy'],
  ['game-feed','Social','social']
 ];
 const collection=[
  ['media','Filmes e Séries','film',{collection:'filmes'}],['anime','Animes','anime',{collection:'animes'}],
  ['discover','Minha Steam','steam',{kind:'steam'}],['discover','Meu Retrô','retro',{kind:'retro'}]
 ];
 const more=[
  ['lists','Listas','lists'],['recommendations','Indicações','recommend'],['clubs','Clube do mês','club'],['settings','Configurações','settings']
 ];
 const button=([view,label,icon,extra={}])=>{
  const attrs=extra.action?`data-shell-action="${extra.action}"`:`data-view="${view}"`;
  return `<button type="button" ${attrs}${extra.collection?` data-collection="${extra.collection}"`:''}${extra.kind?` data-discover-kind="${extra.kind}"`:''}>${svg(icons[icon])}<span>${label}</span></button>`;
 };
 nav.innerHTML=`<div class="shell-nav-main">${main.map(button).join('')}</div><div class="shell-nav-more shell-nav-collection"><small>COLEÇÃO</small>${collection.map(button).join('')}</div><div class="shell-nav-more"><small>MAIS</small>${more.map(button).join('')}</div>`;

 const logo=$('.sidebar .logo');
 if(logo)logo.innerHTML='<img src="icon.png" alt=""><span class="logo-copy"><strong>Caverna</strong><small>DOS CLTs</small></span>';

 const bell=$('#notificationBell');if(bell&&logo)logo.after(bell);
 const rail=document.createElement('aside');
 rail.className='cavern-rail';rail.setAttribute('aria-label','Amigos e atividade nos jogos');
 const community=$('#sidebarCommunity');
 if(community)rail.append(community);
 shell.append(rail);
 rail.insertAdjacentHTML('afterbegin',`<label class="rail-search">${svg(icons.search)}<input type="search" placeholder="Buscar amigos..." aria-label="Buscar amigos"></label>`);
 rail.querySelector('.rail-search input').addEventListener('input',e=>{const q=e.target.value.trim().toLowerCase();rail.querySelectorAll('[data-sidebar-chat]').forEach(b=>b.hidden=!!q&&!b.textContent.toLowerCase().includes(q))});
 const sync=()=>{if($('#content').classList.contains('navigation-reading'))return;document.body.dataset.screen=state.current||'home';document.body.classList.toggle('rail-off',['chat','friends'].includes(state.current))};
 const baseNavigate=navigate;
 navigate=async function(view){
  try{await baseNavigate(view)}finally{sync()}
 };
 const baseHome=renderHome;
 renderHome=async function(){
  await baseHome();
  if(state.current!=='home')return;
  const content=$('#content');$('.hero-activity')?.remove();
  const recent=$('.shelf-section .section-head');
  if(recent&&!recent.querySelector('[data-shell-go]')){
   recent.insertAdjacentHTML('beforeend','<button type="button" class="link-button" data-shell-go="library">Ver todos →</button>');
  }
  content.querySelectorAll('[data-shell-go]').forEach(item=>item.onclick=()=>navigate(item.dataset.shellGo));
 };
 const baseProfile=renderProfile;
 renderProfile=async function(userId){
  await baseProfile(userId);
  if(state.current!=='profile')return;
  const card=$('.complete-profile'),overview=$('#profileOverview');
  if(!card||!overview||card.dataset.cavern)return;
  card.dataset.cavern='1';
  const stat=label=>[...card.querySelectorAll('.profile-stats span')].find(s=>window.batI18n.ptText(s).includes(label))?.querySelector('b')?.textContent||'0';
  const level=(overview.querySelector('.level-card h2')?.textContent||'').replace(/\D/g,'')||'1';
  const xp=window.batI18n.ptText(overview.querySelector('.level-card p'));
  const progress=overview.querySelector('.level-card progress');
  const unlocked=(window.batI18n.ptText(overview.querySelector('.profile-feature p')).match(/^(\d+) de/)||[])[1]||'0';
  const friends=overview.querySelectorAll('.friend-grid .friend-card').length;
  const cell=(icon,value,label,extra='')=>`<div class="cavern-stat">${svg(icons[icon])}<span><b>${esc(value)}</b><small>${label}</small>${extra}</span></div>`;
  card.insertAdjacentHTML('afterend',`<section class="cavern-stats" aria-label="Resumo do perfil"><div class="cavern-stat cavern-level"><i>${esc(level)}</i><span><b>Nível ${esc(level)}</b><small>${esc(xp.replace(' acumulados',''))}</small><progress max="${progress?.max||1}" value="${progress?.value||0}"></progress></span></div>${cell('trophy',unlocked,'Conquistas')}${cell('library',stat('jogos'),'Jogos')}${cell('stats',stat('jogadas'),'Tempo de jogo')}${cell('friends',friends,'Amigos')}</section>`);
  const highlights=[...overview.querySelectorAll('.profile-feature')].find(n=>window.batI18n.ptText(n.querySelector('h3'))==='Conquistas em destaque');
  const bio=card.querySelector('.profile-info>p');
  const about=document.createElement('article');about.className='profile-feature cavern-about';
  about.innerHTML=`<h3>Sobre mim</h3><p${bio?.hasAttribute('data-i18n-skip')?' data-i18n-skip':''}>${esc(bio?.textContent||'Este perfil ainda não tem uma bio.')}</p>`;
  const columns=document.createElement('div');columns.className='cavern-overview-grid';
  columns.append(about);if(highlights)columns.append(highlights);
  overview.prepend(columns);
  overview.querySelector('.profile-overview-columns')?.classList.add('cavern-hidden-level');
  const favorites=overview.querySelector('#profile-featured')?.closest('.shelf-section')||overview.querySelector('.shelf-section');
  if(favorites){overview.append(favorites);favorites.classList.add('cavern-favorites');favorites.querySelector('h2')&&(favorites.querySelector('h2').textContent='Jogos em destaque');favorites.querySelectorAll('.cinema-card').forEach((c,i)=>c.insertAdjacentHTML('afterbegin',`<em class="cavern-rank">${i+1}</em>`))}
 };
 const baseRetroDiscover=renderDiscover;
 renderDiscover=async function(){
  await baseRetroDiscover();
  if(state.current!=='discover'||state.discoverTab!=='retro')return;
  const out=$('#discoverBody'),hero=out?.querySelector('.retro-profile');
  if(!hero||out.querySelector('.cavern-stats'))return;
  const cards=[...out.querySelectorAll('.retro-game-card')];
  let got=0,total=0,hard=0;
  cards.forEach(c=>{got+=Number(c.dataset.earned)||0;total+=Number(c.dataset.total)||0;hard+=Number(c.dataset.hardcore)||0});
  const points=(window.batI18n.ptText(hero.querySelector('p')).match(/^([\d.,]+) pontos · ([\d.,]+)/)||[]).slice(1);
  const cell=(icon,value,label)=>`<div class="cavern-stat">${svg(icons[icon])}<span><b>${esc(value)}</b><small>${label}</small></span></div>`;
  hero.insertAdjacentHTML('afterend',`<section class="cavern-stats cavern-retro-stats" aria-label="Resumo retrô">${cell('trophy',points[0]||'0','Pontos')}${cell('stats',points[1]||'0','True points')}${cell('library',cards.length,'Jogos')}${cell('trophy',`${got}/${total}`,'Conquistas')}${cell('trophy',hard,'Hardcore')}</section>`);
 };
 const hoursOf=v=>Number(String(v??'').match(/\d+(?:[.,]\d+)?/)?.[0]?.replace(',','.'))||0;
 const libTabs=games=>[['all','Todos',()=>true],['progress',games?'Em progresso':'Assistindo',s=>s==='progress'],['done',games?'Concluídos':'Concluídos',s=>['finished','platinum'].includes(s)],['backlog',games?'Não iniciados':'Para assistir',s=>s==='backlog'],['favorite','Favoritos',s=>s==='favorite']];
 const baseLibraryDraw=drawLibrary;
 drawLibrary=function(){
  baseLibraryDraw();
  if(state.current!=='library')return;
  const content=$('#content'),box=$('#libraryGroups');
  if(!content||!box||!state.libraryRows)return;
  const games=state.libraryCategory==='jogos',tabs=libTabs(games),key=tabs.some(t=>t[0]===state.cavernFilter)?state.cavernFilter:'all',view=localStorage.getItem('cavern-lib-view')==='list'?'list':'grid';
  state.cavernFilter=key;
  const match=tabs.find(t=>t[0]===key)[2];
  box.classList.toggle('cavern-list',view==='list');
  content.querySelector('.cavern-lib-bar')?.remove();
  content.querySelector('.cavern-featured')?.remove();
  const bar=document.createElement('div');
  bar.className='cavern-lib-bar';
  bar.innerHTML=`<div class="cavern-lib-tabs" role="tablist">${tabs.map(([k,l,f])=>`<button type="button" role="tab" data-lib-filter="${k}" aria-selected="${k===key}" class="${k===key?'active':''}">${l} (${state.libraryRows.filter(r=>f(normalizedStatus(r.status))).length})</button>`).join('')}</div><div class="cavern-library-display"><div class="cavern-cover-toggle" role="group" aria-label="Orientação dos cards"><button type="button" data-lib-format="poster" aria-pressed="${document.body.dataset.cardFormat!=='landscape'}" class="${document.body.dataset.cardFormat!=='landscape'?'active':''}">Vertical</button><button type="button" data-lib-format="landscape" aria-pressed="${document.body.dataset.cardFormat==='landscape'}" class="${document.body.dataset.cardFormat==='landscape'?'active':''}">Horizontal</button></div><div class="cavern-view-toggle" role="group" aria-label="Modo de exibição"><button type="button" data-lib-view="grid" aria-label="Grade" aria-pressed="${view==='grid'}" class="${view==='grid'?'active':''}">${svg('<rect x="4" y="4" width="6" height="6"/><rect x="14" y="4" width="6" height="6"/><rect x="4" y="14" width="6" height="6"/><rect x="14" y="14" width="6" height="6"/>')}</button><button type="button" data-lib-view="list" aria-label="Lista" aria-pressed="${view==='list'}" class="${view==='list'?'active':''}">${svg('<path d="M8 6h12M8 12h12M8 18h12M4 6h.01M4 12h.01M4 18h.01"/>')}</button></div></div>`;
  (content.querySelector('.library-controls')||box).after(bar);
  bar.querySelectorAll('[data-lib-filter]').forEach(b=>b.onclick=()=>{state.cavernFilter=b.dataset.libFilter;drawLibrary()});
  bar.querySelectorAll('[data-lib-format]').forEach(b=>b.onclick=()=>window.batcavernaSetCardFormat(b.dataset.libFormat));
  bar.querySelectorAll('[data-lib-view]').forEach(b=>b.onclick=()=>{localStorage.setItem('cavern-lib-view',b.dataset.libView);drawLibrary()});
  const featured=games&&key==='all'&&state.libraryStatus==='all'&&!state.libraryQuery&&!($('#libraryGenre')?.value)&&!($('#libraryPlatform')?.value)?[...state.libraryRows].filter(r=>hoursOf(r.horas)>0).sort((a,b)=>hoursOf(b.horas)-hoursOf(a.horas)).slice(0,2):[];
  if(!featured.length)return;
  const section=document.createElement('section');
  section.className='cavern-featured';
  section.innerHTML=`<header><h2>Em destaque</h2><button type="button" class="cavern-link" data-featured-all>Ver todos →</button></header><div class="cavern-featured-grid">${featured.map(r=>`<article class="cavern-featured-card" data-featured="${esc(r.id)}"><img src="icon.png" ${window.BatSensitive.attrs(r)} data-cover="${esc(coverUrl(r.capa))}" data-cover-name="${esc(r.nome)}" data-cover-game="1" data-auto-format="1" data-cover-format="${document.body.dataset.cardFormat||'poster'}" data-steam-appid="${esc(r.steam_appid||'')}" alt=""><div class="cavern-featured-body"><h3>${esc(r.nome)}</h3><small>${esc(r.status||'Na biblioteca')}</small>${playtimeBadge(r.horas)}<div class="cavern-featured-actions">${r.steam_appid?'<button type="button" class="primary" data-featured-play>▶ Jogar</button>':''}<button type="button" class="secondary" data-featured-details aria-label="Ver detalhes de ${esc(r.nome)}">…</button></div></div></article>`).join('')}</div>`;
  bar.after(section);
  section.querySelector('[data-featured-all]').onclick=()=>{state.librarySort='hours';const sort=$('#librarySort');if(sort)sort.value='hours';drawLibrary();box.scrollIntoView({block:'start'})};
  section.querySelectorAll('.cavern-featured-card').forEach(card=>{
   const row=featured.find(r=>String(r.id)===card.dataset.featured);
   card.querySelector('[data-featured-details]').onclick=()=>window.batcavernaOpenDetails(row);
   const play=card.querySelector('[data-featured-play]');
   if(play)play.onclick=()=>call('launch_game',{appid:Number(row.steam_appid)}).catch(e=>globalThis.toast(failure(e)));
  });
  hydrateCovers(section);
 };
 sync();

 let pending=null,checking=false;
 const updateNoticeBox=()=>{
  let box=$('#updateToast');
  if(!box){box=document.createElement('aside');box.id='updateToast';box.className='update-toast';box.setAttribute('role','status');document.body.append(box)}
  return box;
 };
 const hideToast=()=>{$('#updateToast')?.remove()};
 const installNow=async()=>{
  if(!pending||!await confirmUpdate(pending))return;
  const box=updateNoticeBox();box.innerHTML=`<strong>Instalando a versão ${esc(pending.version)}…</strong><small>Baixando e verificando a assinatura.</small>`;
  try{await api.installUpdate(pending.version);box.innerHTML='<strong>Atualização instalada</strong><small>O instalador iniciará a versão nova.</small>'}
  catch(error){box.innerHTML=`<strong>Não foi possível instalar</strong><small>${esc(failure(error))}</small><div><button type="button" class="secondary" data-update-dismiss>Fechar</button></div>`;box.querySelector('[data-update-dismiss]').onclick=hideToast}
 };
 const markSidebar=()=>{
  const foot=$('.sidebar-foot');if(!foot||!pending)return;
  let link=$('#updateLink');
  if(!link){link=document.createElement('button');link.id='updateLink';link.type='button';link.className='update-link';link.onclick=installNow;foot.prepend(link)}
  link.textContent=`⬆ Atualizar para ${pending.version}`;
 };
 const announce=update=>{
  pending=update;markSidebar();
  if(sessionStorage.getItem('bc-update-dismissed')===update.version)return;
  const box=updateNoticeBox();
  box.innerHTML=`<strong>Nova versão ${esc(update.version)} disponível</strong><small>Atualize para receber as melhorias mais recentes.</small><div><button type="button" class="primary" data-update-now>Ver e instalar</button><button type="button" class="secondary" data-update-later>Depois</button></div>`;
  box.querySelector('[data-update-now]').onclick=installNow;
  box.querySelector('[data-update-later]').onclick=()=>{sessionStorage.setItem('bc-update-dismissed',update.version);hideToast()};
 };
 let lastCheck=0;
 const autoCheck=async()=>{
  if(checking||$('#appShell').hidden||!state.userId||Date.now()-lastCheck<30*60*1000)return;
  checking=true;
  try{const update=await api.checkForUpdates();lastCheck=Date.now();if(update?.available&&update.version)announce(update)}
  catch{}
  finally{checking=false}
 };
 setTimeout(autoCheck,5000);
 setInterval(autoCheck,60*1000);
})();

(()=>{const previous=renderFriends;renderFriends=async function(){await previous();if(['friends','chat'].includes(state.current))try{await window.batcavernaGroupHub?.()}catch(error){toast(failure(error))}}})();

(()=>{const open=image=>{if(!image.currentSrc&&!image.src)return;const overlay=window.batcavernaPopup('<header><h2>Imagem da publicação</h2><button type="button" data-close aria-label="Fechar">×</button></header><img class="community-image-full" alt="Imagem ampliada da publicação">','community-image-viewer');overlay.querySelector('img').src=image.currentSrc||image.src;overlay.querySelector('[data-close]').onclick=()=>overlay.remove();overlay.addEventListener('keydown',e=>{if(e.key==='Escape')overlay.remove()});overlay.querySelector('[data-close]').focus();};document.addEventListener('click',e=>{const image=e.target.closest('.feed-media img');if(image)open(image)});document.addEventListener('keydown',e=>{if((e.key==='Enter'||e.key===' ')&&e.target.matches('.feed-media img')){e.preventDefault();open(e.target)}})})();

(()=>{const previous=renderSettings;renderSettings=async function(){await previous();const panel=$('#settingsPanel');if(state.current!=='settings'||!panel)return;const nav=$('.settings-nav');if(!nav||nav.querySelector('[data-credits]'))return;const button=document.createElement('button');button.dataset.credits='1';button.textContent='Créditos e serviços';nav.append(button);button.onclick=()=>{nav.querySelectorAll('button').forEach(b=>b.classList.toggle('active',b===button));panel.innerHTML='<h2>Créditos e serviços</h2><div class="settings-row"><div><strong>Privacidade e seus dados</strong><small>Dados usados, fornecedores, contato e solicitações de exclusão.</small></div><button class="secondary" data-provider-url="https://batcavernaclt.gamersclt.workers.dev/privacidade">Ler aviso</button></div><p>Caverna dos CLTs é um aplicativo independente. Imagens, jogos, marcas e obras pertencem aos seus respectivos titulares.</p><div class="settings-row"><div><strong>IGDB</strong><small>Dados e imagens de jogos fornecidos por IGDB.com. Não há vínculo ou endosso à Caverna dos CLTs.</small></div><button class="secondary" data-provider-url="https://www.igdb.com">Site oficial</button></div><img src="tmdb-logo.svg" alt="TMDB" style="width:110px;height:auto"><div class="settings-row"><div><strong>TMDB</strong><small>This product uses the TMDB API but is not endorsed or certified by TMDB.</small></div><button class="secondary" data-provider-url="https://www.themoviedb.org">Site oficial</button></div><div class="settings-row"><div><strong>DeepL.com</strong><small>Tradução automática de descrições públicas do catálogo, quando disponível. Aplicativo independente, sem endosso do DeepL.</small></div><button class="secondary" data-provider-url="https://www.deepl.com">Site oficial</button></div><div class="settings-row"><div><strong>AniList</strong><small>Dados e imagens de animes fornecidos pela AniList. Aplicativo independente.</small></div><button class="secondary" data-provider-url="https://anilist.co">Site oficial</button></div><div class="settings-row"><div><strong>RetroAchievements</strong><small>Dados de progresso e conquistas fornecidos pelo RetroAchievements. Remover um jogo aqui não altera sua conta no serviço.</small></div><button class="secondary" data-provider-url="https://retroachievements.org">Site oficial</button></div><div class="settings-row"><div><strong>Steam / Valve</strong><small>Steam e o logotipo Steam são marcas da Valve Corporation. Dados fornecidos como disponíveis, sem garantia de exatidão ou disponibilidade. Sem vínculo ou endosso da Valve.</small></div><button class="secondary" data-provider-url="https://store.steampowered.com">Site oficial</button></div><div class="settings-row"><div><strong>Supabase</strong><small>Autenticação, banco de dados, armazenamento e funções do aplicativo.</small></div><button class="secondary" data-provider-url="https://supabase.com">Site oficial</button></div><div class="settings-row"><div><strong>Firebase</strong><small>Serviço de notificações do Android.</small></div><button class="secondary" data-provider-url="https://firebase.google.com">Site oficial</button></div><div class="settings-row"><div><strong>SteamGridDB</strong><small>Artes de jogos fornecidas pela comunidade SteamGridDB. Os direitos pertencem aos respectivos titulares.</small></div><button class="secondary" data-provider-url="https://www.steamgriddb.com">Site oficial</button></div>';panel.querySelectorAll('[data-provider-url]').forEach(b=>b.onclick=()=>api.open(b.dataset.providerUrl));};};})();

(()=>{const removeHints=root=>{if(root.nodeType!==1)return;if(root.hasAttribute('title')){if(!root.hasAttribute('aria-label')&&root.matches('button,a,input'))root.setAttribute('aria-label',root.getAttribute('title'));root.removeAttribute('title')}root.querySelectorAll('[title]').forEach(removeHints);};removeHints(document.documentElement);new MutationObserver(records=>records.forEach(r=>{if(r.type==='attributes')removeHints(r.target);else r.addedNodes.forEach(removeHints)})).observe(document.documentElement,{childList:true,subtree:true,attributes:true,attributeFilter:['title']});})();
document.addEventListener('click',event=>{if(!event.target.closest('[data-credits]'))return;queueMicrotask(()=>{const row=[...document.querySelectorAll('#settingsPanel .settings-row')].find(item=>item.querySelector('strong')?.textContent==='IGDB');if(!row)return;row.querySelector('small').textContent='Game data and media provided by IGDB.com. A IGDB não concede direitos sobre conteúdos de terceiros; esses direitos pertencem aos respectivos titulares.';const button=row.querySelector('button');if(button)button.textContent='Abrir IGDB.com';});});
let pcDetectionResult=null;
function showPcDetection(owner,message){pcDetectionResult={owner,message};if(owner!==state.userId)return;const note=document.querySelector('.pc-game-settings .pc-detection-note');if(note)note.textContent=[message,pcGamePreferences.error(owner)].filter(Boolean).join(' ');}
(()=>{const previous=renderSettings;renderSettings=async function(){
 await previous();if(state.current!=='settings'||state.settingsTab!=='app')return;
 const panel=$('#settingsPanel'),settingsOwner=state.userId;let prefs=await pcGamePreferences.load(settingsOwner);if(state.userId!==settingsOwner||!panel.isConnected||state.current!=='settings'||state.settingsTab!=='app')return;
 const section=document.createElement('section');section.className='pc-game-settings';
 section.innerHTML=`<header class="pc-settings-heading"><div><span class="settings-eyebrow">PRESENÇA E TEMPO DE JOGO</span><h3>Jogos abertos no PC</h3></div><div class="pc-settings-actions"><button type="button" class="secondary" data-pc-detect-now>↻ Verificar agora</button><button type="button" class="primary" data-pc-map>+ Associar executável</button></div></header><div class="pc-preference"><div><strong>Compartilhar atividade deste PC</strong></div><input aria-label="Mostrar jogo detectado aos amigos" type="checkbox" data-pc-enabled ${prefs.enabled!==false?'checked':''}></div><div class="pc-preference"><div><strong>Registrar tempo de jogo</strong><small>Contagem local com o aplicativo aberto.</small></div><input aria-label="Registrar tempo de jogo" type="checkbox" data-pc-track ${prefs.trackTime!==false?'checked':''}></div><div class="pc-detection-note"></div><div class="pc-mapping-toolbar"><h4>Executáveis associados <span data-map-count></span></h4><input type="search" data-map-search aria-label="Buscar associações" placeholder="Buscar jogo ou executável"></div><div data-pc-mappings></div>`;panel.append(section);
 const save=async patch=>{const stored=await pcGamePreferences.update(settingsOwner,patch);prefs=await pcGamePreferences.load(settingsOwner);if(!stored)toast(pcGamePreferences.error(settingsOwner));return stored};section.querySelector('[data-pc-track]').onchange=async e=>{await save({trackTime:e.target.checked})};section.querySelector('[data-pc-enabled]').onchange=async e=>{await save({enabled:e.target.checked});window.dispatchEvent(new Event('batcaverna:presence-refresh'))};if(pcDetectionResult?.owner===settingsOwner||pcGamePreferences.error(settingsOwner))section.querySelector('.pc-detection-note').textContent=[pcDetectionResult?.owner===settingsOwner?pcDetectionResult.message:'',pcGamePreferences.error(settingsOwner)].filter(Boolean).join(' ');
 const searchKey=v=>String(v||'').normalize('NFD').replace(/[\u0300-\u036f]/g,'').toLocaleLowerCase('pt-BR');
 const paint=()=>{const list=section.querySelector('[data-pc-mappings]'),q=searchKey(section.querySelector('[data-map-search]').value);section.querySelector('[data-map-count]').textContent=prefs.mappings.length;list.innerHTML=prefs.mappings.map((m,i)=>({m,i})).filter(({m})=>searchKey(m.name+' '+m.process).includes(q)).map(({m,i})=>`<article class="pc-mapping-row"><span class="pc-exe-icon" aria-hidden="true">EXE</span><div><strong>${esc(m.name)}${m.automatic?'<small class="pc-auto-label">Reconhecido automaticamente</small>':''}</strong><code>${esc(m.process)}${/\.exe$/i.test(m.process)?'':'.exe'}</code></div><button type="button" class="link-button" data-pc-remove="${i}" aria-label="Remover associação de ${esc(m.name)}">Remover</button></article>`).join('')||`<div class="pc-empty">${prefs.mappings.length?'Nenhuma associação encontrada.':'Nenhum executável associado.'}</div>`;list.querySelectorAll('[data-pc-remove]').forEach(b=>b.onclick=async()=>{const selected=prefs.mappings[Number(b.dataset.pcRemove)];await save(current=>({mappings:current.mappings.filter(m=>m.name!==selected.name||m.process!==selected.process)}));paint()})};section.querySelector('[data-map-search]').oninput=paint;section.querySelector('[data-pc-detect-now]').onclick=e=>{const button=e.currentTarget;button.disabled=true;button.textContent='Verificando…';showPcDetection(state.userId,'Verificando jogos abertos…');window.dispatchEvent(new CustomEvent('batcaverna:pc-detect-now',{detail:{manual:true}}));setTimeout(()=>{if(button.isConnected){button.disabled=false;button.textContent='↻ Verificar agora'}},2500)};paint();
 section.querySelector('[data-pc-map]').onclick=async()=>{const owner=state.userId;try{
 const [games,processes]=await Promise.all([api.library('jogos'),call('running_processes')]);if(owner!==state.userId||!section.isConnected)return;
 const o=window.batcavernaPopup(`<header><div><small class="settings-eyebrow">DETECÇÃO NO WINDOWS</small><h2>Associar executável</h2></div><button type="button" class="icon-button" data-close aria-label="Fechar">×</button></header><form class="pc-association-form"><div class="pc-selector-columns"><section><h3>Jogo da biblioteca</h3><input type="search" name="gameSearch" aria-label="Buscar jogo da biblioteca" placeholder="Buscar jogo"><div class="pc-search-results" data-game-results></div></section><section><h3>Programa aberto</h3><div class="pc-process-search"><input type="search" name="processSearch" aria-label="Buscar executável" placeholder="Buscar executável"><button type="button" class="secondary" data-refresh-processes aria-label="Atualizar programas abertos">↻</button></div><div class="pc-search-results" data-process-results></div></section></div><div class="pc-association-summary" aria-live="polite"></div><p class="form-error" role="status"></p><footer><button type="button" class="secondary" data-cancel>Cancelar</button><button class="primary" type="submit" disabled>Salvar associação</button></footer></form>`,'pc-game-dialog');
 const f=o.querySelector('form'),note=f.querySelector('[role=status]');let game=null,process='',running=processes||[];
 const summary=()=>{f.querySelector('.pc-association-summary').textContent=game&&process?game.nome+' → '+process+'.exe':'';f.querySelector('[type=submit]').disabled=!game||!process};
 const drawGames=()=>{const box=f.querySelector('[data-game-results]'),q=searchKey(f.elements.gameSearch.value),found=games.filter(g=>searchKey(g.nome).includes(q));box.innerHTML=found.map(g=>`<button type="button" data-game="${esc(g.id)}" aria-pressed="${game?.id===g.id}"><span><strong>${esc(g.nome)}</strong><small>${esc(g.loja||g.plataforma||'Biblioteca')}</small></span><i aria-hidden="true">${game?.id===g.id?'✓':'+'}</i></button>`).join('')||'<p class="pc-empty">Nenhum jogo encontrado.</p>';box.querySelectorAll('[data-game]').forEach(b=>b.onclick=()=>{game=games.find(g=>String(g.id)===b.dataset.game);drawGames();summary()})};
 const drawProcesses=()=>{const box=f.querySelector('[data-process-results]'),q=searchKey(f.elements.processSearch.value);box.innerHTML=running.filter(p=>searchKey(p).includes(q)).map(p=>`<button type="button" data-process="${esc(p)}" aria-pressed="${process===p}"><code>${esc(p)}.exe</code><i aria-hidden="true">${process===p?'✓':'+'}</i></button>`).join('')||'<p class="pc-empty">Nenhum programa encontrado.</p>';box.querySelectorAll('[data-process]').forEach(b=>b.onclick=()=>{process=b.dataset.process;drawProcesses();summary()})};
 f.elements.gameSearch.oninput=drawGames;f.elements.processSearch.oninput=drawProcesses;f.querySelector('[data-cancel]').onclick=()=>o.remove();f.querySelector('[data-refresh-processes]').onclick=async e=>{const button=e.currentTarget;button.disabled=true;try{running=await call('running_processes');if(!running.includes(process))process='';drawProcesses();summary();note.textContent=''}catch(error){note.textContent=failure(error)}finally{button.disabled=false}};
 f.onsubmit=async e=>{e.preventDefault();if(!game||!running.includes(process)||owner!==state.userId)return;const updated=prefs.mappings.filter(m=>m.name!==game.nome&&searchKey(m.process.replace(/\.exe$/i,''))!==searchKey(process));if(updated.length>=200){note.textContent='Limite de 200 associações atingido.';return}const stored=await save(current=>({mappings:[...current.mappings.filter(m=>m.name!==game.nome&&searchKey(m.process.replace(/\.exe$/i,''))!==searchKey(process)),{name:game.nome,process}]}));if(owner!==state.userId)return;paint();if(stored){o.remove();toast('Executável associado.')}else note.textContent=pcGamePreferences.error(owner);};drawGames();drawProcesses();summary();f.elements.gameSearch.focus();
 }catch(error){toast(failure(error))}};
};})();

// Full-screen read feedback is coordinated by navigation-feedback.js.

function learnPcExecutable(mappings,row,detected){
 const current=Array.isArray(mappings)?mappings:[],process=String(detected?.process||'').replace(/\.exe$/i,'');
 if(!row||detected?.source!=='automatic'||Number(detected.confidence)<82||!process||current.length>=200)return current;
 const normalized=process.toLocaleLowerCase('pt-BR');
 if(current.some(mapping=>mapping.name===row.nome||String(mapping.process||'').replace(/\.exe$/i,'').toLocaleLowerCase('pt-BR')===normalized))return current;
 return [...current,{name:row.nome,process,automatic:true}];
}
// Cumulative sessions remain idempotent when a heartbeat is retried.
function createPcPlayTracker({send,now,uuid,onProgress}){
 let active=null;const pending=[];
 const flush=async session=>{const hours=await send({op:'record_pc_play',item_id:Number(session.id),session:session.key,seconds:session.seconds,close:session!==active});if(hours!=null&&Number.isFinite(Number(hours))&&Number(hours)!==session.lastHours){session.lastHours=Number(hours);onProgress(session.id,Number(hours));}};
 return {reset(){active=null;pending.length=0},async update(row){
  if(active&&String(active.id)!==String(row?.id)){active.seconds=Math.max(active.seconds,Math.floor((now()-active.start)/1000));pending.push(active);active=null;}
  if(row&&!active)active={id:row.id,key:uuid(),start:now(),seconds:0};
  while(pending.length){await flush(pending[0]);pending.shift();}
  if(active){active.seconds=Math.max(0,Math.floor((now()-active.start)/1000));await flush(active);}
 }};
}
(()=>{let owner='',rows=[],loaded=0,busy=false,nextSteam=0,nextLocal=0,cursor=0,lastError=0,nextSync=0;const localUnlocked=new Map();
 // O tempo é contado neste PC e gravado em disco a cada verificação; o servidor recebe o total a cada
 // 10 minutos, ao fechar o jogo ou quando a pessoa volta para a janela.
 const synced=result=>{nextSync=result?.error?Math.min(nextSync,Date.now()+120000):Date.now()+600000;return result};
 window.addEventListener('batcaverna:awake',()=>{nextSync=0;tick()});
 const tracker=createPcPlayTracker({send:input=>{if(owner!==state.userId)throw Error('Conta alterada');const {close,...play}=input;return call('progress_sync',{input:{...play,op:'record',defer:!close,owner}}).then(result=>{if(owner!==state.userId)return;if(close)synced(result);window.dispatchEvent(new CustomEvent('batcaverna:sync-state',{detail:result}));return result.synced?.[String(input.item_id)]?.hours})},now:()=>performance.now(),uuid:()=>crypto.randomUUID(),onProgress:()=>{if(owner!==state.userId)return;loaded=0;window.dispatchEvent(new Event('batcaverna:progress-updated'))}});
 const tick=async event=>{const manual=event?.detail?.manual===true;if(busy||!state.userId||$('#appShell').hidden){if(manual)toast('A verificação já está em andamento.');return}busy=true;const user=state.userId;let foundName='';
 try{
  if(owner!==user){owner=user;rows=[];loaded=nextSteam=nextLocal=nextSync=cursor=0;localUnlocked.clear();tracker.reset()}
  if(manual||Date.now()>=nextSync)await call('progress_sync',{input:{op:'flush',owner:user}}).then(result=>{if(user!==state.userId)return;nextSync=Date.now()+600000;synced(result);window.dispatchEvent(new CustomEvent('batcaverna:sync-state',{detail:result}))});
  if(manual||Date.now()-loaded>(window.BatActivity.awake()?300000:1800000)){try{rows=await api.library('jogos');loaded=Date.now()}catch{loaded=Date.now();if(!rows.length)return}}if(user!==state.userId)return;
  const prefs=await pcGamePreferences.load(user);if(user!==state.userId)return;
  let mappings=Array.isArray(prefs.mappings)?prefs.mappings:[];
  let row=null;if(prefs.trackTime!==false){const detected=await call('detect_pc_game',{input:{names:rows.map(r=>r.nome),mappings}});if(user!==state.userId)return;row=rows.find(r=>r.nome===detected?.name)||null;foundName=row?.nome||'';showPcDetection(user,row?'Jogo detectado: '+row.nome+'.':'Nenhum jogo reconhecido.');
   const learned=learnPcExecutable(mappings,row,detected);if(learned!==mappings){mappings=learned;const stored=await pcGamePreferences.update(user,current=>({mappings:learnPcExecutable(current.mappings,row,detected)}));if(user!==state.userId)return;toast(stored?`Executável reconhecido: ${row.nome} → ${detected.process}.exe`:`Jogo detectado: ${row.nome}. ${pcGamePreferences.error(user)}`);window.dispatchEvent(new CustomEvent('batcaverna:pc-mapping-learned',{detail:{user,name:row.nome,process:detected.process}}));if(state.current==='settings'&&state.settingsTab==='app')renderSettings().catch(()=>{});}else if(manual){toast(row?`Jogo detectado: ${row.nome}.`:'Nenhum jogo foi reconhecido. Use “Associar executável” para escolher o processo aberto.');}
  }
  if(row)rememberHomeGame(row);await tracker.update(row);if(user!==state.userId)return;widgetNow(user,row);
  if(row?.steam_appid&&Date.now()>=nextLocal){nextLocal=Date.now()+60000;try{const local=await api.localSteamAchievements(row.steam_appid);if(!local?.found)nextLocal=Date.now()+600000;else if(localUnlocked.get(row.steam_appid)!==local.unlocked){localUnlocked.set(row.steam_appid,local.unlocked);loaded=0;window.dispatchEvent(new Event('batcaverna:progress-updated'))}}catch{nextLocal=Date.now()+120000}}
  // Do not import the Steam total while the same game has a local active session.
  const linked=[...new Set(rows.filter(r=>String(r.id)!==String(row?.id)).map(r=>Number(r.steam_appid)).filter(id=>id>0))];
  // Horas da Steam: um lote de 5 jogos por minuto só com a janela aberta; depois de passar por toda a
  // biblioteca, espera 3 h. Antes rodava sem parar (inclusive na bandeja) e estourava o limite diário da conta.
  if(linked.length&&state.profile?.steam_id&&window.BatActivity.awake()&&Date.now()>=nextSteam){if(cursor>=linked.length)cursor=0;const batch=linked.slice(cursor,cursor+5);cursor=cursor+5>=linked.length?0:cursor+5;nextSteam=Date.now()+(cursor===0?3*3600000:60000);try{const result=await api.bright({op:'steamSync',appids:batch});if(result.updated){loaded=0;window.dispatchEvent(new Event('batcaverna:progress-updated'))}}catch(error){nextSteam=Date.now()+(/Muitas tentativas|Limite/i.test(String(error?.message||error))?3600000:120000)}}
 }catch(error){showPcDetection(user,foundName?'Jogo detectado: '+foundName+'. Não foi possível confirmar o registro de tempo agora.':'Não foi possível concluir a verificação. Tente novamente.');if(manual)toast(failure(error));else if(user===state.userId&&Date.now()-lastError>300000){lastError=Date.now();toast('Não foi possível registrar o tempo de jogo. Nova tentativa automática em 30 segundos.');}}
 finally{busy=false}};setTimeout(tick,10000);setInterval(tick,30000);
 window.addEventListener('batcaverna:pc-detect-now',tick);
})();

// Widget da área de trabalho: a janela principal avisa o jogo detectado (localStorage, mesma origem)
// e reabre o widget ao entrar, se a pessoa deixou ligado.
let widgetLast='';
function widgetNow(user,row){const value=JSON.stringify({owner:user,name:row?.nome||null});const at=Date.now();
 // Regrava a cada minuto com jogo aberto, para o widget saber que ainda está rodando.
 if(value===widgetLast&&!row)return;widgetLast=value;try{localStorage.setItem('bc-widget-now',JSON.stringify({owner:user,name:row?.nome||null,at}))}catch{}}
(()=>{let opened='';setInterval(()=>{if(!state.userId||$('#appShell')?.hidden||opened===state.userId)return;opened=state.userId;if(localStorage.getItem('bc-widget')==='1')call('desktop_widget',{action:'open'}).catch(()=>{});},3000);})();

// Keep the navigation width as a device preference, independently of account data.
(()=>{
 const sidebar=document.querySelector('.sidebar'),nav=document.querySelector('#mainNav');
 if(!sidebar||!nav)return;
 const key='bc-sidebar-compact-v1',narrow=matchMedia('(max-width: 820px)');
 let compact=false;try{compact=localStorage.getItem(key)==='1'}catch{}
 const toggle=document.createElement('button');toggle.type='button';toggle.className='sidebar-toggle';
 toggle.setAttribute('aria-controls','mainNav');
 toggle.innerHTML='<svg viewBox="0 0 24 24" aria-hidden="true" fill="none" stroke="currentColor" stroke-width="1.7"><rect x="3" y="4" width="18" height="16" rx="3"/><path d="M9 4v16m6-11-3 3 3 3"/></svg><span>Compactar menu</span>';
 sidebar.querySelector('.logo')?.after(toggle);
 for(const button of nav.querySelectorAll('button'))button.setAttribute('aria-label',button.textContent.trim());
 document.querySelector('#sidebarAccount')?.setAttribute('aria-label','Meu perfil');
 const tip=document.createElement('div');tip.id='sidebarLabel';tip.className='sidebar-tooltip';tip.setAttribute('role','tooltip');tip.hidden=true;document.body.append(tip);
 let described=null;
 const hide=()=>{tip.hidden=true;described?.removeAttribute('aria-describedby');described=null;};
 const apply=()=>{
  document.documentElement.classList.toggle('sidebar-compact',compact);
  const label=narrow.matches?'Menu compacto nesta largura':compact?'Expandir menu':'Compactar menu';
  toggle.disabled=narrow.matches;toggle.setAttribute('aria-label',label);toggle.setAttribute('aria-expanded',String(!compact&&!narrow.matches));toggle.querySelector('span').textContent=label;hide();
 };
 toggle.onclick=()=>{compact=!compact;try{localStorage.setItem(key,compact?'1':'0')}catch{}apply()};
 const show=button=>{
  hide();if(!button||!(compact||narrow.matches))return;
  const label=button.getAttribute('aria-label')||button.textContent.trim();if(!label)return;
  described=button;button.setAttribute('aria-describedby',tip.id);tip.textContent=label;tip.hidden=false;
  const rect=button.getBoundingClientRect();tip.style.left=Math.min(rect.right+12,innerWidth-tip.offsetWidth-12)+'px';tip.style.top=Math.max(8,Math.min(rect.top+(rect.height-tip.offsetHeight)/2,innerHeight-tip.offsetHeight-8))+'px';
 };
 sidebar.addEventListener('pointerover',e=>show(e.target.closest('button')));
 sidebar.addEventListener('pointerleave',hide);
 sidebar.addEventListener('focusin',e=>show(e.target.closest('button')));
 sidebar.addEventListener('focusout',hide);sidebar.addEventListener('click',hide);
 sidebar.addEventListener('scroll',()=>{if(described)show(described)},true);window.addEventListener('resize',hide);
 document.addEventListener('keydown',e=>{if(e.key==='Escape')hide()});
 narrow.addEventListener('change',apply);
 window.addEventListener('storage',e=>{if(e.key===key||e.key===null){compact=e.newValue==='1';apply()}});
 apply();
})();
