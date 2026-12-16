// Início 3.0: destaque à esquerda e, ao lado, "Continue de onde parou" (com % de conquistas) e a meta do ano.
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
 window.BatHomeV3={resume,goal};
 if(typeof renderHome!=='function')return;

 const base=renderHome;let generation=0;
 renderHome=async function(){
  const ticket=++generation;await base.apply(this,arguments);
  if(ticket!==generation||state.current!=='home')return;
  const host=$('#content'),columns=host.querySelector('.dashboard-columns');if(!columns)return;
  host.classList.add('home-v3');columns.querySelector('.home-side')?.remove();
  const games=Array.isArray(state.resumeGames)?state.resumeGames:[],ach=window.BatAchievements;
  const active=document.querySelector('.home-hero-art')?.getAttribute('data-cover-name');
  const activeId=games.find(g=>g&&g.nome===active)?.id;
  const list=resume(games,3,activeId);
  const side=document.createElement('aside');side.className='home-side';side.setAttribute('aria-label','Resumo rápido');
  const row=(g,i)=>{const p=ach?ach.pct(g):-1;return `<button type="button" class="home-side-game" data-side-game="${i}"><img src="icon.png" ${window.BatSensitive?window.BatSensitive.attrs(g):''} data-cover="${esc(coverUrl(g.capa))}" data-cover-name="${esc(g.nome)}" data-cover-game="1" data-cover-format="poster" data-steam-appid="${esc(g.steam_appid||'')}" alt=""><span><b>${esc(g.nome)}</b>${p>=0?`<span class="home-side-bar"><i style="width:${p}%"></i></span><small>${esc(ach.label(p))}${p>=75&&p<100?' · quase lá':' das conquistas'}</small>`:`<small>${esc(formatPlaytime(g.horas))} h jogadas</small>`}</span></button>`};
  side.innerHTML=`<section class="home-side-card"><header><h3>Continue de onde parou</h3><button type="button" class="link-button" data-side-all>Ver tudo</button></header>${list.length?list.map(row).join(''):'<p class="muted">Nenhum outro jogo em andamento.</p>'}</section><section class="home-side-card home-side-goal" data-side-goal><span class="eyebrow">META</span><b>Carregando…</b></section>`;
  columns.append(side);hydrateCovers(side);
  side.querySelectorAll('[data-side-game]').forEach(b=>b.onclick=()=>window.batcavernaOpenDetails?.(list[Number(b.dataset.sideGame)]));
  side.querySelector('[data-side-all]').onclick=()=>host.querySelector('.continuity')?.scrollIntoView({behavior:'smooth',block:'start'});
  let summary=null;try{summary=await call('play_summary')}catch{summary=null}
  if(ticket!==generation||!side.isConnected)return;
  const year=new Date().getFullYear(),g=goal(window.BatRhythm?window.BatRhythm.progress(games,summary&&summary.goals,year):null),card=side.querySelector('[data-side-goal]');
  card.innerHTML=`<span class="eyebrow">${esc(g.title.toUpperCase())}</span><b>${esc(g.detail)}</b>${g.empty?'<button type="button" class="secondary" data-side-goal-edit>Definir meta</button>':`<span class="home-side-bar goal"><i style="width:${g.pct}%"></i></span><small>${esc(g.note)}</small>`}`;
  card.querySelector('[data-side-goal-edit]')?.addEventListener('click',()=>host.querySelector('.rhythm-goals')?.scrollIntoView({behavior:'smooth',block:'center'}));
 };
})();
