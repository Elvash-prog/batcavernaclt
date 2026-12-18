// Início 4.0 (conceito A): cabeçalho com data, busca e sininho; destaque grande; "Continue de onde parou" em capas;
// números da coleção; e, à direita, a meta do ano em anel, quem está online, o desafio ativo e a atividade dos amigos.
(()=>{'use strict';
 const playing=g=>/progresso|jogando/i.test(String(g&&g.status||''));
 const stamp=g=>Date.parse(g&&(g.updated_at||g.data))||0;
 /** Até {@code max} jogos em andamento, os mais recentes primeiro, sem repetir o destaque. */
 function resume(games,max=3,skip=null){
  return (games||[]).filter(g=>g&&(!g.categoria||g.categoria==='jogos')&&playing(g)&&String(g.id)!==String(skip))
   .sort((a,b)=>stamp(b)-stamp(a)||String(a.nome||'').localeCompare(String(b.nome||''),'pt-BR')).slice(0,max);
 }
 /** Texto e porcentagem do card da meta do ano. */
 function goal(p){
  if(!p||!p.finishGoal)return {title:`Meta ${p&&p.year||new Date().getFullYear()}`,detail:'Defina quantos jogos quer zerar este ano.',pct:0,empty:true};
  const left=Math.max(0,p.finishGoal-p.done);
  return {title:`Meta ${p.year}`,detail:`${p.done} de ${p.finishGoal} jogos zerados`,note:left?`Faltam ${left} para bater a meta`:'Meta batida! 🎉',pct:p.finishPct,empty:false};
 }
 /** Selo da capa: zerado/platinado em dourado, % de conquistas (rosa a partir de 75%) ou "JOGANDO". */
 function badge(g,pct){
  const s=String(g&&g.status||'').normalize('NFD').replace(/[\u0300-\u036f]/g,'').toLowerCase();
  if(/platina|100%/.test(s))return {label:'PLATINADO',tone:'gold'};
  if(/zerado|finaliz|conclu/.test(s))return {label:'ZERADO',tone:'gold'};
  if(pct>0&&pct<100)return {label:`${(Math.round(pct*10)/10).toLocaleString('pt-BR')}%`,tone:pct>=75?'pink':'accent'};
  if(pct>=100)return {label:'100%',tone:'gold'};
  return {label:'JOGANDO',tone:'accent'};
 }
 /** "Bom dia", "Boa tarde" ou "Boa noite" pela hora local. */
 const salute=(date=new Date())=>{const h=date.getHours();return h>=5&&h<12?'Bom dia':h>=12&&h<18?'Boa tarde':'Boa noite'};
 /** Data do cabeçalho, ex.: "Quarta, 16 de dezembro". */
 function today(date=new Date()){const t=date.toLocaleDateString('pt-BR',{weekday:'long',day:'numeric',month:'long'}).replace('-feira','');return t.charAt(0).toUpperCase()+t.slice(1)}
 /** Tempo relativo curto para a atividade dos amigos. */
 function ago(value,now=Date.now()){const t=Date.parse(value||'');if(!t)return '';const m=Math.max(0,Math.round((now-t)/60000));if(m<1)return 'agora';if(m<60)return `há ${m} min`;const h=Math.round(m/60);if(h<24)return `há ${h} h`;const d=Math.round(h/24);return d===1?'ontem':`há ${d} dias`}
 window.BatHomeV3={resume,goal,badge,salute,today,ago};
 if(typeof renderHome!=='function')return;

 const svg=d=>`<svg viewBox="0 0 24 24" aria-hidden="true" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="${d}"/></svg>`;
 const SEARCH='M11 4a7 7 0 1 0 0 14 7 7 0 0 0 0-14zM20 20l-3.5-3.5',BELL='M6 9a6 6 0 0 1 12 0c0 6 3 7 3 7H3s3-1 3-7M10 20a2 2 0 0 0 4 0';
 const cover=(g,format)=>`<img loading="lazy" src="icon.png" ${window.BatSensitive?window.BatSensitive.attrs(g):''} data-cover="${esc(coverUrl(g.capa))}" data-cover-name="${esc(g.nome)}" data-cover-game="1" data-cover-format="${format}" data-steam-appid="${esc(g.steam_appid||'')}" alt="">`;
 let generation=0;

 function header(host){
  const welcome=host.querySelector(':scope>.studio-welcome');if(!welcome||welcome.querySelector('.home-v4-tools'))return;
  const eyebrow=welcome.querySelector('.studio-eyebrow');if(eyebrow)eyebrow.textContent=today();
  const title=welcome.querySelector('.hero-greeting');const name=state.profile&&(state.profile.nome||state.profile.slug);if(title&&name)title.textContent=`${salute()}, ${name}`;
  const tools=document.createElement('div');tools.className='home-v4-tools';
  tools.innerHTML=`<form class="home-v4-search" role="search"><label>${svg(SEARCH)}<input type="search" name="q" placeholder="Buscar na sua biblioteca…" aria-label="Buscar na sua biblioteca"><kbd>Ctrl K</kbd></label></form><button type="button" class="home-v4-bell" aria-label="Notificações">${svg(BELL)}<i hidden></i></button>`;
  const add=welcome.querySelector('.studio-add');if(add){add.textContent='+ Adicionar';tools.append(add)}welcome.append(tools);
  tools.querySelector('form').onsubmit=e=>{e.preventDefault();const q=e.target.elements.q.value.trim();state.libraryCategory='jogos';state.libraryQuery=q;navigate('library')};
  const bell=tools.querySelector('.home-v4-bell'),count=tools.querySelector('.home-v4-bell i');
  bell.onclick=()=>document.querySelector('#notificationBell')?.click();
  const sync=()=>{const source=document.querySelector('#bellCount'),n=source&&!source.hidden?Number(source.textContent)||0:0;count.hidden=n<1;count.textContent=n>9?'9+':String(n)};sync();const source=document.querySelector('#bellCount');if(source){const watch=new MutationObserver(()=>{if(!bell.isConnected){watch.disconnect();return}sync()});watch.observe(source,{childList:true,characterData:true,subtree:true,attributes:true,attributeFilter:['hidden']})}
 }

 function continueGrid(main,games,skip){
  const list=resume(games,5,skip),ach=window.BatAchievements;
  const box=document.createElement('section');box.className='home-v4-continue';box.setAttribute('aria-label','Continue de onde parou');
  box.innerHTML=`<header><h3>Continue de onde parou</h3><button type="button" class="link-button" data-continue-all>Ver biblioteca</button></header>`+(`<div class="home-v4-covers">${list.map((g,i)=>{const p=ach?ach.pct(g):-1,b=badge(g,p);const hours=Number(playtimeHours(g.horas))||0;
   const caption=p>=75&&p<100?'Quase lá':hours?`${formatPlaytime(g.horas)} h jogadas`:'Em andamento';
   return `<button type="button" class="home-v4-cover" data-continue="${i}" title="${esc(g.nome)}"><span class="home-v4-art">${cover(g,'poster')}<em class="tone-${b.tone}">${esc(b.label)}</em></span><b>${esc(g.nome)}</b><span class="home-v4-bar tone-${b.tone}"><i style="width:${Math.max(0,Math.min(100,p))}%"></i></span><small>${esc(caption)}</small></button>`}).join('')}</div>`);
  if(!list.length)return;main.append(box);hydrateCovers(box);
  box.querySelectorAll('[data-continue]').forEach(b=>b.onclick=()=>window.batcavernaOpenDetails?.(list[Number(b.dataset.continue)]));
  box.querySelector('[data-continue-all]').onclick=()=>{state.libraryCategory='jogos';navigate('library')};
 }

 // Desafios e atividade mudam devagar: reaproveita a resposta por 60 s ao voltar para o Início.
 const memo=new Map();
 function cached(key,load,ttl=60000){const k=String(typeof state!=='undefined'&&state.userId||'')+':'+key,hit=memo.get(k),now=Date.now();
  if(hit&&now-hit.at<ttl)return hit.value;const value=Promise.resolve().then(load);memo.set(k,{at:now,value});value.catch(()=>memo.delete(k));return value}

 function online(side){
  const card=document.createElement('section');card.className='home-side-card home-v4-online';side.append(card);
  let last='';const paint=()=>{if(!card.isConnected)return false;if(document.hidden)return true;const friends=typeof window.batcavernaFriends==='function'?window.batcavernaFriends():[],presence=window.batcavernaFriendPresence||(()=>null);
   const list=window.BatSocialOverview?window.BatSocialOverview.online(friends,presence):[];const initial=n=>(String(n||'').trim()[0]||'?').toLocaleUpperCase('pt-BR');
   const html=`<header><h3>Online agora</h3><small>${list.length} de ${friends.length}</small></header>`+(list.length?list.slice(0,5).map(({friend,text,game})=>`<button type="button" class="home-v4-friend" data-friend="${esc(friend.id)}"><span class="home-v4-avatar"><img src="icon.png" data-private-src="${esc(friend.avatar_url||'')}" alt=""><i>${esc(initial(friend.nome))}</i></span><span><b>${esc(friend.nome||'Amigo')}</b><small class="${game?'is-game':''}">${esc(text)}</small></span></button>`).join(''):`<p class="muted">${friends.length?'Nenhum amigo online agora.':'Adicione amigos para ver quem está jogando.'}</p>`);if(last===html)return true;last=html;card.innerHTML=html;
   card.querySelectorAll('[data-friend]').forEach(b=>b.onclick=()=>{state.profileUser=b.dataset.friend;navigate('profile')});
   Promise.resolve().then(()=>hydrateMedia(card)).catch(()=>{});return true};
  paint();const timer=setInterval(()=>{if(!paint())clearInterval(timer)},15000);
 }

 async function challenge(side,alive){
  const C=window.BatChallenges;if(!C)return;let list=[];try{list=await cached('challenges',()=>call('challenges'))}catch{list=[]}
  if(!alive())return;const active=(Array.isArray(list)?list:[]).find(c=>c&&c.status==='active');if(!active)return;
  const d=C.describe(active),card=document.createElement('section');card.className='home-side-card home-v4-challenge';
  card.innerHTML=`<span class="eyebrow">DESAFIO${d.status?' · '+esc(d.status.toUpperCase()):''}</span><b>${esc(d.title||'Desafio entre amigos')}</b><div class="home-v4-duel"><span>Você</span><span class="home-v4-bar"><i style="width:${d.mePct}%"></i></span><strong>${esc(d.me)}</strong></div><div class="home-v4-duel them"><span>${esc(d.friend)}</span><span class="home-v4-bar tone-pink"><i style="width:${d.themPct}%"></i></span><strong>${esc(d.them)}</strong></div>`;
  card.onclick=()=>document.querySelector('#challenges')?.scrollIntoView({behavior:'smooth',block:'center'});
  const anchor=side.querySelector('.home-v4-online');anchor?anchor.after(card):side.append(card);
 }

 async function activity(side,alive){
  let rows=[];try{rows=await cached('feed',()=>call('community',{input:{op:'game_feed',action:'list',data:{}}}))}catch{rows=[]}
  if(!alive())return;rows=(Array.isArray(rows)?rows:[]).filter(r=>r&&String(r.user_id)!==String(state.userId)).slice(0,3);if(!rows.length)return;
  const model=window.BatGameFeed,card=document.createElement('section');card.className='home-side-card home-v4-activity';
  card.innerHTML=`<header><h3>Atividade</h3><button type="button" class="link-button" data-feed-all>Ver feed</button></header>`+rows.map(r=>{const act=model?model.action(r):'',tone=/platin|zerou/i.test(act)?'gold':'accent';return `<p><b>${esc(r.author?.nome||'Amigo')}</b> ${esc(act.toLowerCase())} <span class="tone-${tone}">${esc(r.title?.nome||'um jogo')}</span><small>${esc(ago(r.created_at))}</small></p>`}).join('');
  card.querySelector('[data-feed-all]').onclick=()=>navigate('game-feed');side.append(card);
 }

 const base=renderHome;
 renderHome=async function(){
  const ticket=++generation;await base.apply(this,arguments);
  if(ticket!==generation||state.current!=='home')return;
  const host=$('#content'),columns=host.querySelector('.dashboard-columns');if(!columns)return;
  host.classList.add('home-v3','home-v4');host.classList.remove('library-v4');columns.querySelector('.home-side')?.remove();header(host);
  const invite=host.querySelector(':scope>.retro-invite'),welcome=host.querySelector(':scope>.studio-welcome');if(invite&&welcome)welcome.after(invite);
  const owner=state.userId,alive=()=>ticket===generation&&state.current==='home'&&state.userId===owner&&columns.isConnected;
  const games=Array.isArray(state.resumeGames)?state.resumeGames:[];
  const libraryNav=document.querySelector('#mainNav [data-view="library"]');if(libraryNav){let n=libraryNav.querySelector('.nav-count');if(!n){n=document.createElement('em');n.className='nav-count';libraryNav.append(n)}n.textContent=games.length?String(games.length):'';n.hidden=!games.length}
  const active=document.querySelector('.home-hero-art')?.getAttribute('data-cover-name');
  const activeGame=games.find(g=>g&&g.nome===active);
  const main=document.createElement('div');main.className='home-v4-main';
  const hero=columns.querySelector('.home-hero');if(hero){main.append(hero);
   if(activeGame&&!hero.querySelector('.home-v4-poster')){const poster=document.createElement('span');poster.className='home-v4-poster';poster.setAttribute('aria-hidden','true');poster.innerHTML=cover(activeGame,'poster');hero.append(poster);hydrateCovers(poster)}}
  columns.prepend(main);continueGrid(main,games,activeGame&&activeGame.id);
  const metrics=host.querySelector(':scope>.studio-metrics');if(metrics)main.append(metrics);
  const continuity=host.querySelector('.continuity h2');if(continuity)continuity.textContent='Tudo em andamento';
  const side=document.createElement('aside');side.className='home-side';side.setAttribute('aria-label','Resumo rápido');
  side.innerHTML='<section class="home-side-card home-side-goal" data-side-goal><span class="eyebrow">META</span><b>Carregando…</b></section>';
  columns.append(side);online(side);void challenge(side,alive);void activity(side,alive);
  // A meta do ano carrega depois, sem segurar a troca de aba.
  void call('play_summary').catch(()=>null).then(summary=>{
  if(!alive()||!side.isConnected)return;
  const year=new Date().getFullYear(),g=goal(window.BatRhythm?window.BatRhythm.progress(games,summary&&summary.goals,year):null),card=side.querySelector('[data-side-goal]');
  const pct=Math.max(0,Math.min(100,Math.round(Number(g.pct)||0)));
  card.innerHTML=`<span class="home-v4-ring" style="--pct:${g.empty?0:pct}"><b>${g.empty?'—':pct+'%'}</b></span><span class="home-v4-goal-copy"><span class="eyebrow">${esc(g.title.toUpperCase())}</span><b>${esc(g.detail)}</b>${g.empty?'<button type="button" class="secondary" data-side-goal-edit>Definir meta</button>':`<small>${esc(g.note)}</small>`}</span>`;
  card.querySelector('[data-side-goal-edit]')?.addEventListener('click',()=>host.querySelector('.rhythm-goals')?.scrollIntoView({behavior:'smooth',block:'center'}));
  });
 };
 document.addEventListener('keydown',e=>{if((e.ctrlKey||e.metaKey)&&!e.altKey&&e.key.toLowerCase()==='k'){const input=document.querySelector('.home-v4-search input');if(input){e.preventDefault();input.focus();input.select()}}});
})();
