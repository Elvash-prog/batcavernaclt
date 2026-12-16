import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import vm from 'node:vm';
const context={window:{}};vm.runInNewContext(fs.readFileSync(new URL('../src/achievements-view.js',import.meta.url),'utf8'),context);
const {group,label,pct}=context.window.BatAchievements;
test('agrupa jogos por progresso de conquistas e calcula a média',()=>{
 const g=group([
  {nome:'Warspear Online',categoria:'jogos',conquistas:75.61},{nome:'Biped',categoria:'jogos',conquistas:'66.7'},
  {nome:'Hades',categoria:'jogos',conquistas:100,updated_at:'2026-12-01'},{nome:'Celeste',categoria:'jogos',conquistas:100,updated_at:'2026-12-10'},
  {nome:'Novo',categoria:'jogos',conquistas:0},{nome:'Sem Steam',categoria:'jogos',conquistas:null},{nome:'Duna',categoria:'filmes',conquistas:50}]);
 assert.equal(g.tracked,5);assert.equal(g.untouched,1);assert.equal(g.average,68);
 assert.deepEqual(Array.from(g.near,x=>x.nome),['Warspear Online']);assert.deepEqual(Array.from(g.progress,x=>x.nome),['Biped']);
 assert.deepEqual(Array.from(g.done,x=>x.nome),['Celeste','Hades']);
});
test('formata porcentagens em português e limita valores',()=>{
 assert.equal(label(75.61),'75,6%');assert.equal(label(100),'100%');assert.equal(label(45),'45%');
 assert.equal(pct({conquistas:140}),100);assert.equal(pct({conquistas:'x'}),-1);assert.equal(pct({}),-1);
});
