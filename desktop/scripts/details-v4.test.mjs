import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import vm from 'node:vm';
const context={window:{}};vm.runInNewContext(fs.readFileSync(new URL('../src/details-v4.js',import.meta.url),'utf8'),context);
const {chips,since}=context.window.BatDetailsV4;
test('chips do topo dos detalhes',()=>{
 const list=Array.from(chips({plataforma:'PC',ano:'2025'},{label:'JOGANDO',tone:'accent'},['Ação','RPG','Indie']),c=>c.label);
 assert.deepEqual(list,['JOGANDO','PC','Ação','RPG','2025']);
 assert.deepEqual(Array.from(chips({ano:'s/d'},null,[]),c=>c.label),[]);
});
test('data de entrada na coleção',()=>{
 assert.equal(since(''),'');
 assert.match(since('2026-03-10T12:00:00Z'),/2026/);
});
