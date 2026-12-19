// Perfil do amigo no estilo dos widgets do Android: destaque "Jogando agora" com a capa
// desfocada ao fundo e a fileira dos últimos jogos zerados/platinados.
// As regras (qual jogo está em andamento, ordem dos zerados) ficam em
// window.BatFriendProfile para serem testadas sem a interface.
(()=>{'use strict';
 const plain=v=>String(v||'').normalize('NFD').replace(/[̀-ͯ]/g,'').toLowerCase();
 /** Etapa do status: playing, finished, platinum ou outra. */
 function stage(status){const s=plain(status);if(/platin|100%/.test(s))return 'platinum';if(/zerad|conclu|finaliz/.test(s))return 'finished';if(/progresso|jogando/.test(s))return 'playing';return 'other'}
 const isGame=x=>!!x&&x.categoria==='jogos';
 /** Jogo em andamento atualizado por último. */
 function nowPlaying(rows){let best=null;for(const x of rows||[]){if(!isGame(x)||stage(x.status)!=='playing')continue;if(!best||String(x.updated_at||'')>String(best.updated_at||''))best=x}return best}
 /** Zerados e platinados, do mais recente (data de conclusão) ao mais antigo. */
 function recentDone(rows,max=6){return (rows||[]).filter(x=>isGame(x)&&['finished','platinum'].includes(stage(x.status))).sort((a,b)=>String(b.data||'').localeCompare(String(a.data||''))||String(b.updated_at||'').localeCompare(String(a.updated_at||''))).slice(0,max)}
 /** "hoje", "ontem", "há 3 dias" a partir da última atualização. */
 function since(iso,now=Date.now()){const t=Date.parse(iso||'');if(!t)return '';const d=Math.floor((now-t)/86400000);if(d<=0)return 'atualizado hoje';if(d===1)return 'atualizado ontem';if(d<30)return `atualizado há ${d} dias`;const m=Math.floor(d/30);return m<12?`atualizado há ${m} ${m===1?'mês':'meses'}`:'atualizado há mais de um ano'}
 window.BatFriendProfile={stage,nowPlaying,recentDone,since};
 if(typeof renderProfile!=='function'||typeof document==='undefined')return;

 const esc=v=>String(v??'').replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
 const hours=h=>typeof formatPlaytime==='function'?formatPlaytime(h):String(Math.round(Number(h)||0));
 const sensitive=item=>window.BatSensitive?.attrs?window.BatSensitive.attrs(item):'';
 const cover=(item,cls)=>`<img class="${cls}" loading="lazy" src="icon.png" ${sensitive(item)} data-cover="${esc(typeof coverUrl==='function'?coverUrl(item.capa):item.capa||'')}" data-cover-name="${esc(item.nome)}" data-cover-game="1" data-steam-appid="${esc(item.steam_appid||'')}" alt="">`;
 function spotlight(rows){
  const now=nowPlaying(rows),done=recentDone(rows,6);if(!now&&!done.length)return null;
  const box=document.createElement('section');box.className='friend-spotlight'+(now?'':' only-recent');
  box.innerHTML=(now?`<button type="button" class="spot-now" data-spot-item="${esc(now.id)}" aria-label="Ver detalhes de ${esc(now.nome)}"><span class="spot-bg">${cover(now,'spot-blur')}</span>${cover(now,'spot-poster')}<span class="spot-text"><span class="spot-pill">JOGANDO AGORA</span><strong>${esc(now.nome)}</strong><small>${esc([now.plataforma,Number(now.horas)>0?hours(now.horas)+' h jogadas':'',since(now.updated_at)].filter(Boolean).join(' · '))}</small></span></button>`:'')
   +(done.length?`<div class="spot-done"><h3>Últimos zerados</h3><div class="spot-row">${done.map(x=>`<button type="button" class="spot-tile" data-spot-item="${esc(x.id)}" title="${esc(x.nome)}">${cover(x,'spot-tile-img')}<span class="spot-badge ${stage(x.status)}">${stage(x.status)==='platinum'?'🏆':'✅'}</span><small>${esc(x.nome)}</small></button>`).join('')}</div></div>`:'');
  box.querySelectorAll('[data-spot-item]').forEach(b=>b.onclick=()=>{const item=(rows||[]).find(x=>String(x.id)===b.dataset.spotItem);if(item&&typeof openDetails==='function')openDetails(item,true)});
  return box;
 }
 window.BatFriendProfile.spotlight=spotlight;
 const base=renderProfile;
 renderProfile=async function(userId=null,...rest){
  const result=await base.call(this,userId,...rest);
  if(!userId||String(userId)===String(state.userId)||state.current!=='profile')return result;
  const card=document.querySelector('#content .complete-profile');if(!card||card.classList.contains('friend-profile'))return result;
  card.classList.add('friend-profile');
  try{
  const rows=Array.isArray(window.batcavernaProfileRows)?window.batcavernaProfileRows:[],now=nowPlaying(rows);
  const info=card.querySelector('.profile-info small');
  if(now&&info&&!card.querySelector('.friend-now-pill')){const pill=document.createElement('span');pill.className='friend-now-pill';pill.innerHTML=uiLineIcon('gamepad')+' '+esc(now.nome);info.after(pill)}
  document.querySelector('#profileOverview .friend-current-game')?.remove();
  const spot=spotlight(rows);if(spot){card.after(spot);if(typeof hydrateCovers==='function')hydrateCovers(spot)}
  if(window.BatSafety&&!card.querySelector('.friend-safety')){const name=(card.querySelector('.profile-info h1,.profile-info h2,.profile-info strong')?.textContent||'').trim(),safety=document.createElement('div');safety.className='friend-safety';safety.innerHTML='<button type="button" class="link-button" data-friend-report>Denunciar perfil</button><button type="button" class="link-button danger-link" data-friend-block>Bloquear</button>';(card.querySelector('.profile-info')||card).append(safety);
   const friend=String(userId);safety.querySelector('[data-friend-report]').onclick=()=>window.BatSafety.report('user',friend,friend,name);safety.querySelector('[data-friend-block]').onclick=()=>window.BatSafety.block(friend,name,()=>{state.profileUser=null;navigate('friends')});}
  }catch(err){window.batcavernaFriendProfileError=String(err&&err.stack||err);console.error('Perfil do amigo',err)}
  return result;
 };
})();
