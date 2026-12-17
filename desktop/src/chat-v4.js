'use strict';
(()=>{
 /* Conversas 4.0 — o chat abre direto nas conversas, com painel do amigo, busca na conversa,
    prévia da última mensagem na lista e atalho para indicar um jogo. */
 const ICON={
  search:'<circle cx="10.5" cy="10.5" r="6.5"/><path d="m16 16 4 4"/>',
  gift:'<path d="M20 12v9H4v-9M2 7h20v5H2zM12 21V7M12 7H7.5a2.5 2.5 0 1 1 0-5C11 2 12 7 12 7Zm0 0h4.5a2.5 2.5 0 1 0 0-5C13 2 12 7 12 7Z"/>',
  user:'<circle cx="12" cy="8" r="4"/><path d="M4 21a8 8 0 0 1 16 0"/>',
  users:'<circle cx="9" cy="8" r="3.5"/><path d="M2.5 20a6.5 6.5 0 0 1 13 0M16 4.5a3.5 3.5 0 0 1 0 7M18 14a5 5 0 0 1 3.5 6"/>',
  panel:'<rect x="3" y="4" width="18" height="16" rx="2"/><path d="M15 4v16"/>',
  close:'<path d="M6 6l12 12M18 6 6 18"/>',
  up:'<path d="m6 15 6-6 6 6"/>',down:'<path d="m6 9 6 6 6-6"/>'
 };
 const icon=n=>`<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">${ICON[n]}</svg>`;
 const key=v=>String(v||'').normalize('NFD').replace(/[\u0300-\u036f]/g,'').toLocaleLowerCase('pt-BR');
 const target=()=>String(window.batcavernaChatTarget?.()||'lobby');
 const friendId=()=>{const t=target();return t.startsWith('private:')?t.slice(8):''};
 const friends=()=>window.batcavernaFriends?.()||[];
 const presence=f=>{try{return window.batcavernaFriendPresence?.(f)||{}}catch{return {}}};
 const store=name=>`bc-chat-${name}:${state.userId}`;
 const read=name=>{try{return JSON.parse(localStorage.getItem(store(name))||'{}')||{}}catch{return {}}};
 const write=(name,value)=>{try{localStorage.setItem(store(name),JSON.stringify(value))}catch{}};
 const timeFormat=new Intl.DateTimeFormat('pt-BR',{hour:'2-digit',minute:'2-digit'}),dayFormat=new Intl.DateTimeFormat('pt-BR',{day:'2-digit',month:'2-digit'});
 const when=iso=>{const d=new Date(iso);if(!Number.isFinite(d.getTime()))return '';const today=new Date();return d.toDateString()===today.toDateString()?timeFormat.format(d):dayFormat.format(d)};
 const panelOpen=()=>localStorage.getItem('bc-chat-panel')!=='0';

 /* 1. A aba de chat abre direto na última conversa (ou no primeiro amigo). */
 const baseNavigate=navigate;
 navigate=async function(view,...rest){
  if(view==='chat'&&target()==='lobby'){
   let list=friends();if(!list.length)list=await api.friends().catch(()=>[]);
   const last=read('last').id,pick=list.find(f=>String(f.id)===String(last))||list[0];
   if(pick&&window.batcavernaChooseChat){await window.batcavernaChooseChat(pick);return}
  }
  return baseNavigate(view,...rest);
 };

 /* 2. Prévia da última mensagem de cada conversa, guardada localmente. */
 function rememberLast(){
  const id=friendId(),box=document.querySelector('#liveMessages');if(!id||!box)return;
  const items=box.querySelectorAll('article.message[data-message]'),lastNode=items[items.length-1];if(!lastNode)return;
  const mine=lastNode.classList.contains('mine'),media=!!lastNode.querySelector('.message-media');
  const text=(lastNode.querySelector('.message-text,.message-body,p')?.textContent||'').trim();
  const days=box.querySelectorAll('[data-chat-day]'),day=/(\d{2})\/(\d{2})\/(\d{4})/.exec(days[days.length-1]?.dataset.chatDay||''),clock=/(\d{1,2}):(\d{2})/.exec(lastNode.querySelector('time')?.textContent||'');
  const parsed=day&&clock?new Date(Number(day[3]),Number(day[2])-1,Number(day[1]),Number(clock[1]),Number(clock[2])):null;
  const all=read('previews'),label=(mine?'Você: ':'')+(text||(media?'📷 Foto':'Mensagem'));
  const preview={text:label,at:parsed&&Number.isFinite(parsed.getTime())?parsed.toISOString():all[id]?.text===label?all[id].at:new Date().toISOString()};
  if(all[id]?.text!==preview.text||all[id]?.at!==preview.at){all[id]=preview;write('previews',all)}
  write('last',{id});
 }
 function paintPreviews(){
  const all=read('previews');
  document.querySelectorAll('.chat-studio [data-chat-user]').forEach(button=>{
   const p=all[button.dataset.chatUser],copy=button.querySelector('.chat-contact-copy');if(!copy)return;
   let line=copy.querySelector('.chat-v4-last'),stamp=button.querySelector('.chat-v4-time');
   const playing=presence(friends().find(f=>String(f.id)===button.dataset.chatUser)||{}).text||'';
   if(!p){line?.remove();stamp?.remove();return}
   if(!line){line=document.createElement('em');line.className='chat-v4-last';copy.append(line)}
   line.textContent=p.text;line.title=p.text;
   if(!stamp){stamp=document.createElement('time');stamp.className='chat-v4-time';button.append(stamp)}
   stamp.textContent=when(p.at);
   button.classList.toggle('chat-v4-playing',/jogando/i.test(playing));
  });
 }

 /* 3. Busca dentro da conversa. */
 function installSearch(){
  const header=document.querySelector('.chat-studio .conversation>header');if(!header||header.querySelector('.chat-v4-tools'))return;
  const tools=document.createElement('div');tools.className='chat-v4-tools';
  tools.innerHTML=`<div class="chat-v4-find" hidden><input type="search" placeholder="Buscar nesta conversa" aria-label="Buscar nesta conversa"><span aria-live="polite"></span><button type="button" class="icon-button" data-find="prev" aria-label="Resultado anterior">${icon('up')}</button><button type="button" class="icon-button" data-find="next" aria-label="Próximo resultado">${icon('down')}</button></div><button type="button" class="icon-button" data-chat-find aria-label="Buscar na conversa" title="Buscar na conversa">${icon('search')}</button>${friendId()?`<button type="button" class="icon-button" data-chat-recommend-top aria-label="Indicar um jogo" title="Indicar um jogo">${icon('gift')}</button>`:''}<button type="button" class="icon-button" data-chat-panel aria-label="Mostrar painel do amigo" title="Painel do amigo" aria-pressed="${panelOpen()}">${icon('panel')}</button>`;
  header.append(tools);
  const find=tools.querySelector('.chat-v4-find'),input=find.querySelector('input'),count=find.querySelector('span');let hits=[],at=0;
  const clear=()=>document.querySelectorAll('#liveMessages .chat-v4-hit,#liveMessages .chat-v4-current').forEach(n=>n.classList.remove('chat-v4-hit','chat-v4-current'));
  const focus=()=>{document.querySelectorAll('#liveMessages .chat-v4-current').forEach(n=>n.classList.remove('chat-v4-current'));const n=hits[at];if(!n){count.textContent=input.value.trim()?'0 resultados':'';return}n.classList.add('chat-v4-current');n.scrollIntoView({block:'center',behavior:'smooth'});count.textContent=`${at+1} de ${hits.length}`};
  const run=()=>{clear();const q=key(input.value.trim());hits=q?[...document.querySelectorAll('#liveMessages article.message')].filter(n=>key(n.querySelector('p')?.textContent||'').includes(q)):[];hits.forEach(n=>n.classList.add('chat-v4-hit'));at=Math.max(0,hits.length-1);focus()};
  input.oninput=run;input.onkeydown=e=>{if(e.key==='Enter'){e.preventDefault();if(hits.length){at=(at+(e.shiftKey?-1:1)+hits.length)%hits.length;focus()}}if(e.key==='Escape'){e.stopPropagation();find.hidden=true;input.value='';clear();count.textContent=''}};
  find.querySelector('[data-find="prev"]').onclick=()=>{if(hits.length){at=(at-1+hits.length)%hits.length;focus()}};
  find.querySelector('[data-find="next"]').onclick=()=>{if(hits.length){at=(at+1)%hits.length;focus()}};
  tools.querySelector('[data-chat-find]').onclick=()=>{find.hidden=!find.hidden;if(!find.hidden)input.focus();else{input.value='';clear();count.textContent=''}};
  tools.querySelector('[data-chat-recommend-top]')?.addEventListener('click',()=>recommend());
  tools.querySelector('[data-chat-panel]').onclick=e=>{const open=!panelOpen();localStorage.setItem('bc-chat-panel',open?'1':'0');e.currentTarget.setAttribute('aria-pressed',String(open));document.querySelector('.chat-studio')?.classList.toggle('chat-v4-panel-off',!open)};
 }

 /* 4. Botão "Indicar jogo" no compositor. */
 function recommend(){const id=friendId();if(typeof window.batcavernaRecommend!=='function'){toast('Abra a aba Indicações para indicar um jogo.');return}window.batcavernaRecommend('',id).catch?.(e=>toast(String(e?.message||e)))}
 function installComposer(){
  const form=document.querySelector('#liveMessageForm');if(!form||!friendId()||form.querySelector('[data-chat-recommend]'))return;
  const b=document.createElement('button');b.type='button';b.className='chat-v4-recommend';b.dataset.chatRecommend='';b.innerHTML=`${icon('gift')}<span>Indicar jogo</span>`;b.title='Indicar um jogo para este amigo';b.onclick=recommend;
  const attach=form.querySelector('.attach-button');(attach||form.firstElementChild)?.after(b);
 }

 /* 5. Painel do amigo: status, jogos em comum e fotos trocadas. */
 const bundles=new Map();
 async function common(id){
  const hit=bundles.get(id);if(hit&&Date.now()-hit.at<5*60e3)return hit.rows;
  const [bundle,mine]=await Promise.all([call('community',{input:{op:'profile_bundle',id:String(id)}}).catch(()=>null),api.library('jogos').catch(()=>[])]);
  const theirs=(bundle?.items||[]).filter(x=>x.categoria==='jogos'),names=new Map(mine.map(x=>[key(x.nome),x]));
  const rows=theirs.filter(x=>names.has(key(x.nome))).map(x=>({...names.get(key(x.nome)),friendStatus:x.status,friendHours:x.horas}));
  bundles.set(id,{at:Date.now(),rows});return rows;
 }
 function photos(){return [...document.querySelectorAll('#liveMessages .message-media')].filter(n=>!n.dataset.chatPreview&&n.getAttribute('src')&&!/(^|\/)icon\.png$/.test(n.getAttribute('src'))).slice(-6).reverse()}
 async function paintPanel(){
  const shell=document.querySelector('.chat-studio');if(!shell)return;
  shell.classList.add('chat-v4');shell.classList.toggle('chat-v4-panel-off',!panelOpen());
  let panel=shell.querySelector('.chat-v4-info');
  const id=friendId(),friend=friends().find(f=>String(f.id)===id);
  if(!id||!friend){panel?.remove();shell.classList.add('chat-v4-no-panel');return}
  shell.classList.remove('chat-v4-no-panel');
  if(!panel){panel=document.createElement('aside');panel.className='chat-v4-info';panel.setAttribute('aria-label','Sobre o amigo');shell.append(panel)}
  const p=presence(friend),playing=/jogando/i.test(p.text||'');
  if(panel.dataset.friend!==id){
   panel.dataset.friend=id;
   panel.innerHTML=`<header class="chat-v4-who"><img src="icon.png" data-private-src="${esc(friend.avatar_url||'')}" alt=""><strong>${esc(friend.nome||friend.slug||'Amigo')}</strong><small class="chat-v4-status"></small><div class="chat-v4-actions"><button type="button" class="secondary" data-chat-v4-profile>${icon('user')}Perfil</button><button type="button" class="primary" data-chat-v4-recommend>${icon('gift')}Indicar</button></div></header><section class="chat-v4-now" hidden><h4>Jogando agora</h4><div></div></section><section><h4>Jogos em comum <span data-common-count></span></h4><div class="chat-v4-common"><p class="chat-v4-muted">Carregando…</p></div></section><section><h4>Fotos trocadas</h4><div class="chat-v4-photos"></div></section><button type="button" class="link-button chat-v4-friends" data-chat-v4-friends>${icon('users')}Gerenciar amigos</button>`;
   hydrateMedia(panel);
   panel.querySelector('[data-chat-v4-profile]').onclick=()=>{state.profileUser=friend.id;navigate('profile')};
   panel.querySelector('[data-chat-v4-recommend]').onclick=recommend;
   panel.querySelector('[data-chat-v4-friends]').onclick=()=>navigate('friends');
   common(id).then(rows=>{if(panel.dataset.friend!==id||!panel.isConnected)return;const box=panel.querySelector('.chat-v4-common');panel.querySelector('[data-common-count]').textContent=rows.length?String(rows.length):'';box.innerHTML=rows.length?rows.slice(0,6).map((g,i)=>`<button type="button" data-common="${i}" title="${esc(g.nome)}"><img src="icon.png" ${window.BatSensitive?.attrs?.(g)||''} data-cover="${esc(coverUrl(g.capa))}" data-cover-name="${esc(g.nome)}" data-cover-year="${esc(g.ano||'')}" data-cover-game="1" data-cover-kind="game" data-cover-format="poster" data-steam-appid="${esc(g.steam_appid||'')}" alt=""><span>${esc(g.nome)}</span></button>`).join(''):'<p class="chat-v4-muted">Nenhum jogo em comum ainda.</p>';hydrateCovers(box);box.querySelectorAll('[data-common]').forEach(b=>b.onclick=()=>window.batcavernaOpenDetails?.(rows[Number(b.dataset.common)]))});
  }
  const status=panel.querySelector('.chat-v4-status');status.textContent=p.text||'';status.classList.toggle('online',!!p.online);
  const now=panel.querySelector('.chat-v4-now');now.hidden=!playing;if(playing)now.querySelector('div').textContent=String(p.text).replace(/^jogando\s*/i,'');
  const list=photos(),box=panel.querySelector('.chat-v4-photos'),sig=list.map(n=>n.getAttribute('src')).join('|');
  if(box.dataset.sig!==sig){box.dataset.sig=sig;box.innerHTML=list.length?list.map((n,i)=>`<button type="button" data-photo="${i}" aria-label="Abrir foto"><img src="${esc(n.currentSrc||n.src)}" alt=""></button>`).join(''):'<p class="chat-v4-muted">Nenhuma foto por aqui.</p>';box.querySelectorAll('[data-photo]').forEach(b=>b.onclick=()=>{const n=list[Number(b.dataset.photo)];if(n?.isConnected){n.scrollIntoView({block:'center'});n.click()}})}
 }

 let observer=null,timer=0;
 function refresh(){clearTimeout(timer);timer=setTimeout(()=>{if(state.current!=='chat')return;rememberLast();paintPreviews();paintPanel().catch(()=>{})},120)}
 function enhance(){
  if(state.current!=='chat')return;const shell=document.querySelector('.chat-studio');if(!shell)return;
  installSearch();installComposer();refresh();
  const back=document.querySelector('#chatBack');if(back){back.setAttribute('aria-label','Amigos');back.title='Amigos'}
  observer?.disconnect();const box=document.querySelector('#liveMessages');
  if(box){observer=new MutationObserver(refresh);observer.observe(box,{childList:true,subtree:true,attributes:true,attributeFilter:['src']})}
 }
 const baseChat=renderChat;
 renderChat=async function(...args){const result=await baseChat.apply(this,args);try{enhance()}catch{}return result};
 window.BatChatV4={when,key};
})();
