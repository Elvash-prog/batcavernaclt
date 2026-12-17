// Social › resumo (repaginada 3.0): "Online agora" e o clube do mês no topo do feed dos amigos.
(()=>{'use strict';
 /** Amigos com presença visível, cada um com o texto da atividade (ex.: "Jogando · Hades"). */
 function online(friends,presenceOf){
  const out=[];for(const f of friends||[]){if(!f||f.unavailable)continue;let p;try{p=presenceOf(f)}catch{p=null}if(p&&p.online)out.push({friend:f,text:p.text||'Online',game:p.game||''})}
  return out.sort((a,b)=>Number(!!b.game)-Number(!!a.game));
 }
 /** Resumo do primeiro clube: votação aberta ou o jogo do mês escolhido. */
 function clubLine(club){
  if(!club)return null;const name=club.nome||'Clube';
  if(club.open){const n=(club.suggestions||[]).length;return {label:`CLUBE · ${name}`.toUpperCase(),title:'🗳 Votação aberta',detail:n?`${n} ${n===1?'sugestão':'sugestões'} até agora`:'Ninguém sugeriu ainda. Seja o primeiro!'}}
  const g=club.winner||{};return {label:`CLUBE · ${name}`.toUpperCase(),title:g.nome||'Jogo do mês',detail:`${(club.members||[]).length} ${(club.members||[]).length===1?'membro':'membros'} jogando juntos`};
 }
 /** As 3 sugestões mais votadas com a fatia de votos de cada uma (0–100). */
 function votes(suggestions){const list=(Array.isArray(suggestions)?suggestions:[]).map((s,i)=>({nome:(s&&s.titulo&&s.titulo.nome)||'Jogo',votes:Math.max(0,Math.floor(Number(s&&s.votes)||0)),i})).sort((a,b)=>b.votes-a.votes||a.i-b.i).slice(0,3);const total=list.reduce((n,x)=>n+x.votes,0);return list.map(x=>({nome:x.nome,votes:x.votes,pct:total?Math.round(x.votes/total*100):0}));}
 const initial=name=>(String(name||'').trim()[0]||'?').toLocaleUpperCase('pt-BR');
 window.BatSocialOverview={online,clubLine,initial,votes};
 if(typeof navigate!=='function')return;

 const baseNavigate=navigate;
 navigate=async function(view){
  const result=await baseNavigate(view);
  if(view==='game-feed'&&state.current==='game-feed')void mount();
  return result;
 };
 async function mount(){
  const host=$('#content'),rail=host.querySelector('[data-social-rail]');if(!rail||host.querySelector('.social-overview'))return;
  const owner=state.userId,box=document.createElement('section');box.className='social-overview';box.setAttribute('aria-label','Resumo social');
  box.innerHTML='<div class="social-online"><h3>Jogando agora</h3><span class="eyebrow" data-online-title>ONLINE AGORA</span><div class="social-online-strip" data-online-strip><p class="muted">Carregando amigos…</p></div></div><div class="social-club" data-social-club></div>';
  rail.prepend(box);
  const alive=()=>box.isConnected&&state.current==='game-feed'&&state.userId===owner;
  const paintOnline=()=>{if(!alive())return;const friends=typeof window.batcavernaFriends==='function'?window.batcavernaFriends():[];const presence=window.batcavernaFriendPresence||(()=>null);const list=online(friends,presence);
   box.querySelector('[data-online-title]').textContent=`ONLINE AGORA · ${list.length}`;const strip=box.querySelector('[data-online-strip]');
   strip.innerHTML=list.length?list.map(({friend,text})=>`<button type="button" class="social-online-friend" data-online-friend="${esc(friend.id)}" title="${esc(friend.nome||'Amigo')} · ${esc(text)}"><span class="social-online-avatar"><img src="icon.png" data-private-src="${esc(friend.avatar_url||'')}" alt=""><i>${esc(initial(friend.nome))}</i></span><b>${esc(friend.nome||'Amigo')}</b><small>${esc(text)}</small></button>`).join(''):`<p class="muted">${friends.length?'Nenhum amigo online agora.':'Adicione amigos para ver quem está jogando.'}</p>`;
   strip.querySelectorAll('[data-online-friend]').forEach(b=>b.onclick=()=>{state.profileUser=b.dataset.onlineFriend;navigate('profile')});
   Promise.resolve().then(()=>hydrateMedia(strip)).catch(()=>{});
  };
  paintOnline();const timer=setInterval(()=>{if(!alive()){clearInterval(timer);return}paintOnline()},15000);
  let clubs=[];try{clubs=await call('community',{input:{op:'clubs',action:'mine',data:{}}})}catch{clubs=[]}
  if(!alive())return;const line=clubLine(Array.isArray(clubs)?clubs[0]:null),slot=box.querySelector('[data-social-club]');
  const club=Array.isArray(clubs)?clubs[0]:null,bars=club&&club.open?votes(club.suggestions):[];
  slot.innerHTML=line?`<button type="button" class="social-club-card" data-open-club><span class="eyebrow">${esc(line.label)}</span><b>${esc(line.title)}</b><small>${esc(line.detail)}</small>${bars.length?`<ul class="social-votes">${bars.map((v,i)=>`<li class="tone-${['pink','accent','violet'][i]}"><span><b>${esc(v.nome)}</b><em>${v.pct}%</em></span><i><s style="width:${v.pct}%"></s></i></li>`).join('')}</ul><span class="social-club-cta">${club.open?'Votar no próximo jogo':'Ver o clube'}</span>`:''}</button>`:`<button type="button" class="social-club-card" data-open-club><span class="eyebrow">CLUBE DO MÊS</span><b>Nenhum clube ainda</b><small>Crie um clube e chame os amigos para escolher o jogo do mês.</small></button>`;
  slot.querySelector('[data-open-club]').onclick=()=>window.batcavernaOpenClubs?window.batcavernaOpenClubs(Array.isArray(clubs)&&clubs[0]?clubs[0].id:null):navigate('clubs');
 }
})();
