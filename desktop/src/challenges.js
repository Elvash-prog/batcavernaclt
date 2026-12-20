// Desafios entre amigos e Retrospectiva de um amigo.
// Desafio: um amigo propõe (zerar, platinar ou jogar horas no PC num prazo), o outro aceita
// e o placar é calculado no servidor (clt_my_challenges). Aparece no Início, junto de "Seu ritmo",
// e no perfil do amigo ("⚔ Desafiar"). A Retrospectiva do amigo usa a mesma conta da sua.
(()=>{'use strict';
 const KINDS={finish:'Zerar jogos',platinum:'Platinar jogos',hours:'Horas jogadas no PC'};
 const DAY=86400000;
 /** Separa a coleção (linhas de itens) nas listas que a Retrospectiva usa. */
 function splitCollections(rows){
  const out={jogos:[],filmes:[],series:[],animes:[]};
  for(const r of rows||[]){if(!r)continue;if(r.categoria==='jogos'){out.jogos.push(r);continue}
   const t=String(r.tipo||'').normalize('NFD').replace(/[̀-ͯ]/g,'').toLowerCase();out[/serie/.test(t)?'series':/anime/.test(t)?'animes':'filmes'].push(r)}
  return out;
 }
 const num=v=>{const n=Number(v);return Number.isFinite(n)?n:0};
 const fmtScore=(v,kind)=>kind==='hours'?(Math.round(num(v)*10)/10).toLocaleString('pt-BR')+' h':String(Math.round(num(v)));
 /** Texto do prazo: dias restantes de um desafio ativo. */
 function timeLeft(ends,now=Date.now()){const t=Date.parse(ends||'');if(!t)return '';const ms=t-now;if(ms<=0)return 'Prazo encerrado';const d=Math.ceil(ms/DAY);if(d>1)return `${d} dias restantes`;const h=Math.max(1,Math.ceil(ms/3600000));return h>=24?'1 dia restante':`${h} h restantes`}
 /** Resumo de um desafio para exibição. */
 function describe(ch,now=Date.now()){
  const friend=ch?.friend_profile?.nome||'Amigo',kind=ch?.kind,target=num(ch?.target);
  const me=num(ch?.me),them=num(ch?.friend),pct=v=>target?Math.min(100,Math.round(v/target*100)):0;
  let status='';
  if(ch?.status==='pending')status=ch.role==='opponent'?`${friend} desafiou você`:`Aguardando ${friend} aceitar`;
  else if(ch?.status==='active')status=timeLeft(ch.ends_at,now);
  else if(ch?.status==='finished')status=ch.result==='won'?'Você venceu! 🏆':ch.result==='lost'?`${friend} venceu`:'Empate';
  else if(ch?.status==='declined')status='Recusado';
  else if(ch?.status==='cancelled')status='Cancelado';
  return {friend,title:ch?.label?ch.label.charAt(0).toUpperCase()+ch.label.slice(1):'',status,me:fmtScore(me,kind),them:fmtScore(them,kind),mePct:pct(me),themPct:pct(them),
   scored:ch?.status==='active'||ch?.status==='finished',
   actions:ch?.status==='pending'?(ch.role==='opponent'?['accept','decline']:['cancel']):ch?.status==='active'?['giveup']:[]};
 }
 window.BatChallenges={splitCollections,describe,timeLeft,KINDS};
 if(typeof document==='undefined'||typeof navigate!=='function')return;

 const esc=v=>String(v??'').replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
 const call=(cmd,args)=>typeof invoke==='function'?invoke(cmd,args):Promise.reject(new Error('indisponível'));
 const fail=e=>typeof failure==='function'?failure(e):String(e?.message||e||'Erro');
 let list=null;

 function row(ch){
  const d=describe(ch),bar=(label,value,pct,mine)=>`<div class="challenge-side${mine?' mine':''}"><span>${esc(label)}</span><div class="rhythm-meter"><i style="width:${pct}%"></i></div><b>${esc(value)}</b></div>`;
  const buttons={accept:'<button type="button" class="primary" data-challenge-act="accept">Aceitar</button>',decline:'<button type="button" class="secondary" data-challenge-act="decline">Recusar</button>',cancel:'<button type="button" class="secondary" data-challenge-act="cancel">Cancelar</button>',giveup:'<button type="button" class="rhythm-link" data-challenge-act="giveup">Desistir</button>'};
  return `<li class="challenge-item status-${esc(ch.status)}${ch.result?' result-'+esc(ch.result):''}" data-challenge-id="${esc(ch.id)}">
   <div class="challenge-head"><b>${esc(d.title)}</b><span>vs ${esc(d.friend)}</span></div>
   ${d.scored?`<div class="challenge-score">${bar('Você',d.me,d.mePct,true)}${bar(d.friend,d.them,d.themPct,false)}</div>`:''}
   <div class="challenge-foot"><small>${esc(d.status)}</small>${d.actions.map(a=>buttons[a]).join('')}</div></li>`;
 }
 function card(){
  const items=Array.isArray(list)?list:[],open=items.filter(c=>c.status==='pending'||c.status==='active'),past=items.filter(c=>!open.includes(c)).slice(0,3);
  const waiting=items.filter(c=>c.status==='pending'&&c.role==='opponent').length;
  return `<article class="rhythm-card challenge-card" id="challenges"><header><small>DESAFIOS</small><span>${waiting?`${waiting} ${waiting===1?'convite':'convites'} para responder`:open.length?`${open.length} em andamento`:''}</span></header>
   ${list===null?'<p class="rhythm-hint">Carregando desafios…</p>':items.length?`<ul class="challenge-list">${[...open,...past].map(row).join('')}</ul>`:'<p class="rhythm-hint">Desafie um amigo pelo perfil dele: quem zera, platina ou joga mais num prazo.</p>'}
   <p class="rhythm-status" role="status"></p></article>`;
 }
 async function load(){try{const r=await call('challenges');list=Array.isArray(r)?r:[]}catch{list=list||[]}return list}
 function paint(){const old=document.querySelector('.rhythm-panel .challenge-card');const grid=document.querySelector('.rhythm-panel .rhythm-grid');if(!grid)return;const holder=document.createElement('div');holder.innerHTML=card();const el=holder.firstElementChild;if(old)old.replaceWith(el);else{const raffle=grid.querySelector('.rhythm-raffle');raffle?raffle.before(el):grid.append(el)}wire(el)}
 function wire(el){
  el.querySelectorAll('[data-challenge-act]').forEach(b=>b.onclick=async()=>{const id=b.closest('[data-challenge-id]')?.dataset.challengeId,act=b.dataset.challengeAct,status=el.querySelector('.rhythm-status');
   if(!id)return;if((act==='giveup'||act==='cancel')&&!confirm(act==='giveup'?'Desistir deste desafio?':'Cancelar este desafio?'))return;
   el.querySelectorAll('button').forEach(x=>x.disabled=true);status.textContent='Salvando…';
   try{if(act==='accept'||act==='decline')await call('respond_challenge',{id,accept:act==='accept'});else await call('cancel_challenge',{id});await load();paint()}
   catch(e){status.textContent=fail(e);el.querySelectorAll('button').forEach(x=>x.disabled=false)}});
 }
 let loading=false;
 async function mount(){
  if(state.current!=='home'||loading)return;const grid=document.querySelector('#content .rhythm-panel .rhythm-grid');if(!grid||grid.querySelector('.challenge-card'))return;
  loading=true;try{paint();await load();if(state.current==='home')paint()}finally{loading=false}
 }
 new MutationObserver(()=>{if(state.current==='home')void mount()}).observe(document.querySelector('#content')||document.body,{childList:true,subtree:true});

 // Novo desafio a partir do perfil do amigo.
 function openCreate(friendId,friendName){
  const o=popup(`<button class="detail-close icon-button" data-close aria-label="Fechar">×</button><form class="challenge-form"><small class="compare-eyebrow">NOVO DESAFIO</small><h2>Desafiar ${esc(friendName||'amigo')}</h2>
   <label><span>Desafio</span><select name="kind">${Object.entries(KINDS).map(([k,v])=>`<option value="${k}">${v}</option>`).join('')}</select></label>
   <label><span data-target-label>Quantos jogos</span><input type="number" name="target" min="1" max="100" value="3" required></label>
   <label><span>Prazo</span><select name="days"><option value="7">7 dias</option><option value="14">14 dias</option><option value="30" selected>30 dias</option><option value="90">90 dias</option></select></label>
   <p class="rhythm-hint" data-challenge-rule></p>
   <div class="challenge-form-actions"><button type="submit" class="primary">Enviar desafio</button><button type="button" class="secondary" data-close>Cancelar</button></div><p class="rhythm-status" role="status"></p></form>`,'challenge-modal');
  const form=o.querySelector('form'),kind=form.elements.kind,target=form.elements.target,rule=form.querySelector('[data-challenge-rule]'),label=form.querySelector('[data-target-label]');
  const sync=()=>{const hours=kind.value==='hours';label.textContent=hours?'Quantas horas':'Quantos jogos';target.max=hours?500:100;if(hours&&Number(target.value)<5)target.value=10;if(!hours&&Number(target.value)>100)target.value=3;
   rule.textContent=(hours?'Conta o tempo registrado pela Caverna dos CLTs no PC durante o prazo.':'Conta os jogos com data de conclusão dentro do prazo.')+' Vence quem tiver mais quando o prazo acabar ou quem bater a meta primeiro.'};
  kind.onchange=sync;sync();
  form.onsubmit=async e=>{e.preventDefault();const status=form.querySelector('.rhythm-status'),btn=form.querySelector('[type=submit]');btn.disabled=true;status.textContent='Enviando…';
   try{await call('create_challenge',{input:{friend:String(friendId),kind:kind.value,target:Number(target.value),days:Number(form.elements.days.value)}});status.textContent='Desafio enviado! Ele aparece no seu Início.';list=null;setTimeout(()=>o.remove?.(),900)}
   catch(err){status.textContent=fail(err);btn.disabled=false}};
 }

 // Retrospectiva de um amigo (mesma conta da sua, sem salvar imagem).
 async function openFriendRetro(friendId,friendName){
  const R=window.BatRetrospective;if(!R)return;const year=new Date().getFullYear();
  const o=popup(`<button class="detail-close icon-button" data-close aria-label="Fechar">×</button><div class="friend-retro"><p class="rhythm-hint">Montando a retrospectiva…</p></div>`,'friend-retro-modal');
  const box=o.querySelector('.friend-retro');
  try{
   const rows=await call('friend_retrospective',{friend:String(friendId)}),d=R.compute(splitCollections(rows),year),name=esc(friendName||'Seu amigo');
   const hours=h=>Math.round(h).toLocaleString('pt-BR')+' h',stat=(v,l)=>`<div class="retro-stat"><strong>${esc(v)}</strong><span>${esc(l)}</span></div>`;
   const poster=(g,i,extra,kind)=>`<figure class="retro-poster ready" style="--i:${i}"><div class="retro-poster-art"><img alt="" src="icon.png" data-cover="${esc((()=>{try{return typeof coverUrl==='function'?coverUrl(g.capa):g.capa}catch{return ''}})())}" data-cover-name="${esc(g.nome)}" data-cover-game="1" data-cover-format="poster" data-steam-appid="${esc(g.steam_appid||'')}"></div><figcaption><b title="${esc(g.nome)}">${esc(g.nome)}</b>${extra?`<span class="retro-tag retro-tag-${kind}">${esc(extra)}</span>`:''}</figcaption></figure>`;
   const block=(title,games,fn)=>games.length?`<section class="retro-block"><h2>${title}</h2><div class="retro-row">${games.map(fn).join('')}</div></section>`:'';
   const h=g=>Number(String(g.horas??'').replace(',','.'))||0;
   box.innerHTML=`<section class="retro-hero"><small>RETROSPECTIVA DE ${name.toUpperCase()}</small><h1>${year}</h1><p>O ano de ${name} em jogos.</p>
    <div class="retro-stats">${stat(d.finished+d.platinum,'zerados')}${stat(d.platinum,'platinados')}${stat(hours(d.hours),'em jogos de história')}${stat(d.started,'começados')}</div></section>
    ${block('Mais jogados',d.mostPlayed,(g,i)=>poster(g,i,hours(h(g)),'hours'))}
    ${block(`Zerados em ${year}`,d.completed,(g,i)=>poster(g,i,/platina|100%/i.test(g.status)?'🏆 Platina':'✓ Zerado',/platina|100%/i.test(g.status)?'platinum':'finished'))}
    ${block('Melhor avaliados',d.bestRated,(g,i)=>poster(g,i,String(g.nota||'').replace(/^[^\p{L}]+/u,''),'note'))}
    <section class="retro-block"><div class="retro-fact-grid">
     ${d.genre?`<div><span>Gênero favorito</span><b>${esc(d.genre.name)}</b></div>`:''}${d.platform?`<div><span>Plataforma</span><b>${esc(d.platform.name)}</b></div>`:''}
     ${d.busiestMonth?`<div><span>Mês mais ativo</span><b>${esc(d.busiestMonth.name)}</b><small>${d.busiestMonth.count} zerados</small></div>`:''}
     ${d.longest?`<div><span>Jornada mais longa</span><b>${esc(d.longest.nome)}</b><small>${hours(h(d.longest))}</small></div>`:''}
     <div><span>Filmes, séries e animes</span><b>${d.media.filmes+d.media.series+d.media.animes}</b></div></div></section>
    ${!d.completed.length&&!d.mostPlayed.length?`<p class="rhythm-hint">${name} ainda não tem jogos com datas de conclusão em ${year}.</p>`:''}`;
   if(typeof hydrateCovers==='function')hydrateCovers(box);
  }catch(err){box.innerHTML=`<p class="rhythm-hint">${esc(fail(err))}</p>`}
 }
 window.batcavernaFriendRetrospective=openFriendRetro;

 if(typeof renderProfile==='function'){const baseProfile=renderProfile;renderProfile=async function(userId=null,...rest){const result=await baseProfile.call(this,userId,...rest);
  if(userId&&String(userId)!==String(state.userId)&&state.current==='profile'){const actions=document.querySelector('#content .profile-actions'),name=document.querySelector('#content .profile-info h2')?.textContent||'';
   if(actions&&!actions.querySelector('[data-challenge-friend]')){const b=document.createElement('button');b.type='button';b.className='secondary';b.dataset.challengeFriend='1';b.textContent='⚔ Desafiar';b.onclick=()=>openCreate(userId,name);actions.append(b)}
   if(actions&&window.BatRetrospective?.available?.()&&!actions.querySelector('[data-friend-retro]')){const r=document.createElement('button');r.type='button';r.className='secondary';r.dataset.friendRetro='1';r.textContent=`★ Retrospectiva ${new Date().getFullYear()}`;r.onclick=()=>void openFriendRetro(userId,name);actions.append(r)}}
  return result}}
 // Notificação de desafio abre o Início no cartão de desafios.
 window.batcavernaOpenChallenges=async()=>{await navigate('home');list=null;for(let i=0;i<20;i++){const el=document.querySelector('.challenge-card');if(el){await load();paint();document.querySelector('.challenge-card')?.scrollIntoView({block:'center',behavior:'smooth'});return}await new Promise(r=>setTimeout(r,150))}};
})();
