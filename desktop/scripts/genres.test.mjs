import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import vm from 'node:vm';
const context={window:{}};vm.runInNewContext(fs.readFileSync(new URL('../src/genres.js',import.meta.url),'utf8'),context);
const {canonical,normalize,GAME,MEDIA}=context.window.BatGenres;
test('sinônimos em inglês e com emoji viram um só gênero',()=>{
 assert.deepEqual([...normalize(['Action','⚔️ Ação','Ação','Adventure','🧭 Aventura'])],['⚔️ Ação','🧭 Aventura']);
 assert.equal(canonical('Co-op Online'),'🤝 Cooperativo');
 assert.equal(canonical('Online Co-op'),'🤝 Cooperativo');
 assert.equal(canonical('Horror'),'👻 Terror');
 assert.equal(canonical('Role-playing (RPG)'),'📜 RPG');
 assert.equal(canonical("Hack and slash/Beat 'em up"),'🪓 Hack and Slash');
 assert.equal(canonical('Gratuitos para Jogar'),'🆓 Gratuito');
 assert.equal(canonical('Multijogador Massivo'),'🌐 MMO');
});
test('gênero desconhecido é mantido e duplicatas ignoram maiúsculas',()=>{
 assert.deepEqual([...normalize(['Algo Novo','algo novo',' ','Puzzle'])],['Algo Novo','🧩 Puzzle']);
});
test('opções do editor são nomes canônicos',()=>{
 for(const name of [...GAME,...MEDIA])assert.equal(canonical(name),name);
 assert.ok(GAME.includes('🤝 Cooperativo')&&GAME.includes('👻 Terror'));
});
