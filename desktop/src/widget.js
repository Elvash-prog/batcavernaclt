// Widget da área de trabalho: jogo atual e meta do ano. Usa os comandos do programa (mesma sessão);
// o "jogando agora" chega pelo localStorage, gravado pela janela principal quando detecta um jogo.
import './i18n.js';
import './widget.css';
import {nowPlaying,goal,coverUrl,hours,plain} from './widget-model.js';
const invoke=window.__TAURI__?.core?.invoke;
const $=s=>document.querySelector(s);
let games=[],goals=null,loadedAt=0,failed='';
const signal=()=>{try{return JSON.parse(localStorage.getItem('bc-widget-now')||'null')}catch{return null}};
function paint(){
 const label=$('[data-now-label]'),name=$('[data-now-name]'),meta=$('[data-now-meta]'),cover=$('[data-cover]');
 $('[data-now]').classList.toggle('message',!!failed);
 if(failed){label.textContent='WIDGET';name.textContent=failed;meta.textContent='';cover.replaceChildren();$('[data-goal]').hidden=true;return}
 const now=nowPlaying(games,signal());
 label.textContent=now?(now.live?'JOGANDO AGORA':'JOGADO RECENTEMENTE'):'NENHUM JOGO EM ANDAMENTO';
 name.textContent=now?now.game.nome:'Marque um jogo como "Em progresso".';
 meta.textContent=now?[now.game.plataforma&&plain(now.game.plataforma),hours(now.game.horas)].filter(Boolean).join(' · '):'';
 $('[data-now]').classList.toggle('live',!!(now&&now.live));
 const src=now&&coverUrl(now.game.capa);cover.replaceChildren();
 if(src){const img=new Image();img.alt='';img.referrerPolicy='no-referrer';img.onerror=()=>img.remove();img.src=src;cover.append(img)}
 const g=goal(games,goals),box=$('[data-goal]');box.hidden=false;
 $('[data-goal-title]').textContent=`META ${g.year}`;
 $('[data-goal-detail]').textContent=g.empty?'Sem meta definida':`${g.done} de ${g.target} jogos zerados`;
 $('[data-ring]').style.setProperty('--pct',g.empty?0:g.pct);$('[data-ring-label]').textContent=g.empty?'—':g.pct+'%';
}
async function load(force=false){
 if(!invoke){failed='Abra pelo programa Caverna dos CLTs.';paint();return}
 if(!force&&Date.now()-loadedAt<5*60000){paint();return}
 try{
  const [rows,summary]=await Promise.all([invoke('library',{category:'jogos'}),invoke('play_summary').catch(()=>null)]);
  games=Array.isArray(rows)?rows:[];goals=summary&&summary.goals||null;loadedAt=Date.now();failed='';
 }catch(error){
  const text=String(error?.message||error||'');failed=/sess|entre|login|autentic/i.test(text)?'Entre na Caverna dos CLTs para ver seu resumo.':'Sem conexão agora. Tentando de novo em instantes.';
  loadedAt=Date.now()-4*60000;
 }
 paint();
}
$('[data-close]').addEventListener('click',()=>{localStorage.setItem('bc-widget','0');invoke?.('desktop_widget',{action:'close'})});
$('[data-open]').addEventListener('click',()=>invoke?.('desktop_widget',{action:'main'}));
window.addEventListener('storage',e=>{if(e.key==='bc-widget-now')paint();if(e.key==='bc-widget-refresh')load(true)});
window.addEventListener('focus',()=>load());
setInterval(()=>load(),180000);setInterval(paint,30000);
load(true);
