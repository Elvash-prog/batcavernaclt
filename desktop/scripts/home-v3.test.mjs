import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import vm from 'node:vm';
const context={window:{}};vm.runInNewContext(fs.readFileSync(new URL('../src/home-v3.js',import.meta.url),'utf8'),context);
const {resume,goal,badge,salute,today,ago}=context.window.BatHomeV3;
test('selo da capa no Início 4.0',()=>{
 assert.deepEqual({...badge({status:'✅ Zerado'},40)},{label:'ZERADO',tone:'gold'});
 assert.deepEqual({...badge({status:'🏆 100% (Platina)'},-1)},{label:'PLATINADO',tone:'gold'});
 assert.equal(badge({status:'🎮 Em Progresso'},75.6).tone,'pink');
 assert.equal(badge({status:'🎮 Em Progresso'},45).tone,'accent');
 assert.equal(badge({status:'🎮 Em Progresso'},-1).label,'JOGANDO');
 assert.equal(badge({status:'🎮 Em Progresso'},0).label,'JOGANDO');
});
test('saudação, data e tempo relativo',()=>{
 assert.equal(salute(new Date(2026,11,16,8)),'Bom dia');assert.equal(salute(new Date(2026,11,16,14)),'Boa tarde');assert.equal(salute(new Date(2026,11,16,23)),'Boa noite');assert.equal(salute(new Date(2026,11,16,3)),'Boa noite');
 assert.match(today(new Date(2026,11,16,12)),/^[A-ZÀ-Ú].*16.*dezembro/);assert.doesNotMatch(today(new Date(2026,11,16,12)),/-feira/);
 const now=Date.parse('2026-12-16T12:00:00Z');
 assert.equal(ago('2026-12-16T11:40:00Z',now),'há 20 min');assert.equal(ago('2026-12-16T10:00:00Z',now),'há 2 h');assert.equal(ago('2026-12-15T10:00:00Z',now),'ontem');assert.equal(ago('',now),'');
});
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
