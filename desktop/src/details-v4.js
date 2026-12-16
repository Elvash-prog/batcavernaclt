// Detalhes 4.0 (conceito C): topo cinematográfico com chips (status, plataforma, gêneros, ano),
// números grandes (horas, conquistas, nota, na coleção desde) e "Jogar na Steam" quando o jogo tem vínculo.
(()=>{'use strict';
 /** Chips do topo: status (com tom), plataforma, até dois gêneros e o ano. */
 function chips(item,badge,genres){
  const out=[];if(badge)out.push({label:badge.label,tone:badge.tone});
  const plat=String(item&&(item.plataforma||item.onde||item.loja)||'').trim();if(plat)out.push({label:plat});
  for(const g of (genres||[]).slice(0,2))if(String(g).trim())out.push({label:String(g).trim()});
  const year=String(item&&item.ano||'').trim();if(/^\d{4}$/.test(year))out.push({label:year});
  return out;
 }
 /** "desde mar. 2026" a partir de created_at (vazio se não houver data). */
 function since(value){const t=Date.parse(value||'');if(!t)return '';return new Date(t).toLocaleDateString('pt-BR',{month:'short',year:'numeric'}).replace(/\s*de\s*/,' ')}
 window.BatDetailsV4={chips,since};
 if(typeof document==='undefined'||!document.body)return;

 document.addEventListener('batcaverna:item-details',event=>{
  const {item,readOnly}=event.detail||{};const overlay=document.querySelector('.editor-overlay:last-of-type'),modal=overlay?.querySelector('.reference-detail'),summary=modal?.querySelector('.reference-detail-summary');
  if(!item||!summary||modal.classList.contains('detail-v4'))return;
  modal.classList.add('detail-v4');
  const game=item.categoria==='jogos'||!item.categoria,ach=window.BatAchievements,pct=game&&ach?ach.pct(item):-1;
  const badge=window.BatLibraryV4?window.BatLibraryV4.badge(item,pct):null;
  const genres=typeof genreList==='function'?genreList(item.generos):String(item.generos||'').split(',');
  const list=chips(item,badge,genres);
  if(list.length){const row=document.createElement('div');row.className='detail-v4-chips';row.innerHTML=list.map(c=>`<span class="${c.tone?'tone-'+c.tone:''}">${esc(c.label)}</span>`).join('');
   const title=summary.querySelector('.detail-title-row');title?title.before(row):summary.prepend(row)}
  const metrics=summary.querySelector('.detail-personal-metrics');
  if(metrics){metrics.classList.add('detail-v4-stats');
   const stat=(value,label,tone='')=>{const a=document.createElement('article');a.className='detail-v4-stat'+(tone?' tone-'+tone:'');const s=document.createElement('small');s.textContent=label;const b=document.createElement('strong');b.textContent=value;a.append(s,b);return a};
   const hoursCard=metrics.querySelector('[data-detail-edit="horas"]');
   if(pct>=0){const label=(Math.round(pct*10)/10).toLocaleString('pt-BR')+'%';const card=stat(label,'Conquistas',pct>=100?'gold':pct>=75?'pink':'accent');hoursCard?hoursCard.after(card):metrics.prepend(card);modal.classList.add('has-v4-achievements')}
   const when=since(item.created_at);if(when)metrics.append(stat(when,'Na coleção desde'));
  }
  const actions=modal.querySelector('.detail-primary-actions'),appid=Number(item.steam_appid);
  if(game&&!readOnly&&appid>0&&actions&&!actions.querySelector('[data-detail-play]')){
   const play=document.createElement('button');play.type='button';play.className='primary detail-v4-play';play.dataset.detailPlay='1';play.textContent='▶ Jogar na Steam';
   play.onclick=()=>call('launch_game',{appid}).catch(e=>toast(failure(e)));actions.prepend(play);
   actions.querySelector('#editInformation')?.classList.replace('primary','secondary');
  }
 });
 // Editor 4.0: a capa do título abre a coluna da esquerda (com a busca no catálogo); abas e campos à direita.
 if(typeof openItemEditor==='function'){
  const baseEditor=openItemEditor;
  openItemEditor=function(...args){
   const result=baseEditor.apply(this,args);
   const f=document.querySelector('.editor-overlay:last-of-type form.item-editor-modern');
   if(!f||f.classList.contains('editor-v4'))return result;
   f.classList.add('editor-v4');f.parentElement?.classList.add('editor-v4-overlay');
   const search=f.querySelector(':scope>.catalog-search'),preview=f.querySelector('#itemCoverPreview');
   const side=document.createElement('aside');side.className='editor-v4-side';
   const figure=document.createElement('figure');figure.className='editor-v4-poster';
   const img=document.createElement('img');img.alt='';img.decoding='async';
   const empty=document.createElement('figcaption');empty.textContent='Sem capa ainda';
   figure.append(img,empty);side.append(figure);
   const sync=()=>{const src=preview?.getAttribute('src')||'';const ok=!!src&&!/^(about:blank|undefined|null)?$/.test(src);
    img.dataset.sensitive=preview?.dataset.sensitive||'0';if(ok&&img.getAttribute('src')!==src)img.src=src;figure.classList.toggle('is-empty',!ok)};
   img.onerror=()=>figure.classList.add('is-empty');img.onload=()=>figure.classList.remove('is-empty');
   sync();if(preview)new MutationObserver(sync).observe(preview,{attributes:true,attributeFilter:['src','data-sensitive']});
   if(search){search.before(side);side.append(search)}else f.querySelector(':scope>header')?.after(side);
   const small=f.querySelector(':scope>header small');if(small)small.textContent=small.textContent.trim().toLowerCase().replace(/^./,c=>c.toUpperCase());
   return result;
  };
 }
})();
