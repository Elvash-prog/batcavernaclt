'use strict';
// Etiquetas/gêneros no editor: toque para marcar (Cooperativo, Terror…), sempre com o nome padronizado.
(()=>{
 const G=window.BatGenres;if(!G||typeof openItemEditor!=='function')return;
 const split=value=>String(value||'').split(/[•,|]/).map(s=>s.trim()).filter(Boolean);
 function install(form){
  const input=form?.querySelector('input[name="generos"]');if(!input||input.dataset.genrePicker)return;input.dataset.genrePicker='1';
  const media=!form.querySelector('[name="plataforma"]')&&state.libraryCategory!=='jogos';
  const options=G.options(media),box=document.createElement('div');box.className='genre-picker';box.setAttribute('role','group');box.setAttribute('aria-label','Etiquetas rápidas');
  const collapsed=14;let expanded=false;
  const current=()=>G.normalize(split(input.value));
  const write=list=>{input.value=list.join(' • ');input.dispatchEvent(new Event('input',{bubbles:true}));};
  const paint=()=>{const chosen=new Set(current().map(G.key));const extra=current().filter(n=>!options.includes(n));
   const shown=expanded?options:options.filter((n,i)=>i<collapsed||chosen.has(G.key(n)));
   box.innerHTML=shown.map(n=>`<button type="button" class="genre-chip${chosen.has(G.key(n))?' on':''}" data-genre="${esc(n)}" aria-pressed="${chosen.has(G.key(n))}">${esc(n)}</button>`).join('')+extra.map(n=>`<button type="button" class="genre-chip on custom" data-genre="${esc(n)}" aria-pressed="true" title="Etiqueta personalizada">${esc(n)}</button>`).join('')+(options.length>collapsed?`<button type="button" class="genre-more" data-genre-more>${expanded?'Menos':'＋ Mais etiquetas'}</button>`:'');
   box.querySelectorAll('[data-genre]').forEach(b=>b.onclick=()=>{const name=b.dataset.genre,list=current(),k=G.key(name),has=list.some(n=>G.key(n)===k);write(has?list.filter(n=>G.key(n)!==k):[...list,name]);paint();});
   box.querySelector('[data-genre-more]')?.addEventListener('click',()=>{expanded=!expanded;paint();});};
  input.placeholder='Toque nas etiquetas abaixo ou digite (separe por •)';
  input.addEventListener('change',()=>{const list=current();if(list.join(' • ')!==input.value.trim())input.value=list.join(' • ');paint();});
  input.addEventListener('input',()=>{if(!box.contains(document.activeElement))paint();});
  (input.closest('label')||input).after(box);paint();
 }
 const base=openItemEditor;
 openItemEditor=function(...args){const result=base.apply(this,args);install(document.querySelector('.editor-overlay:last-of-type form'));return result;};
 window.BatGenrePicker={install};
})();
