import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import vm from 'node:vm';
const context={window:{}};vm.runInNewContext(fs.readFileSync(new URL('../src/challenges.js',import.meta.url),'utf8'),context);
const {splitCollections,describe,timeLeft}=context.window.BatChallenges;
const now=Date.parse('2026-12-14T12:00:00Z');
test('coleção do amigo é separada em jogos, filmes, séries e animes',()=>{
 const out=splitCollections([{categoria:'jogos',nome:'A'},{categoria:'filmes',tipo:'📺 Série',nome:'B'},{categoria:'filmes',tipo:'anime',nome:'C'},{categoria:'filmes',tipo:'🎬 Filme',nome:'D'},null]);
 assert.deepEqual([out.jogos.length,out.series.length,out.animes.length,out.filmes.length],[1,1,1,1]);
});
test('prazo mostra dias ou horas restantes',()=>{
 assert.equal(timeLeft('2026-12-17T12:00:00Z',now),'3 dias restantes');
 assert.equal(timeLeft('2026-12-14T15:00:00Z',now),'3 h restantes');
 assert.equal(timeLeft('2026-12-13T12:00:00Z',now),'Prazo encerrado');
});
test('desafio pendente mostra quem responde e as ações certas',()=>{
 const base={kind:'finish',target:3,label:'zerar 3 jogos em 30 dias',friend_profile:{nome:'Ana'},status:'pending'};
 const received=describe({...base,role:'opponent'},now),sent=describe({...base,role:'creator'},now);
 assert.equal(received.status,'Ana desafiou você');assert.deepEqual([...received.actions],['accept','decline']);
 assert.equal(sent.status,'Aguardando Ana aceitar');assert.deepEqual([...sent.actions],['cancel']);
 assert.equal(received.title,'Zerar 3 jogos em 30 dias');assert.equal(received.scored,false);
});
test('placar ativo e resultado final',()=>{
 const active=describe({kind:'hours',target:10,status:'active',role:'creator',me:2.5,friend:12,ends_at:'2026-12-20T12:00:00Z',friend_profile:{nome:'Ana'}},now);
 assert.equal(active.me,'2,5 h');assert.equal(active.mePct,25);assert.equal(active.themPct,100);assert.deepEqual([...active.actions],['giveup']);
 assert.equal(describe({status:'finished',result:'won',kind:'finish',me:3,friend:1},now).status,'Você venceu! 🏆');
 assert.equal(describe({status:'finished',result:'lost',kind:'finish',friend_profile:{nome:'Ana'}},now).status,'Ana venceu');
 assert.equal(describe({status:'finished',result:'tie',kind:'finish'},now).status,'Empate');
});
