import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import vm from 'node:vm';
const context={window:{}};vm.runInNewContext(fs.readFileSync(new URL('../src/retrospective.js',import.meta.url),'utf8'),context);
const {compute,score,available,social}=context.window.BatRetrospective;
test('retrospectiva aparece só em dezembro',()=>{assert.equal(available(new Date(2026,11,1)),true);assert.equal(available(new Date(2026,10,30)),false);});
test('notas viram pontuação comparável',()=>{assert.equal(score('💎 Lenda (GOTY)'),6);assert.equal(score('⭐⭐⭐⭐½ Excelente'),4.5);assert.equal(score('❤️ Excelente'),4.5);assert.equal(score('Sem avaliação'),0);});
test('resumo do ano usa status, datas, horas e notas da coleção',()=>{
 const jogos=[
  {nome:'A',status:'✅ Zerado',data:'2026-03-10',horas:40,nota:'⭐⭐⭐⭐ Muito bom',generos:'RPG • Ação',plataforma:'💻 PC'},
  {nome:'B',status:'🏆 100% (Platina)',data:'2026-03-22',horas:'80,5',nota:'💎 Lenda (GOTY)',generos:['RPG'],plataforma:'💻 PC'},
  {nome:'C',status:'🎮 Em Progresso',inicio:'2026-07-01',horas:12,generos:'Plataforma'},
  {nome:'D',status:'✅ Zerado',data:'2025-12-30',horas:99},
  {nome:'E',status:'❌ Abandonado',updated_at:'2026-05-01T00:00:00Z',horas:3}
 ];
 const r=compute({jogos,filmes:[{status:'✅ Assistido',data:'2026-02-01'}],series:[],animes:[]},2026);
 assert.equal(r.finished,1);assert.equal(r.platinum,1);assert.equal(r.started,1);assert.equal(r.abandoned,1);
 assert.equal(r.hours,121,'só jogos zerados no ano');assert.deepEqual([...r.mostPlayed.map(g=>g.nome)],['B','A']);
 assert.deepEqual([...r.completed.map(g=>g.nome)],['A','B']);assert.equal(r.bestRated[0].nome,'B');
 assert.equal(r.longest.nome,'B');assert.equal(r.genre.name,'RPG');assert.equal(r.platform.name,'PC');
 assert.equal(r.busiestMonth.name,'Março');assert.equal(r.media.filmes,1);
});
test('jogos online ficam fora das horas, dos mais jogados e da jornada mais longa',()=>{
 const jogos=[{nome:'Warspear Online',status:'✅ Zerado',data:'2026-05-01',horas:1197,generos:'RPG • Massively Multiplayer'},{nome:'Guild Wars 2',status:'🎮 Em Progresso',updated_at:'2026-06-01',horas:432,generos:['MMORPG']},{nome:'Elden Ring',status:'✅ Zerado',data:'2026-04-01',horas:200,generos:'RPG'}];
 const r=compute({jogos},2026);
 assert.equal(r.hours,200);assert.deepEqual([...r.mostPlayed.map(g=>g.nome)],['Elden Ring']);assert.equal(r.longest.nome,'Elden Ring');assert.equal(r.finished,2,'zerados continuam contando');
});
test('zerado sem data de conclusão não entra na retrospectiva do ano',()=>{
 const r=compute({jogos:[{nome:'Com data',status:'✅ Zerado',data:'2026-02-01',horas:10},{nome:'Sem data',status:'✅ Zerado',updated_at:'2026-11-01T00:00:00Z',horas:99}]},2026);
 assert.equal(r.finished,1);assert.deepEqual([...r.completed.map(g=>g.nome)],['Com data']);assert.equal(r.hours,10);
});
test('capítulo social mostra só o que aconteceu no ano',()=>{
 const s=social({reactions_received:12,top_emoji:'🔥',reactions_given:1,new_friends:0,challenges:3,challenge_wins:2,club_rounds:0,partner:{nome:'Ana',avatar_url:null}});
 assert.deepEqual(JSON.parse(JSON.stringify(s.stats)),[['12 🔥','reações recebidas'],['1','reação enviada'],['2 de 3','desafios vencidos']]);
 assert.equal(s.partner.nome,'Ana');assert.equal(s.line,'🔥 12 reações · ⚔ 2 desafios vencidos · 🤝 Ana');
 assert.equal(social({reactions_received:0,top_emoji:null}).empty,true);assert.equal(social(null).empty,true);
});
