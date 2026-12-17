(function(root){
 const clean=value=>String(value||'').normalize('NFD').replace(/[\u0300-\u036f]/g,'').trim().toLowerCase();
 function action(event){const kind=event.meta?.acao;if(kind==='started')return 'Começou a jogar';if(kind==='recommend')return 'Recomenda';if(kind==='finished')return 'Zerou';const status=clean(event.status);if(/platina|100%/.test(status))return 'Platinou';if(/zerado|finaliz|conclu/.test(status))return 'Zerou';if(/progresso|jogando/.test(status))return 'Começou a jogar';if(/paus/.test(status))return 'Pausou';return kind==='adicionou'?'Adicionou à biblioteca':'Atualizou na biblioteca';}
 function title(value){const result={categoria:'jogos'};for(const key of ['nome','capa','capa_adulta','ano','generos','plataforma','steam_appid'])if(value?.[key]!=null)result[key]=value[key];return result;}
 const REACTIONS=['❤️','🔥','👏','🎉','😮','😂'];
 function highlight(event){const label=action(event);return label==='Platinou'?'platinum':label==='Zerou'?'finished':'';}
 function reactions(event){const counts=event?.reactions&&typeof event.reactions==='object'?event.reactions:{};const mine=event?.my_reaction||(event?.liked&&!Object.keys(counts).length?'❤️':'');return REACTIONS.map(emoji=>({emoji,count:Math.max(0,Number(counts[emoji])||0)+(!Object.keys(counts).length&&emoji==='❤️'&&event?.like_count?Number(event.like_count)||0:0),mine:mine===emoji}));}
 /** Resumo dos últimos 7 dias: quantos zeraram, começaram, recomendaram e platinaram. */
 function week(rows,now=Date.now()){const out={finished:0,started:0,recommend:0,platinum:0};for(const row of rows||[]){const at=Date.parse(row?.created_at||'');if(!Number.isFinite(at)||now-at>7*864e5||at-now>864e5)continue;const label=action(row);if(label==='Platinou')out.platinum++;else if(label==='Zerou')out.finished++;else if(label==='Começou a jogar')out.started++;else if(label==='Recomenda')out.recommend++}return out;}
 const model={REACTIONS,highlight,reactions,action,title,week,cursor:row=>({before_id:String(row.id),before_time:row.created_at}),manual:row=>['started','recommend','finished'].includes(row.meta?.acao)};
 root.BatGameFeed=model;
})(typeof window==='undefined'?globalThis:window);
