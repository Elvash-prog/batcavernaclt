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
   <p class="muted">${esc(person)} não fica sabendo quem denunciou. A equipe da BatCaverna analisa e pode remover o conteúdo ou a conta.</p>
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
 window.BatSafety={report,block,blockedRow};
})();
