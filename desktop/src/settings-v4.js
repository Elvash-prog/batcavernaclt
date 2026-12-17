// Configurações 4.0: todas as abas numa página só, com índice, busca e selos "Na conta" / "Neste PC".
// As abas continuam sendo montadas pelos módulos de sempre; aqui elas só são reunidas e organizadas.
(()=>{
 if(typeof renderSettings!=='function'||typeof document==='undefined')return;
 const TABS=[
  ['account','Conta','Acesso, e-mail, perfil e sessão'],
  ['appearance','Aparência','Tema, cores, fonte, capas e tamanho da interface'],
  ['notifications','Notificações','O que chega no sino, no Windows e no celular'],
  ['privacy','Privacidade e backup','Dados da conta, bloqueios e cópia da coleção'],
  ['integrations','Integrações','Contas de jogos e serviços que alimentam a coleção'],
  ['app','Aplicativo','Atualizações, Windows, jogos abertos e diagnóstico'],
  ['credits','Créditos e serviços','Fornecedores, atribuições e aviso de privacidade']
 ];
 const ICONS={
  account:'<circle cx="12" cy="8" r="4"/><path d="M4 21a8 8 0 0 1 16 0"/>',
  appearance:'<path d="M12 3a9 9 0 1 0 0 18c1.1 0 2-.9 2-2 0-1.1.9-2 2-2h2.3A4.7 4.7 0 0 0 21 9.7C21 5.9 17 3 12 3z"/>',
  notifications:'<path d="M6 8a6 6 0 0 1 12 0c0 7 3 9 3 9H3s3-2 3-9"/><path d="M10.3 21a1.9 1.9 0 0 0 3.4 0"/>',
  privacy:'<path d="M12 3 4 6v6c0 5 3.4 8.5 8 9 4.6-.5 8-4 8-9V6z"/>',
  integrations:'<path d="M10 13a5 5 0 0 0 7.5.5l3-3a5 5 0 0 0-7-7l-1.7 1.7"/><path d="M14 11a5 5 0 0 0-7.5-.5l-3 3a5 5 0 0 0 7 7l1.7-1.7"/>',
  app:'<rect x="3" y="4" width="18" height="13" rx="2"/><path d="M8 21h8M12 17v4"/>',
  credits:'<circle cx="12" cy="12" r="9"/><path d="M12 11v6M12 7.5v.5"/>'
 };
 // Onde cada opção vale: na conta (PC e celular) ou só neste computador.
 const PC=/sair da conta|windows|segundo plano|som de notifica|iniciar (com|minimizado)|reduzir anima|modo compacto|layout|atualiza|diagn[oó]stico|jogos abertos|compartilhar atividade|registrar tempo|execut[aá]ve|interface/i;
 const ACCOUNT=/e-?mail|senha|sua conta|meu perfil|perfil p|^tema|cores|fundo do aplicativo|fonte|conte[uú]do adulto|central de notifica|dados privados|amigos e bloqueios|backup|steam|retroachievements/i;
 const CATEGORIES=[['mensagens','Mensagens e grupos','Conversas privadas e em grupo'],['social','Comunidade','Publicações, reações e comentários'],['amigos_jogos','Jogos dos amigos','Quando um amigo zera ou platina um jogo'],['clube','Clube do mês','Votação e jogo escolhido'],['desafios','Desafios','Convites e resultados entre amigos'],['amizades','Amizades','Convites de amizade e de grupos'],['indicacoes','Indicações','Sugestões enviadas por amigos'],['progresso','Progresso','Missões, conquistas e novos níveis']];
 const fold=v=>String(v||'').normalize('NFD').replace(/[\u0300-\u036f]/g,'').toLowerCase().trim();
 const pause=()=>new Promise(r=>setTimeout(r,0));
 const features=(action,data={})=>call('community',{input:{op:'features',action,data}});
 const base=renderSettings;
 let generation=0,interaction=null,busy=null;

 async function renderTab(tab){
  state.settingsTab=tab==='credits'?'account':tab;
  await base();
  if(state.current!=='settings')return null;
  if(tab==='credits'){const button=document.querySelector('#content .settings-nav [data-credits]');if(!button)return null;button.click();await pause();}
  const panel=document.querySelector('#content #settingsPanel');if(!panel)return null;
  panel.removeAttribute('id');panel.classList.add('settings-v4-panel');panel.dataset.v4Tab=tab;
  panel.querySelector('.settings-section-links')?.remove();
  badges(panel);
  if(tab==='notifications')await categories(panel);
  return panel;
 }
 function badges(panel){
  for(const title of panel.querySelectorAll('.settings-row strong:first-child, h3')){
   if(title.closest('.settings-v4-head')||title.querySelector('.settings-v4-scope'))continue;
   const text=title.textContent.trim();let scope='';
   if(PC.test(text))scope='pc';else if(ACCOUNT.test(text))scope='conta';
   if(!scope)continue;const badge=document.createElement('span');badge.className='settings-v4-scope '+scope;badge.textContent=scope==='pc'?'Neste PC':'Na conta';title.append(' ',badge);
  }
 }
 async function categories(panel){
  // A antiga tela "Preferências por categoria" vira interruptores direto na seção.
  for(const row of panel.querySelectorAll('.settings-row'))if(/prefer[eê]ncias por categoria/i.test(row.textContent))row.remove();
  const box=document.createElement('div');box.className='settings-v4-categories';box.innerHTML='<div class="settings-v4-cat-head"><strong>Por categoria <span class="settings-v4-scope conta">Na conta</span></strong><small>Salva sozinho e vale no PC e no celular.</small></div><div class="settings-v4-cat-grid" role="group" aria-label="Notificações por categoria"></div><p class="settings-v4-cat-status muted" role="status"></p>';
  panel.append(box);const grid=box.querySelector('.settings-v4-cat-grid'),status=box.querySelector('[role=status]');
  let prefs={};try{const rows=await features('preferences');prefs=rows?.[0]||{};}catch{status.textContent='Não foi possível carregar as preferências agora.';}
  grid.innerHTML=CATEGORIES.map(([k,l,d])=>`<label class="settings-v4-cat"><span><b>${esc(l)}</b><small>${esc(d)}</small></span><input type="checkbox" data-v4-pref="${k}" ${prefs[k]!==false?'checked':''}><i aria-hidden="true"></i></label>`).join('');
  grid.addEventListener('change',async()=>{const data={};for(const input of grid.querySelectorAll('[data-v4-pref]'))data[input.dataset.v4Pref]=input.checked;status.textContent='Salvando…';try{await features('save_preferences',data);status.textContent='Preferências salvas.';}catch(error){status.textContent='Não foi possível salvar. Tente de novo.';}});
 }
 function section(tab,panel){
  const [, label, description]=TABS.find(t=>t[0]===tab);
  const wrap=document.createElement('section');wrap.className='settings-v4-section';wrap.id='settings-v4-'+tab;wrap.dataset.v4Tab=tab;wrap.setAttribute('aria-labelledby','settings-v4-title-'+tab);
  wrap.innerHTML=`<header class="settings-v4-head"><span class="settings-v4-ico" aria-hidden="true"><svg viewBox="0 0 24 24">${ICONS[tab]}</svg></span><div><h2 id="settings-v4-title-${tab}">${esc(label)}</h2><p>${esc(description)}</p></div></header>`;
  panel.querySelector('.settings-section-heading')?.remove();
  for(const old of panel.querySelectorAll(':scope>h2'))old.remove();
  wrap.append(panel);return wrap;
 }
 function layout(sections){
  const root=document.createElement('div');root.className='settings-v4';
  root.innerHTML=`<header class="settings-v4-top"><div><h1>Configurações</h1><p>Todas as opções do BatCaverna para PC numa página só.</p></div><div class="settings-v4-legend"><span class="settings-v4-scope conta">Na conta</span><small>vale no PC e no celular</small><span class="settings-v4-scope pc">Neste PC</span><small>só neste computador</small></div></header><div class="settings-v4-body"><aside class="settings-v4-index" aria-label="Índice das configurações"><label class="settings-v4-search"><span class="sr-only">Buscar opção</span><input type="search" placeholder="Buscar opção…" maxlength="100" data-v4-search><kbd>Ctrl K</kbd></label><nav>${TABS.map(([k,l])=>`<a href="#settings-v4-${k}" data-v4-link="${k}" data-settings-tab="${k}"><span>${esc(l)}</span></a>`).join('')}</nav><p class="settings-v4-empty" hidden role="status">Nenhuma opção encontrada.</p></aside><div class="settings-v4-column" id="settingsPanel"></div></div>`;
  const column=root.querySelector('.settings-v4-column');sections.forEach(s=>column.append(s));
  wire(root);return root;
 }
 function wire(root){
  const column=root.querySelector('.settings-v4-column'),search=root.querySelector('[data-v4-search]'),empty=root.querySelector('.settings-v4-empty');
  for(const link of root.querySelectorAll('[data-v4-link]'))link.addEventListener('click',e=>{e.preventDefault();const target=root.querySelector('#settings-v4-'+link.dataset.v4Link);target?.scrollIntoView({block:'start',behavior:matchMedia('(prefers-reduced-motion: reduce)').matches||document.body.classList.contains('no-animations')?'auto':'smooth'});});
  // Quem trata um clique ainda pode olhar state.settingsTab: ele passa a ser a seção onde o clique aconteceu.
  for(const type of ['pointerdown','click','change','input','submit','keydown'])column.addEventListener(type,e=>{const s=e.target.closest?.('.settings-v4-section');if(!s)return;const tab=s.dataset.v4Tab;if(tab!=='credits')state.settingsTab=tab;interaction={tab,at:Date.now()};},true);
  search.addEventListener('input',()=>{
   const words=fold(search.value).split(/\s+/).filter(Boolean);let total=0;
   for(const s of column.querySelectorAll('.settings-v4-section')){
    const items=[...s.querySelectorAll('.settings-row, .settings-v4-cat')];let visible=0;
    const headMatch=words.length&&words.every(w=>fold(s.querySelector('.settings-v4-head').textContent).includes(w));
    for(const item of items){const show=!words.length||headMatch||words.every(w=>fold(item.textContent).includes(w));item.classList.toggle('settings-v4-hidden',!show);item.classList.toggle('settings-v4-hit',!!words.length&&show&&!headMatch);if(show)visible++;}
    const sectionMatch=!words.length||headMatch||visible>0||words.every(w=>fold(s.textContent).includes(w));
    s.hidden=!sectionMatch;if(sectionMatch)total++;
    root.querySelector(`[data-v4-link="${s.dataset.v4Tab}"]`)?.classList.toggle('settings-v4-off',!sectionMatch);
   }
   empty.hidden=total>0;
  });
  const content=document.querySelector('#content');
  if(content&&'IntersectionObserver' in window){const spy=new IntersectionObserver(entries=>{for(const entry of entries)if(entry.isIntersecting){const tab=entry.target.dataset.v4Tab;for(const a of root.querySelectorAll('[data-v4-link]'))a.toggleAttribute('aria-current',a.dataset.v4Link===tab);}},{root:content,rootMargin:'-10% 0px -75% 0px'});root.querySelectorAll('.settings-v4-section').forEach(s=>spy.observe(s));}
 }
 document.addEventListener('keydown',e=>{if(!(e.ctrlKey||e.metaKey)||e.key.toLowerCase()!=='k'||state.current!=='settings')return;const input=document.querySelector('#content [data-v4-search]');if(!input)return;e.preventDefault();input.focus();input.select();});

 function freeze(root,content){
  // Mantém a página visível (congelada) enquanto uma seção é montada de novo por baixo.
  const rect=content.getBoundingClientRect(),top=content.scrollTop,cover=document.createElement('div');
  cover.className='settings-v4-freeze';cover.setAttribute('aria-hidden','true');Object.assign(cover.style,{left:rect.left+'px',top:rect.top+'px',width:rect.width+'px',height:rect.height+'px'});
  const inner=document.createElement('div');inner.className=content.className;inner.style.transform=`translateY(${-top}px)`;inner.append(root);cover.append(inner);document.body.append(cover);
  content.classList.add('settings-v4-building');return {cover,top};
 }
 function thaw(frozen,root,content){content.replaceChildren(root);content.classList.remove('settings-v4-building');frozen.cover.remove();content.scrollTop=frozen.top;}

 renderSettings=async function(...args){
  // Cada chamada nova vence: a anterior percebe e para sem mexer na tela.
  const my=++generation,stale=()=>my!==generation||state.current!=='settings';
  const run=paint(my,stale,args);busy=run.catch(()=>{});return run;
 };
 async function paint(my,stale,args){
  const content=document.querySelector('#content');if(!content)return base(...args);
  const current=content.querySelector(':scope>.settings-v4');
  const recent=interaction&&Date.now()-interaction.at<8000?interaction.tab:null;
  const start=state.settingsTab;
  if(current&&recent&&state.current==='settings'){
   // Só a seção mexida é montada de novo, com a página congelada na frente.
   interaction=null;
   // A seção que será refeita vira só imagem (sem ids e inerte): nunca há dois controles iguais na tela.
   const live=current.querySelector('#settings-v4-'+recent),ghost=live?.cloneNode(true);
   if(ghost){ghost.removeAttribute('id');ghost.querySelectorAll('[id]').forEach(n=>n.removeAttribute('id'));ghost.inert=true;live.replaceWith(ghost);}
   const frozen=freeze(current,content);
   try{
    const panel=await renderTab(recent);
    if(stale()){frozen.cover.remove();if(my===generation)content.classList.remove('settings-v4-building');return;}
    if(ghost)ghost.replaceWith(panel?section(recent,panel):live);
    thaw(frozen,current,content);state.settingsTab=recent==='credits'?start:recent;
   }catch(error){frozen.cover.remove();content.classList.remove('settings-v4-building');throw error;}
   return;
  }
  content.classList.add('settings-v4-building');
  try{
   const sections=[];
   for(const [tab] of TABS){const panel=await renderTab(tab);if(stale())return;if(panel)sections.push(section(tab,panel));}
   const root=layout(sections);content.replaceChildren(root);
   state.settingsTab=start||'account';
   const focus=TABS.some(t=>t[0]===start)&&start!=='account'?root.querySelector('#settings-v4-'+start):null;
   content.scrollTop=0;if(focus)focus.scrollIntoView({block:'start'});
  }finally{if(my===generation)content.classList.remove('settings-v4-building');}
 }
 // Trocar de tela espera a montagem das configurações em curso (até 3 s): ela escreve em #content
 // e não pode cair por cima da tela nova.
 if(typeof navigate==='function'){
  const baseNavigate=navigate;
  navigate=async function(...args){
   if(busy)await Promise.race([busy,new Promise(r=>setTimeout(r,3000))]);
   return baseNavigate.apply(this,args);
  };
 }
 window.batcavernaSettingsV4={tabs:TABS.map(t=>t[0])};
})();
