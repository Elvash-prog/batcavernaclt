// Configurações 4.0: abas com índice lateral, busca em todas as abas e selos "Na conta" / "Neste PC".
// Todas as abas são montadas pelos módulos de sempre e ficam prontas; só a escolhida aparece.
(()=>{
 if(typeof renderSettings!=='function'||typeof document==='undefined')return;
 const TABS=[
  ['account','Conta','Acesso, e-mail, perfil e sessão'],
  ['appearance','Aparência','Idioma, tema, cores, fonte, capas e tamanho da interface'],
  ['notifications','Notificações','O que chega no sino, no Windows e no celular'],
  ['privacy','Privacidade e backup','Dados da conta, bloqueios e cópia da coleção'],
  ['integrations','Integrações','Contas de jogos e serviços que alimentam a coleção'],
  ['app','Aplicativo','Atualizações, Windows, jogos abertos e diagnóstico'],
  ['support','Apoie a Caverna dos CLTs','Sem anúncios e sem assinatura: um café ajuda a manter tudo no ar'],
  ['credits','Créditos e serviços','Fornecedores, atribuições e aviso de privacidade']
 ];
 const KOFI='https://ko-fi.com/elvash';
 const ICONS={
  account:'<circle cx="12" cy="8" r="4"/><path d="M4 21a8 8 0 0 1 16 0"/>',
  appearance:'<path d="M12 3a9 9 0 1 0 0 18c1.1 0 2-.9 2-2 0-1.1.9-2 2-2h2.3A4.7 4.7 0 0 0 21 9.7C21 5.9 17 3 12 3z"/>',
  notifications:'<path d="M6 8a6 6 0 0 1 12 0c0 7 3 9 3 9H3s3-2 3-9"/><path d="M10.3 21a1.9 1.9 0 0 0 3.4 0"/>',
  privacy:'<path d="M12 3 4 6v6c0 5 3.4 8.5 8 9 4.6-.5 8-4 8-9V6z"/>',
  integrations:'<path d="M10 13a5 5 0 0 0 7.5.5l3-3a5 5 0 0 0-7-7l-1.7 1.7"/><path d="M14 11a5 5 0 0 0-7.5-.5l-3 3a5 5 0 0 0 7 7l1.7-1.7"/>',
  app:'<rect x="3" y="4" width="18" height="13" rx="2"/><path d="M8 21h8M12 17v4"/>',
  support:'<path d="M4 9h13v5a5 5 0 0 1-5 5H9a5 5 0 0 1-5-5z"/><path d="M17 11h1.5a2.5 2.5 0 0 1 0 5H17"/>',
  credits:'<circle cx="12" cy="12" r="9"/><path d="M12 11v6M12 7.5v.5"/>'
 };
 // Onde cada opção vale: na conta (PC e celular) ou só neste computador.
 const PC=/sair da conta|windows|segundo plano|som de notifica|iniciar (com|minimizado)|reduzir anima|modo compacto|layout|atualiza|diagn[oó]stico|jogos abertos|compartilhar atividade|registrar tempo|execut[aá]ve|interface/i;
 const ACCOUNT=/e-?mail|senha|sua conta|meu perfil|perfil p|^tema|cores|fundo do aplicativo|fonte|conte[uú]do adulto|central de notifica|dados privados|amigos e bloqueios|backup|steam|retroachievements/i;
 const CATEGORIES=[['mensagens','Mensagens','Conversas privadas'],['social','Comunidade','Publicações, reações e comentários'],['amigos_jogos','Jogos dos amigos','Quando um amigo zera ou platina um jogo'],['clube','Clube do mês','Votação e jogo escolhido'],['desafios','Desafios','Convites e resultados entre amigos'],['amizades','Amizades','Pedidos de amizade'],['indicacoes','Indicações','Sugestões enviadas por amigos'],['progresso','Progresso','Missões, conquistas e novos níveis']];
 const fold=v=>String(v||'').normalize('NFD').replace(/[\u0300-\u036f]/g,'').toLowerCase().trim();
 const pause=()=>new Promise(r=>setTimeout(r,0));
 const features=(action,data={})=>call('community',{input:{op:'features',action,data}});
 const base=renderSettings;
 let generation=0,interaction=null,busy=null,pending=null;

 function supportPanel(){
  const panel=document.createElement('div');panel.className='settings-v4-panel settings-v4-support';panel.dataset.v4Tab='support';
  panel.innerHTML=`<div class="settings-v4-support-card"><p>A Caverna dos CLTs é gratuita e sem anúncios. Banco de dados, armazenamento e os serviços de catálogo custam todo mês. Se o app faz parte do seu dia, um café no Ko-fi ajuda a manter tudo no ar.</p><ul><li><b>Sem anúncios</b><small>nunca</small></li><li><b>Tudo liberado</b><small>para todos</small></li><li><b>Doação</b><small>opcional</small></li></ul><div class="settings-row"><div><strong>Apoiar no Ko-fi</strong><small>Abre no navegador. Nada muda no app se você não doar.</small></div><button type="button" class="primary settings-v4-kofi" data-kofi>Apoiar no Ko-fi</button></div></div>`;
  return panel;
 }
 async function renderTab(tab){
  if(tab==='support')return supportPanel();
  state.settingsTab=tab==='credits'?'account':tab;
  await base();
  if(state.current!=='settings')return null;
  if(tab==='credits'){const button=document.querySelector('#content .settings-nav [data-credits]');if(!button)return null;button.click();await pause();}
  const panel=document.querySelector('#content #settingsPanel');if(!panel)return null;
  panel.removeAttribute('id');panel.classList.add('settings-v4-panel');panel.dataset.v4Tab=tab;
  panel.querySelector('.settings-section-links')?.remove();
  badges(panel);
  if(tab==='notifications')await categories(panel);
  if(tab==='privacy'){publicLink(panel);void window.BatSafety?.blockedRow(panel);void window.BatSafety?.adminRow(panel);}
  if(tab==='app')widgetRow(panel);
  if(tab==='appearance')languageRow(panel);
  return panel;
 }
 // Idioma da interface (Neste PC). Descrições dos jogos continuam em português.
 function languageRow(panel){
  const row=document.createElement('div');row.className='settings-row settings-v4-language';
  const lang=window.batI18n?.lang==='en'?'en':'pt';
  row.innerHTML=`<div><strong>Idioma · Language <span class="settings-v4-scope pc">Neste PC</span></strong><small>O app reinicia para aplicar. As descrições dos jogos continuam em português.</small></div><select data-language aria-label="Idioma" data-i18n-skip><option value="pt"${lang==='pt'?' selected':''}>Português (Brasil)</option><option value="en"${lang==='en'?' selected':''}>English</option></select>`;
  panel.prepend(row);
  row.querySelector('[data-language]').addEventListener('change',e=>window.batI18n?.set(e.target.value));
 }
 // Widget da área de trabalho (Neste PC): janelinha sempre visível com o jogo atual e a meta do ano.
 function widgetRow(panel){
  const row=document.createElement('div');row.className='settings-row settings-v4-widget';
  row.innerHTML=`<div><strong>Widget na área de trabalho <span class="settings-v4-scope pc">Neste PC</span></strong><small>Uma janelinha no canto da tela com o jogo que você está jogando e a meta do ano. Dá para arrastar e fechar no próprio widget.</small></div><button type="button" class="toggle" data-widget-toggle role="switch" aria-label="Widget na área de trabalho"></button>`;
  panel.append(row);const toggle=row.querySelector('[data-widget-toggle]');
  const paint=on=>{toggle.classList.toggle('on',on);toggle.setAttribute('aria-checked',String(on));};
  paint(localStorage.getItem('bc-widget')==='1');
  call('desktop_widget',{action:'status'}).then(r=>paint(!!r?.open)).catch(()=>{});
  toggle.addEventListener('click',async()=>{const on=!toggle.classList.contains('on');toggle.disabled=true;try{await call('desktop_widget',{action:on?'open':'close'});localStorage.setItem('bc-widget',on?'1':'0');paint(on);}catch(err){toast(failure(err));}finally{toggle.disabled=false;}});
 }
 // Link público da coleção: desligado até a pessoa ligar; o código pode ser trocado a qualquer hora.
 const PUBLIC_BASE='https://batcavernaclt.gamersclt.workers.dev/c/';
 function publicLink(panel){
  const row=document.createElement('div');row.className='settings-row settings-v4-public';
  row.innerHTML=`<div><strong>Link público da coleção <span class="settings-v4-scope conta">Na conta</span></strong><small>Quem tiver o link vê seus títulos, status, notas, plataformas e horas. Comentários, preços e datas não aparecem, e capas marcadas como adultas ficam de fora.</small><div class="settings-v4-public-url" hidden><input readonly data-public-url aria-label="Link público da coleção"><button type="button" class="secondary" data-public-copy>Copiar</button><button type="button" class="secondary" data-public-rotate>Trocar link</button></div><small role="status" data-public-status></small></div><button type="button" class="toggle" data-public-toggle role="switch" aria-checked="false" aria-label="Link público da coleção" disabled></button>`;
  panel.append(row);
  const toggle=row.querySelector('[data-public-toggle]'),box=row.querySelector('.settings-v4-public-url'),input=row.querySelector('[data-public-url]'),status=row.querySelector('[data-public-status]');
  const paint=token=>{const on=!!token;toggle.classList.toggle('on',on);toggle.setAttribute('aria-checked',String(on));box.hidden=!on;input.value=on?PUBLIC_BASE+token:'';};
  const run=async(action,message)=>{toggle.disabled=true;row.querySelectorAll('.settings-v4-public-url button').forEach(b=>b.disabled=true);status.textContent=message;try{const r=await call('public_library_link',{action});paint(r?.token||null);status.textContent=action==='get'?'':action==='disable'?'Link desligado. Quem tinha o link não vê mais a coleção.':action==='rotate'?'Link trocado. O anterior parou de funcionar.':'Link ligado. Copie e envie para quem quiser.';}catch(err){status.textContent=failure(err);}finally{toggle.disabled=false;row.querySelectorAll('.settings-v4-public-url button').forEach(b=>b.disabled=false);}};
  toggle.addEventListener('click',async()=>{if(toggle.classList.contains('on')){if(!await window.batcavernaConfirm('Desligar o link público?','Quem tiver o link deixa de ver sua coleção.'))return;run('disable','Desligando…');}else run('enable','Ligando…');});
  row.querySelector('[data-public-rotate]').addEventListener('click',async()=>{if(!await window.batcavernaConfirm('Trocar o link?','O link atual para de funcionar e um novo é criado.'))return;run('rotate','Trocando…');});
  row.querySelector('[data-public-copy]').addEventListener('click',async()=>{try{await navigator.clipboard.writeText(input.value);status.textContent='Link copiado.';}catch{input.select();status.textContent='Selecionado: use Ctrl+C para copiar.';}});
  run('get','Carregando…');
 }
 function badges(panel){
  for(const title of panel.querySelectorAll('.settings-row strong:first-child, h3')){
   if(title.closest('.settings-v4-head')||title.querySelector('.settings-v4-scope'))continue;
   const text=window.batI18n.ptText(title).trim();let scope='';
   if(PC.test(text))scope='pc';else if(ACCOUNT.test(text))scope='conta';
   if(!scope)continue;const badge=document.createElement('span');badge.className='settings-v4-scope '+scope;badge.textContent=scope==='pc'?'Neste PC':'Na conta';title.append(' ',badge);
  }
 }
 async function categories(panel){
  // A antiga tela "Preferências por categoria" vira interruptores direto na seção.
  for(const row of panel.querySelectorAll('.settings-row'))if(/prefer[eê]ncias por categoria/i.test(window.batI18n.ptText(row)))row.remove();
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
  root.innerHTML=`<header class="settings-v4-top"><div><h1>Configurações</h1><p>Escolha uma aba ao lado. A busca procura em todas.</p></div><div class="settings-v4-legend"><span class="settings-v4-scope conta">Na conta</span><small>vale no PC e no celular</small><span class="settings-v4-scope pc">Neste PC</span><small>só neste computador</small></div></header><div class="settings-v4-body"><aside class="settings-v4-index" aria-label="Índice das configurações"><label class="settings-v4-search"><span class="sr-only">Buscar opção</span><input type="search" placeholder="Buscar opção…" maxlength="100" data-v4-search><kbd>Ctrl K</kbd></label><nav>${TABS.map(([k,l])=>`<a href="#settings-v4-${k}" data-v4-link="${k}" data-settings-tab="${k}"><span>${esc(l)}</span></a>`).join('')}</nav><p class="settings-v4-empty" hidden role="status">Nenhuma opção encontrada.</p></aside><div class="settings-v4-column" id="settingsPanel"></div></div>`;
  const column=root.querySelector('.settings-v4-column');sections.forEach(s=>column.append(s));
  wire(root);return root;
 }
 function wire(root){
  const column=root.querySelector('.settings-v4-column'),search=root.querySelector('[data-v4-search]'),empty=root.querySelector('.settings-v4-empty');
  for(const link of root.querySelectorAll('[data-v4-link]'))link.addEventListener('click',e=>{e.preventDefault();if(search.value){search.value='';filter();}show(root,link.dataset.v4Link);document.querySelector('#content')?.scrollTo({top:0});});
  root.addEventListener('click',e=>{if(e.target.closest('[data-kofi]'))openKofi();});
  // Quem trata um clique ainda pode olhar state.settingsTab: ele passa a ser a seção onde o clique aconteceu.
  for(const type of ['pointerdown','click','change','input','submit','keydown'])column.addEventListener(type,e=>{const s=e.target.closest?.('.settings-v4-section');if(!s)return;const tab=s.dataset.v4Tab;if(tab==='support')return;if(tab!=='credits')state.settingsTab=tab;interaction={tab,at:Date.now()};},true);
  const filter=()=>{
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
   if(!words.length)show(root,root.dataset.active);else root.classList.add('settings-v4-searching');
  };
  search.addEventListener('input',filter);
 }
 // Mostra só a aba escolhida; as outras continuam montadas (a busca procura em todas).
 function show(root,tab){
  if(!TABS.some(t=>t[0]===tab))tab='account';
  root.dataset.active=tab;root.classList.remove('settings-v4-searching');
  for(const s of root.querySelectorAll('.settings-v4-section'))s.hidden=s.dataset.v4Tab!==tab;
  for(const a of root.querySelectorAll('[data-v4-link]')){a.toggleAttribute('aria-current',a.dataset.v4Link===tab);a.classList.remove('settings-v4-off');}
  for(const item of root.querySelectorAll('.settings-v4-hidden,.settings-v4-hit'))item.classList.remove('settings-v4-hidden','settings-v4-hit');
  if(tab!=='credits'&&tab!=='support')state.settingsTab=tab;
 }
 function openKofi(){try{if(typeof api!=='undefined'&&api.open)Promise.resolve(api.open(KOFI)).catch(()=>window.open(KOFI,'_blank','noopener'));else window.open(KOFI,'_blank','noopener');}catch{window.open(KOFI,'_blank','noopener');}}
 window.batcavernaOpenKofi=openKofi;
 // Cartão discreto de apoio no rodapé do menu (fora de .sidebar-foot, que outros módulos redesenham).
 (()=>{
  const foot=document.querySelector('#appShell .sidebar-foot');if(!foot||document.querySelector('#sidebarSupport'))return;
  const card=document.createElement('button');card.type='button';card.id='sidebarSupport';card.className='sidebar-support';
  card.setAttribute('aria-label','Apoiar a Caverna dos CLTs no Ko-fi (abre no navegador)');
  card.innerHTML='<svg aria-hidden="true" width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M4 9h13v5a5 5 0 0 1-5 5H9a5 5 0 0 1-5-5z"/><path d="M17 11h1.5a2.5 2.5 0 0 1 0 5H17"/><path d="M10.5 15.5s-2.5-1.4-2.5-3a1.3 1.3 0 0 1 2.5-.6 1.3 1.3 0 0 1 2.5.6c0 1.6-2.5 3-2.5 3z" fill="currentColor" stroke="none"/></svg><span><b>Apoiar o projeto</b><small>Sem anúncios. Um café no Ko-fi ajuda.</small></span>';
  card.addEventListener('click',openKofi);foot.before(card);
 })();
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
    thaw(frozen,current,content);
    if(!current.classList.contains('settings-v4-searching'))show(current,current.dataset.active||recent);
    state.settingsTab=recent==='credits'||recent==='support'?start:recent;
   }catch(error){frozen.cover.remove();content.classList.remove('settings-v4-building');throw error;}
   return;
  }
  content.classList.add('settings-v4-building');
  try{
   const sections=[];
   for(const [tab] of TABS){const panel=await renderTab(tab);if(stale())return;if(panel)sections.push(section(tab,panel));}
   const root=layout(sections);content.replaceChildren(root);
   show(root,pending||start||'account');pending=null;
   content.scrollTop=0;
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
 // Outros módulos podem abrir uma aba específica (ex.: o cartão de apoio do menu).
 window.batcavernaSettingsV4={tabs:TABS.map(t=>t[0]),open:async tab=>{pending=tab;state.settingsTab=tab==='support'||tab==='credits'?'account':tab;await navigate('settings');}};
})();
