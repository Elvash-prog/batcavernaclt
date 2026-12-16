// Aba "Conquistas" (repaginada 3.0): média, platinas, próxima platina e o progresso de cada jogo.
// Usa o campo "conquistas" (0–100) da coleção; a sincronização da Steam mantém o número em dia.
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
 window.BatAchievements={group,label,pct};
 if(typeof navigate!=='function')return;

 const baseNavigate=navigate;let generation=0;
 const cover=g=>`<img src="icon.png" ${window.BatSensitive?window.BatSensitive.attrs(g):''} data-cover="${esc(coverUrl(g.capa))}" data-cover-name="${esc(g.nome)}" data-cover-game="1" data-cover-format="poster" data-steam-appid="${esc(g.steam_appid||'')}" alt="">`;
 const row=(g,i)=>{const p=pct(g);return `<button type="button" class="ach-row${p>=100?' ach-done':p>=75?' ach-near':''}" data-ach="${i}"><span class="ach-cover">${cover(g)}</span><span class="ach-info"><span class="ach-line"><b>${esc(g.nome)}</b><em>${p>=100?'🏆 100%':label(p)}</em></span><span class="ach-bar"><i style="width:${p}%"></i></span></span></button>`};
 const ring=v=>`<div class="ach-ring" style="--ach:${v}" role="img" aria-label="Média de ${v}% das conquistas"><span>${v}%</span></div>`;

 navigate=async function(view){
  if(view!=='achievements'){generation++;$('#content').classList.remove('achievements-screen');return baseNavigate(view)}
  const ticket=++generation,owner=state.userId;state.current=view;state.navigationSequence=(state.navigationSequence||0)+1;
  document.body.dataset.screen=view;$$('[data-view]').forEach(b=>b.classList.toggle('active',b.dataset.view===view));setPage('Conquistas','CAÇA ÀS CONQUISTAS');
  const host=$('#content');host.className='content achievements-screen';host.removeAttribute('aria-busy');host.innerHTML='<p class="ach-state">Carregando suas conquistas…</p>';
  let games;try{games=await api.library('jogos')}catch(e){if(ticket===generation)host.innerHTML=`<p class="ach-state">${esc(e?.message||'Conquistas indisponíveis no momento.')}</p>`;return}
  if(ticket!==generation||state.current!==view||state.userId!==owner)return;
  const g=group(Array.isArray(games)?games:(games?.items||[]));
  if(!g.tracked){host.innerHTML='<section class="ach-empty"><span class="eyebrow">CONQUISTAS</span><h2>Nenhum progresso ainda</h2><p>Vincule sua Steam e sincronize a biblioteca para ver o progresso das conquistas aqui.</p></section>';return}
  const all=[...g.near,...g.progress,...g.done];const next=g.near[0]||g.progress[0];
  const section=(title,list,offset,tone)=>list.length?`<section class="ach-section ach-${tone}"><h3><i aria-hidden="true"></i>${title} <small>${list.length}</small></h3><div class="ach-list">${list.map((x,k)=>row(x,offset+k)).join('')}</div></section>`:'';
  const nextP=next?pct(next):0;
  host.innerHTML=`<header class="ach-head"><span class="eyebrow">CAÇA ÀS CONQUISTAS</span><h2>Conquistas</h2></header><div class="ach-top"><section class="ach-hero">${ring(g.average)}<div class="ach-stats">
   <div><b class="ach-gold">${g.done.length}</b><span>${g.done.length===1?'platina':'platinas'}</span></div>
   <div><b class="ach-pink">${g.near.length}</b><span>quase lá</span></div>
   <div><b>${g.progress.length}</b><span>em andamento</span></div>
   <div><b>${g.tracked}</b><span>jogos com conquistas</span></div></div></section>
   ${next?`<button type="button" class="ach-next" data-ach="${all.indexOf(next)}"><span class="ach-next-cover">${cover(next)}</span><span class="ach-next-info"><span class="eyebrow">PRÓXIMA PLATINA</span><b>${esc(next.nome)}</b><span class="ach-bar ach-gold-bar"><i style="width:${nextP}%"></i></span><small>Faltam ${label(100-nextP)} · ${label(nextP)}</small></span></button>`:'<section class="ach-next ach-next-empty"><span class="eyebrow">PRÓXIMA PLATINA</span><b>Comece um jogo com conquistas</b></section>'}</div>
   <div class="ach-sections">${section('Quase lá',g.near,0,'near')}${section('Em andamento',g.progress,g.near.length,'progress')}${section('Completos',g.done,g.near.length+g.progress.length,'done')}</div>`;
  host.onclick=e=>{const b=e.target.closest('[data-ach]');if(!b)return;const item=all[Number(b.dataset.ach)];if(item)openDetails(item)};
  hydrateCovers(host);
 };
})();
