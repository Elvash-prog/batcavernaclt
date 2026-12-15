import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import vm from 'node:vm';
const context={window:{}};vm.runInNewContext(fs.readFileSync(new URL('../src/friend-profile.js',import.meta.url),'utf8'),context);
const {stage,nowPlaying,recentDone,since}=context.window.BatFriendProfile;
const rows=[
 {id:1,categoria:'jogos',nome:'Antigo',status:'🎮 Em Progresso',updated_at:'2026-11-01T00:00:00Z',horas:3},
 {id:2,categoria:'jogos',nome:'Atual',status:'🎮 Em Progresso',updated_at:'2026-12-14T00:00:00Z',horas:'2.5'},
 {id:3,categoria:'jogos',nome:'Hades',status:'✅ Zerado',data:'2026-10-02',horas:31},
 {id:4,categoria:'jogos',nome:'Celeste',status:'🏆 100% (Platina)',data:'2026-11-20',horas:20},
 {id:5,categoria:'jogos',nome:'Fila',status:'📌 Backlog'},
 {id:6,categoria:'filmes',nome:'Duna',status:'✅ Assistido'}];
test('etapas reconhecem os status com e sem emoji',()=>{
 assert.equal(stage('🏆 100% (Platina)'),'platinum');assert.equal(stage('Zerado'),'finished');assert.equal(stage('🎮 Em Progresso'),'playing');assert.equal(stage('📌 Backlog'),'other');
});
test('jogando agora é o jogo em andamento atualizado por último',()=>{
 assert.equal(nowPlaying(rows).nome,'Atual');assert.equal(nowPlaying([rows[2]]),null);
});
test('últimos zerados vêm do mais recente, só jogos',()=>{
 assert.deepEqual(recentDone(rows).map(x=>x.nome),['Celeste','Hades']);assert.equal(recentDone(rows,1).length,1);
});
test('tempo desde a atualização',()=>{
 const now=Date.parse('2026-12-15T12:00:00Z');
 assert.equal(since('2026-12-15T01:00:00Z',now),'atualizado hoje');assert.equal(since('2026-12-14T01:00:00Z',now),'atualizado ontem');assert.equal(since('2026-12-05T12:00:00Z',now),'atualizado há 10 dias');assert.equal(since('',now),'');
});
