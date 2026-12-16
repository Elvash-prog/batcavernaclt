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
   aside.innerHTML=`<section data-v4-platforms><h4>PLATAFORMA</h4><div class="library-v4-chips"></div></section><section data-v4-genres><h4>GÊNERO</h4><div class="library-v4-genres"></div></section><section data-v4-sort><h4>ORDENAR</h4></section>${state.libraryCategory==='jogos'?'<section class="library-v4-raffle"><b>Sem ideia do que jogar?</b><small>Sorteie um jogo do backlog pelo seu humor.</small><button type="button" class="secondary" data-v4-raffle>Sortear</button></section>':''}`;
   aside.querySelector('[data-v4-raffle]')?.addEventListener('click',async()=>{await navigate('home');document.querySelector('.rhythm-raffle')?.scrollIntoView({behavior:'smooth',block:'center'})});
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

 function cards(content,rows){
  const byId=new Map(rows.map(r=>[String(r.id),r])),ach=window.BatAchievements;
  content.querySelectorAll('#libraryGroups .reference-card[data-detail]').forEach(card=>{
   if(card.dataset.v4)return;card.dataset.v4='1';const row=byId.get(card.dataset.detail);if(!row)return;
   const game=!row.categoria||row.categoria==='jogos',pct=game&&ach?ach.pct(row):-1,b=badge(row,pct),wrap=card.querySelector('.cover-wrap');if(!wrap)return;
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
  cards(content,rows);
 }
 const base=drawLibrary;
 drawLibrary=function(){const out=base.apply(this,arguments);decorate();return out };
 const baseNavigate=navigate;
 navigate=async function(view){try{return await baseNavigate.apply(this,arguments)}finally{if(state.current!=='library')$('#content')?.classList.remove('library-v4')}};
 const baseRender=renderLibrary;
 renderLibrary=async function(){const out=await baseRender.apply(this,arguments);decorate();return out};
})();
