// Backup da coleção (Configurações › Privacidade): baixa planilha (.csv) ou backup completo (.json)
// e restaura um backup adicionando só os títulos que faltam — nada é sobrescrito nem apagado.
(()=>{'use strict';
 const FIELDS=['categoria','tipo','nome','plataforma','status','nota','data','inicio','horas','tempo_est','conquistas','loja','ano','prioridade','onde','duracao','generos','steam_appid','preco','review','capa','capa_adulta'];
 const HEADERS={categoria:'Categoria',tipo:'Tipo',nome:'Nome',plataforma:'Plataforma',status:'Status',nota:'Nota',data:'Concluído em',inicio:'Começou em',horas:'Horas',tempo_est:'Tempo estimado (h)',conquistas:'Conquistas (%)',loja:'Loja',ano:'Ano',prioridade:'Prioridade',onde:'Onde assistir',duracao:'Duração',generos:'Gêneros',steam_appid:'Steam App ID',preco:'Preço',review:'Review',capa:'Capa',capa_adulta:'Capa adulta'};
 const BY_HEADER=Object.fromEntries(Object.entries(HEADERS).map(([k,v])=>[norm(v),k]));
 function norm(v){return String(v||'').normalize('NFD').replace(/[̀-ͯ]/g,'').toLowerCase().trim()}
 const cell=v=>{if(v==null)return '';const s=Array.isArray(v)?v.join(' • '):typeof v==='number'?String(v).replace('.',','):String(v);return /[";\n\r]/.test(s)||/^\s|\s$/.test(s)?'"'+s.replace(/"/g,'""')+'"':s};
 /** Planilha no padrão do Excel em português (separador ";" e vírgula decimal). */
 function toCsv(items){return [FIELDS.map(f=>HEADERS[f]).join(';'),...(items||[]).map(it=>FIELDS.map(f=>cell(it[f])).join(';'))].join('\r\n')}
 function toJson(items,now=new Date()){return JSON.stringify({app:'BatCaverna',kind:'collection-backup',version:1,exported_at:now.toISOString(),items:(items||[]).map(it=>Object.fromEntries(FIELDS.map(f=>[f,it[f]??null])))},null,1)}
 function parseCsv(text){
  const rows=[];let row=[],field='',quoted=false;const s=String(text||'').replace(/^﻿/,'');
  const sep=(s.split(/\r?\n/,1)[0].match(/;/g)||[]).length>=(s.split(/\r?\n/,1)[0].match(/,/g)||[]).length?';':',';
  for(let i=0;i<s.length;i++){const ch=s[i];
   if(quoted){if(ch==='"'){if(s[i+1]==='"'){field+='"';i++}else quoted=false}else field+=ch;continue}
   if(ch==='"')quoted=true;else if(ch===sep){row.push(field);field=''}else if(ch==='\n'||ch==='\r'){if(ch==='\r'&&s[i+1]==='\n')i++;row.push(field);rows.push(row);row=[];field=''}else field+=ch}
  if(field!==''||row.length){row.push(field);rows.push(row)}
  return rows.filter(r=>r.some(v=>String(v).trim()!==''));
 }
 /** Lê um backup .json da Caverna dos CLTs ou uma planilha .csv exportada por ele. */
 function parseBackup(text,name=''){
  const raw=String(text||'').trim();let items;
  if(/\.json$/i.test(name)||raw.startsWith('{')||raw.startsWith('[')){const data=JSON.parse(raw);items=Array.isArray(data)?data:data?.items;if(!Array.isArray(items))throw new Error('Este arquivo não é um backup da Caverna dos CLTs.')}
  else{const rows=parseCsv(raw);if(rows.length<2)throw new Error('A planilha está vazia.');const keys=rows[0].map(h=>BY_HEADER[norm(h)]||FIELDS.find(f=>f===norm(h))||'');if(!keys.includes('nome')||!keys.includes('categoria'))throw new Error('A planilha precisa das colunas Categoria e Nome.');
   items=rows.slice(1).map(r=>Object.fromEntries(keys.map((k,i)=>[k,r[i]]).filter(([k,v])=>k&&v!==undefined&&v!=='')))}
  return items.filter(it=>it&&typeof it==='object').map(it=>{const out={};for(const f of FIELDS){let v=it[f];if(v==null||v==='')continue;if(f==='generos')v=Array.isArray(v)?v.map(String):String(v).split(/\s*[•,|]\s*/).filter(Boolean);else if(f==='capa_adulta')v=v===true||/^(true|sim|1)$/i.test(String(v));else if(['horas','tempo_est','conquistas','preco','steam_appid','ano'].includes(f))v=String(v).replace(',','.').trim();else v=String(v);out[f]=v}
   out.categoria=/^jogo/i.test(out.categoria||'')?'jogos':/^(filme|serie|série|anime)/i.test(out.categoria||'')?'filmes':out.categoria;return out}).filter(it=>it.nome&&['jogos','filmes'].includes(it.categoria));
 }
 const summary=items=>{const s={jogos:0,filmes:0};for(const it of items)s[it.categoria]=(s[it.categoria]||0)+1;return s};
 window.BatBackup={toCsv,toJson,parseBackup,parseCsv,summary,FIELDS};
 if(typeof document==='undefined'||typeof renderSettings!=='function')return;

 const esc=v=>String(v??'').replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
 const fail=e=>typeof failure==='function'?failure(e):String(e?.message||e);
 async function download(kind,button,status){
  button.disabled=true;status.textContent='Preparando sua coleção…';
  try{const r=await invoke('export_library');const items=Array.isArray(r?.items)?r.items:[];
   const saved=await invoke('save_export',{input:{kind,content:kind==='csv'?toCsv(items):toJson(items)}});status.textContent=`${items.length} títulos salvos em Downloads: ${saved?.name||''}`}
  catch(e){status.textContent=fail(e)}finally{button.disabled=false}
 }
 async function restore(file,status,controls){
  if(!file)return;if(file.size>40_000_000){status.textContent='Arquivo grande demais.';return}
  let items;try{items=parseBackup(await file.text(),file.name)}catch(e){status.textContent=e instanceof SyntaxError?'Este arquivo não é um backup válido.':fail(e);return}
  if(!items.length){status.textContent='Nenhum título encontrado no arquivo.';return}
  const s=summary(items);
  if(!confirm(`Restaurar ${items.length} títulos (${s.jogos} jogos, ${s.filmes} filmes/séries/animes)?\n\nSó entram os que ainda não estão na sua coleção. Nada será apagado ou alterado.`)){status.textContent='Restauração cancelada.';return}
  controls.forEach(b=>b.disabled=true);let added=0,skipped=0,failed=0;
  try{for(let i=0;i<items.length;i+=500){status.textContent=`Restaurando… ${Math.min(i+500,items.length)} de ${items.length}`;const r=await invoke('import_items',{items:items.slice(i,i+500)});added+=Number(r?.added)||0;skipped+=Number(r?.skipped)||0;failed+=Number(r?.failed)||0}
   status.textContent=`Pronto: ${added} adicionados, ${skipped} já estavam na coleção${failed?`, ${failed} com dados inválidos`:''}.`;
   if(added&&typeof screenCache!=='undefined')screenCache.invalidate();}
  catch(e){status.textContent=`${fail(e)} (${added} adicionados antes da falha)`}finally{controls.forEach(b=>b.disabled=false)}
 }
 function mount(){
  if(state.current!=='settings'||state.settingsTab!=='privacy')return;const panel=document.querySelector('#settingsPanel');if(!panel||panel.querySelector('.backup-settings'))return;
  const box=document.createElement('section');box.className='backup-settings';
  box.innerHTML=`<h3>Backup da coleção</h3><p>Baixe todos os seus jogos, filmes, séries e animes, com status, notas, datas, horas e reviews.</p>
   <div class="backup-actions"><button type="button" class="secondary" data-backup="csv">Baixar planilha (.csv)</button><button type="button" class="secondary" data-backup="json">Baixar backup completo (.json)</button>
   <label class="secondary backup-restore" tabindex="0" role="button">Restaurar backup…<input type="file" accept=".json,.csv,application/json,text/csv" hidden></label></div>
   <p class="backup-note">A restauração só adiciona o que estiver faltando: nada é apagado nem sobrescrito, e não gera XP nem avisos no feed.</p><p class="backup-status" role="status"></p>`;
  panel.append(box);const status=box.querySelector('.backup-status'),buttons=[...box.querySelectorAll('[data-backup]')],input=box.querySelector('input[type=file]'),label=box.querySelector('.backup-restore');
  buttons.forEach(b=>b.onclick=()=>download(b.dataset.backup,b,status));
  label.onkeydown=e=>{if(e.key==='Enter'||e.key===' '){e.preventDefault();input.click()}};
  input.onchange=()=>{const f=input.files?.[0];input.value='';void restore(f,status,buttons)};
 }
 const base=renderSettings;
 renderSettings=async function(...args){const r=await base.apply(this,args);mount();return r};
 new MutationObserver(()=>mount()).observe(document.querySelector('#content')||document.body,{childList:true,subtree:true});
})();
