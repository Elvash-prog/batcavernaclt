// Retrospectiva do ano: aparece só em dezembro, no menu e como convite no Início.
// Os números saem da coleção (status, nota, horas e datas); nada é enviado ao servidor.
// "Salvar imagem" desenha um cartão 1080×1350 em canvas e grava na pasta Downloads.
(()=>{'use strict';
 const MONTHS=['Janeiro','Fevereiro','Março','Abril','Maio','Junho','Julho','Agosto','Setembro','Outubro','Novembro','Dezembro'];
 const yearOf=value=>{const m=/^(\d{4})-\d{2}/.exec(String(value||''));return m?Number(m[1]):0};
 const monthOf=value=>{const m=/^\d{4}-(\d{2})/.exec(String(value||''));return m?Number(m[1])-1:-1};
 const statusOf=value=>{const v=String(value||'').normalize('NFD').replace(/[̀-ͯ]/g,'').toLowerCase();if(/platina|100%/.test(v))return 'platinum';if(/zerado|finaliz|conclu|assistido/.test(v))return 'finished';if(/abandon|dropp/.test(v))return 'abandoned';if(/progresso|jogando|assistindo/.test(v))return 'progress';return 'other'};
 // Nota em escala 0–6: Lenda vale 6; estrelas contam 1 cada e ½ vale meia.
 function score(nota){const t=String(nota||'');if(/lenda|goty/i.test(t))return 6;const stars=(t.match(/⭐/g)||[]).length+(t.includes('½')?.5:0);if(stars)return stars;if(/obra-prima/i.test(t))return 5;if(/excelente/i.test(t))return 4.5;if(/muito bom/i.test(t))return 4;if(/\bbom\b/i.test(t))return 3.5;if(/\bok\b/i.test(t))return 3;if(/fraco/i.test(t))return 2;if(/ruim/i.test(t))return 1;return 0}
 const hours=item=>Math.max(0,Number(String(item.horas??'').replace(',','.'))||0);
 // Jogos online (MMO, MOBA, battle royale…) não entram nas horas nem nos mais jogados:
 // a retrospectiva conta o tempo em jogos de história.
 const ONLINE=/\b(mmo|mmorpg|massively|multijogador massivo|moba|battle royale|online)\b/i;
 const online=item=>ONLINE.test(genres(item).join(' '))||ONLINE.test(String(item.nome||''));
 const genres=item=>(Array.isArray(item.generos)?item.generos:String(item.generos||'').split(/\s*[•,|]\s*/)).map(g=>String(g).trim()).filter(Boolean);
 function top(map){let best='',value=0;for(const [k,v] of map)if(v>value){best=k;value=v}return best?{name:best,value}:null}
 /** Resumo de um ano a partir das linhas da coleção, agrupadas por categoria. */
 function compute(collections,year){
  const games=(collections.jogos||[]).filter(Boolean),done=item=>['finished','platinum'].includes(statusOf(item.status));
  const touched=item=>[item.data,item.inicio,item.updated_at,item.created_at].some(d=>yearOf(d)===year);
  // Só conta como zerado no ano quem tem data de conclusão naquele ano.
  const finishedYear=item=>done(item)&&yearOf(item.data)===year;
  const active=games.filter(touched),finished=games.filter(finishedYear);
  const genreHours=new Map(),platforms=new Map(),months=new Array(12).fill(0);
  // Tudo que é "do ano" olha só para os jogos zerados ou platinados naquele ano.
  for(const g of finished){for(const name of genres(g))genreHours.set(name,(genreHours.get(name)||0)+Math.max(1,hours(g)));const p=String(g.plataforma||'').replace(/^[^\p{L}\p{N}]+/u,'').trim();if(p)platforms.set(p,(platforms.get(p)||0)+1)}
  for(const g of finished){const m=monthOf(g.data);if(m>=0)months[m]++}
  const busiest=months.some(Boolean)?months.indexOf(Math.max(...months)):-1;
  const media=['filmes','series','animes'].map(key=>({key,rows:(collections[key]||[]).filter(r=>r&&done(r)&&yearOf(r.data)===year)}));
  return {
   year,
   finished:finished.filter(g=>statusOf(g.status)==='finished').length,
   platinum:finished.filter(g=>statusOf(g.status)==='platinum').length,
   started:games.filter(g=>yearOf(g.inicio||g.created_at)===year).length,
   abandoned:active.filter(g=>statusOf(g.status)==='abandoned').length,
   hours:Math.round(finished.filter(g=>!online(g)).reduce((s,g)=>s+hours(g),0)),
   mostPlayed:[...finished].filter(g=>hours(g)>0&&!online(g)).sort((a,b)=>hours(b)-hours(a)).slice(0,5),
   completed:[...finished].sort((a,b)=>String(a.data).localeCompare(String(b.data))),
   bestRated:[...finished].filter(g=>score(g.nota)>0).sort((a,b)=>score(b.nota)-score(a.nota)||hours(b)-hours(a)).slice(0,5),
   longest:[...finished].filter(g=>!online(g)).sort((a,b)=>hours(b)-hours(a))[0]||null,
   genre:top(genreHours),platform:top(platforms),
   busiestMonth:busiest>=0?{name:MONTHS[busiest],count:months[busiest]}:null,
   media:Object.fromEntries(media.map(m=>[m.key,m.rows.length]))
  };
 }
 const available=(date=new Date())=>date.getMonth()===11;
 /** Números do capítulo "Seu ano com os amigos" (só o que for maior que zero). */
 function social(j){
  const n=k=>Math.max(0,Number(j?.[k])||0),plural=(v,one,many)=>v===1?one:many,stats=[];
  const reactions=n('reactions_received'),emoji=j?.top_emoji?String(j.top_emoji):'',given=n('reactions_given'),fresh=n('new_friends'),duels=n('challenges'),wins=n('challenge_wins'),rounds=n('club_rounds'),picks=n('club_wins'),votes=n('votes'),sent=n('recs_sent'),got=n('recs_received');
  if(reactions)stats.push([reactions+(emoji?' '+emoji:''),plural(reactions,'reação recebida','reações recebidas')]);
  if(given)stats.push([String(given),plural(given,'reação enviada','reações enviadas')]);
  if(fresh)stats.push([String(fresh),plural(fresh,'amigo novo','amigos novos')]);
  if(duels)stats.push([`${wins} de ${duels}`,plural(duels,'desafio vencido','desafios vencidos')]);
  if(rounds)stats.push([String(rounds),plural(rounds,'mês de clube','meses de clube')]);
  if(picks)stats.push([String(picks),plural(picks,'sugestão sua venceu','sugestões suas venceram')]);
  if(votes)stats.push([String(votes),plural(votes,'voto no clube','votos no clube')]);
  if(sent)stats.push([String(sent),plural(sent,'recomendação enviada','recomendações enviadas')]);
  if(got)stats.push([String(got),plural(got,'recomendação recebida','recomendações recebidas')]);
  const partner=j?.partner?.nome?{nome:String(j.partner.nome),avatar:String(j.partner.avatar_url||'')}:null;
  const line=[reactions&&`${emoji||'❤️'} ${reactions} ${plural(reactions,'reação','reações')}`,wins&&`⚔ ${wins} ${plural(wins,'desafio vencido','desafios vencidos')}`,partner&&`🤝 ${partner.nome}`].filter(Boolean).join(' · ');
  return {stats,partner,line,empty:!stats.length&&!partner};
 }
 window.BatRetrospective={compute,score,available,online,social};
 if(typeof document==='undefined'||typeof navigate!=='function')return;

 const esc=value=>String(value??'').replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
 const fmtHours=h=>Math.round(h).toLocaleString('pt-BR')+' h';
 const cover=item=>{try{return typeof coverUrl==='function'?coverUrl(item.capa):item.capa}catch{return ''}};
 async function collections(){const keys=['jogos','filmes','series','animes'],rows=await Promise.all(keys.map(k=>api.library(k).then(r=>Array.isArray(r)?r.flat():[]).catch(()=>[])));return Object.fromEntries(keys.map((k,i)=>[k,rows[i]]))}

 function poster(item,index,extra=''){const kind=/platina/i.test(extra)?'platinum':/zerado/i.test(extra)?'finished':/ h$/.test(extra)?'hours':'note';return `<figure class="retro-poster" style="--i:${index}" tabindex="0" role="button" data-retro-open="${index}" aria-label="Ver detalhes de ${esc(item.nome)}"><div class="retro-poster-art"><img alt="" src="icon.png" data-retro-cover="${index}" data-cover="${esc(cover(item))}" data-cover-name="${esc(item.nome)}" data-cover-game="1" data-cover-format="poster" data-steam-appid="${esc(item.steam_appid||'')}"></div><figcaption><b title="${esc(item.nome)}">${esc(item.nome)}</b>${extra?`<span class="retro-tag retro-tag-${kind}">${kind==='hours'?'<svg aria-hidden="true" width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round"><circle cx="12" cy="12" r="9"/><path d="M12 7v5l3 2"/></svg>':kind==='platinum'?'🏆 ':kind==='finished'?'✓ ':''}${esc(extra)}</span>`:''}</figcaption></figure>`}
 async function render(){
  const year=new Date().getFullYear();
  if(typeof setPage==='function')setPage('Retrospectiva '+year,'SEU ANO NA CAVERNA');
  const content=document.querySelector('#content');content.className='content retro-year';
  content.innerHTML='<div class="loading">Montando sua retrospectiva…</div>';
  const [rows,pc,friends]=await Promise.all([collections(),Promise.resolve(window.batcavernaPlaySummary?.()).catch(()=>null),(typeof invoke==='function'?invoke('retrospective_social',{year}):Promise.reject()).catch(()=>null)]);const data=compute(rows,year);data.social=friends?social(Array.isArray(friends)?friends[0]:friends):null;if(state.current!=='retrospective')return;
  // Horas medidas pelo detector de jogos do PC (sessões reais), quando houver.
  const pcHours=Number(pc?.years?.[String(year)]?.hours)||0;
  const items=[...data.mostPlayed,...data.completed,...data.bestRated];
  const stat=(value,label)=>`<div class="retro-stat"><strong>${esc(value)}</strong><span>${esc(label)}</span></div>`;
  content.innerHTML=`
   <section class="retro-hero"><small>RETROSPECTIVA</small><h1>${year}</h1><p>Seu ano em jogos, histórias e conquistas.</p>
    <div class="retro-stats">${stat(data.finished+data.platinum,'zerados')}${stat(data.platinum,'platinados')}${stat(fmtHours(data.hours),'em jogos de história')}${stat(data.started,'começados')}</div>
    <button class="primary retro-save" id="retroSave">Salvar como imagem</button><p class="retro-save-status" role="status"></p></section>
   ${data.social?`<section class="retro-block retro-social"><small>SEU ANO COM OS AMIGOS</small>${data.social.empty?'<p class="retro-social-empty">Reaja ao feed, entre num clube ou desafie um amigo e este capítulo ganha vida no ano que vem.</p>':`
    ${data.social.partner?`<div class="retro-partner"><img alt="" src="icon.png" data-private-src="${esc(data.social.partner.avatar||'')}"><div><span>Parceiro do ano</span><b>${esc(data.social.partner.nome)}</b><small>Quem mais trocou reações, desafios e dicas com você</small></div></div>`:''}
    ${data.social.stats.length?`<div class="retro-social-grid">${data.social.stats.map(([v,l])=>stat(v,l)).join('')}</div>`:''}`}</section>`:''}
   ${data.mostPlayed.length?`<section class="retro-block"><h2>Mais jogados</h2><div class="retro-row">${data.mostPlayed.map((g,i)=>poster(g,i,fmtHours(Number(String(g.horas).replace(',','.'))||0))).join('')}</div></section>`:''}
   ${data.completed.length?`<section class="retro-block"><h2>Zerados em ${year}</h2><div class="retro-row">${data.completed.map((g,i)=>poster(g,data.mostPlayed.length+i,statusOf(g.status)==='platinum'?'Platina':'Zerado')).join('')}</div></section>`:''}
   ${data.bestRated.length?`<section class="retro-block"><h2>Melhor avaliados</h2><div class="retro-row">${data.bestRated.map((g,i)=>poster(g,data.mostPlayed.length+data.completed.length+i,String(g.nota||'').replace(/^[^\p{L}]+/u,''))).join('')}</div></section>`:''}
   <section class="retro-block retro-facts"><h2>Seu perfil</h2><div class="retro-fact-grid">
    ${data.genre?`<div><span>Gênero favorito</span><b>${esc(data.genre.name)}</b></div>`:''}
    ${data.platform?`<div><span>Plataforma</span><b>${esc(data.platform.name)}</b></div>`:''}
    ${data.busiestMonth?`<div><span>Mês mais ativo</span><b>${esc(data.busiestMonth.name)}</b><small>${data.busiestMonth.count} zerados</small></div>`:''}
    ${data.longest?`<div><span>Jornada mais longa</span><b>${esc(data.longest.nome)}</b><small>${fmtHours(Number(String(data.longest.horas).replace(',','.'))||0)}</small></div>`:''}
    ${pcHours?`<div><span>Tempo registrado no PC</span><b>${fmtHours(pcHours)}</b><small>medido automaticamente</small></div>`:''}
    <div><span>Filmes, séries e animes</span><b>${data.media.filmes+data.media.series+data.media.animes}</b><small>${data.media.filmes} filmes · ${data.media.series} séries · ${data.media.animes} animes</small></div>
   </div></section>
   ${!items.length?`<p class="empty">Ainda não há jogos com datas em ${year}. Atualize status e datas na sua biblioteca para montar a retrospectiva.</p>`:''}`;
  // Mesmo carregamento das capas da biblioteca (capa salva, Steam ou busca), para a imagem ser a mesma.
  content.querySelectorAll('[data-retro-cover]').forEach(img=>{const ready=()=>{if(!/icon\.png$/.test(img.src))img.closest('.retro-poster')?.classList.add('ready')};img.addEventListener('load',ready);ready()});
  if(typeof hydrateCovers==='function')hydrateCovers(content);
  if(typeof hydrateMedia==='function')hydrateMedia(content);
  content.querySelector('.retro-partner img')?.addEventListener('error',e=>{e.currentTarget.src='icon.png'},{once:true});
  // Clique abre os detalhes só para leitura (sem editar status, nota ou horas).
  const open=i=>{const item=items[Number(i)];if(item&&typeof window.batcavernaOpenDetails==='function')void window.batcavernaOpenDetails({...item},true)};
  content.querySelectorAll('[data-retro-open]').forEach(el=>{el.addEventListener('click',()=>open(el.dataset.retroOpen));el.addEventListener('keydown',e=>{if(e.key==='Enter'||e.key===' '){e.preventDefault();open(el.dataset.retroOpen)}})});
  const covers=new Map();const collect=()=>items.forEach((item,i)=>{const img=content.querySelector(`[data-retro-cover="${i}"]`);if(!img||covers.has(item))return;const shown=img.complete&&img.naturalWidth&&!/icon\.png$/.test(img.src)?img.src:'';const src=shown||img.dataset.cover||'';if(src)covers.set(item,src)});
  content.querySelector('#retroSave').onclick=async event=>{const button=event.currentTarget,status=content.querySelector('.retro-save-status');button.disabled=true;status.textContent='Gerando imagem…';
   try{collect();const png=await card(data,covers);const saved=await invoke('save_retrospective_image',{input:{year,base64:png.split(',')[1]}});status.textContent='Imagem salva em Downloads: '+(saved?.name||'');}catch(e){status.textContent=typeof failure==='function'?failure(e):String(e?.message||e)}finally{button.disabled=false}};
 }

 // Cartão para compartilhar: cores do tema atual, números grandes e até 5 capas.
 // Cartão para compartilhar (formato story 9:16, 1620×2880): números, mais jogados,
 // grade com os zerados do ano e perfil, nas cores do tema atual.
 async function card(data,covers){
  const W=1080,H=1920,S=1.5,canvas=document.createElement('canvas');canvas.width=W*S;canvas.height=H*S;const x=canvas.getContext('2d');x.scale(S,S);
  const css=getComputedStyle(document.documentElement),token=(n,f)=>css.getPropertyValue(n).trim()||f;
  const hex=(v,f)=>/^#[0-9a-f]{6}$/i.test(v)?v:f,bg=hex(token('--bg',''),'#07121b'),panel=hex(token('--panel',''),'#101f2b'),accent=hex(token('--accent',''),'#7947f5'),text=hex(token('--text',''),'#edf4fa');
  const grad=x.createLinearGradient(0,0,W,H);grad.addColorStop(0,panel);grad.addColorStop(1,bg);x.fillStyle=grad;x.fillRect(0,0,W,H);
  const glow=x.createRadialGradient(W*.85,140,10,W*.85,140,700);glow.addColorStop(0,accent+'66');glow.addColorStop(1,accent+'00');x.fillStyle=glow;x.fillRect(0,0,W,H);
  await document.fonts?.ready;const family=getComputedStyle(document.body).fontFamily,font=(w,s)=>`${w} ${s}px ${family}`;
  const muted=()=>{x.globalAlpha=.68},solid=()=>{x.globalAlpha=1};
  const remote=src=>/^https?:/i.test(src||''),fetchCover=url=>typeof loadPublicCover==='function'?loadPublicCover(url,10,true):api.coverImage(url);
  const wanted=[...data.mostPlayed.slice(0,5),...data.completed.slice(0,16)];
  await Promise.all(wanted.map(async item=>{const src=covers.get(item);if(!remote(src))return;try{const local=await fetchCover(src);if(local&&!remote(local))covers.set(item,local);else covers.delete(item)}catch{covers.delete(item)}}));
  const poster=async(item,px,py,cw,ch,r)=>{x.save();roundRect(x,px,py,cw,ch,r);x.clip();x.fillStyle=accent+'33';x.fillRect(px,py,cw,ch);const src=covers.get(item);
   if(src&&!/^https?:/i.test(src)){try{const im=await load(src);const k=Math.max(cw/im.width,ch/im.height),w=im.width*k,h=im.height*k;x.drawImage(im,px+(cw-w)/2,py+(ch-h)/2,w,h)}catch{}}x.restore()};
  x.fillStyle=accent;x.font=font(700,28);x.fillText('RETROSPECTIVA BATCAVERNA',80,130);
  x.fillStyle=text;x.font=font(800,230);x.fillText(String(data.year),66,350);
  const stats=[[data.finished+data.platinum,'zerados'],[data.platinum,'platinados'],[fmtHours(data.hours),'em jogos de história'],[data.started,'começados']];
  stats.forEach(([v,l],i)=>{const cx=80+(i%2)*470,cy=480+Math.floor(i/2)*150;x.fillStyle=text;solid();x.font=font(800,76);x.fillText(String(v),cx,cy);muted();x.font=font(500,30);x.fillText(l,cx,cy+44);solid()});
  let y=820;
  if(data.mostPlayed.length){x.fillStyle=text;x.font=font(700,38);x.fillText('Mais jogados',80,y);const list=data.mostPlayed.slice(0,5),cw=170,ch=255,gap=17;
   for(let i=0;i<list.length;i++){const px=80+i*(cw+gap);await poster(list[i],px,y+30,cw,ch,16);x.fillStyle=text;x.font=font(650,22);const lines=wrap2(x,list[i].nome,cw);lines.forEach((l,k)=>x.fillText(l,px,y+30+ch+32+k*26));muted();x.font=font(500,20);x.fillText(fmtHours(Number(String(list[i].horas).replace(',','.'))||0),px,y+30+ch+32+lines.length*26+4);solid()}
   y+=30+255+130}
  if(data.completed.length){const total=data.completed.length,shown=data.completed.slice(0,total>16?15:16);x.fillStyle=text;x.font=font(700,38);const title=`Zerados em ${data.year}`,tw=x.measureText(title).width;x.fillText(title,80,y);muted();x.font=font(500,26);x.fillText(`${total} jogos`,80+tw+20,y);solid();
   const cols=8,gap=12,cw=(W-160-gap*(cols-1))/cols,ch=cw*1.5;
   for(let i=0;i<shown.length;i++){const px=80+(i%cols)*(cw+gap),py=y+30+Math.floor(i/cols)*(ch+gap);await poster(shown[i],px,py,cw,ch,10)}
   if(total>shown.length){const i=shown.length,px=80+(i%cols)*(cw+gap),py=y+30+Math.floor(i/cols)*(ch+gap);x.save();roundRect(x,px,py,cw,ch,10);x.fillStyle=accent+'40';x.fill();x.fillStyle=text;x.font=font(800,30);x.textAlign='center';x.fillText('+'+(total-shown.length),px+cw/2,py+ch/2+10);x.restore()}
   y+=30+Math.ceil(Math.min(16,total)/cols)*(ch+gap)+40}
  const facts=[data.genre&&['Gênero favorito',data.genre.name],data.busiestMonth&&['Mês mais ativo',data.busiestMonth.name],data.longest&&['Jornada mais longa',data.longest.nome]].filter(Boolean);
  const friends=data.social?.line||'',footer=H-56;
  // De baixo para cima: marca, amigos (se couber) e fatos; nada passa por cima de nada.
  let fy=friends?footer-190:footer-110;if(fy<y+30)fy=y+30;const showFriends=friends&&fy+150<=footer-40;
  x.save();x.globalAlpha=.14;x.fillStyle=text;x.fillRect(80,fy-48,W-160,2);x.restore();
  facts.forEach(([l,v],i)=>{const cx=80+i*310;muted();x.fillStyle=text;x.font=font(500,24);x.fillText(l,cx,fy);solid();x.font=font(700,32);x.fillText(clip(x,v,290),cx,fy+42)});
  if(showFriends){x.fillStyle=accent;x.font=font(700,22);x.fillText('COM OS AMIGOS',80,fy+106);x.fillStyle=text;x.font=font(700,30);x.fillText(clip(x,friends,W-160),80,fy+146)}
  muted();x.fillStyle=text;x.font=font(600,22);x.fillText('Caverna dos CLTs',80,footer);x.textAlign='right';x.fillText(String(data.year),W-80,footer);x.textAlign='left';solid();
  return canvas.toDataURL('image/png');
 }
 const load=src=>new Promise((ok,fail)=>{const im=new Image();im.onload=()=>ok(im);im.onerror=fail;im.src=src});
 const wrap2=(x,t,w)=>{const words=String(t||'').split(/\s+/);let a='';let i=0;for(;i<words.length;i++){const next=a?a+' '+words[i]:words[i];if(x.measureText(next).width>w&&a)break;a=next}if(i>=words.length)return [clip(x,a,w)];return [clip(x,a,w),clip(x,words.slice(i).join(' '),w)]};
 const clip=(x,t,w)=>{t=String(t||'');if(x.measureText(t).width<=w)return t;while(t.length>1&&x.measureText(t+'…').width>w)t=t.slice(0,-1);return t+'…'};
 function roundRect(x,px,py,w,h,r){x.beginPath();x.moveTo(px+r,py);x.arcTo(px+w,py,px+w,py+h,r);x.arcTo(px+w,py+h,px,py+h,r);x.arcTo(px,py+h,px,py,r);x.arcTo(px,py,px+w,py,r);x.closePath()}

 // Entrada no menu e convite no Início, só em dezembro.
 function installEntry(){
  if(!available())return;
  const anchor=document.querySelector('#mainNav [data-view="recommendations"]');
  if(anchor&&!document.querySelector('#mainNav [data-view="retrospective"]')){const b=anchor.cloneNode(true);b.dataset.view='retrospective';b.classList.remove('active');b.innerHTML='<svg aria-hidden="true" width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round"><path d="M12 3l2.4 4.9 5.4.8-3.9 3.8.9 5.4L12 15.4 7.2 17.9l.9-5.4L4.2 8.7l5.4-.8z"/></svg><span>Retrospectiva</span>';b.onclick=()=>navigate('retrospective');anchor.after(b)}
 }
 function invite(){
  if(!available()||state.current!=='home')return;const content=document.querySelector('#content');if(!content||content.querySelector('.retro-invite'))return;
  const year=new Date().getFullYear(),box=document.createElement('button');box.type='button';box.className='retro-invite';box.innerHTML=`<small>CHEGOU</small><b>Sua Retrospectiva ${year}</b><span>Veja seus mais jogados, zerados do ano e salve como imagem ›</span>`;box.onclick=()=>navigate('retrospective');
  const first=content.querySelector('.studio-welcome');first?first.after(box):content.prepend(box);
 }
 const base=navigate;
 navigate=async function(view,...args){
  if(view==='retrospective'){state.current=view;document.querySelectorAll('[data-view]').forEach(b=>b.classList.toggle('active',b.dataset.view===view));document.body.dataset.screen=view;try{await render()}catch(e){if(typeof errorCard==='function')errorCard(e)}return}
  const result=await base.call(this,view,...args);invite();return result;
 };
 window.BatRetrospective.card=card;
 installEntry();new MutationObserver(installEntry).observe(document.querySelector('#mainNav')||document.body,{childList:true,subtree:true});
 new MutationObserver(()=>invite()).observe(document.querySelector('#content')||document.body,{childList:true});
})();
