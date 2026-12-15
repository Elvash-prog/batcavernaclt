import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import vm from 'node:vm';
const context={window:{}};vm.runInNewContext(fs.readFileSync(new URL('../src/rhythm.js',import.meta.url),'utf8'),context);
const {progress,options,candidates,raffle,durationOf}=context.window.BatRhythm;
const games=[
 {id:1,nome:'A',status:'✅ Zerado',data:'2026-02-01'},
 {id:2,nome:'B',status:'🏆 100% (Platina)',data:'2026-06-01'},
 {id:3,nome:'C',status:'✅ Zerado',data:'2025-06-01'},
 {id:4,nome:'D',status:'📌 Backlog',generos:['RPG','Ação'],plataforma:'💻 PC',tempo_est:60},
 {id:5,nome:'E',status:'📌 Backlog',generos:['Plataforma'],plataforma:'🎮 PlayStation 5',tempo_est:8},
 {id:6,nome:'F',status:'📌 Backlog',generos:['RPG'],plataforma:'💻 PC'},
 {id:7,nome:'G',status:'🎮 Em Progresso',generos:['RPG'],plataforma:'💻 PC',tempo_est:20}
];
test('metas contam zerados do ano e tamanho do backlog',()=>{
 const p=progress(games,{year:2026,finish_goal:4,backlog_goal:1},2026);
 assert.equal(p.done,2);assert.equal(p.finishGoal,4);assert.equal(p.finishPct,50);assert.equal(p.backlog,3);assert.equal(p.backlogLeft,2);
 const old=progress(games,{year:2025,finish_goal:10,backlog_goal:null},2026);
 assert.equal(old.finishGoal,0,'meta de outro ano não vale');assert.equal(old.backlogGoal,null);
});
test('sorteio só usa o backlog e respeita os filtros',()=>{
 assert.deepEqual([...options(games).platforms],['PC','PlayStation 5']);assert.equal(options(games).genres[0],'RPG');
 assert.deepEqual(candidates(games,{genre:'RPG'}).map(g=>g.nome),['D','F']);
 assert.deepEqual(candidates(games,{duration:'curto'}).map(g=>g.nome),['E']);
 assert.deepEqual(candidates(games,{platform:'PC',duration:'longo'}).map(g=>g.nome),['D']);
 assert.equal(durationOf(games[5]),'');assert.equal(raffle(games,{genre:'Terror'}),null);
 assert.equal(raffle(games,{genre:'RPG'},()=>0,games[3]).nome,'F','sortear outro evita repetir');
});
test('fila mantém a ordem salva e move uma posição por vez',()=>{
 const {queueItems,moveId}=context.window.BatRhythm;
 assert.deepEqual(queueItems(games,[6,4,99]).map(g=>g.nome),['F','D'],'ignora o que saiu da coleção');
 assert.deepEqual([...moveId([1,2,3],3,-1)],['1','3','2']);assert.deepEqual([...moveId([1,2,3],1,-1)],['1','2','3']);
});
test('comparação conta zerados, quem zerou primeiro e quem jogou mais',()=>{
 const {compareStats}=context.window.BatRhythm;
 const r=compareStats([
  {nome:'A',me:{status:'✅ Zerado',data:'2025-01-01',horas:30},friend:{status:'🏆 100% (Platina)',data:'2026-01-01',horas:50}},
  {nome:'B',me:{status:'📌 Backlog'},friend:{status:'✅ Zerado',data:'2024-05-05',horas:10}},
  {nome:'C',me:{status:'✅ Zerado',data:'2026-03-01',horas:12},friend:{status:'✅ Zerado',data:'2025-03-01',horas:12}}
 ]);
 assert.equal(r.total,3);assert.equal(r.meDone,2);assert.equal(r.friendDone,3);assert.equal(r.meFirst,1);assert.equal(r.friendFirst,1);assert.equal(r.meMoreHours,0);assert.equal(r.friendMoreHours,2);
});
test('virada do ano: resumo e sugestão só em janeiro e sem meta do ano novo',()=>{
 const {turn}=context.window.BatRhythm;
 const list=[{status:'✅ Zerado',data:'2026-03-01'},{status:'🏆 100% (Platina)',data:'2026-11-01'},{status:'✅ Zerado',data:'2027-01-02'},{status:'📌 Backlog'}];
 const jan=new Date(2027,0,5);
 const t=JSON.parse(JSON.stringify(turn(list,{year:2026,finish_goal:2,backlog_goal:10},{'2026':{hours:120.4}},jan)));
 assert.deepEqual(t,{year:2027,prev:2026,done:2,prevGoal:2,hit:true,hours:120,suggestion:3});
 assert.equal(turn(list,{year:2027,finish_goal:5},{},jan),null);
 assert.equal(turn(list,null,{},new Date(2027,1,1)),null);
 assert.equal(turn([],null,{},jan).suggestion,12);
 assert.equal(turn(Array.from({length:30},()=>({status:'Zerado',data:'2026-05-05'})),{year:2026,finish_goal:40},{},jan).suggestion,44);
});
