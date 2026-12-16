import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import vm from 'node:vm';
const context={window:{}};vm.runInNewContext(fs.readFileSync(new URL('../src/social-overview.js',import.meta.url),'utf8'),context);
const {online,clubLine,initial}=context.window.BatSocialOverview;
test('mostra só amigos online e quem está jogando primeiro',()=>{
 const friends=[{id:'a',nome:'Duda'},{id:'b',nome:'Lucas'},{id:'c',nome:'Bia'},{id:'d',nome:'Perfil indisponível',unavailable:true}];
 const presence={a:{online:true,text:'Online',game:''},b:{online:true,text:'Jogando · Forza Horizon 6',game:'Forza Horizon 6'},c:{online:false,text:'Offline'},d:{online:true,text:'Online'}};
 const list=online(friends,f=>presence[f.id]);
 assert.deepEqual(Array.from(list,x=>x.friend.nome),['Lucas','Duda']);
 assert.equal(online(friends,()=>{throw new Error('x')}).length,0);
});
test('resume o clube aberto ou o jogo do mês',()=>{
 assert.equal(clubLine(null),null);
 assert.equal(clubLine({nome:'Turma',open:true,suggestions:[{},{}]}).detail,'2 sugestões até agora');
 const done=clubLine({nome:'Turma',open:false,winner:{nome:'Hades'},members:[{},{},{}]});
 assert.equal(done.title,'Hades');assert.equal(done.label,'CLUBE · TURMA');assert.equal(done.detail,'3 membros jogando juntos');
 assert.equal(initial('lucas'),'L');assert.equal(initial(''),'?');
});
