import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import vm from 'node:vm';
const context={window:{}};vm.runInNewContext(fs.readFileSync(new URL('../src/home-v3.js',import.meta.url),'utf8'),context);
const {resume,goal}=context.window.BatHomeV3;
test('lista os jogos em andamento mais recentes sem repetir o destaque',()=>{
 const games=[{id:1,nome:'Control',status:'🎮 Em Progresso',updated_at:'2026-12-10'},{id:2,nome:'Biped',status:'🎮 Em Progresso',updated_at:'2026-12-12'},
  {id:3,nome:'Hades',status:'✅ Zerado',updated_at:'2026-12-15'},{id:4,nome:'Duna',categoria:'filmes',status:'▶️ Assistindo'},{id:5,nome:'RDR2',status:'🎮 Em Progresso',updated_at:'2026-11-01'}];
 assert.deepEqual(Array.from(resume(games,3,1),g=>g.nome),['Biped','RDR2']);
 assert.deepEqual(Array.from(resume(games,1),g=>g.nome),['Biped']);
});
test('descreve a meta do ano',()=>{
 assert.equal(goal({year:2027,done:14,finishGoal:40,finishPct:35}).detail,'14 de 40 jogos zerados');
 assert.equal(goal({year:2027,done:14,finishGoal:40,finishPct:35}).note,'Faltam 26 para bater a meta');
 assert.equal(goal({year:2027,done:40,finishGoal:40,finishPct:100}).note,'Meta batida! 🎉');
 assert.equal(goal({year:2027,done:0,finishGoal:0}).empty,true);
});
const details={window:{}};vm.runInNewContext(fs.readFileSync(new URL('../src/details-v3.js',import.meta.url),'utf8'),details);
test('fundo dos detalhes só usa capas reais e seguras',()=>{
 const {backdrop}=details.window.BatDetailsV3;
 assert.equal(backdrop('icon.png'),'');assert.equal(backdrop('http://x/icon.png'),'');assert.equal(backdrop('javascript:alert(1)'),'');
 assert.equal(backdrop('https://cdn.test/capa.jpg'),'https://cdn.test/capa.jpg');assert.equal(backdrop('data:image/png;base64,AAA'),'data:image/png;base64,AAA');
});
