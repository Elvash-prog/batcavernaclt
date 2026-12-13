import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import vm from 'node:vm';
const context={window:{}};vm.runInNewContext(fs.readFileSync(new URL('../src/backup.js',import.meta.url),'utf8'),context);
const {toCsv,toJson,parseBackup,summary}=context.window.BatBackup;
const items=[
 {id:1,categoria:'jogos',nome:'Hades; "Edição" Final',plataforma:'💻 PC',status:'✅ Zerado',data:'2026-02-01',horas:42.5,generos:['Ação','Roguelike'],review:'Ótimo\nrecomendo',steam_appid:1145360,capa_adulta:false},
 {id:2,categoria:'filmes',tipo:'Anime',nome:'Frieren',status:'📺 Assistindo',horas:null,generos:[]}
];
test('planilha usa ponto e vírgula, vírgula decimal e aspas quando preciso',()=>{
 const csv=toCsv(items),lines=csv.split('\r\n');
 assert.match(lines[0],/^Categoria;Tipo;Nome;Plataforma;Status/);
 assert.ok(csv.includes('"Hades; ""Edição"" Final"'));assert.ok(csv.includes(';42,5;'));assert.ok(csv.includes('Ação • Roguelike'));assert.ok(csv.includes('"Ótimo\nrecomendo"'));
});
test('planilha exportada volta igual na restauração',()=>{
 const back=parseBackup(toCsv(items),'colecao.csv');
 assert.equal(back.length,2);assert.equal(back[0].nome,'Hades; "Edição" Final');assert.equal(back[0].horas,'42.5');assert.deepEqual([...back[0].generos],['Ação','Roguelike']);
 assert.equal(back[0].review,'Ótimo\nrecomendo');assert.equal(back[0].capa_adulta,false);assert.equal(back[1].tipo,'Anime');assert.equal(back[1].categoria,'filmes');
 assert.equal(back[0].id,undefined,'o id antigo nunca é enviado');
});
test('backup .json completo e validação de arquivos',()=>{
 const json=toJson(items,new Date('2026-12-13T00:00:00Z'));const data=JSON.parse(json);
 assert.equal(data.app,'BatCaverna');assert.equal(data.items.length,2);assert.equal(data.items[0].id,undefined);
 const back=parseBackup(json,'b.json');assert.equal(back[0].steam_appid,'1145360');assert.deepEqual({...summary(back)},{jogos:1,filmes:1});
 assert.throws(()=>parseBackup('{"x":1}','b.json'),/não é um backup/);
 assert.throws(()=>parseBackup('a;b\n1;2','x.csv'),/Categoria e Nome/);
 assert.equal(parseBackup(JSON.stringify([{categoria:'livros',nome:'X'},{categoria:'Jogos',nome:'Y'}])).length,1);
});
