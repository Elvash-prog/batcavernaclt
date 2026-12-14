// Regras de exibição do Clube do jogo do mês (sem DOM, testáveis no Node).
(()=>{'use strict';
 const fold=v=>String(v||'').normalize('NFD').replace(/[̀-ͯ]/g,'').toLowerCase();
 /** Nome do mês a partir de "AAAA-MM". */
 function monthLabel(value){const m=/^(\d{4})-(\d{2})/.exec(String(value||''));if(!m)return '';const name=new Date(Number(m[1]),Number(m[2])-1,1).toLocaleDateString('pt-BR',{month:'long'});return name.charAt(0).toUpperCase()+name.slice(1);}
 /** Data curta "dd/mm" a partir de "AAAA-MM-DD". */
 function shortDate(value){const m=/^(\d{4})-(\d{2})-(\d{2})/.exec(String(value||''));return m?`${m[3]}/${m[2]}`:'';}
 /** Situação de um membro no jogo escolhido. */
 function stage(row){if(!row||!row.has)return 'missing';const s=fold(row.status);if(/platin|100/.test(s))return 'platinum';if(/zerad|finaliz|conclu|terminad/.test(s))return 'finished';if(/jogando|playing|andamento|progresso/.test(s))return 'playing';return 'library';}
 const STAGE_LABEL={platinum:'🏆 Platinou',finished:'✅ Zerou',playing:'🎮 Jogando',library:'📚 Na biblioteca',missing:'Ainda não tem'};
 function stageLabel(row){return STAGE_LABEL[stage(row)];}
 /** Resumo do progresso coletivo. */
 function summary(progress){const rows=Array.isArray(progress)?progress:[];const out={total:rows.length,has:0,playing:0,done:0,hours:0};for(const r of rows){const s=stage(r);if(s!=='missing')out.has++;if(s==='playing')out.playing++;if(s==='finished'||s==='platinum')out.done++;const h=Number(r&&r.horas);if(Number.isFinite(h)&&h>0)out.hours+=h;}out.hours=Math.round(out.hours*10)/10;return out;}
 /** Sugestões ordenadas por votos (empate: ordem de chegada) e a líder atual. */
 function ranked(suggestions){return (Array.isArray(suggestions)?suggestions:[]).map((s,i)=>({...s,votes:Math.max(0,Math.floor(Number(s&&s.votes)||0)),order:i})).sort((a,b)=>b.votes-a.votes||a.order-b.order);}
 function leader(suggestions){const r=ranked(suggestions);return r.length&&r[0].votes>0?r[0]:null;}
 /** Texto do prazo da votação ("Faltam 3 dias", "Termina hoje"). */
 function hoursText(value){const h=Number(value);if(!Number.isFinite(h)||h<=0)return '';const total=Math.round(h*60);if(total<60)return `${Math.max(1,total)}min`;const hh=Math.floor(total/60),mm=total%60;return hh>=100||!mm?`${hh.toLocaleString('pt-BR')}h`:`${hh}h ${mm}min`;}
 function deadlineText(value,now=new Date()){const m=/^(\d{4})-(\d{2})-(\d{2})/.exec(String(value||''));if(!m)return '';const end=Date.UTC(Number(m[1]),Number(m[2])-1,Number(m[3])),today=Date.UTC(now.getFullYear(),now.getMonth(),now.getDate()),days=Math.round((end-today)/86400000);if(days<=0)return 'Termina hoje';return days===1?'Falta 1 dia':`Faltam ${days} dias`;}
 (typeof window!=='undefined'?window:globalThis).BatClubs={monthLabel,shortDate,stage,stageLabel,summary,ranked,leader,deadlineText,hoursText};
})();
