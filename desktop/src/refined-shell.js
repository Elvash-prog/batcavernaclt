// Caverna refinada (conceito A): o botão "Amigos" da lateral fixa ou recolhe o painel de
// amigos como uma coluna à direita; o conteúdo se ajusta. A escolha fica salva no PC.
(()=>{
 const KEY='bc-friends-drawer-v1';
 const shell=document.getElementById('appShell');
 const rail=shell&&shell.querySelector('.cavern-rail');
 const foot=shell&&shell.querySelector('.sidebar-foot');
 if(!rail||!foot)return;
 document.body.classList.add('refined-ui');
 if(!rail.id)rail.id='friendsDrawer';
 const button=document.createElement('button');
 button.type='button';button.id='friendsToggle';button.className='friends-toggle';
 button.setAttribute('aria-controls',rail.id);button.setAttribute('aria-expanded','false');
 button.innerHTML='<svg aria-hidden="true" width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round"><circle cx="9" cy="8" r="3.5"/><path d="M2.5 20a6.5 6.5 0 0 1 13 0M16 4.5a3.5 3.5 0 0 1 0 7M18 14a6 6 0 0 1 3.5 6"/></svg><span>Amigos</span><b class="friends-toggle-count" hidden></b>';
 // Fica fora de .sidebar-foot, que é redesenhado por outros módulos.
 foot.before(button);
 const count=button.querySelector('b');
 const refresh=()=>{
  const online=[...rail.querySelectorAll('[data-sidebar-chat]')].filter(item=>!item.closest('.rail-offline')).length;
  count.hidden=!online;count.textContent=online+' online';
  button.setAttribute('aria-label',online?`Amigos, ${online} online`:'Amigos');
 };
 new MutationObserver(refresh).observe(rail,{childList:true,subtree:true});
 refresh();
 const isOpen=()=>document.body.classList.contains('friends-open');
 const set=(open,focus,persist=true)=>{
  document.body.classList.toggle('friends-open',open);
  button.setAttribute('aria-expanded',String(open));
  rail.toggleAttribute('inert',!open);
  if(persist)try{localStorage.setItem(KEY,open?'1':'0')}catch{}
  if(open&&focus&&!rail.contains(document.activeElement))rail.querySelector('.rail-search input')?.focus({preventScroll:true});
 };
 button.addEventListener('click',()=>set(!isOpen(),true));
 // A tela de Amigos saiu: o painel lateral concentra amigos e "Adicionar amigo".
 const tools=document.createElement('div');tools.className='rail-tools';
 tools.innerHTML='<button type="button" id="railAddFriend" class="secondary">+ Adicionar amigo</button>';
 rail.querySelector('.rail-search')?.after(tools);
 tools.querySelector('#railAddFriend').addEventListener('click',()=>window.batcavernaOpenFriendSearch?.());
 window.batcavernaFriendsDrawer={open(){set(true,true,false)},close(){set(false,false,false)},refreshGroups:()=>{}};
 // Quem pedia a tela de Amigos (ou a antiga Comunidade) agora abre o painel.
 if(typeof navigate==='function'){
  const baseNavigate=navigate;
  navigate=function(view,...rest){
   if(view==='friends'||view==='social'){
    const away=!state.current||['friends','chat','social'].includes(state.current);
    const done=away?baseNavigate.call(this,'game-feed',...rest):Promise.resolve();
    return Promise.resolve(done).then(()=>window.batcavernaFriendsDrawer.open());
   }
   return baseNavigate.call(this,view,...rest);
  };
 }
 let initial=false;try{initial=localStorage.getItem(KEY)==='1'}catch{}
 set(initial,false);
 // Minha Steam sem perfil conectado: botão que abre direto a seção Integrações.
 const content=document.getElementById('content');
 if(content)new MutationObserver(()=>{
  const empty=[...content.querySelectorAll(':scope > div > .empty, :scope > .empty')].find(e=>/Conecte seu perfil Steam/.test(window.batI18n.ptText(e)));
  if(!empty||empty.querySelector('.steam-connect'))return;
  empty.classList.add('steam-connect-empty');
  const go=document.createElement('button');go.type='button';go.className='primary steam-connect';go.textContent='Conectar Steam';
  go.addEventListener('click',()=>{try{if(typeof ui!=='undefined')ui.configSection='integrations';state.settingsTab='integrations'}catch{}document.querySelector('#mainNav [data-view="settings"]')?.click()});
  empty.append(go);
 }).observe(content,{childList:true,subtree:true});
 // Trocar de seção nas Configurações redesenha a tela em várias etapas; a transição
 // de visualização mantém a imagem anterior até a nova estar pronta, sem piscar.
 if(typeof renderSettings==='function'&&document.startViewTransition){
  const base=renderSettings;let navAt=-1e9;
  // Só a troca de seção pelo menu usa a transição; outros redesenhos seguem imediatos.
  document.addEventListener('click',event=>{if(event.target.closest?.('.settings-nav button'))navAt=performance.now()},true);
  renderSettings=function(...args){
   if(state.current!=='settings'||!document.querySelector('#settingsPanel')||performance.now()-navAt>400)return base.apply(this,args);
   const scroll=document.querySelector('#appShell > main')?.scrollTop;
   let done;
   // A imagem anterior fica no máximo 600 ms; se a seção demorar, ela termina de carregar à vista.
   const t=document.startViewTransition(()=>{done=Promise.resolve(base.apply(this,args)).then(()=>{const m=document.querySelector('#appShell > main');if(m&&scroll!=null)m.scrollTop=scroll});return Promise.race([done,new Promise(r=>setTimeout(r,600))])});
   t.ready.catch(()=>{});t.finished.catch(()=>{});
   window.__settingsSwap=t.updateCallbackDone.catch(()=>{}).then(()=>done).catch(()=>{});
   return window.__settingsSwap;
  };
 }
})();
