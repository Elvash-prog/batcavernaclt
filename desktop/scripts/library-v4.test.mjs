import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import vm from 'node:vm';
const context={window:{}};vm.runInNewContext(fs.readFileSync(new URL('../src/library-v4.js',import.meta.url),'utf8'),context);
const {badge,tally,pill}=context.window.BatLibraryV4;
const plain=v=>v&&{...v};
test('selo das capas da Biblioteca 4.0',()=>{
 assert.deepEqual(plain(badge({categoria:'jogos',status:'🏆 100% (Platina)'})),{label:'PLATINADO',tone:'gold'});
 assert.deepEqual(plain(badge({categoria:'jogos',status:'✅ Zerado'})),{label:'ZERADO',tone:'gold'});
 assert.deepEqual(plain(badge({categoria:'filmes',status:'✅ Concluído'})),{label:'CONCLUÍDO',tone:'gold'});
 assert.equal(badge({categoria:'jogos',status:'🎮 Em Progresso'},80).tone,'pink');
 assert.equal(badge({categoria:'jogos',status:'🎮 Em Progresso'},30).label,'30%');
 assert.equal(badge({categoria:'jogos',status:'🎮 Em Progresso'}).label,'JOGANDO');
 assert.equal(badge({categoria:'filmes',status:'▶️ Assistindo'}).label,'ASSISTINDO');
 assert.equal(badge({categoria:'filmes',status:'⭐ Favorito'}).tone,'pink');
 const now=Date.parse('2026-12-16T12:00:00Z');
 assert.equal(badge({categoria:'jogos',status:'📌 Backlog',created_at:'2026-12-10T12:00:00Z'},-1,now).label,'NOVO');
 assert.equal(badge({categoria:'jogos',status:'📌 Backlog',created_at:'2026-10-10T12:00:00Z'},-1,now),null);
});
test('contagem de plataformas e gêneros e rótulo das abas',()=>{
 const rows=[{plataforma:'PC'},{plataforma:'PC'},{plataforma:'Switch'},{plataforma:''}];
 assert.deepEqual(Array.from(tally(rows,r=>[r.plataforma]),x=>`${x.label}:${x.count}`),['PC:2','Switch:1']);
 assert.equal(pill('Todos (5)'),'Todos · 5');assert.equal(pill('Todos · 5'),'Todos · 5');
});
