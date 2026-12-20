// Denunciar perfis, atividades do feed e mensagens, e bloquear pessoas.
// A denúncia vai para a equipe (clt_report); o bloqueio usa bloquear_usuario_clt.
(()=>{'use strict';
 const KINDS=['user','post','comment','message','group_message','feed'];
 const REASONS=[['spam','Spam ou propaganda'],['ofensivo','Ofensa, assédio ou discurso de ódio'],['sexual','Conteúdo sexual'],['violencia','Violência ou ameaça'],['golpe','Golpe ou fraude'],['outro','Outro motivo']];
 const ID=/^[A-Za-z0-9_-]{1,80}$/;
 const title=kind=>kind==='user'?'Denunciar perfil':kind==='comment'?'Denunciar comentário':kind==='message'||kind==='group_message'?'Denunciar mensagem':'Denunciar publicação';
 /** Só dá para denunciar conteúdo válido de outra pessoa. */
 const canReport=(kind,target,owner,me)=>KINDS.includes(kind)&&ID.test(String(target||''))&&!!owner&&String(owner)!==String(me);
 globalThis.BatSafetyModel={KINDS,REASONS,title,canReport};
 if(typeof document==='undefined'||typeof call!=='function')return;

 const esc=v=>String(v??'').replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
 const who=name=>String(name||'').trim()||'esta pessoa';
 const community=input=>call('community',{input});
 const message=e=>typeof failure==='function'?failure(e):String(e&&e.message||e);
 function overlay(html){const o=document.createElement('div');o.className='editor-overlay journey-overlay safety-overlay';o.innerHTML=`<section class="editor journey-dialog">${html}</section>`;document.body.append(o);const close=()=>o.remove();o.onclick=e=>{if(e.target===o)close()};o.querySelectorAll('[data-close]').forEach(b=>b.onclick=close);o.addEventListener('keydown',e=>{if(e.key==='Escape')close()});o.querySelector('input,button')?.focus();return o}

 function report(kind,target,owner,name){
  if(!canReport(kind,target,owner,state.userId)){toast('Não dá para denunciar este conteúdo.');return null}
  const person=who(name);
  const o=overlay(`<form class="journey-dialog-form safety-report" data-safety-report><header><div><small>DENÚNCIA ANÔNIMA</small><h2>${esc(title(kind))}</h2></div><button type="button" data-close aria-label="Fechar">×</button></header>
   <p class="muted">${esc(person)} não fica sabendo quem denunciou. A equipe da Caverna dos CLTs analisa e pode remover o conteúdo ou a conta.</p>
   <fieldset class="safety-reasons"><legend>Motivo</legend>${REASONS.map(([v,l])=>`<label><input type="radio" name="reason" value="${v}"> ${esc(l)}</label>`).join('')}</fieldset>
   <label>Detalhes (opcional)<textarea name="details" maxlength="500" rows="3"></textarea></label>
   <label class="safety-block"><input type="checkbox" name="block"> Bloquear ${esc(person)} também</label>
   <p role="status" data-safety-status></p><footer><button type="button" class="secondary" data-close>Cancelar</button><button class="danger" data-safety-send>Enviar denúncia</button></footer></form>`);
  const form=o.querySelector('form'),status=o.querySelector('[data-safety-status]');
  form.onsubmit=async e=>{e.preventDefault();const reason=form.elements.reason.value;if(!reason){status.textContent='Escolha um motivo.';return}
   const send=form.querySelector('[data-safety-send]');send.disabled=true;status.textContent='Enviando…';
   try{await community({op:'report',kind,id:String(target),reason,details:form.elements.details.value});}
   catch(err){status.textContent=message(err);send.disabled=false;return}
   if(form.elements.block.checked){try{await community({op:'block',id:String(owner)});o.remove();toast(`Denúncia enviada e ${person} foi bloqueado.`);afterBlock(owner);}catch(err){o.remove();toast('Denúncia enviada, mas não deu para bloquear: '+message(err))}return}
   o.remove();toast('Denúncia enviada. Obrigado por avisar.');};
  return o;
 }
 function afterBlock(id){if(typeof ui==='object'&&ui&&Array.isArray(ui.friends))ui.friends=ui.friends.filter(f=>String(f.id)!==String(id));}
 function block(owner,name,after){
  if(!ID.test(String(owner||''))||String(owner)===String(state.userId))return null;const person=who(name);
  const o=overlay(`<section class="confirm-content" data-safety-confirm><header><h2>Bloquear ${esc(person)}?</h2><button type="button" data-close aria-label="Fechar">×</button></header><p>${esc(person)} deixa de ser seu amigo, não pode mais falar com você e não vê suas atividades. Dá para desbloquear em Configurações › Privacidade.</p><p role="status"></p><footer><button type="button" class="secondary" data-close>Cancelar</button><button type="button" class="danger" data-safety-block>Bloquear</button></footer></section>`);
  const b=o.querySelector('[data-safety-block]');b.onclick=async()=>{b.disabled=true;try{await community({op:'block',id:String(owner)});o.remove();toast(`${person} foi bloqueado.`);afterBlock(owner);if(after)after();}catch(err){b.disabled=false;o.querySelector('[role=status]').textContent=message(err)}};
  return o;
 }
 /** Lista de bloqueados com "Desbloquear", para Configurações › Privacidade. */
 async function blockedRow(panel){
  const row=document.createElement('div');row.className='settings-row settings-v4-blocked';row.dataset.blockedList='';
  row.innerHTML='<div><strong>Usuários bloqueados <span class="settings-v4-scope conta">Na conta</span></strong><small>Quem você bloqueou não fala com você nem vê suas atividades.</small><div class="safety-blocked-rows" data-blocked-rows><span class="muted">Carregando…</span></div></div>';
  panel.append(row);const box=row.querySelector('[data-blocked-rows]');
  // A seção pode ainda não estar na tela quando a lista chega: pinta assim mesmo.
  const paint=async()=>{let rows;try{rows=await community({op:'blocked'})}catch(err){box.textContent=message(err);return}

   box.innerHTML=(rows||[]).map(p=>`<div class="safety-blocked" data-blocked="${esc(p.id)}"><span>${esc(p.nome||'Usuário')}</span><button type="button" class="secondary" data-unblock="${esc(p.id)}">Desbloquear</button></div>`).join('')||'<span class="muted">Ninguém bloqueado.</span>';
   box.querySelectorAll('[data-unblock]').forEach(b=>b.onclick=async()=>{b.disabled=true;try{await community({op:'unblock',id:b.dataset.unblock});toast('Desbloqueado.');await paint()}catch(err){b.disabled=false;toast(message(err))}});};
  await paint();return row;
 }
 // ---- Central de denúncias (só administradores) ----
 const REASON_LABEL=Object.fromEntries(REASONS);
 const KIND_LABEL={user:'Perfil',post:'Publicação',comment:'Comentário',message:'Mensagem',group_message:'Mensagem de grupo',feed:'Feed'};
 const STATUS_LABEL={aberta:'Aberta',analisada:'Analisada',descartada:'Descartada'};
 const admin=(action,data={})=>community({op:'reports_admin',action,data});
 let adminCache=null;
 const isAdmin=async()=>{if(adminCache&&adminCache.user===state.userId)return adminCache.value;let value=false;try{value=!!(await admin('is_admin'))?.[0]?.admin}catch{}adminCache={user:state.userId,value};return value};
 const when=iso=>{const d=new Date(iso);return Number.isFinite(d.getTime())?d.toLocaleString('pt-BR',{day:'2-digit',month:'2-digit',hour:'2-digit',minute:'2-digit'}):''};
 function card(r){return `<article class="report-card" data-report-id="${esc(r.id)}"><header><span class="report-kind">${esc(KIND_LABEL[r.kind]||r.kind)}</span><span class="report-reason">${esc(REASON_LABEL[r.reason]||r.reason)}</span><span class="report-status is-${esc(r.status)}">${esc(STATUS_LABEL[r.status]||r.status)}</span><time>${esc(when(r.created_at))}</time></header>
  <p class="report-who"><b>${esc(r.reported_name)}</b> denunciado por ${esc(r.reporter_name)}${Number(r.against_user)>1?` · <span class="report-many">${Number(r.against_user)} denúncias contra essa pessoa</span>`:''}${Number(r.same_target)>1?` · ${Number(r.same_target)} sobre este conteúdo`:''}</p>
  ${r.snapshot?`<blockquote data-i18n-skip>${esc(r.snapshot)}</blockquote>`:''}${r.details?`<p class="report-details" data-i18n-skip>“${esc(r.details)}”</p>`:''}
  <footer>${r.kind!=='user'?`<button type="button" class="danger" data-report-remove="${esc(r.id)}">Remover conteúdo</button>`:''}${r.reported_user_id&&String(r.reported_user_id)!==String(state.userId)?`<button type="button" class="secondary" data-report-block="${esc(r.id)}">Bloquear ${esc(r.reported_name)}</button>`:''}${r.status!=='analisada'?`<button type="button" class="secondary" data-report-status="analisada" data-id="${esc(r.id)}">Marcar analisada</button>`:''}${r.status!=='descartada'?`<button type="button" class="secondary" data-report-status="descartada" data-id="${esc(r.id)}">Descartar</button>`:''}${r.status!=='aberta'?`<button type="button" class="link-button" data-report-status="aberta" data-id="${esc(r.id)}">Reabrir</button>`:''}</footer></article>`}
 async function center(){
  if(!await isAdmin()){toast('Só a equipe da Caverna dos CLTs acessa as denúncias.');return null}
  const o=overlay(`<section class="journey-picker report-center" data-report-center><header><div><small>EQUIPE BATCAVERNA</small><h2>Central de denúncias</h2></div><button type="button" data-close aria-label="Fechar">×</button></header>
   <nav class="report-filters" role="tablist">${[['aberta','Abertas'],['analisada','Analisadas'],['descartada','Descartadas'],['todas','Todas']].map(([v,l],i)=>`<button type="button" role="tab" data-report-filter="${v}" aria-selected="${i===0}">${l}</button>`).join('')}</nav>
   <p role="status" data-report-state></p><div class="report-list" data-report-list></div></section>`);
  const list=o.querySelector('[data-report-list]'),status=o.querySelector('[data-report-state]');let filter='aberta',rows=[];
  const load=async()=>{status.textContent='Carregando…';list.replaceChildren();try{rows=await admin('list',{status:filter})||[]}catch(err){status.textContent=message(err);return}
   status.textContent=rows.length?`${rows.length} ${rows.length===1?'denúncia':'denúncias'}`:'Nenhuma denúncia aqui.';list.innerHTML=rows.map(card).join('');
   const find=id=>rows.find(r=>String(r.id)===String(id));
   list.querySelectorAll('[data-report-status]').forEach(b=>b.onclick=async()=>{b.disabled=true;try{await admin('set_status',{id:Number(b.dataset.id),status:b.dataset.reportStatus});await load()}catch(err){b.disabled=false;toast(message(err))}});
   list.querySelectorAll('[data-report-remove]').forEach(b=>b.onclick=async()=>{if(!b.dataset.armed){b.dataset.armed='1';b.textContent='Confirmar remoção (não dá para desfazer)';return}b.disabled=true;try{const r=await admin('remove_content',{id:Number(b.dataset.reportRemove)});toast(r?.[0]?.removed?'Conteúdo removido.':'O conteúdo já não existia; denúncia marcada como analisada.');await load()}catch(err){b.disabled=false;toast(message(err))}});
   list.querySelectorAll('[data-report-block]').forEach(b=>b.onclick=()=>{const r=find(b.dataset.reportBlock);if(r)block(String(r.reported_user_id),r.reported_name)});};
  o.querySelectorAll('[data-report-filter]').forEach(b=>b.onclick=()=>{filter=b.dataset.reportFilter;o.querySelectorAll('[data-report-filter]').forEach(x=>x.setAttribute('aria-selected',String(x===b)));void load()});
  await load();return o;
 }
 /** Linha "Central de denúncias" em Privacidade, só para administradores. */
 async function adminRow(panel){
  if(!await isAdmin())return null;
  const row=document.createElement('div');row.className='settings-row settings-v4-reports';
  row.innerHTML='<div><strong>Central de denúncias <span class="settings-v4-scope conta">Equipe</span></strong><small>Veja o que foi denunciado, remova conteúdo e marque como analisado.</small></div><button type="button" class="secondary" data-open-report-center>Abrir</button>';
  panel.prepend(row);row.querySelector('[data-open-report-center]').onclick=()=>void center();return row;
 }
 if(typeof routeNotification==='function'){const baseRoute=routeNotification;routeNotification=async function(n,...rest){if(String(n?.tipo||'')==='sistema_denuncia'){document.getElementById('notificationPopup')?.remove();try{await call('community',{input:{op:'read_notification',id:String(n.id)}})}catch{}if(typeof refreshNotifications==='function')refreshNotifications().catch(()=>{});await center();return}return baseRoute.call(this,n,...rest)};}
 // ---- Regras da comunidade: aceite antes de usar Social, conversas, clubes e listas ----
 const RULES_URL='https://batcavernaclt.gamersclt.workers.dev/regras',RULES_VERSION=1;
 let rulesNavSeq=0;
 const RULED=new Set(['game-feed','social','friends','chat','clubs','lists']);
 const rulesKey=()=>`bc-rules-v${RULES_VERSION}:${state.userId}`;
 let rulesAsk=null;
 function rulesDialog(){return new Promise(resolve=>{
  const o=overlay(`<section class="journey-picker rules-gate" data-rules-gate><header><div><small>ANTES DE CONTINUAR</small><h2>Regras da comunidade</h2></div></header>
   <p>Para usar o Social, as conversas, os clubes e as listas compartilhadas, aceite as regras da comunidade:</p>
   <ul><li>Nada de ofensas, assédio, ameaças ou discurso de ódio.</li><li>Nada de nudez, conteúdo sexual ou violento.</li><li>Nada que envolva menores de idade de forma inadequada (tolerância zero).</li><li>Nada de golpes, spam, pirataria ou dados pessoais de outras pessoas.</li></ul>
   <p class="muted">Conteúdo fora das regras pode ser removido e a conta pode ser suspensa. Use Denunciar e Bloquear quando precisar. <a href="${RULES_URL}" data-rules-link>Ler as regras completas</a></p>
   <p role="status" data-rules-status></p><footer><button type="button" class="secondary" data-rules-decline>Agora não</button><button type="button" class="primary" data-rules-accept>Li e aceito</button></footer></section>`);
  o.onclick=null;o.addEventListener('keydown',e=>{if(e.key==='Escape')e.stopImmediatePropagation()},true);
  o.querySelector('[data-rules-link]').onclick=e=>{e.preventDefault();try{if(typeof api!=='undefined'&&api.open)Promise.resolve(api.open(RULES_URL)).catch(()=>window.open(RULES_URL,'_blank','noopener'));else window.open(RULES_URL,'_blank','noopener')}catch{window.open(RULES_URL,'_blank','noopener')}};
  o.querySelector('[data-rules-decline]').onclick=()=>{o.remove();resolve(false)};
  const ok=o.querySelector('[data-rules-accept]');ok.onclick=async()=>{ok.disabled=true;try{await community({op:'rules',action:'accept'});localStorage.setItem(rulesKey(),'1');o.remove();resolve(true)}catch(err){ok.disabled=false;o.querySelector('[data-rules-status]').textContent=message(err)}};
 })}
 async function rulesAccepted(){
  if(!state.userId||localStorage.getItem(rulesKey())==='1')return true;
  try{const r=await community({op:'rules',action:'status'});if(r?.[0]?.accepted){localStorage.setItem(rulesKey(),'1');return true}}catch{return true}
  rulesAsk??=rulesDialog().finally(()=>{rulesAsk=null});return rulesAsk;
 }
 if(typeof navigate==='function'){const baseNavigate=navigate;navigate=function(view,...rest){const seq=++rulesNavSeq;if(!RULED.has(view)||!state.userId||localStorage.getItem(rulesKey())==='1')return baseNavigate.call(this,view,...rest);return rulesAccepted().then(ok=>{if(seq!==rulesNavSeq)return;if(ok)return baseNavigate.call(this,view,...rest);if(state.current&&!RULED.has(state.current))return;return baseNavigate.call(this,'home');})};}
 window.BatSafety={report,block,blockedRow,center,adminRow,rulesAccepted};
})();
