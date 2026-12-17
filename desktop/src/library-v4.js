// Biblioteca 4.0 (conceito B): cabeçalho com resumo e categorias, filtros num painel à esquerda,
// abas de status em pílulas "Todos · N" e capas com selo de status, horas e barra de conquistas.
(()=>{'use strict';
 const fold=v=>String(v||'').normalize('NFD').replace(/[\u0300-\u036f]/g,'').toLowerCase();
 /** Selo da capa conforme o status (e a % de conquistas nos jogos). Sem selo para backlog comum. */
 function badge(row,pct=-1,now=Date.now()){
  const s=fold(row&&row.status),game=!row||!row.categoria||row.categoria==='jogos';
  if(/platina|100%/.test(s))return {label:'PLATINADO',tone:'gold'};
  if(/zerado|finaliz|conclu/.test(s))return {label:game?'ZERADO':'CONCLUÍDO',tone:'gold'};
  if(/assistido/.test(s))return {label:'ASSISTIDO',tone:'gold'};
  if(/favorit/.test(s))return {label:'FAVORITO',tone:'pink'};
  if(/assistindo|maratonando/.test(s))return {label:'ASSISTINDO',tone:'accent'};
  if(/progresso|jogando/.test(s)){if(pct>0&&pct<100)return {label:`${(Math.round(pct*10)/10).toLocaleString('pt-BR')}%`,tone:pct>=75?'pink':'accent'};return {label:'JOGANDO',tone:'accent'}}
  if(/abandon|desist/.test(s))return {label:'ABANDONADO',tone:'muted'};
  if(/paus/.test(s))return {label:'PAUSADO',tone:'muted'};
  const created=Date.parse(row&&row.created_at||'');if(created&&now-created<14*86400000&&now>=created)return {label:'NOVO',tone:'violet'};
  return null;
 }
 /** Contagem por valor (plataforma ou gênero), do mais comum ao menos comum. */
 function tally(rows,pick,max=8){
  const map=new Map();for(const r of rows||[])for(const v of pick(r)){const k=String(v||'').trim();if(k)map.set(k,(map.get(k)||0)+1)}
  return [...map].sort((a,b)=>b[1]-a[1]||a[0].localeCompare(b[0],'pt-BR')).slice(0,max).map(([label,count])=>({label,count}));
 }
 /** "Todos (5)" → "Todos · 5". */
 const pill=text=>String(text||'').replace(/\s*\((\d+)\)\s*$/,' · $1');
 window.BatLibraryV4={badge,tally,pill};
 if(typeof drawLibrary!=='function')return;

 const KINDS=[['jogos','Jogos','#mainNav [data-collection="jogos"]'],['filmes','Filmes e séries','#mainNav [data-collection="filmes"]'],['animes','Animes','#mainNav [data-collection="animes"]'],['retro','Retrô','#mainNav [data-discover-kind="retro"]']];
 const genresOf=r=>typeof genreList==='function'?genreList(r.generos):String(r.generos||'').split(/[,;/]/);

 function header(content){
  const hero=content.querySelector('#libraryCollectionHero');if(!hero||hero.querySelector('.library-v4-kinds'))return;
  const active=state.libraryCategory==='series'?'filmes':state.libraryCategory;
  const kinds=document.createElement('div');kinds.className='library-v4-kinds';kinds.setAttribute('role','group');kinds.setAttribute('aria-label','Coleções');
  kinds.innerHTML=KINDS.map(([key,label])=>`<button type="button" data-v4-kind="${key}" aria-pressed="${key===active}" class="${key===active?'active':''}">${label}</button>`).join('');
  kinds.querySelectorAll('[data-v4-kind]').forEach(b=>b.onclick=()=>{if(b.classList.contains('active'))return;document.querySelector(KINDS.find(k=>k[0]===b.dataset.v4Kind)[2])?.click()});
  hero.append(kinds);
  const add=content.querySelector('#addItem');if(add){add.textContent='＋ Adicionar';hero.append(add)}
 }

 function filters(content,rows){
  let body=content.querySelector(':scope>.library-v4-body');
  if(!body){body=document.createElement('div');body.className='library-v4-body';body.innerHTML='<aside class="library-v4-filters" aria-label="Filtros"></aside><div class="library-v4-results"></div>';(content.querySelector('.library-controls')||content.querySelector('#libraryGroups')).after(body)}
  const aside=body.querySelector('.library-v4-filters'),results=body.querySelector('.library-v4-results');
  ['.cavern-lib-bar','#activeLibraryFilters','#statusTabs','#genreChips','#libraryGroups'].forEach(sel=>{const n=content.querySelector(sel);if(n)results.append(n)});
  const platform=content.querySelector('#libraryPlatform'),genre=content.querySelector('#libraryGenre'),sort=content.querySelector('#librarySort');
  if(!aside.childElementCount){
   aside.innerHTML=`<section data-v4-platforms><h4>PLATAFORMA</h4><div class="library-v4-chips"></div></section><section data-v4-genres><h4>GÊNERO</h4><div class="library-v4-genres"></div></section><section data-v4-sort><h4>ORDENAR</h4></section>${state.libraryCategory==='jogos'?raffleSection(rows):''}`;
   wireRaffle(aside,rows);
  }
  if(sort&&sort.parentElement!==aside.querySelector('[data-v4-sort]'))aside.querySelector('[data-v4-sort]').append(sort);
  const set=(select,value)=>{if(!select)return;select.value=select.value===value?'':value;select.dispatchEvent(new Event('change',{bubbles:true}))};
  const has=(select,value)=>!!select&&[...select.options].some(o=>o.value===value);
  const plats=tally(rows,r=>[r.plataforma||r.loja],6).filter(p=>has(platform,p.label));
  const chipBox=aside.querySelector('.library-v4-chips');
  chipBox.innerHTML=plats.length?plats.map(p=>`<button type="button" data-v4-platform="${esc(p.label)}" aria-pressed="${platform&&platform.value===p.label}">${esc(p.label)} · ${p.count}</button>`).join(''):'<small class="muted">Nenhuma plataforma registrada.</small>';
  chipBox.querySelectorAll('[data-v4-platform]').forEach(b=>b.onclick=()=>set(platform,b.dataset.v4Platform));
  aside.querySelector('[data-v4-platforms]').hidden=!platform;
  const gens=tally(rows,genresOf,8).filter(g=>has(genre,g.label));
  const genreBox=aside.querySelector('.library-v4-genres');
  genreBox.innerHTML=gens.length?gens.map(g=>`<button type="button" data-v4-genre="${esc(g.label)}" aria-pressed="${genre&&genre.value===g.label}"><span>${esc(g.label)}</span><small>${g.count}</small></button>`).join(''):'<small class="muted">Nenhum gênero registrado.</small>';
  genreBox.querySelectorAll('[data-v4-genre]').forEach(b=>b.onclick=()=>set(genre,b.dataset.v4Genre));
  aside.querySelector('[data-v4-genres]').hidden=!genre;
 }

 // Sorteio do backlog: fica só na Biblioteca; o jogo sorteado aparece sozinho na grade.
 const PLATFORMS=['PC','PlayStation 5','PlayStation 4','PlayStation 3','PlayStation 2','PlayStation','PS Vita','PSP','Xbox Series','Xbox One','Xbox 360','Xbox','Switch','Wii U','Wii','GameCube','Nintendo 64','Nintendo 3DS','Nintendo DS','Game Boy Advance','Game Boy','Super Nintendo','NES','Mega Drive','Master System','Dreamcast','Steam Deck','Mac','Linux','Mobile'];
 const cleanPlatform=v=>String(v||'').replace(/^[^\p{L}\p{N}]+/u,'').trim();
 /** Todas as plataformas conhecidas mais as que aparecem na coleção, com quantos jogos do backlog cada uma tem. */
 function platformOptions(rows){
  const R=window.BatRhythm,backlog=R?R.candidates(rows,{}):[],count=new Map();
  for(const g of backlog){const p=cleanPlatform(g.plataforma);if(p)count.set(p,(count.get(p)||0)+1)}
  const extra=[...count.keys()].filter(p=>!PLATFORMS.includes(p)).sort((a,b)=>a.localeCompare(b,'pt-BR'));
  return [...PLATFORMS,...extra].map(label=>({label,count:count.get(label)||0}));
 }
 let picked={id:'',name:''},lastPick=null;
 function raffleSection(rows){
  const R=window.BatRhythm;if(!R)return '';
  const opts=R.options(rows),genres=[...new Set([...opts.genres,...tally(rows,genresOf,200).map(g=>g.label)])];
  const option=(v,label)=>`<option value="${esc(v)}">${esc(label)}</option>`;
  return `<section class="library-v4-raffle" data-v4-raffle-box><b>🎲 Sorteio do backlog</b><small>${opts.total} ${opts.total===1?'jogo':'jogos'} na fila</small>
   <form data-v4-raffle-form><label><span>Gênero</span><select name="genre"><option value="">Qualquer</option>${genres.map(g=>option(g,g)).join('')}</select></label>
   <label><span>Plataforma</span><select name="platform"><option value="">Qualquer</option>${platformOptions(rows).map(p=>option(p.label,p.count?`${p.label} (${p.count})`:p.label)).join('')}</select></label>
   <label><span>Duração</span><select name="duration"><option value="">Qualquer</option><option value="curto">Curto (até 15 h)</option><option value="medio">Médio (15–40 h)</option><option value="longo">Longo (40 h+)</option></select></label>
   <button type="submit" class="primary" data-v4-raffle ${opts.total?'':'disabled'}>Sortear</button><p class="library-v4-raffle-note" role="status"></p></form></section>`;
 }
 function resetFilters(){for(const id of ['#libraryPlatform','#libraryGenre']){const n=document.querySelector(id);if(n&&n.value){n.value='';n.dispatchEvent(new Event('change',{bubbles:true}))}}}
 function showOnly(game){
  picked={id:String(game.id),name:String(game.nome||'')};state.libraryStatus='all';resetFilters();
  state.libraryQuery=picked.name;const search=document.querySelector('#librarySearch');if(search)search.value=picked.name;
  drawLibrary();document.querySelector('.library-v4-picked')?.scrollIntoView({block:'start',behavior:'smooth'});
 }
 function clearPick(redraw=true){picked={id:'',name:''};if(!redraw)return;state.libraryQuery='';const search=document.querySelector('#librarySearch');if(search)search.value='';drawLibrary()}
 function wireRaffle(aside,rows){
  const form=aside.querySelector('[data-v4-raffle-form]');if(!form)return;
  form.onsubmit=e=>{e.preventDefault();const R=window.BatRhythm,note=form.querySelector('.library-v4-raffle-note');if(!R)return;
   const f=new FormData(form),filters={genre:f.get('genre')||'',platform:f.get('platform')||'',duration:f.get('duration')||''};
   const pool=Array.isArray(state.libraryRows)&&state.libraryRows.length?state.libraryRows:rows,game=R.raffle(pool,filters,Math.random,lastPick);
   if(!game){note.textContent='Nenhum jogo do backlog com esses filtros.';return}
   note.textContent='';lastPick=game;showOnly(game)};
 }
 function pickedView(content){
  content.querySelector('.library-v4-picked')?.remove();
  if(!picked.id)return;
  if(state.libraryQuery!==picked.name){clearPick(false);return}
  const cardsNow=[...content.querySelectorAll('#libraryGroups [data-detail]')];
  for(const card of cardsNow)card.classList.toggle('library-v4-unpicked',card.dataset.detail!==picked.id);
  content.querySelectorAll('#libraryGroups .collection-status-heading').forEach(h=>{const group=h.parentElement;h.classList.toggle('library-v4-unpicked',!!group&&!group.querySelector(`[data-detail="${CSS.escape(picked.id)}"]`))});
  const game=(state.libraryRows||[]).find(r=>String(r.id)===picked.id);
  const banner=document.createElement('div');banner.className='library-v4-picked';banner.setAttribute('role','status');
  banner.innerHTML=`<span>🎲 Sorteado para você: <b>${esc(picked.name)}</b></span><div><button type="button" class="primary" data-pick-open>Ver detalhes</button><button type="button" class="secondary" data-pick-again>Sortear outro</button><button type="button" class="secondary" data-pick-clear>Mostrar tudo</button></div>`;
  banner.querySelector('[data-pick-open]').onclick=()=>{if(game&&window.batcavernaOpenDetails)window.batcavernaOpenDetails(game);else content.querySelector(`#libraryGroups [data-detail="${CSS.escape(picked.id)}"]`)?.click()};
  banner.querySelector('[data-pick-again]').onclick=()=>content.querySelector('[data-v4-raffle-form]')?.requestSubmit();
  banner.querySelector('[data-pick-clear]').onclick=()=>clearPick();
  const groups=content.querySelector('#libraryGroups');groups?.before(banner);
 }

 function cards(content,rows){
  const byId=new Map(rows.map(r=>[String(r.id),r])),ach=window.BatAchievements;
  content.querySelectorAll('#libraryGroups .reference-card[data-detail]').forEach(card=>{
   if(card.dataset.v4)return;card.dataset.v4='1';const row=byId.get(card.dataset.detail);if(!row)return;
   const game=!row.categoria||row.categoria==='jogos',pct=game&&ach?ach.pct(row):-1,b=badge(row,pct),wrap=card.querySelector('.cover-wrap');if(!wrap)return;
   card.classList.toggle('v4-badged',!!b);
   if(b){const em=document.createElement('em');em.className=`library-v4-badge tone-${b.tone}`;em.textContent=b.label;wrap.append(em)}
   const hours=game&&typeof playtimeHours==='function'?Number(playtimeHours(row.horas))||0:0;
   if(hours>0){const h=document.createElement('b');h.className='library-v4-hours';h.textContent=`${formatPlaytime(row.horas)} h`;wrap.append(h)}
   if(pct>0){const ach=document.createElement('span');ach.className=`library-v4-ach tone-${pct>=100?'gold':pct>=75?'pink':'accent'}`;ach.setAttribute('aria-label',`Conquistas: ${Math.round(pct)}%`);ach.innerHTML=`<span class="library-v4-bar"><i style="width:${Math.min(100,pct)}%"></i></span><small>🏆 ${(Math.round(pct*10)/10).toLocaleString('pt-BR')}%</small>`;(card.querySelector('.body')||card).append(ach)}
  });
  content.querySelectorAll('#libraryGroups .collection-status-heading').forEach(h=>h.classList.add('library-v4-heading'));
 }

 function decorate(){
  if(state.current!=='library')return;
  const content=$('#content'),rows=Array.isArray(state.libraryRows)?state.libraryRows:[];if(!content||!content.querySelector('#libraryGroups'))return;
  content.classList.add('library-v4');content.classList.remove('home-v4');content.querySelector('.cavern-featured')?.remove();
  header(content);filters(content,rows);
  content.querySelectorAll('.cavern-lib-tabs [data-lib-filter]').forEach(b=>{b.textContent=pill(b.textContent)});
  cards(content,rows);pickedView(content);
 }
 const base=drawLibrary;
 drawLibrary=function(){const out=base.apply(this,arguments);decorate();return out };
 const baseNavigate=navigate;
 navigate=async function(view){try{return await baseNavigate.apply(this,arguments)}finally{if(state.current!=='library')$('#content')?.classList.remove('library-v4')}};
 const baseRender=renderLibrary;
 renderLibrary=async function(){const out=await baseRender.apply(this,arguments);decorate();return out};
})();
