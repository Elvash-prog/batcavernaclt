'use strict';
const readyImages=new Map(),imageJobs=new Map(),publicImageJobs=new Map(),coverChoices=new Map(),failedImages=new Map(),failedCoverTitles=new Set();
const COVER_RETRY_MS=300000;
let coverChoiceSnapshot={name:'',raw:null,rows:{}};
function savedCoverChoice(key,value){try{const name='bc-cover-choices-v2:'+state.userId,raw=localStorage.getItem(name)||'{}';if(coverChoiceSnapshot.name!==name||coverChoiceSnapshot.raw!==raw){const parsed=JSON.parse(raw);coverChoiceSnapshot={name,raw,rows:parsed&&typeof parsed==='object'&&!Array.isArray(parsed)?parsed:{}};}const rows=coverChoiceSnapshot.rows;if(value===undefined)return /^data:/i.test(rows[key]||'')?'':rows[key]||'';if(/^data:/i.test(String(value)))return value;const next=Object.fromEntries(Object.entries(rows).filter(([,v])=>!/^data:/i.test(String(v))));delete next[key];next[key]=value;const bounded=Object.fromEntries(Object.entries(next).slice(-512)),serialized=JSON.stringify(bounded);localStorage.setItem(name,serialized);coverChoiceSnapshot={name,raw:serialized,rows:bounded};}catch{}return value||'';}
const emptyImage='data:image/svg+xml,%3Csvg xmlns="http://www.w3.org/2000/svg" width="1" height="1"/%3E';
// Capa que falhou (limite de buscas, rede instável) volta a ser tentada sozinha: 5, 15 e 45 min depois,
// só com a janela visível. Antes ficava preta até a tela ser redesenhada ou o usuário pedir.
const COVER_RETRY_DELAYS=[300000,900000,2700000];
function scheduleCoverRetry(img,url){const n=Number(img.dataset.coverRetries||0);if(n>=COVER_RETRY_DELAYS.length)return;img.dataset.coverRetries=String(n+1);img.dataset.coverRetryUrl=url||'';img.dataset.coverRetryAt=String(Date.now()+COVER_RETRY_DELAYS[n])}
function retryFailedCovers(now=Date.now()){if(typeof document==='undefined'||document.hidden)return 0;const due=[...document.querySelectorAll('img[data-cover-retry-at]')].filter(img=>img.isConnected&&Number(img.dataset.coverRetryAt)<=now);if(!due.length)return 0;failedImages.clear();for(const img of due){img.removeAttribute('data-cover-retry-at');img.dataset.cover=img.dataset.coverRetryUrl||'';img.dataset.coverVisible='1'}if(typeof hydrateCovers==='function')hydrateCovers({querySelectorAll:()=>due});return due.length}
if(typeof setInterval==='function'&&typeof document!=='undefined')setInterval(()=>{try{retryFailedCovers()}catch{}},60000);
function rememberFailedImage(key,title=''){failedImages.delete(key);failedImages.set(key,Date.now()+COVER_RETRY_MS);if(title)failedCoverTitles.add(`${state.userId}|${String(title).toLocaleLowerCase('pt-BR')}`);if(failedImages.size>160)failedImages.delete(failedImages.keys().next().value)}
const mediaCoverKind=item=>item?.categoria==='jogos'||!item?.categoria?'game':/anime|🍥/i.test(item.tipo||'')?'anime':/serie|série|📺/i.test(item.tipo||'')?'series':'movie';
const publicCover=value=>/^https:\/\/(?:images\.igdb\.com\/igdb\/image\/upload\/t_|cdn2?\.steamgriddb\.com\/(?:grid|hero|logo|icon)\/|(?:shared|cdn)\.(?:cloudflare|fastly|akamai)\.steamstatic\.com\/(?:store_item_assets\/steam\/apps|steam\/apps)\/|steamcdn-a\.akamaihd\.net\/steam\/apps\/|image\.tmdb\.org\/t\/p\/|s4\.anilist\.co\/file\/anilistcdn\/media\/|(?:media|cdn)\.retroachievements\.org\/)/i.test(String(value||''));
function coverFitsFormat(source,orientation){
 try{const u=new URL(source);if(u.protocol!=='https:'||u.username||u.password||u.port||u.search||u.hash)return false;
  if(u.hostname==='images.igdb.com')return (orientation==='poster'?/^\/igdb\/image\/upload\/t_cover_/:/^\/igdb\/image\/upload\/t_(?:screenshot|720p|1080p)_/).test(u.pathname);
  if(/^(?:shared|cdn)\.(?:cloudflare|fastly|akamai)\.steamstatic\.com$/.test(u.hostname))return (orientation==='poster'?/\/library_600x900\./:/\/(?:header|library_hero)\./).test(u.pathname);
 }catch{}return false;
}
function loadPublicCover(source,priority=0,hero=false){
 const jobKey=hero?"hero:"+source:source;
 let task=publicImageJobs.get(jobKey);if(!task){task=queueCover(()=>globalThis.window?.BatCoverQuality?.load(source,url=>api.coverImage(url),hero)||api.coverImage(source),priority).finally(()=>{if(publicImageJobs.get(jobKey)===task)publicImageJobs.delete(jobKey)});publicImageJobs.set(jobKey,task)}return task;
}
const coverKey=(url,name,appid,format,kind='')=>JSON.stringify(kind&&kind!=='game'?[state.userId,url||'',name||'',appid||'',format||'',kind]:[state.userId,url||'',name||'',appid||'',format||'']);
function cachedCover(item,format){const kind=mediaCoverKind(item),key=coverKey(coverUrl(item.capa),item.nome+(item.ano?':'+item.ano:''),String(item.steam_appid||''),format,kind);return readyImages.get(key)||(coverUrl(item.capa)?emptyImage:savedCoverChoice(key)||emptyImage);}
function installRefinement(env){
 const {ui,xapi,popup,wireShelves,genreList,number,details,catalogDetails,icon}=env;
 const isGame=item=>item.categoria==='jogos'||!item.categoria;
 const format=()=>ui.theme.cardFormat==='landscape'?'landscape':'poster';
 const coverFallback=async(url,name,appid,game,orientation,kind,year)=>{
  // A capa salva pode ter saído do ar (a Steam mudou o endereço de muitas artes):
  // se ela falhar, procura outra pelo nome e pelo App ID, sem alterar o que está salvo.
  if(url){try{return await api.coverImage(requiresMediaSigning(url)?await signed(url):url)}catch{}}
  if(game&&name){try{const preferred=await chooseCover({nome:name,steam_appid:appid,categoria:'jogos'},orientation);if(preferred&&preferred!==url)if(preferred)return await api.coverImage(preferred)}catch{}}
  if(game&&appid){const steam=`https://shared.cloudflare.steamstatic.com/store_item_assets/steam/apps/${appid}/${orientation==='poster'?'library_600x900.jpg':'header.jpg'}`;try{return await api.coverImage(steam)}catch{}}
  if(!game&&name){try{const provider=kind==='anime'?'anilist':'tmdb',mediaKind=kind==='series'?'tv':'movie',result=await api.catalog({provider,kind:mediaKind,query:name}),list=provider==='anilist'?result.data?.Page?.media:result.results,clean=v=>String(v||'').normalize('NFD').replace(/[\u0300-\u036f]/g,'').toLowerCase().replace(/[^a-z0-9]/g,''),exact=(list||[]).filter(x=>[x.name,x.original_name,x.original_title,x.title?.english,x.title?.romaji,typeof x.title==='string'?x.title:''].some(v=>clean(v)===clean(name))),release=x=>String(x.release_date||x.first_air_date||x.startDate?.year||'').slice(0,4),hit=exact.find(x=>year&&release(x)===String(year).slice(0,4))||(exact.length===1?exact[0]:null);if(!hit)throw Error('Correspondência ambígua');let source;if(provider==='anilist')source=orientation==='landscape'?hit.bannerImage||(hit.coverImage?.extraLarge||hit.coverImage?.large||hit.coverImage?.medium):(hit.coverImage?.extraLarge||hit.coverImage?.large||hit.coverImage?.medium);else{const path=orientation==='landscape'?hit.backdrop_path||hit.poster_path:hit.poster_path||hit.backdrop_path;if(path)source=`https://image.tmdb.org/t/p/${orientation==='landscape'?'w1280':'w500'}${path}`}if(source)return await api.coverImage(source)}catch{}}
  if(url){try{return await api.coverImage(requiresMediaSigning(url)?await signed(url):url)}catch{}}
  throw Error('Capa indisponível');
 };
 const coverMetrics={cache:0,direct:0,lookup:0,batches:0,cancelled:0},coverLookupBatches=new Map();let coverMetricTimer=0;
 const coverMetric=key=>{coverMetrics[key]++;if(coverMetricTimer)return;coverMetricTimer=setTimeout(()=>{coverMetricTimer=0;const message=`cache=${coverMetrics.cache}; direct=${coverMetrics.direct}; lookup=${coverMetrics.lookup}; batches=${coverMetrics.batches}; cancelled=${coverMetrics.cancelled}`;for(const name of Object.keys(coverMetrics))coverMetrics[name]=0;call('client_log',{input:{level:'INFO',stage:'COVER_PIPELINE',message}}).catch(()=>{})},15000)};
 function batchGridCover(name,orientation){return new Promise(resolve=>{let batch=coverLookupBatches.get(orientation);if(!batch){batch={rows:[],timer:0,busy:false};coverLookupBatches.set(orientation,batch)}batch.rows.push({name,resolve});if(!batch.timer&&!batch.busy)batch.timer=setTimeout(()=>flushGridCovers(orientation),30)})}
 async function flushGridCovers(orientation){const batch=coverLookupBatches.get(orientation);if(!batch||batch.busy)return;batch.timer=0;const rows=batch.rows.splice(0,20);if(!rows.length)return;batch.busy=true;coverMetric('batches');try{const result=await api.bright({op:'capas',nomes:rows.map(row=>row.name),format:orientation}),covers=result.capas||[];rows.forEach((row,index)=>row.resolve(covers[index]||''))}catch{rows.forEach(row=>row.resolve(''))}finally{batch.busy=false;if(batch.rows.length)batch.timer=setTimeout(()=>flushGridCovers(orientation),30)}}
 async function chooseCover(item,orientation=format(),fallback=''){
  if(!isGame(item))return fallback||coverUrl(item.capa);
  const stored=coverUrl(item.capa)||fallback;if(stored)return stored;
  const key=JSON.stringify([item.nome,item.ano||'',item.steam_appid||'',orientation]);
  let task=coverChoices.get(key);if(!task){coverMetric('lookup');task=(async()=>{
   // Capa principal: IGDB; depois a arte oficial da Steam; por último a SteamGridDB.
   try{const data=await api.catalog({provider:'igdb',query:item.nome}),hit=matchCatalogTitle(data.results,item);const image=orientation==='poster'?hit?.cover_image:hit?.background_image;if(image&&!(orientation==='poster'?/\/t_screenshot_/.test(image):/\/t_cover_/.test(image)))return image}catch{}
   if(/^[1-9][0-9]{0,9}$/.test(String(item.steam_appid||''))){const steam=`https://shared.cloudflare.steamstatic.com/store_item_assets/steam/apps/${item.steam_appid}/${orientation==='poster'?'library_600x900.jpg':'header.jpg'}`;try{await api.coverImage(steam);return steam}catch{}}
   const grid=await batchGridCover(item.nome,orientation);if(grid)return grid;return fallback||coverUrl(item.capa)})();coverChoices.set(key,task);task.then(found=>{if(!found&&coverChoices.get(key)===task)coverChoices.delete(key)},()=>{if(coverChoices.get(key)===task)coverChoices.delete(key)});if(coverChoices.size>128)coverChoices.delete(coverChoices.keys().next().value)}return task;
 }
 const pendingCovers=new Set();const coverObserver=new IntersectionObserver(entries=>{for(const entry of entries)if(entry.isIntersecting){coverObserver.unobserve(entry.target);pendingCovers.delete(entry.target);entry.target._loadCover?.();delete entry.target._loadCover;}},{rootMargin:'400px'});
 hydrateCovers=function(root){for(const old of pendingCovers)if(!old.isConnected){coverObserver.unobserve(old);pendingCovers.delete(old);delete old._loadCover}for(const img of root.querySelectorAll('[data-cover]')){if(img.classList.contains('home-hero-art')){const item={nome:img.dataset.coverName,capa:img.dataset.cover,steam_appid:img.dataset.steamAppid,capa_adulta:img.dataset.sensitive==='1'};img.removeAttribute('data-cover');void loadHomeHero(img,item);continue;}if(!img.dataset.coverVisible){img.dataset.coverVisible='1';img._loadCover=()=>{if(img.isConnected)hydrateCovers({querySelectorAll:()=>[img]})};pendingCovers.add(img);coverObserver.observe(img);continue;}
  const steamSaved=img.dataset.coverGame==='1'&&state.current!=='discover'&&/^https:\/\/(?:(?:shared|cdn)\.(?:akamai|cloudflare|fastly)\.steamstatic\.com|steamcdn-a\.akamaihd\.net)\//.test(img.dataset.cover||'');if(steamSaved){img.dataset.steamFallback=img.dataset.cover;img.dataset.cover='';img.dataset.coverChoice='igdb'}
  const url=img.dataset.cover,name=img.dataset.coverName,year=img.dataset.coverYear,appid=img.dataset.steamAppid,game=img.dataset.coverGame==='1',kind=img.dataset.coverKind||(game?'game':'movie'),genericGameCover=!url||/shared\.cloudflare\.steamstatic\.com|cdn\.cloudflare\.steamstatic\.com|steamcdn-a\.akamaihd\.net|images\.igdb\.com/i.test(url),autoFormat=img.dataset.autoFormat==='1'||game&&genericGameCover&&!isPinnedCover(url),orientation=img.dataset.coverFormat||format(),key=coverKey(url,name+(year?':'+year:'')+(img.dataset.coverChoice?'|'+img.dataset.coverChoice:''),appid,orientation,kind),priority=img.getBoundingClientRect().top<=innerHeight+40?10:0;img.removeAttribute('data-cover');
  const failureTitle=`${state.userId}|${String(name||'').toLocaleLowerCase('pt-BR')}`,recovered=()=>{if(img.src===emptyImage)return;img.removeAttribute('data-cover-retry-at');failedCoverTitles.delete(failureTitle);img.classList.remove('image-unavailable');img.removeAttribute('title')};img.onload=recovered;
  const fallback=()=>{const task=imageJobs.get(key)||queueCover(()=>{if(!img.isConnected){coverMetric('cancelled');throw Error('Capa cancelada')}return coverFallback(url,name,appid,game,orientation,kind,year)},priority).then(src=>{readyImages.set(key,src);savedCoverChoice(key,src);if(readyImages.size>160)readyImages.delete(readyImages.keys().next().value);imageJobs.delete(key);return src}).catch(error=>{imageJobs.delete(key);rememberFailedImage(key,name);throw error});imageJobs.set(key,task);task.then(src=>{if(!img.isConnected)return;img.src=src;img.onerror=()=>{rememberFailedImage(key,name);img.src=emptyImage;img.classList.add('image-unavailable');img.title='A capa escolhida está indisponível. Escolha outra em Editar informações.';scheduleCoverRetry(img,url)}}).catch(()=>{if(!img.isConnected)return;rememberFailedImage(key,name);img.src=emptyImage;img.classList.add('image-unavailable');img.title='A capa escolhida está indisponível. Escolha outra em Editar informações.';scheduleCoverRetry(img,url)})};
  const ready=readyImages.get(key);if(ready){coverMetric('cache');img.src=ready;img.onerror=()=>{rememberFailedImage(key,name);img.src=emptyImage;img.classList.add('image-unavailable')};continue}
  const failedUntil=failedImages.get(key);if(failedUntil&&failedUntil>Date.now()){img.src=url||emptyImage;img.onerror=()=>{img.src=emptyImage;img.classList.add('image-unavailable')};continue}failedImages.delete(key);
  let fallbackStarted=false;img.onerror=()=>{if(fallbackStarted)return;fallbackStarted=true;fallback()};
  const setSource=source=>{const load=publicCover(source)?loadPublicCover(source,priority):requiresMediaSigning(source)?signed(source):Promise.resolve(source);void load.then(src=>{if(publicCover(source)){readyImages.set(key,src);savedCoverChoice(key,source);if(readyImages.size>160)readyImages.delete(readyImages.keys().next().value)}if(img.isConnected)img.src=src}).catch(()=>{fallbackStarted=true;if(img.isConnected)fallback()})};
  const selected=url||savedCoverChoice(key);
  if(selected){coverMetric('cache');setSource(selected)}else if(autoFormat&&game&&!coverFitsFormat(url,orientation)){img.src=emptyImage;void queueCover(()=>{if(!img.isConnected){coverMetric('cancelled');throw Error('Capa cancelada')}return chooseCover({nome:name,steam_appid:appid,categoria:'jogos'},orientation,url)},priority).then(preferred=>{if(!img.isConnected||fallbackStarted)return;const source=preferred||url;if(source){savedCoverChoice(key,source);setSource(source)}else{fallbackStarted=true;fallback()}}).catch(()=>{fallbackStarted=true;fallback()})}else if(url){coverMetric('direct');setSource(url)}else{img.src=emptyImage;if(name){fallbackStarted=true;fallback()}}
 }};
 const mediaURLs=new Map(),baseSigned=signed;
 signed=async function(url){const key=state.userId+':'+url,hit=mediaURLs.get(key);if(hit&&hit.until>Date.now())return hit.task;const task=baseSigned(url);mediaURLs.set(key,{task,until:Date.now()+300000});return task};
 const mediaReady=new Map();hydrateMedia=function(root=document){for(const n of root.querySelectorAll('[data-private-src]')){const url=String(n.dataset.privateSrc||'').trim(),key=state.userId+':'+url,cached=mediaReady.get(key);n.removeAttribute('data-private-src');if(!url){n.src='icon.png';continue}if(cached&&Date.now()-cached.at<240000){n.src=cached.src;continue}void (requiresMediaSigning(url)?signed(url):Promise.resolve(url)).then(src=>{if(src!=='icon.png')mediaReady.set(key,{src,at:Date.now()});if(n.isConnected)n.src=src}).catch(()=>{if(n.isConnected)n.src='icon.png'})}return Promise.resolve()};
 const baseCard=mediaCard;mediaCard=function(item){let html=baseCard(item);if(String(item.id).startsWith('rec-'))html=html.replace('data-cover-format=', 'data-auto-format="1" data-cover-format=');return html.replace('src="icon.png"',`src="${esc(cachedCover(item,format()))}"`)};
 // A single render keeps cached covers and status sections stable.
 let selecting=false,selected=new Set(),visible=[],collection=state.libraryCategory;
 const pageLimits=new Map(),cardSignatures=new WeakMap();let pageKey='',progressiveObserver=null;
 function decorateLibraryCards(root){
  wireShelves(root,visible);
  root.querySelectorAll('.cinema-card').forEach(card=>{const body=card.querySelector('.body');if(body)card.append(body)});
  if(selecting)root.querySelectorAll('[data-detail]').forEach(card=>{
   const id=String(card.dataset.detail);card.classList.toggle('selected-card',selected.has(id));
   card.querySelector('.card-select')?.remove();const pick=document.createElement('input');pick.type='checkbox';pick.checked=selected.has(id);pick.className='card-select';pick.setAttribute('aria-label','Selecionar '+card.getAttribute('aria-label'));card.prepend(pick);
   const toggle=()=>{if(selected.has(id))selected.delete(id);else selected.add(id);pick.checked=selected.has(id);card.classList.toggle('selected-card',pick.checked);updateSelection()};
   card.onclick=e=>{e.preventDefault();toggle()};card.onkeydown=e=>{if(['Enter',' '].includes(e.key)){e.preventDefault();toggle()}};
  });
 }
 drawLibrary=function(){
  const rows=ui.rows.filter(row=>normalizedStatus(row.status)!=='steam'),groups=statusGroups(state.libraryCategory==='jogos'),status=$('#statusTabs');if(!status)return;
  progressiveObserver?.disconnect();progressiveObserver=null;
  const key=JSON.stringify([state.userId,state.libraryCategory,state.libraryQuery,state.libraryStatus,state.librarySort,ui.genre,ui.platform,state.cavernFilter]);
  if(key!==pageKey){pageKey=key;pageLimits.clear()}
  const counts=new Map();for(const row of rows){const group=normalizedStatus(row.status);counts.set(group,(counts.get(group)||0)+1)}
  status.innerHTML=[['all','Todos'],...groups].map(([key,label])=>`<button data-status="${key}" class="${state.libraryStatus===key?'active':''}">${label} <b>${key==='all'?rows.length:counts.get(key)||0}</b></button>`).join('');
  status.querySelectorAll('button').forEach(b=>b.onclick=()=>{state.libraryStatus=b.dataset.status;drawLibrary()});
  const chips=$('#genreChips'),genres=[...new Set(rows.flatMap(x=>window.BatLibraryQuery.tags(x.generos)))];chips.innerHTML=genres.length?['',...genres].map(g=>`<button data-genre-chip="${esc(g)}" class="${ui.genre===g?'active':''}">${esc(g||'Todos os gêneros')}</button>`).join(''):'';
  chips.querySelectorAll('button').forEach(b=>b.onclick=()=>{ui.genre=b.dataset.genreChip;$('#libraryGenre').value=ui.genre;drawLibrary()});
  const cavernMatch=item=>{const s=normalizedStatus(item.status);switch(state.cavernFilter){case 'progress':return s==='progress';case 'done':return ['finished','platinum'].includes(s);case 'backlog':return s==='backlog';case 'favorite':return s==='favorite';default:return true}};
  const queryMatches=window.BatLibraryQuery.predicate({query:state.libraryQuery,genre:ui.genre,platform:ui.platform});
  visible=rows.filter(x=>queryMatches(x)&&(state.libraryStatus==='all'||normalizedStatus(x.status)===state.libraryStatus)&&cavernMatch(x)).sort(window.BatLibraryQuery.comparator(state.librarySort));
  const grouped=new Map(groups.map(([key])=>[key,[]]));for(const item of visible)grouped.get(normalizedStatus(item.status))?.push(item);
  const box=$('#libraryGroups'),previousCards=new Map([...box.querySelectorAll('[data-detail]')].map(node=>[node.dataset.detail,node]));box.innerHTML=visible.length?`<div class="collection-result-count" role="status">${visible.length} títulos na sua coleção</div>`:'';
  if(!visible.length){const filtered=Boolean(state.libraryQuery||ui.genre||ui.platform||state.libraryStatus!=='all'||state.cavernFilter&&state.cavernFilter!=='all');box.append(window.BatFeedback.message({title:filtered?'Nenhum resultado por aqui':'Sua coleção começa aqui',description:filtered?'Nenhum título encontrado.':'Nenhum título na biblioteca.',actionLabel:filtered?'Limpar busca e filtros':'Adicionar primeiro título',onAction:()=>filtered?$('#activeLibraryFilters [data-clear-library-filters]')?.click():$('#addItem')?.click()}));}
  progressiveObserver=new IntersectionObserver(entries=>{for(const entry of entries)if(entry.isIntersecting)entry.target._loadNext?.()},{rootMargin:'700px 0px'});
  for(const [key,label] of groups){
   const items=grouped.get(key);if(!items.length)continue;
   const section=document.createElement('section');section.className='collection-section';section.dataset.statusGroup=key;
   section.innerHTML=`<h2 class="collection-status-heading">${esc(label)} <small>${items.length}</small></h2><div class="reference-collection"></div>`;box.append(section);
   const grid=section.querySelector('.reference-collection');let count=0;
   const more=document.createElement('button');more.type='button';more.className='secondary collection-more';section.append(more);
   const append=end=>{const fragment=document.createElement('div');fragment.innerHTML=items.slice(count,end).map(mediaCard).join('');while(fragment.firstChild)grid.append(fragment.firstChild);const added=document.createElement('div'); // Bind only new cards, preserving previous DOM and covers.
    const nodes=[...grid.children].slice(count);for(let i=0;i<nodes.length;i++){let node=nodes[i];const item=items[count+i],signature=JSON.stringify([item,format(),selecting]),previous=previousCards.get(String(item.id));if(previous&&cardSignatures.get(previous)===signature){node.replaceWith(previous);node=previous;}cardSignatures.set(node,signature);added.append(node);}grid.append(added);decorateLibraryCards(added);added.replaceWith(...added.childNodes);
    count=end;pageLimits.set(key,count);more.hidden=count>=items.length;more.textContent=`Ver mais ${Math.min(24,items.length-count)} · ${items.length-count} restantes`;};
   const next=()=>{progressiveObserver?.unobserve(more);append(Math.min(items.length,count+24));if(!more.hidden)progressiveObserver?.observe(more)};append(Math.min(items.length,Math.max(24,pageLimits.get(key)||0)));more.onclick=next;more._loadNext=next;if(!more.hidden)progressiveObserver.observe(more);
  }
  updateSelection();
  let filters=$('#activeLibraryFilters');if(!filters){filters=document.createElement('div');filters.id='activeLibraryFilters';filters.className='active-library-filters';$('.library-controls').after(filters);}
  const active=[state.libraryQuery&&'Busca: '+state.libraryQuery,ui.genre&&'Gênero: '+ui.genre,ui.platform&&'Plataforma: '+ui.platform,state.cavernFilter&&state.cavernFilter!=='all'&&'Progresso: '+({progress:'Em progresso',done:'Concluídos',backlog:'Não iniciados',favorite:'Favoritos'}[state.cavernFilter]||state.cavernFilter),state.libraryStatus!=='all'&&'Status: '+(groups.find(g=>g[0]===state.libraryStatus)?.[1]||state.libraryStatus)].filter(Boolean);
  filters.hidden=active.length===0;
  filters.innerHTML=active.map(label=>`<span>${esc(label)}</span>`).join('')+`<button type="button" data-clear-library-filters>Limpar busca e filtros</button>`;
  filters.querySelector('button').onclick=()=>{state.libraryQuery='';state.libraryStatus='all';state.cavernFilter='all';ui.genre=ui.platform='';$('#librarySearch').value='';$('#libraryGenre').value='';$('#libraryPlatform').value='';drawLibrary();$('#librarySearch').focus();};
 };
 window.batcavernaRefreshLibraryItem=updated=>{
  if(state.current!=='library')return false;
  const row=ui.rows.find(x=>String(x.id)===String(updated.id));if(!row||row.tipo!==updated.tipo||row.categoria!==updated.categoria)return false;
  Object.assign(row,updated);const scroller=$('#content'),box=$('#libraryGroups'),position=window.BatLibraryQuery.capture(scroller,box);drawLibrary();window.BatLibraryQuery.restore(scroller,box,position);
  const metrics=$$('.library-hero-metrics strong');if(metrics.length===3){metrics[0].textContent=ui.rows.length;metrics[1].textContent=ui.rows.filter(x=>normalizedStatus(x.status)==='progress').length;metrics[2].textContent=ui.rows.filter(x=>['finished','platinum','favorite'].includes(normalizedStatus(x.status))).length;}return true;
 };
 function updateSelection(){const count=$('#selectionCount');if(count)count.textContent=`${selected.size} selecionados`;$$('[data-bulk-action]').forEach(b=>b.disabled=!selected.size);}
 const baseLibrary=renderLibrary;renderLibrary=async function(){if(collection!==state.libraryCategory){collection=state.libraryCategory;selected.clear();selecting=false}await baseLibrary();if(state.current!=='library')return;$('.cinema-tabs')?.remove();setPage({jogos:'Biblioteca',filmes:'Filmes e séries',series:'Filmes e séries',animes:'Animes'}[state.libraryCategory],'');const toolbar=$('.library-toolbar');if(['filmes','series'].includes(state.libraryCategory)){const tabs=document.createElement('div');tabs.className='tabs media-kind-tabs';tabs.innerHTML=['filmes','series'].map(k=>`<button data-media-kind="${k}" class="${k===state.libraryCategory?'active':''}">${k==='filmes'?'Filmes':'Séries'}</button>`).join('');toolbar.prepend(tabs);tabs.querySelectorAll('button').forEach(b=>b.onclick=()=>{selected.clear();state.libraryCategory=b.dataset.mediaKind;state.libraryStatus='all';ui.genre=ui.platform='';renderLibrary()})}const repair=document.createElement('button');repair.id='repairCovers';repair.className='secondary';repair.textContent='Buscar capas ausentes';repair.onclick=repairCovers;toolbar.append(repair);const button=document.createElement('button');button.id='selectItems';button.className='secondary';button.textContent=selecting?'Concluir seleção':'Selecionar títulos';toolbar.append(button);const bar=document.createElement('div');bar.id='bulkBar';bar.hidden=!selecting;bar.className='bulk-toolbar';bar.innerHTML='<b id="selectionCount"></b><button id="selectVisible">Selecionar resultados</button><button id="clearSelection">Desmarcar</button><button data-bulk-action="update">Atualizar dados</button><button data-bulk-action="edit">Alterar status ou tipo</button><button data-bulk-action="delete" class="danger">Excluir</button>';toolbar.after(bar);button.onclick=()=>{selecting=!selecting;selected.clear();button.textContent=selecting?'Concluir seleção':'Selecionar títulos';bar.hidden=!selecting;drawLibrary()};bar.querySelector('#selectVisible').onclick=()=>{visible.forEach(x=>selected.add(String(x.id)));drawLibrary()};bar.querySelector('#clearSelection').onclick=()=>{selected.clear();drawLibrary()};bar.querySelectorAll('[data-bulk-action]').forEach(b=>b.onclick=()=>bulk(b.dataset.bulkAction));updateSelection();};
 async function fullData(item,orientation,includeCover=false){
  const game=isGame(item),anime=/anime|🍥/i.test(item.tipo||''),provider=game?'igdb':anime?'anilist':'tmdb',kind=/serie|série|📺/i.test(item.tipo||'')?'tv':'movie';let d,fields={};
  {const result=await api.catalog({provider,kind,query:item.nome}),list=provider==='anilist'?result.data?.Page?.media:result.results,clean=v=>String(v||'').normalize('NFD').replace(/[\u0300-\u036f]/g,'').toLowerCase().replace(/[^a-z0-9]/g,'');const hit=(list||[]).find(x=>[x.name,x.title?.english,x.title?.romaji,typeof x.title==='string'?x.title:''].some(v=>clean(v)===clean(item.nome)));if(!hit)throw Error('Sem correspondência exata no catálogo; revise este título individualmente.');d=provider==='anilist'?hit:await api.catalog({provider,kind,id:hit.id});fields.generos=normalizeGenres(d.genres);if(game&&!item.steam_appid&&d.steam_appid)fields.steam_appid=d.steam_appid;fields.ano=Number(String(d.released||d.release_date||d.first_air_date||d.startDate?.year||'').slice(0,4))||item.ano;if(includeCover&&!isPinnedCover(item.capa))fields.capa=game?await chooseCover(item,orientation,d.background_image):provider==='anilist'?(orientation==='landscape'?d.bannerImage||(d.coverImage?.extraLarge||d.coverImage?.large||d.coverImage?.medium):(d.coverImage?.extraLarge||d.coverImage?.large||d.coverImage?.medium)):'https://image.tmdb.org/t/p/'+(orientation==='landscape'&&d.backdrop_path?'w1280'+d.backdrop_path:'w500'+d.poster_path);if(!game&&provider==='tmdb'){const p=await api.catalog({provider,kind,id:d.id,providers:true}).catch(()=>null);if(p?.results?.BR?.flatrate?.length)fields.onde=p.results.BR.flatrate.map(x=>x.provider_name).join(' • ');if(d.runtime)fields.duracao=d.runtime+' min';}}
  return Object.fromEntries(Object.entries(fields).filter(([key,v])=>v!=null&&v!==''&&(key!=='capa'||!isPinnedCover(item.capa))));
 }
 function batchContext(){
  const owner=state.userId,category=state.libraryCategory,rows=ui.rows;
  const allowed=()=>state.userId===owner;
  const assertOwner=()=>{if(!allowed())throw Error('A conta mudou. Abra a biblioteca da conta atual.');};
  const finished=()=>{if(allowed()&&ui.rows===rows){state.libraryRows=rows;if(state.current==='library')drawLibrary();}};
  const closed=()=>{if(allowed()&&state.current==='library'&&state.libraryCategory===category)renderLibrary().catch(errorCard);};
  return {owner,category,rows,allowed,assertOwner,finished,closed};
 }
 async function repairCovers(){
  const context=batchContext(),titleKey=item=>`${context.owner}|${String(item.nome||'').toLocaleLowerCase('pt-BR')}`;
  const list=context.rows.filter(item=>!isPinnedCover(item.capa)&&(!coverUrl(item.capa)||failedCoverTitles.has(titleKey(item))));
  if(!list.length){toast('Nenhuma capa ausente ou quebrada foi detectada.');return;}
  const o=popup(`<h2>Reparar ${list.length} capas</h2><p>Busca novamente somente capas ausentes ou que falharam ao carregar. Capas escolhidas manualmente serão preservadas.</p><label>Formato desejado<select id="repairFormat"><option value="poster">Vertical</option><option value="landscape">Horizontal</option></select></label><p id="repairProgress" role="status">Pronto para verificar ${list.length} títulos.</p><ul id="repairErrors"></ul><footer><button class="secondary" data-close>Cancelar</button><button class="primary" id="repairConfirm">Reparar capas</button></footer>`,'bulk-dialog');
  o.querySelector('#repairFormat').value=format();
  o.querySelector('#repairConfirm').onclick=()=>{
   const orientation=o.querySelector('#repairFormat').value;
   window.BatBatchOperation.attach({overlay:o,items:list,allowed:context.allowed,finished:context.finished,closed:context.closed,errorText:failure,concurrency:4,successLabel:'reparadas',failureLabel:'com erro',progressSelector:'#repairProgress',errorsSelector:'#repairErrors',perform:async item=>{
    let source;
    if(isGame(item)){coverChoices.delete(JSON.stringify([item.nome,item.ano||'',item.steam_appid||'',orientation]));source=await chooseCover({...item,capa:''},orientation,'');}
    else source=(await fullData(item,orientation,true)).capa;
    if(!source)throw Error('Nenhuma capa correspondente foi encontrada.');
    await api.coverImage(source);context.assertOwner();
    await api.saveItem({id:String(item.id),nome:item.nome,categoria:isGame(item)?'jogos':'filmes',capa:source});
    if(context.allowed()){item.capa=source;failedCoverTitles.delete(titleKey(item));}
   }});
  };
 }
 async function bulk(action){
  const context=batchContext(),list=context.rows.filter(x=>selected.has(String(x.id))),game=context.category==='jogos';
  if(!list.length)return;
  const statuses=game?['📌 Backlog','🎮 Em Progresso','✅ Zerado','🏆 100% (Platina)','⏸️ Pausado','❌ Abandonado']:['⏳ Para Assistir','▶️ Assistindo','✅ Concluído','⭐ Favorito','⏸️ Pausado','❌ Abandonado'];
  const o=popup(`<h2>${action==='delete'?'Excluir':action==='update'?'Atualizar':'Alterar'} ${list.length} títulos</h2><p>${action==='update'?'Atualiza os dados do catálogo e as capas. Suas notas, horas e progresso serão preservados.':action==='delete'?'Os títulos selecionados serão removidos da sua biblioteca.':'Edição dos títulos selecionados.'}</p>${action==='update'?'<label>Formato da capa<select id="bulkFormat"><option value="poster">Vertical</option><option value="landscape">Horizontal</option></select></label>':action==='edit'?`<label>Status<select id="bulkStatus"><option value="">Manter status</option>${selectOptions(statuses,'')}</select></label>${!game?'<label>Tipo<select id="bulkType"><option value="">Manter tipo</option><option value="filme">Filme</option><option value="serie">Série</option><option value="anime">Anime</option></select></label>':''}`:''}<p id="bulkProgress" role="status"></p><ul id="bulkErrors"></ul><footer><button class="secondary" data-close>Cancelar</button><button class="${action==='delete'?'danger':'primary'}" id="bulkConfirm">${action==='delete'?'Excluir selecionados':'Aplicar'}</button></footer>`,'bulk-dialog');
  if(action==='update')o.querySelector('#bulkFormat').value=format();
  o.querySelector('#bulkConfirm').onclick=()=>{
   const orientation=o.querySelector('#bulkFormat')?.value,fields={};
   if(action==='edit'){
    const status=o.querySelector('#bulkStatus').value,type=o.querySelector('#bulkType')?.value;
    if(status)fields.status=status;if(type)fields.tipo=type;
    if(!Object.keys(fields).length){o.querySelector('#bulkProgress').textContent='Selecione um campo para alterar.';return;}
   }
   window.BatBatchOperation.attach({overlay:o,items:list,allowed:context.allowed,finished:context.finished,closed:context.closed,errorText:failure,successLabel:action==='delete'?'excluídos':'concluídos',failureLabel:action==='delete'?'não excluídos':'não atualizados',progressSelector:'#bulkProgress',errorsSelector:'#bulkErrors',perform:async item=>{
    if(action==='delete'){
     context.assertOwner();await api.deleteItem(item.id);
     if(context.allowed()){const index=context.rows.findIndex(x=>String(x.id)===String(item.id));if(index>=0)context.rows.splice(index,1);}
    }else{
     const patch=action==='update'?await fullData(item,orientation):fields;
     context.assertOwner();await api.saveItem({id:String(item.id),nome:item.nome,categoria:game?'jogos':'filmes',...patch});
     if(context.allowed())Object.assign(item,patch);
    }
    if(context.allowed())selected.delete(String(item.id));
   }});
  };
 }

 const editor=openItemEditor;openItemEditor=function(item){editor(item);const f=document.querySelector('.editor-overlay:last-of-type form');if(!f)return;const game=state.libraryCategory==='jogos';if(!game)for(const name of ['conquistas','tempo_est','steam_appid'])f.elements[name]?.closest('label')?.remove();const holder=f.querySelector('[data-item-panel="cover"]');holder.insertAdjacentHTML('afterbegin',`<label>Formato da capa<select id="editorCoverOrientation"><option value="poster">Vertical</option><option value="landscape">Horizontal</option></select></label>`);const orientation=f.querySelector('#editorCoverOrientation');orientation.value=format();const preview=f.querySelector('#itemCoverPreview');preview.dataset.format=orientation.value;const coverFormat=f.querySelector('#coverOrientation');if(coverFormat){coverFormat.value=orientation.value;coverFormat.onchange=()=>{orientation.value=coverFormat.value;orientation.onchange();};}orientation.onchange=()=>{if(coverFormat)coverFormat.value=orientation.value;preview.dataset.format=orientation.value;};

 };
 const baseFriends=renderFriends;renderFriends=async function(){await baseFriends();$('#content').classList.add('community-hub');setPage('Amigos e chat','');const go=$('#goChatHub');if(go)go.textContent='Conversas';};
 const baseChat=renderChat;renderChat=async function(){if(!ui.chat&&!ui.group&&!state.chatFriend){await renderFriends();return}await baseChat();if(state.current==='chat')setPage('Amigos e chat','');};
 const social=renderSocial;renderSocial=async function(){await social();$('#content').classList.add('community-feed');setPage('Comunidade','');};
 const profile=renderProfile;renderProfile=async function(id=null){await profile(id);const box=$('#profileMissions');if(!box)return;const cards=[...box.querySelectorAll('.mission-cards article')];if(!cards.length)return;const daily=[],weekly=[];for(const card of cards){const heading=card.querySelector('b').textContent,weeklyCard=window.batI18n.ptText(card.querySelector('p'))==='Nesta semana',target=card.querySelector('progress').max;const objective=document.createElement('p');objective.className='mission-objective';objective.textContent=`Adicionar ${target} ${card.dataset.missionKind==='media'?'filme(s), série(s) ou anime(s)':'jogo(s)'} à biblioteca ${weeklyCard?'nesta semana':'hoje'}.`;card.querySelector('b').after(objective);(weeklyCard?weekly:daily).push(card)}box.innerHTML='';for(const [label,list] of [['Missões diárias',daily],['Missões semanais',weekly]]){const section=document.createElement('section');section.className='mission-period';section.innerHTML=`<h2>${label}</h2><div class="mission-cards"></div>`;section.querySelector('div').append(...list);box.append(section)}};
 const friendNav=$('#mainNav [data-view="friends"]');friendNav?.remove();const chatNav=$('#mainNav [data-view="chat"]');if(chatNav)chatNav.querySelector('span').textContent='Amigos e chat';
 const baseNavigate=navigate;let navigation=0;navigate=async function(view){const seq=++navigation,content=$('#content');content.classList.remove('community-feed','community-hub');content.classList.add('screen-pending');try{await baseNavigate(view==='chat'&&!ui.chat&&!ui.group?'friends':view)}finally{if(seq===navigation){content.classList.remove('screen-pending');$('#mainNav [data-view="chat"]')?.classList.toggle('active',['friends','chat'].includes(state.current))}}};
 installPolish(env);
}
