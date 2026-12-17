// Aba "Conquistas" 4.0 (conceito D): a próxima platina em destaque (anel, o que falta e a raridade),
// as conquistas desbloqueadas recentemente e os jogos em andamento, do mais perto da platina ao mais longe.
// A porcentagem de cada jogo vem do campo "conquistas" (0–100) da coleção; nomes, datas e raridade
// vêm da lista de conquistas da Steam (bright-api "conquistas"), lida só para poucos jogos.
(()=>{'use strict';
 const pct=g=>{if(!g||g.conquistas==null||g.conquistas==='')return -1;const v=Number(g.conquistas);return Number.isFinite(v)?Math.max(0,Math.min(100,v)):-1};
 const label=p=>p>=100?'100%':`${(Math.round(p*10)/10).toLocaleString('pt-BR')}%`;
 const byName=(a,b)=>String(a.nome||'').localeCompare(String(b.nome||''),'pt-BR');
 /** Quase lá (75%+), em andamento, completos (100%) e sem nenhuma conquista. */
 function group(games){
  const out={near:[],progress:[],done:[],untouched:0,tracked:0,average:0};let sum=0;
  for(const g of games||[]){if(!g||(g.categoria&&g.categoria!=='jogos'))continue;const p=pct(g);if(p<0)continue;out.tracked++;sum+=p;
   if(p>=100)out.done.push(g);else if(p>=75)out.near.push(g);else if(p>0)out.progress.push(g);else out.untouched++}
  const byPct=(a,b)=>pct(b)-pct(a)||byName(a,b);out.near.sort(byPct);out.progress.sort(byPct);
  out.done.sort((a,b)=>String(b.updated_at||'').localeCompare(String(a.updated_at||''))||byName(a,b));
  out.average=out.tracked?Math.round(sum/out.tracked):0;return out;
 }
 const rare=a=>{const v=Number(a&&a.raridade);return a&&a.raridade!=null&&Number.isFinite(v)?v:-1};
 /** O que falta para a platina: primeiro as mais comuns (as mais fáceis), sem raridade por último. */
 function remaining(list){
  const left=(list||[]).filter(a=>a&&a.got===false);
  return left.sort((a,b)=>rare(b)-rare(a)||String(a.nome||'').localeCompare(String(b.nome||''),'pt-BR'));
 }
 /** Desbloqueadas recentemente, de vários jogos: [{game, list}] → as mais novas primeiro. */
 function recent(entries,max=5){
  const out=[];for(const e of entries||[])for(const a of (e&&e.list)||[])if(a&&a.got&&/^\d{4}-\d{2}-\d{2}/.test(a.quando||''))out.push({...a,game:e.game});
  return out.sort((a,b)=>String(b.quando).localeCompare(String(a.quando))||rare(a)-rare(b)).slice(0,max);
 }
 /** "hoje", "ontem", "há 3 dias", "há 2 semanas" ou a data. */
 function when(date,now=new Date()){
  const m=/^(\d{4})-(\d{2})-(\d{2})/.exec(date||'');if(!m)return '';
  const d=new Date(Number(m[1]),Number(m[2])-1,Number(m[3])),today=new Date(now.getFullYear(),now.getMonth(),now.getDate());
  const days=Math.round((today-d)/864e5);if(days<=0)return 'hoje';if(days===1)return 'ontem';if(days<7)return `há ${days} dias`;
  if(days<30){const w=Math.floor(days/7);return w===1?'há 1 semana':`há ${w} semanas`}
  return d.toLocaleDateString('pt-BR',{day:'numeric',month:'short',year:d.getFullYear()===today.getFullYear()?undefined:'numeric'}).replace('.','');
 }
 const rarityText=a=>{const r=rare(a);return r<0?'':`${r.toLocaleString('pt-BR')}% dos jogadores`};
 window.BatAchievements={group,label,pct,remaining,recent,when};
 if(typeof navigate!=='function')return;

 // Listas da Steam por jogo, guardadas por 5 minutos na sessão (a API também guarda em cache).
 const lists=new Map();
 function steamList(game){
  const appid=Number(game&&game.steam_appid),steamid=state.profile&&state.profile.steam_id;
  if(!(appid>0)||!steamid||!api.bright)return Promise.resolve(null);
  const key=state.userId+':'+appid,hit=lists.get(key);if(hit&&Date.now()-hit.at<300000)return hit.value;
  const value=api.bright({op:'conquistas',steamid,appid}).then(r=>Array.isArray(r&&r.lista)&&r.progressKnown!==false?r.lista:null).catch(()=>null);
  lists.set(key,{at:Date.now(),value});return value;
 }

 const baseNavigate=navigate;let generation=0;
 const cover=g=>`<img src="icon.png" ${window.BatSensitive?window.BatSensitive.attrs(g):''} data-cover="${esc(coverUrl(g.capa))}" data-cover-name="${esc(g.nome)}" data-cover-game="1" data-cover-format="poster" data-steam-appid="${esc(g.steam_appid||'')}" alt="">`;
 const row=(g,i)=>{const p=pct(g);return `<button type="button" class="ach-row${p>=100?' ach-done':p>=75?' ach-near':''}" data-ach="${i}"><span class="ach-cover">${cover(g)}</span><span class="ach-info"><span class="ach-line"><b>${esc(g.nome)}</b><em>${label(p)}</em></span><span class="ach-bar"><i style="width:${p}%"></i></span><small>${p>=100?'Platinado':p>=75?'Quase lá':'Em andamento'}</small></span></button>`};
 const trophy='<svg viewBox="0 0 24 24" aria-hidden="true"><path d="M8 21h8M12 17v4M7 4h10v5a5 5 0 0 1-10 0z"/><path d="M17 6h3a3 3 0 0 1-3 4M7 6H4a3 3 0 0 0 3 4"/></svg>';
 const ring=(p,sub)=>{const r=72,c=2*Math.PI*r,len=Math.max(0,Math.min(100,p))/100*c;return `<div class="ach-ring" role="img" aria-label="${esc(label(p))} das conquistas"><svg viewBox="0 0 168 168" aria-hidden="true"><circle cx="84" cy="84" r="${r}"/><circle class="ach-ring-value" cx="84" cy="84" r="${r}" stroke-dasharray="${len.toFixed(1)} ${c.toFixed(1)}"/></svg><span><b>${esc(label(p))}</b>${sub?`<small>${esc(sub)}</small>`:''}</span></div>`};

 navigate=async function(view){
  if(view!=='achievements'){generation++;$('#content').classList.remove('achievements-screen');return baseNavigate(view)}
  const ticket=++generation,owner=state.userId;state.current=view;state.navigationSequence=(state.navigationSequence||0)+1;
  document.body.dataset.screen=view;$$('[data-view]').forEach(b=>b.classList.toggle('active',b.dataset.view===view));setPage('Conquistas','CAÇA ÀS CONQUISTAS');
  const host=$('#content');host.className='content achievements-screen';host.removeAttribute('aria-busy');host.innerHTML='<p class="ach-state">Carregando suas conquistas…</p>';
  let games;try{games=await api.library('jogos')}catch(e){if(ticket===generation)host.innerHTML=`<p class="ach-state">${esc(e?.message||'Conquistas indisponíveis no momento.')}</p>`;return}
  const alive=()=>ticket===generation&&state.current===view&&state.userId===owner;
  if(!alive())return;
  const g=group(Array.isArray(games)?games:(games?.items||[]));
  if(!g.tracked){host.innerHTML='<section class="ach-empty"><h2>Nenhum progresso ainda</h2><p>Vincule sua Steam e sincronize a biblioteca para ver o progresso das conquistas aqui.</p></section>';return}
  const all=[...g.near,...g.progress,...g.done];const next=g.near[0]||g.progress[0];const nextP=next?pct(next):0;
  const tiles=[[g.done.length,g.done.length===1?'platina':'platinas','gold'],[g.near.length,'quase lá','pink'],[g.progress.length,'em andamento',''],[g.average+'%','média nos jogos','accent']];
  host.innerHTML=`<header class="ach-head"><div><h2>Conquistas</h2><p>${g.tracked} ${g.tracked===1?'jogo':'jogos'} com conquistas</p></div>
   <div class="ach-filter" role="group" aria-label="Mostrar">${[['progress','Em andamento'],['done','Platinas'],['all','Todos']].map(([k,t],i)=>`<button type="button" data-ach-filter="${k}" aria-pressed="${i===0}">${t}</button>`).join('')}</div></header>
   <div class="ach-tiles">${tiles.map(([v,t,tone])=>`<div class="${tone?'tone-'+tone:''}"><b>${esc(v)}</b><span>${esc(t)}</span></div>`).join('')}</div>
   <div class="ach-top">
    ${next?`<section class="ach-hero" aria-label="Próxima platina"><button type="button" class="ach-hero-cover" data-ach="${all.indexOf(next)}" aria-label="Ver detalhes de ${esc(next.nome)}">${cover(next)}</button>${ring(nextP,'')}
     <div class="ach-hero-info"><span class="ach-kicker">Próxima platina</span><h3>${esc(next.nome)}</h3><p class="ach-hero-sub">Faltam ${esc(label(100-nextP))} para a platina</p><ul class="ach-left" aria-live="polite"></ul></div></section>`
     :`<section class="ach-hero ach-hero-empty"><div class="ach-hero-info"><span class="ach-kicker">Próxima platina</span><h3>Todas platinadas</h3><p class="ach-hero-sub">Comece um jogo novo com conquistas para ver o próximo alvo aqui.</p></div></section>`}
    <section class="ach-recent" aria-label="Desbloqueadas recentemente"><h3>Desbloqueadas recentemente</h3><ol class="ach-timeline"><li class="ach-muted">Carregando…</li></ol></section>
   </div>
   <section class="ach-games"><h3>Jogos <small></small></h3><div class="ach-grid"></div></section>`;
  const grid=host.querySelector('.ach-grid'),count=host.querySelector('.ach-games small');
  const draw=filter=>{const list=filter==='done'?g.done:filter==='all'?all:[...g.near,...g.progress];
   grid.innerHTML=list.map(x=>row(x,all.indexOf(x))).join('')||`<p class="ach-muted">${filter==='done'?'Nenhuma platina ainda. O próximo alvo está logo acima.':'Nenhum jogo em andamento.'}</p>`;
   count.textContent=filter==='done'?'platinados':filter==='all'?'todos':'do mais perto da platina';hydrateCovers(grid)};
  draw('progress');
  host.querySelectorAll('[data-ach-filter]').forEach(b=>b.onclick=()=>{host.querySelectorAll('[data-ach-filter]').forEach(x=>x.setAttribute('aria-pressed',String(x===b)));draw(b.dataset.achFilter)});
  host.onclick=e=>{const b=e.target.closest('[data-ach]');if(!b)return;const item=all[Number(b.dataset.ach)];if(item)openDetails(item)};
  hydrateCovers(host);
  // O que falta na próxima platina.
  const left=host.querySelector('.ach-left');
  if(next&&left){steamList(next).then(list=>{if(!alive()||!left.isConnected)return;
   if(!list){left.innerHTML='';return}
   const miss=remaining(list),sub=host.querySelector('.ach-hero-sub');
   if(sub)sub.textContent=miss.length?`Faltam ${miss.length} ${miss.length===1?'conquista':'conquistas'} · ${list.length-miss.length} de ${list.length}`:'Tudo desbloqueado: só falta sincronizar.';
   left.innerHTML=miss.slice(0,3).map(a=>`<li><span class="ach-ico" aria-hidden="true">${trophy}</span><span><b>${esc(a.nome)}</b>${a.desc?`<small>${esc(a.desc)}</small>`:''}</span><em>${esc(rarityText(a))}</em></li>`).join('');});}
  // Linha do tempo: as listas dos jogos mais recentes com vínculo à Steam (até 6).
  const timeline=host.querySelector('.ach-timeline');
  const candidates=all.filter(x=>Number(x.steam_appid)>0).sort((a,b)=>String(b.updated_at||'').localeCompare(String(a.updated_at||''))).slice(0,6);
  if(!candidates.length||!(state.profile&&state.profile.steam_id)){timeline.innerHTML='<li class="ach-muted">Vincule sua Steam em Configurações › Integrações para ver as conquistas recentes.</li>';return}
  const entries=await Promise.all(candidates.map(async game=>({game,list:await steamList(game)})));
  if(!alive()||!timeline.isConnected)return;
  const items=recent(entries,5);
  timeline.innerHTML=items.length?items.map(a=>{const r=rare(a),gold=r>=0&&r<5;return `<li><i aria-hidden="true"></i><span><b>${esc(a.nome)}</b><small>${esc(a.game.nome)} · ${esc(when(a.quando))}</small></span>${r>=0?`<em class="${gold?'ach-rare':''}">${esc(r.toLocaleString('pt-BR'))}%</em>`:''}</li>`}).join(''):'<li class="ach-muted">Nenhuma conquista recente nos seus jogos da Steam.</li>';
 };
})();
