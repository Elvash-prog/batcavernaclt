// All Twitch credentials and application tokens remain inside the Edge Function.
import {translateDescription} from './translation.js';
import {adultContent} from './handlers.js';
import {persistentCatalogQuery} from './catalog-cache.js';
const clients=new WeakMap();
const FIELDS='id,name,slug,version_parent,summary,storyline,first_release_date,cover.image_id,artworks.image_id,screenshots.image_id,genres.name,platforms.name,involved_companies.developer,involved_companies.publisher,involved_companies.company.name,total_rating,total_rating_count,themes.name,age_ratings.rating_category.rating,age_ratings.rating_content_descriptions.description,alternative_names.name,websites.url';
const response=(data,status=200)=>new Response(JSON.stringify(data),{status,headers:{'Content-Type':'application/json','Cache-Control':'no-store'}});
export function igdbImage(id,size='cover_big'){
 return /^[A-Za-z0-9_-]{1,150}$/.test(id||'')?`https://images.igdb.com/igdb/image/upload/t_${size}/${id}.jpg`:'';
}
export function blockedGame(g){
 const ratings=g.age_ratings||[];
 if((g.themes||[]).some(t=>t.id===42||/erotic/i.test(t.name||'')))return true;
 if(ratings.some(r=>/\bAO\b|adults?\s*only/i.test(r.rating_category?.rating||'')))return true;
 const descriptions=ratings.flatMap(r=>r.rating_content_descriptions||[]).map(d=>d.description||'').join(' ');
 // Regional descriptors such as CERO Sexual Content or Partial Nudity do not
 // classify an ordinary teen/mature game as pornography.
 if(/strong sexual content|sexual violence|sex simulation|pornograph|hentai|erotic/i.test(descriptions))return true;
 return adultContent({...g,tags:[...(g.themes||[]),...(g.alternative_names||[])]});
}
export function sensitiveGame(g){
 // General age-18, violence, nudity and mature themes do not establish pornography.
 const themes=g.themes||[];
 if(themes.some(t=>Number(t.id)===42||/^(?:erotic|pornographic|hentai)$/i.test(t.name||'')))return true;
 const labels=[g.name,g.slug,...(g.alternative_names||[]).map(n=>n.name),...(g.genres||[]).map(n=>n.name)].join(' ');
 return /\b(?:hentai|porn(?:ography|ographic|ografia|ogr[aá]fico)?|eroge|sex(?:ual)? simulator|sex simulation)\b/i.test(labels);
}
export function normalizeGame(g){
 const steamIds=[...new Set((g.websites||[]).map(x=>{try{const u=new URL(x.url);if(u.protocol!=='https:'||u.hostname!=='store.steampowered.com'||u.username||u.password)return null;const id=Number(u.pathname.match(/^\/app\/([1-9][0-9]*)(?:\/|$)/)?.[1]);return Number.isSafeInteger(id)&&id<=4294967295?id:null;}catch{return null}}).filter(Boolean))];
 const poster=igdbImage(g.cover?.image_id),landscape=igdbImage(g.artworks?.[0]?.image_id||g.screenshots?.[0]?.image_id,'screenshot_huge');
 const images=[...(g.artworks||[]),...(g.screenshots||[])].map(x=>igdbImage(x.image_id,'screenshot_huge')).filter(Boolean);
 const companies=g.involved_companies||[];
 const rating=Number(g.total_rating),count=Number(g.total_rating_count)||0;
 return {id:g.id,igdb_id:g.id,steam_appid:steamIds.length===1?steamIds[0]:null,source:'igdb',name:g.name,slug:g.slug||'',adult:sensitiveGame(g),capa_adulta:sensitiveGame(g),
  released:Number.isFinite(g.first_release_date)?new Date(g.first_release_date*1000).toISOString().slice(0,10):'',
  description_raw:[g.summary,g.storyline].filter(Boolean).join('\n\n'),overview:g.summary||'',
  background_image:landscape||poster,background_image_additional:images[1]||poster,cover_image:poster||landscape,
  screenshots:images,short_screenshots:images.map(image=>({image})),
  genres:(g.genres||[]).map(x=>({id:x.id,name:x.name})),
  platforms:(g.platforms||[]).map(x=>({platform:{id:x.id,name:x.name}})),
  developers:companies.filter(x=>x.developer).map(x=>({name:x.company?.name||''})),
  publishers:companies.filter(x=>x.publisher).map(x=>({name:x.company?.name||''})),
  rating:count>0&&Number.isFinite(rating)?Math.max(0,Math.min(5,rating/20)):null,rating_top:5,ratings_count:count,
  stores:(g.websites||[]).filter(x=>/^https?:\/\/store\.steampowered\.com\/app\/\d+/i.test(x.url||'')).map(()=>({store:{name:'Steam'}})),
  // Native clients currently open store links only; do not offer unsupported video links.
  videos:[],
  alternative_names:(g.alternative_names||[]).map(x=>x.name)};
}
const ROMAN={i:'1',ii:'2',iii:'3',iv:'4',v:'5',vi:'6',vii:'7',viii:'8',ix:'9',x:'10',xi:'11',xii:'12',xiii:'13',xiv:'14',xv:'15',xvi:'16',xvii:'17',xviii:'18',xix:'19',xx:'20'};
export function titleKey(value){return String(value||'').normalize('NFD').replace(/[\u0300-\u036f]/g,'').toLowerCase().replace(/[™®©’‘'`]/g,'').replace(/[^\p{L}\p{N}]+/gu,' ').trim().split(' ').map(w=>ROMAN[w]||w).join(' ')}
export function searchParts(value){
 const original=String(value||'').replace(/[\u0000-\u001f]/g,' ').trim(),match=/^(.*?)\s*\(?\b((?:19|20)\d{2})\)?$/.exec(original);
 const year=match?Number(match[2]):0;
 return match&&match[1].trim().length>=2&&year>=1970&&year<=new Date().getUTCFullYear()+2?{original,title:match[1].trim(),year}:{original,title:original,year:0};
}
export function gameSearchScore(game,query){
 const q=titleKey(query),parts=searchParts(query),core=titleKey(parts.title);if(!q)return 0;
 const names=[game.name,...(game.alternative_names||[]).map(x=>typeof x==='string'?x:x.name)];
 const exact=names.findIndex(name=>titleKey(name)===q);if(exact>=0)return exact?990:1000;
 const released=Number(game.first_release_date),releaseYear=Number.isFinite(released)&&released>0?new Date(released*1000).getUTCFullYear():Number(String(game.released||'').slice(0,4));
 if(parts.year&&releaseYear!==parts.year)return 0;
 const wanted=parts.year?core:q,words=wanted.split(' ').filter(Boolean);
 return Math.max(0,...names.map((name,index)=>{const key=titleKey(name),tokens=key.split(' ');if(key===wanted)return index?990:1000;if(!words.every(w=>tokens.some(t=>/^\d+$/.test(w)?t===w:t.startsWith(w))))return 0;return (key.startsWith(wanted)?800:500)-Math.abs(tokens.length-words.length)}));
}
class IgdbError extends Error {constructor(status){super('IGDB');this.status=status;}}
function client(env){
 if(clients.has(env))return clients.get(env);
 let access='',expires=0,refresh=null,queue=Promise.resolve(),last=0;
 const cache=new Map();
 async function token(){
  if(access&&expires>Date.now()+60000)return access;
  if(!refresh)refresh=(async()=>{
   const body=new URLSearchParams({client_id:env.IGDB_CLIENT_ID,client_secret:env.IGDB_CLIENT_SECRET,grant_type:'client_credentials'});
   const r=await fetch('https://id.twitch.tv/oauth2/token',{method:'POST',body,redirect:'error',signal:AbortSignal.timeout(12000)});
   if(!r.ok)throw new IgdbError(503);
   const d=await r.json();if(!/^[A-Za-z0-9_-]{10,2048}$/.test(d.access_token||''))throw new IgdbError(503);
   access=d.access_token;expires=Date.now()+Math.max(0,Number(d.expires_in)||0)*1000;return access;
  })().finally(()=>{refresh=null});
  return refresh;
 }
 async function post(body,endpoint='games'){
  for(let attempt=0;attempt<3;attempt++){
   const bearer=await token();
   // Serialize this isolate to stay below 4 requests/s; 429 also handles other isolates.
   const previous=queue;let release;queue=new Promise(resolve=>{release=resolve});await previous;
   let r;
   try{const delay=300-(Date.now()-last);if(delay>0)await new Promise(resolve=>setTimeout(resolve,delay));last=Date.now();
    r=await fetch('https://api.igdb.com/v4/'+endpoint,{method:'POST',headers:{'Client-ID':env.IGDB_CLIENT_ID,Authorization:'Bearer '+bearer,'Content-Type':'text/plain',Accept:'application/json'},body,redirect:'error',signal:AbortSignal.timeout(15000)});
   }finally{release()}
   if(r.status===401&&attempt===0){access='';expires=0;continue;}
   if(r.status===429&&attempt<2){await new Promise(resolve=>setTimeout(resolve,Math.min(2000,Math.max(1000,Number(r.headers.get('retry-after'))*1000||1000))));continue;}
   if(!r.ok)throw new IgdbError(r.status===429?429:502);
   const data=await r.json();if(!Array.isArray(data))throw new IgdbError(502);return data;
  }
  throw new IgdbError(503);
 }
 async function query(body,endpoint='games'){
  const existing=cache.get(body);if(existing&&existing.until>Date.now())return existing.task;
  const task=persistentCatalogQuery(env,body,()=>post(body,endpoint)).catch(error=>{if(cache.get(body)?.task===task)cache.delete(body);throw error});
  cache.set(body,{task,until:Date.now()+15*60000});if(cache.size>200)cache.delete(cache.keys().next().value);return task;
 }
 const value={query};clients.set(env,value);return value;
}
// Tempo para zerar (média dos jogadores no IGDB), em horas com uma casa decimal.
export function timeToBeatHours(row){
 const h=v=>{const n=Number(v);return Number.isFinite(n)&&n>0?Math.round(n/360)/10:null};
 if(!row)return null;const out={hastily:h(row.hastily),normally:h(row.normally),completely:h(row.completely),count:Math.max(0,Number(row.count)||0)};
 return out.hastily||out.normally||out.completely?out:null;
}
async function timesToBeat(env,ids){
 const list=[...new Set(ids.map(Number).filter(n=>Number.isSafeInteger(n)&&n>0))].slice(0,50);if(!list.length)return new Map();
 try{
  const rows=await client(env).query(`fields game_id,hastily,normally,completely,count; where game_id = (${list.join(',')}); limit ${list.length};`,'game_time_to_beats');
  return new Map(rows.map(r=>[Number(r.game_id),timeToBeatHours(r)]).filter(([,v])=>v));
 }catch{return new Map()}
}
export async function igdbProbe(env){
 if(!env.IGDB_CLIENT_ID||!env.IGDB_CLIENT_SECRET)return false;
 // Two stable catalog fixtures exercise ordinary age descriptors as well as connectivity.
 try{const games=await client(env).query(`fields ${FIELDS}; where id = (113112,21593); limit 2;`);return [113112,21593].every(id=>games.some(g=>g.id===id&&!blockedGame(g)));}catch{return false}
}
export async function igdbCatalog(env,url,path,legacy=false){
 if(!env.IGDB_CLIENT_ID||!env.IGDB_CLIENT_SECRET)return response({error:'IGDB ainda não configurado.'},503);
 const externalId=path.split('/')[1];
 // Legacy clients may retain RAWG search results in memory. Never interpret those IDs as IGDB IDs.
 const legacyOffset=1000000000;
 if(externalId&&legacy&&Number(externalId)<legacyOffset)return response({error:'O catálogo mudou para IGDB. Faça a busca novamente.',code:'CATALOG_SEARCH_AGAIN'},409);
 const id=externalId?(legacy?String(Number(externalId)-legacyOffset):externalId):'',search=(url.searchParams.get('search')||url.searchParams.get('query')||'').trim();
 if(search.length>180)return response({error:'Pesquisa muito longa.'},400);
 const page=Math.min(100,Math.max(1,Number(url.searchParams.get('page'))||1)),size=Math.min(40,Math.max(1,Number(url.searchParams.get('page_size'))||40));
 if(!Number.isInteger(page)||!Number.isInteger(size))return response({error:'Página inválida.'},400);
 const normalize=g=>{const item=normalizeGame(g);if(!includeSensitive){item.adult=false;item.capa_adulta=false;}if(legacy)item.id+=legacyOffset;return item};
 const fields=`fields ${FIELDS}; `;
 const parts=searchParts(search),literal=JSON.stringify(parts.original),yearFilter=parts.year?` & (first_release_date >= ${Date.UTC(parts.year,0,1)/1000} & first_release_date < ${Date.UTC(parts.year+1,0,1)/1000} | name ~ *${literal}* | alternative_names.name ~ *${literal}*)`:'';
 const includeSensitive=url.searchParams.get('include_sensitive')==='1';
 const body=id?fields+`where id = ${Number(id)}; limit 1;`:fields+(search?`search ${JSON.stringify(parts.title)}; `:'sort total_rating_count desc; ')+`where ${includeSensitive?'id > 0':'(themes = null | themes != (42))'}${search?yearFilter:' & cover != null & total_rating_count >= 5'}; limit ${size+1}; offset ${(page-1)*size};`;
 try{
  const raw=await client(env).query(body),visible=includeSensitive?raw:raw.filter(g=>!blockedGame(g));
  if(id){const selected=visible.find(g=>Number(g.id)===Number(id));if(!selected)return response({error:'Jogo não encontrado ou conteúdo não permitido.'},404);const item=normalize(selected),[localized,times]=await Promise.all([translateDescription(env,item.description_raw),timesToBeat(env,[selected.id])]);item.time_to_beat=times.get(Number(selected.id))||null;item.description_raw=localized.text;item.overview=localized.text;item.description_language=localized.translated?'pt-BR':'original';return response(item);}
  const hasMore=raw.length>size,results=raw.slice(0,size).filter(g=>(includeSensitive||!blockedGame(g))&&(!search||gameSearchScore(g,search)>0)).sort((a,b)=>search?gameSearchScore(b,search)-gameSearchScore(a,search)||(Number(!!a.version_parent)-Number(!!b.version_parent)):0).map(normalize);
  const times=await timesToBeat(env,results.map(r=>r.igdb_id));for(const r of results)r.time_to_beat=times.get(Number(r.igdb_id))||null;
  return response({source:'igdb',results,count:(page-1)*size+raw.slice(0,size).length+(hasMore?1:0),total_pages:page+(hasMore?1:0),has_more:hasMore});
 }catch(e){return response({error:e.status===429?'O IGDB atingiu o limite de consultas. Aguarde um instante.':'Não foi possível consultar o IGDB. Tente novamente.',code:e.status===429?'CATALOG_RATE_LIMIT':'CATALOG_UNAVAILABLE'},e.status||502);}
}
