// Regras do widget da área de trabalho (sem DOM), testadas em scripts/desktop-widget.test.mjs.
const norm=v=>String(v||'').normalize('NFD').replace(/[\u0300-\u036f]/g,'').toLowerCase();
export const finished=item=>/(zerad|platina|100%|conclu|finaliz)/.test(norm(item&&item.status));
export const playing=item=>/(progresso|jogando)/.test(norm(item&&item.status));
const yearOf=v=>{const m=/^(\d{4})-/.exec(String(v||''));return m?Number(m[1]):0};
const stamp=g=>Date.parse(g&&(g.updated_at||g.data))||0;
export const plain=v=>{const s=String(v??'').trim(),out=s.replace(/^[^\p{L}\d]+\s*/u,'').trim();return out||s};
export function coverUrl(value){let u=String(value||'').trim();if(u.startsWith('//'))u='https:'+u;if(u.startsWith('http://'))u='https://'+u.slice(7);if(/^\/[^/]+\.(jpg|png|webp)$/i.test(u))u='https://image.tmdb.org/t/p/w500'+u;return /^https:\/\/[^\s"'<>]+$/i.test(u)?u:''}
export function hours(h){const n=Number(String(h??'').replace(',','.'));return Number.isFinite(n)&&n>0?`${(Math.round(n*10)/10).toLocaleString('pt-BR')} h jogadas`:''}
/** Jogo do topo: o detectado agora (aviso do programa com menos de 2 min) ou o último em andamento. */
export function nowPlaying(games,signal,now=Date.now()){
 const list=(games||[]).filter(g=>g&&(!g.categoria||g.categoria==='jogos'));
 if(signal&&signal.name&&now-Number(signal.at||0)<120000){
  const owner=list[0]&&list[0].user_id;
  if(!signal.owner||!owner||String(signal.owner)===String(owner)){const game=list.find(g=>g.nome===signal.name)||{nome:signal.name};return {live:true,game};}
 }
 const recent=list.filter(playing).sort((a,b)=>stamp(b)-stamp(a))[0];
 return recent?{live:false,game:recent}:null;
}
/** Meta do ano: null sem meta; senão concluídos no ano, meta e porcentagem. */
export function goal(games,goals,year=new Date().getFullYear()){
 const target=goals&&Number(goals.year)===year?Number(goals.finish_goal)||0:0;
 if(!target)return {year,empty:true};
 const done=(games||[]).filter(g=>g&&(!g.categoria||g.categoria==='jogos')&&finished(g)&&yearOf(g.data)===year).length;
 return {year,empty:false,done,target,pct:Math.min(100,Math.round(done/target*100))};
}
