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
 /** Itens da fila na ordem salva (ignora o que saiu da coleção). */
 function queueItems(games,ids){const byId=new Map((games||[]).filter(Boolean).map(g=>[String(g.id),g]));return (ids||[]).map(id=>byId.get(String(id))).filter(Boolean)}
 /** Move um id da fila uma posição para cima (-1) ou para baixo (+1). */
 function moveId(ids,id,delta){const list=(ids||[]).map(String),i=list.indexOf(String(id)),j=i+delta;if(i<0||j<0||j>=list.length)return list;[list[i],list[j]]=[list[j],list[i]];return list}
 /** Placar da comparação com um amigo: zerados de cada lado, quem zerou primeiro e quem jogou mais. */
 function compareStats(common){
  const out={total:0,bothDone:0,meDone:0,friendDone:0,meFirst:0,friendFirst:0,meMoreHours:0,friendMoreHours:0};
  for(const g of common||[]){out.total++;const a=g.me||{},b=g.friend||{},da=finished(a),db=finished(b);if(da)out.meDone++;if(db)out.friendDone++;if(da&&db){out.bothDone++;if(a.data&&b.data&&a.data!==b.data){if(String(a.data)<String(b.data))out.meFirst++;else out.friendFirst++}}
   const ha=Number(a.horas)||0,hb=Number(b.horas)||0;if(ha>hb)out.meMoreHours++;else if(hb>ha)out.friendMoreHours++}
  return out;
 }
 /** Virada do ano: em janeiro, enquanto não há meta para o ano novo, resume o ano anterior
  *  e sugere a próxima meta (um pouco acima do que foi zerado ou da meta antiga). */
 function turn(games,goals,years,now=new Date()){
  const year=now.getFullYear();if(now.getMonth()!==0)return null;
  if(goals&&Number(goals.year)===year&&Number(goals.finish_goal)>0)return null;
  const prev=year-1,done=(games||[]).filter(g=>g&&finished(g)&&yearOf(g.data)===prev).length;
  const prevGoal=goals&&Number(goals.year)===prev&&Number(goals.finish_goal)>0?Number(goals.finish_goal):0;
  const hours=Math.round(Number(years?.[String(prev)]?.hours)||0),base=Math.max(done,prevGoal);
  const suggestion=base>0?Math.min(1000,base+Math.max(1,Math.round(base*.1))):12;
  return {year,prev,done,prevGoal,hit:prevGoal>0&&done>=prevGoal,hours,suggestion};
 }
 window.BatRhythm={progress,options,candidates,raffle,durationOf,queueItems,moveId,compareStats,turn};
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
 function turnCard(t){
  const goalLine=t.prevGoal?(t.hit?`Meta de ${t.prevGoal} batida! 🎉`:`A meta era ${t.prevGoal}.`):'';
  return `<article class="rhythm-turn" data-year-turn="${t.year}"><div class="rhythm-turn-text"><small>FELIZ ${t.year}! 🎆</small><h3>Em ${t.prev} você zerou ${t.done} ${t.done===1?'jogo':'jogos'}${t.hours?` e jogou ${t.hours.toLocaleString('pt-BR')} h no PC`:''}.</h3>${goalLine?`<p>${goalLine}</p>`:''}<p>Que tal zerar <b>${t.suggestion}</b> em ${t.year}?</p></div><div class="rhythm-turn-actions"><button type="button" class="primary" data-turn-accept>Definir meta de ${t.suggestion}</button><button type="button" class="secondary" data-turn-other>Escolher outro número</button><button type="button" class="rhythm-link" data-turn-later>Agora não</button><span class="rhythm-status" role="status"></span></div></article>`;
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
 function queueThumb(g,cls){let cover='';try{cover=typeof coverUrl==='function'?coverUrl(g.capa):g.capa}catch{}return `<span class="${cls}" aria-hidden="true">${cover?`<img alt="" src="icon.png" data-cover="${esc(cover)}" data-cover-name="${esc(g.nome)}" data-cover-game="1" data-cover-format="poster" data-steam-appid="${esc(g.steam_appid||'')}">`:'<i>◇</i>'}</span>`}
 function queueMeta(g){return [platformOf(g),estimate(g)?`~${fmt(estimate(g))}`:''].filter(Boolean).join(' · ')}
 function queueTools(g,i,n){return `<span class="rhythm-queue-tools"><button type="button" data-queue-move="-1" title="Subir" aria-label="Subir ${esc(g.nome)}" ${i?'':'disabled'}>↑</button><button type="button" data-queue-move="1" title="Descer" aria-label="Descer ${esc(g.nome)}" ${i<n-1?'':'disabled'}>↓</button><button type="button" data-queue-remove title="Tirar da fila" aria-label="Tirar ${esc(g.nome)} da fila">✕</button></span>`}
 function queueCard(list,ids){
  const items=queueItems(list,ids),inQueue=new Set(items.map(g=>String(g.id))),total=items.reduce((s,g)=>s+estimate(g),0);
  const choices=(list||[]).filter(g=>g&&inBacklog(g)&&!inQueue.has(String(g.id))).sort((a,b)=>String(a.nome).localeCompare(String(b.nome),'pt-BR'));
  const [first,...rest]=items;
  const hero=first?`<div class="rhythm-queue-next" data-queue-id="${esc(first.id)}">${queueThumb(first,'rhythm-queue-cover')}<div class="rhythm-queue-next-info"><small>A SEGUIR</small><button type="button" class="rhythm-queue-name" data-queue-open title="Ver detalhes">${esc(first.nome)}</button><span>${esc(queueMeta(first))}</span>${queueTools(first,0,items.length)}</div></div>`:'';
  const rows=rest.map((g,k)=>{const i=k+1;return `<li data-queue-id="${esc(g.id)}"><span class="rhythm-queue-pos">${i+1}</span>${queueThumb(g,'rhythm-queue-thumb')}<button type="button" class="rhythm-queue-name" data-queue-open title="Ver detalhes">${esc(g.nome)}<small>${esc(queueMeta(g))}</small></button>${queueTools(g,i,items.length)}</li>`}).join('');
  const picker=items.length<20&&choices.length?`<div class="rhythm-queue-add"><button type="button" class="rhythm-queue-add-toggle" data-queue-picker aria-expanded="false">＋ Adicionar do backlog</button><div class="rhythm-queue-picker" hidden><input type="search" data-queue-search placeholder="Buscar no backlog (${choices.length})" aria-label="Buscar jogo do backlog"><div class="rhythm-queue-options">${choices.slice(0,200).map(g=>`<button type="button" data-queue-add="${esc(g.id)}" data-name="${esc(String(g.nome||'').toLocaleLowerCase('pt-BR'))}">${queueThumb(g,'rhythm-queue-thumb')}<span><b>${esc(g.nome)}</b><small>${esc(queueMeta(g))}</small></span><i aria-hidden="true">＋</i></button>`).join('')}</div></div></div>`:'';
  return `<article class="rhythm-card rhythm-queue"><header><small>PRÓXIMOS DA FILA</small><span>${items.length?`${items.length} ${items.length===1?'jogo':'jogos'}${total?` · ~${esc(fmt(total))}`:''}`:''}</span></header>
   ${items.length?`${hero}${rest.length?`<ol class="rhythm-queue-list">${rows}</ol>`:''}`:'<div class="rhythm-queue-empty"><span aria-hidden="true">☰</span><p class="rhythm-hint">Monte a ordem do que jogar a seguir: adicione jogos do backlog aqui ou pelo sorteio.</p></div>'}
   ${picker}
   <p class="rhythm-status" role="status"></p></article>`;
 }
 function showPick(box,item,filters){
  if(!item){box.innerHTML='<p class="rhythm-hint">Nenhum jogo do backlog combina com esses filtros.</p>';return}
  const est=Number(String(item.tempo_est??'').replace(',','.'))||0,cover=(()=>{try{return typeof coverUrl==='function'?coverUrl(item.capa):item.capa}catch{return ''}})();
  box.innerHTML=`<div class="rhythm-picked"><img alt="" src="icon.png" data-cover="${esc(cover)}" data-cover-name="${esc(item.nome)}" data-cover-game="1" data-cover-format="poster" data-steam-appid="${esc(item.steam_appid||'')}"><div><small>QUE TAL JOGAR</small><b>${esc(item.nome)}</b><span>${esc([platformOf(item),est?`~${fmt(est)}`:'',genresOf(item).slice(0,2).join(' · ')].filter(Boolean).join(' · '))}</span><div class="rhythm-pick-actions"><button type="button" class="primary" data-rhythm-open>Ver detalhes</button><button type="button" class="secondary" data-rhythm-queue>＋ Fila</button><button type="button" class="secondary" data-rhythm-again>Sortear outro</button></div></div></div>`;
  if(typeof hydrateCovers==='function')hydrateCovers(box);
  box.querySelector('[data-rhythm-open]').onclick=()=>{if(typeof window.batcavernaOpenDetails==='function')void window.batcavernaOpenDetails({...item})};
  const add=box.querySelector('[data-rhythm-queue]'),queued=(summary?.queue||[]).map(String).includes(String(item.id));if(queued){add.disabled=true;add.textContent='Na fila ✓'}
  add.onclick=async()=>{add.disabled=true;if(await saveQueue([...(summary?.queue||[]),item.id]))add.textContent='Na fila ✓';else add.disabled=false};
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
   const t=turn(list,data?.goals,data?.years),dismissed=(()=>{try{return localStorage.getItem('bc-year-turn-'+year)==='1'}catch{return false}})();
   panel.innerHTML=`<h2 class="rhythm-title">Seu ritmo</h2>${t&&!dismissed?turnCard(t):''}<div class="rhythm-grid">${hoursCard(data,year)}${goalsCard(progress(list,data?.goals,year))}${queueCard(list,data?.queue)}${raffleCard(options(list))}</div>`;
   // Logo abaixo do resumo (ou do destaque), nunca dentro de um bloco recolhido.
   const anchor=content.querySelector(':scope>.studio-metrics')||content.querySelector(':scope>.home-summary')||content.querySelector(':scope>.dashboard-columns');anchor?anchor.after(panel):content.append(panel);
   wire(panel,year);
  }finally{building=false}
 }
 // Salva a fila no servidor e redesenha só o cartão da fila.
 async function saveQueue(ids){
  const panel=document.querySelector('.rhythm-panel'),status=panel?.querySelector('.rhythm-queue .rhythm-status');if(status)status.textContent='Salvando…';
  try{const saved=await call('save_queue',{items:ids.map(Number).filter(n=>n>0).slice(0,20)});summary={...(summary||{}),queue:Array.isArray(saved)?saved:ids};refreshQueue();return true}
  catch(err){if(status)status.textContent=typeof failure==='function'?failure(err):'Não foi possível salvar a fila.';return false}
 }
 function refreshQueue(){const panel=document.querySelector('.rhythm-panel'),old=panel?.querySelector('.rhythm-queue');if(!old)return;const holder=document.createElement('div');holder.innerHTML=queueCard(games,summary?.queue);const card=holder.firstElementChild;old.replaceWith(card);wireQueue(card)}
 function wireQueue(card){
  const ids=()=>(summary?.queue||[]).map(String);
  card.querySelectorAll('[data-queue-id]').forEach(row=>{const id=row.dataset.queueId,item=(games||[]).find(g=>String(g.id)===id);
   row.querySelector('[data-queue-open]').onclick=()=>{if(item&&typeof window.batcavernaOpenDetails==='function')void window.batcavernaOpenDetails({...item})};
   row.querySelectorAll('[data-queue-move]').forEach(b=>b.onclick=()=>saveQueue(moveId(ids(),id,Number(b.dataset.queueMove))));
   row.querySelector('[data-queue-remove]').onclick=()=>saveQueue(ids().filter(x=>x!==id));});
  const toggle=card.querySelector('[data-queue-picker]'),picker=card.querySelector('.rhythm-queue-picker'),search=card.querySelector('[data-queue-search]');
  if(toggle&&picker){toggle.onclick=()=>{const open=picker.hidden;picker.hidden=!open;toggle.setAttribute('aria-expanded',String(open));if(open){if(typeof hydrateCovers==='function')hydrateCovers(picker);search?.focus()}};
   search.oninput=()=>{const q=search.value.trim().toLocaleLowerCase('pt-BR');picker.querySelectorAll('[data-queue-add]').forEach(b=>{b.hidden=!!q&&!b.dataset.name.includes(q)})};
   picker.querySelectorAll('[data-queue-add]').forEach(b=>b.onclick=()=>{b.disabled=true;void saveQueue([...ids(),b.dataset.queueAdd])});}
  const covers=[...card.querySelectorAll('.rhythm-queue-next,.rhythm-queue-list')];if(typeof hydrateCovers==='function')covers.forEach(node=>hydrateCovers(node));
 }
 function wire(panel,year){
  wireQueue(panel.querySelector('.rhythm-queue'));
  const form=panel.querySelector('.rhythm-goal-form'),edit=panel.querySelector('[data-rhythm-edit]');
  edit.onclick=()=>{form.hidden=!form.hidden;if(!form.hidden)form.querySelector('input')?.focus()};
  panel.querySelector('[data-rhythm-cancel]').onclick=()=>{form.hidden=true};
  form.onsubmit=async e=>{e.preventDefault();const status=form.querySelector('.rhythm-status'),btn=form.querySelector('[type=submit]'),f=new FormData(form);
   const finish=Number(f.get('finish'))||0,backlogRaw=String(f.get('backlog')||'').trim();btn.disabled=true;status.textContent='Salvando…';
   try{const goals=await call('save_goals',{input:{year,finish,backlog:backlogRaw===''?null:Number(backlogRaw)}});summary={...(summary||{}),goals};await mount(true)}
   catch(err){status.textContent=typeof failure==='function'?failure(err):'Não foi possível salvar as metas.';btn.disabled=false}};
  const turnBox=panel.querySelector('.rhythm-turn');
  if(turnBox){const hide=()=>{try{localStorage.setItem('bc-year-turn-'+year,'1')}catch{}turnBox.remove()};
   turnBox.querySelector('[data-turn-later]').onclick=hide;
   turnBox.querySelector('[data-turn-other]').onclick=()=>{form.hidden=false;form.querySelector('input')?.focus();form.scrollIntoView({block:'center',behavior:'smooth'})};
   turnBox.querySelector('[data-turn-accept]').onclick=async e=>{const b=e.currentTarget,status=turnBox.querySelector('.rhythm-status'),t=turn(games,summary?.goals,summary?.years);if(!t)return hide();b.disabled=true;status.textContent='Salvando…';
    try{const old=summary?.goals,goals=await call('save_goals',{input:{year,finish:t.suggestion,backlog:old&&old.backlog_goal!=null?Number(old.backlog_goal):null}});summary={...(summary||{}),goals};await mount(true)}
    catch(err){status.textContent=typeof failure==='function'?failure(err):'Não foi possível salvar a meta.';b.disabled=false}};}
  const raffleForm=panel.querySelector('.rhythm-raffle-form'),pick=panel.querySelector('.rhythm-pick');
  raffleForm.onsubmit=e=>{e.preventDefault();const f=new FormData(raffleForm),filters={genre:f.get('genre')||'',platform:f.get('platform')||'',duration:f.get('duration')||''};last=raffle(games,filters,Math.random,last);showPick(pick,last,filters)};
 }
 // Perfil de amigo: comparar as duas bibliotecas.
 const compareRow=(g)=>{const a=g.me||{},b=g.friend||{},h=v=>Number(v)?fmt(v):'—',st=v=>esc(String(v||'—').replace(/^[^\p{L}\p{N}]+/u,''));return `<tr><th scope="row">${esc(g.nome)}</th><td>${st(a.status)}<small>${h(a.horas)}${a.data?` · ${esc(shortDate(a.data))}/${esc(String(a.data).slice(2,4))}`:''}</small></td><td>${st(b.status)}<small>${h(b.horas)}${b.data?` · ${esc(shortDate(b.data))}/${esc(String(b.data).slice(2,4))}`:''}</small></td></tr>`};
 async function openCompare(friendId,friendName){
  const o=popup(`<button class="detail-close icon-button" data-close aria-label="Fechar">×</button><div class="compare-sheet"><small class="compare-eyebrow">COMPARAR BIBLIOTECAS</small><h2>Você e ${esc(friendName||'seu amigo')}</h2><div class="compare-body"><p class="rhythm-hint">Comparando…</p></div></div>`,'compare-modal');
  const body=o.querySelector('.compare-body');
  try{const r=await call('compare_library',{friend:String(friendId)});if(!r){body.innerHTML='<p class="rhythm-hint">Essa comparação só fica disponível entre amigos.</p>';return}
   const common=Array.isArray(r.common)?r.common:[],st=compareStats(common),name=esc(friendName||'Amigo');
   const tile=(v,l)=>`<div class="compare-tile"><b>${v}</b><span>${l}</span></div>`;
   body.innerHTML=`<div class="compare-tiles">${tile(st.total,'jogos em comum')}${tile(`${st.meDone} × ${st.friendDone}`,`zerados (você × ${name})`)}${tile(`${st.meFirst} × ${st.friendFirst}`,'quem zerou primeiro')}${tile(`${st.meMoreHours} × ${st.friendMoreHours}`,'quem jogou mais horas')}</div>
    <p class="compare-note">Você tem ${Number(r.mine)||0} jogos e ${name} tem ${Number(r.theirs)||0}.</p>
    ${common.length?`<div class="compare-table-wrap"><table class="compare-table"><thead><tr><th>Jogo</th><th>Você</th><th>${name}</th></tr></thead><tbody>${common.map(compareRow).join('')}</tbody></table></div>`:'<p class="rhythm-hint">Nenhum jogo em comum ainda.</p>'}`;
  }catch(err){body.innerHTML=`<p class="rhythm-hint">${esc(typeof failure==='function'?failure(err):'Não foi possível comparar agora.')}</p>`}
 }
 window.batcavernaCompareLibrary=openCompare;
 if(typeof renderProfile==='function'){const baseProfile=renderProfile;renderProfile=async function(userId=null,...rest){const result=await baseProfile.call(this,userId,...rest);
  if(userId&&String(userId)!==String(state.userId)&&state.current==='profile'){const actions=document.querySelector('#content .profile-actions');if(actions&&!actions.querySelector('[data-compare-library]')){const b=document.createElement('button');b.type='button';b.className='secondary';b.dataset.compareLibrary='1';b.textContent='⇄ Comparar bibliotecas';const name=document.querySelector('#content .profile-info h2')?.textContent||'';b.onclick=()=>void openCompare(userId,name);actions.append(b)}}
  return result}}
 const base=navigate;
 navigate=async function(view,...args){const result=await base.call(this,view,...args);if(view==='home')void mount();return result};
 new MutationObserver(()=>{if(state.current==='home')void mount()}).observe(document.querySelector('#content')||document.body,{childList:true});
})();
