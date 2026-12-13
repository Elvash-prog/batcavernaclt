// "Seu ritmo" no Início: horas jogadas no PC por semana, metas do ano e sorteio do backlog.
// As horas vêm das sessões registradas pelo detector de jogos (clt_play_summary);
// metas ficam na conta (clt_save_goals) e valem no Windows e no Android.
(()=>{'use strict';
 const norm=v=>String(v||'').normalize('NFD').replace(/[̀-ͯ]/g,'').toLowerCase();
 const yearOf=v=>{const m=/^(\d{4})-/.exec(String(v||''));return m?Number(m[1]):0};
 const finished=item=>/(zerad|platina|100%|conclu|finaliz)/.test(norm(item.status));
 const inBacklog=item=>/backlog/.test(norm(item.status));
 const genresOf=item=>(Array.isArray(item.generos)?item.generos:String(item.generos||'').split(/\s*[•,|]\s*/)).map(g=>String(g).trim()).filter(Boolean);
 const platformOf=item=>String(item.plataforma||'').replace(/^[^\p{L}\p{N}]+/u,'').trim();
 const estimate=item=>Math.max(0,Number(String(item.tempo_est??'').replace(',','.'))||0);
 // Curto: até 15 h · Médio: 15 a 40 h · Longo: mais de 40 h (pela estimativa do título).
 const durationOf=item=>{const h=estimate(item);return !h?'':h<=15?'curto':h<=40?'medio':'longo'};

 /** Progresso das metas do ano a partir dos jogos da coleção. */
 function progress(games,goals,year){
  const list=(games||[]).filter(Boolean),done=list.filter(g=>finished(g)&&yearOf(g.data)===year).length,backlog=list.filter(inBacklog).length;
  const sameYear=goals&&Number(goals.year)===year,finishGoal=sameYear&&Number(goals.finish_goal)>0?Number(goals.finish_goal):0;
  const backlogGoal=goals&&goals.backlog_goal!=null&&goals.backlog_goal!==''?Number(goals.backlog_goal):null;
  return {year,done,finishGoal,finishPct:finishGoal?Math.min(100,Math.round(done/finishGoal*100)):0,backlog,backlogGoal,backlogLeft:backlogGoal==null?null:Math.max(0,backlog-backlogGoal)};
 }
 /** Opções de filtro do sorteio (gêneros e plataformas presentes no backlog). */
 function options(games){
  const backlog=(games||[]).filter(g=>g&&inBacklog(g)),count=(fn)=>{const m=new Map();for(const g of backlog)for(const v of [].concat(fn(g)))if(v)m.set(v,(m.get(v)||0)+1);return [...m].sort((a,b)=>b[1]-a[1]||a[0].localeCompare(b[0],'pt-BR')).map(([v])=>v)};
  return {genres:count(genresOf),platforms:count(platformOf),total:backlog.length};
 }
 /** Candidatos ao sorteio com os filtros escolhidos. */
 function candidates(games,filters={}){
  return (games||[]).filter(g=>g&&inBacklog(g)
   &&(!filters.genre||genresOf(g).includes(filters.genre))
   &&(!filters.platform||platformOf(g)===filters.platform)
   &&(!filters.duration||durationOf(g)===filters.duration));
 }
 function raffle(games,filters={},random=Math.random,avoid=null){
  let pool=candidates(games,filters);if(pool.length>1&&avoid)pool=pool.filter(g=>g!==avoid&&(avoid.id==null||g.id!==avoid.id));
  return pool.length?pool[Math.floor(random()*pool.length)%pool.length]:null;
 }
 window.BatRhythm={progress,options,candidates,raffle,durationOf};
 if(typeof document==='undefined'||typeof navigate!=='function')return;

 const esc=v=>String(v??'').replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
 const call=(cmd,args)=>typeof invoke==='function'?invoke(cmd,args):Promise.reject(new Error('indisponível'));
 const fmt=h=>{const n=Number(h)||0;return (n>=10?Math.round(n):Math.round(n*10)/10).toLocaleString('pt-BR')+' h'};
 const shortDate=iso=>{const m=/^(\d{4})-(\d{2})-(\d{2})/.exec(String(iso||''));return m?`${m[3]}/${m[2]}`:''};
 let summary=null,summaryAt=0,games=null,last=null;
 async function loadSummary(force){if(!force&&summary&&Date.now()-summaryAt<120000)return summary;try{summary=await call('play_summary');summaryAt=Date.now()}catch{summary=summary||{}}return summary}
 async function loadGames(){try{const r=await api.library('jogos');games=Array.isArray(r)?r.flat():[]}catch{games=games||[]}return games}
 window.batcavernaPlaySummary=()=>loadSummary(false);

 function chart(weeks){
  const max=Math.max(1,...weeks.map(w=>Number(w.hours)||0)),now=weeks[weeks.length-1];
  const bars=weeks.map((w,i)=>{const h=Number(w.hours)||0;return `<div class="rhythm-bar${i===weeks.length-1?' current':''}" title="Semana de ${esc(shortDate(w.week))}: ${esc(fmt(h))}"><i style="height:${Math.max(h?6:2,Math.round(h/max*100))}%"></i></div>`}).join('');
  return `<div class="rhythm-chart" role="img" aria-label="Horas jogadas no PC nas últimas ${weeks.length} semanas">${bars}</div><div class="rhythm-axis"><span>${esc(shortDate(weeks[0]?.week))}</span><span>Esta semana · ${esc(fmt(now?.hours))}</span></div>`;
 }
 function hoursCard(data,year){
  const weeks=Array.isArray(data?.weeks)?data.weeks:[],total=data?.years?.[String(year)]?.hours||0,any=weeks.some(w=>Number(w.hours)>0)||total>0;
  return `<article class="rhythm-card rhythm-hours"><header><small>HORAS NO PC</small><b>${esc(fmt(total))}</b><span>em ${year}</span></header>
   ${weeks.length?chart(weeks):''}
   ${any?'':'<p class="rhythm-hint">Abra seus jogos de PC com o BatCaverna aberto: o tempo é registrado sozinho.</p>'}</article>`;
 }
 function goalsCard(p){
  const finish=p.finishGoal?`<div class="rhythm-goal"><div class="rhythm-goal-head"><span>Zerar em ${p.year}</span><b>${p.done} de ${p.finishGoal}</b></div><div class="rhythm-meter"><i style="width:${p.finishPct}%"></i></div><small>${p.done>=p.finishGoal?'Meta batida! 🎉':`Faltam ${p.finishGoal-p.done}`}</small></div>`
   :`<div class="rhythm-goal empty"><span>Zerados em ${p.year}</span><b>${p.done}</b><small>Defina quantos quer zerar no ano.</small></div>`;
  const back=p.backlogGoal!=null?`<div class="rhythm-goal"><div class="rhythm-goal-head"><span>Backlog até ${p.backlogGoal}</span><b>${p.backlog} na fila</b></div><div class="rhythm-meter"><i style="width:${p.backlog<=p.backlogGoal?100:Math.max(4,Math.round(p.backlogGoal/Math.max(1,p.backlog)*100))}%"></i></div><small>${p.backlogLeft?`Faltam ${p.backlogLeft} para a meta`:'Meta batida! 🎉'}</small></div>`
   :`<div class="rhythm-goal empty"><span>No backlog</span><b>${p.backlog}</b><small>Defina até quantos quer chegar.</small></div>`;
  return `<article class="rhythm-card rhythm-goals"><header><small>METAS DE ${p.year}</small><button type="button" class="rhythm-link" data-rhythm-edit>${p.finishGoal||p.backlogGoal!=null?'Editar':'Definir metas'}</button></header>${finish}${back}
   <form class="rhythm-goal-form" hidden><label>Zerar no ano<input type="number" name="finish" min="0" max="1000" value="${p.finishGoal||''}" placeholder="Ex.: 24"></label><label>Backlog até<input type="number" name="backlog" min="0" max="100000" value="${p.backlogGoal??''}" placeholder="Ex.: ${Math.max(0,p.backlog-20)}"></label><div><button type="submit" class="primary">Salvar</button><button type="button" class="secondary" data-rhythm-cancel>Cancelar</button></div><p class="rhythm-status" role="status"></p></form></article>`;
 }
 function raffleCard(opts){
  const sel=(name,label,values)=>`<label><span>${label}</span><select name="${name}"><option value="">Qualquer</option>${values.map(v=>`<option value="${esc(v)}">${esc(v)}</option>`).join('')}</select></label>`;
  return `<article class="rhythm-card rhythm-raffle"><header><small>SORTEIO DO BACKLOG</small><span>${opts.total} na fila</span></header>
   <form class="rhythm-raffle-form">${sel('genre','Gênero',opts.genres.slice(0,40))}${sel('platform','Plataforma',opts.platforms)}<label><span>Duração</span><select name="duration"><option value="">Qualquer</option><option value="curto">Curto (até 15 h)</option><option value="medio">Médio (15–40 h)</option><option value="longo">Longo (40 h+)</option></select></label>
   <button type="submit" class="primary" ${opts.total?'':'disabled'}>🎲 Sortear</button></form><div class="rhythm-pick" aria-live="polite"></div></article>`;
 }
 function showPick(box,item,filters){
  if(!item){box.innerHTML='<p class="rhythm-hint">Nenhum jogo do backlog combina com esses filtros.</p>';return}
  const est=Number(String(item.tempo_est??'').replace(',','.'))||0,cover=(()=>{try{return typeof coverUrl==='function'?coverUrl(item.capa):item.capa}catch{return ''}})();
  box.innerHTML=`<div class="rhythm-picked"><img alt="" src="icon.png" data-cover="${esc(cover)}" data-cover-name="${esc(item.nome)}" data-cover-game="1" data-cover-format="poster" data-steam-appid="${esc(item.steam_appid||'')}"><div><small>QUE TAL JOGAR</small><b>${esc(item.nome)}</b><span>${esc([platformOf(item),est?`~${fmt(est)}`:'',genresOf(item).slice(0,2).join(' · ')].filter(Boolean).join(' · '))}</span><div class="rhythm-pick-actions"><button type="button" class="primary" data-rhythm-open>Ver detalhes</button><button type="button" class="secondary" data-rhythm-again>Sortear outro</button></div></div></div>`;
  if(typeof hydrateCovers==='function')hydrateCovers(box);
  box.querySelector('[data-rhythm-open]').onclick=()=>{if(typeof window.batcavernaOpenDetails==='function')void window.batcavernaOpenDetails({...item})};
  box.querySelector('[data-rhythm-again]').onclick=()=>{last=raffle(games,filters,Math.random,last);showPick(box,last,filters)};
 }
 let building=false;
 async function mount(force=false){
  if(state.current!=='home'||building)return;const content=document.querySelector('#content');if(!content||(!force&&content.querySelector('.rhythm-panel')))return;
  if(!content.querySelector('.studio-metrics,.home-summary,.dashboard-columns'))return;
  building=true;
  try{
   const year=new Date().getFullYear(),[data,list]=await Promise.all([loadSummary(force),loadGames()]);
   if(state.current!=='home'||!content.isConnected)return;content.querySelector('.rhythm-panel')?.remove();
   const panel=document.createElement('section');panel.className='rhythm-panel';panel.setAttribute('aria-label','Seu ritmo');
   panel.innerHTML=`<h2 class="rhythm-title">Seu ritmo</h2><div class="rhythm-grid">${hoursCard(data,year)}${goalsCard(progress(list,data?.goals,year))}${raffleCard(options(list))}</div>`;
   // Logo abaixo do resumo (ou do destaque), nunca dentro de um bloco recolhido.
   const anchor=content.querySelector(':scope>.studio-metrics')||content.querySelector(':scope>.home-summary')||content.querySelector(':scope>.dashboard-columns');anchor?anchor.after(panel):content.append(panel);
   wire(panel,year);
  }finally{building=false}
 }
 function wire(panel,year){
  const form=panel.querySelector('.rhythm-goal-form'),edit=panel.querySelector('[data-rhythm-edit]');
  edit.onclick=()=>{form.hidden=!form.hidden;if(!form.hidden)form.querySelector('input')?.focus()};
  panel.querySelector('[data-rhythm-cancel]').onclick=()=>{form.hidden=true};
  form.onsubmit=async e=>{e.preventDefault();const status=form.querySelector('.rhythm-status'),btn=form.querySelector('[type=submit]'),f=new FormData(form);
   const finish=Number(f.get('finish'))||0,backlogRaw=String(f.get('backlog')||'').trim();btn.disabled=true;status.textContent='Salvando…';
   try{const goals=await call('save_goals',{input:{year,finish,backlog:backlogRaw===''?null:Number(backlogRaw)}});summary={...(summary||{}),goals};await mount(true)}
   catch(err){status.textContent=typeof failure==='function'?failure(err):'Não foi possível salvar as metas.';btn.disabled=false}};
  const raffleForm=panel.querySelector('.rhythm-raffle-form'),pick=panel.querySelector('.rhythm-pick');
  raffleForm.onsubmit=e=>{e.preventDefault();const f=new FormData(raffleForm),filters={genre:f.get('genre')||'',platform:f.get('platform')||'',duration:f.get('duration')||''};last=raffle(games,filters,Math.random,last);showPick(pick,last,filters)};
 }
 const base=navigate;
 navigate=async function(view,...args){const result=await base.call(this,view,...args);if(view==='home')void mount();return result};
 new MutationObserver(()=>{if(state.current==='home')void mount()}).observe(document.querySelector('#content')||document.body,{childList:true});
})();
