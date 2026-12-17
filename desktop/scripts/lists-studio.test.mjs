import test from 'node:test';
import assert from 'node:assert/strict';
import {matches,previews,visibility,collaborative} from '../src/lists-studio.js';
test('list search combines owner, title and ownership filters without changing visibility',()=>{const mine={nome:'Séries de ficção',mine:true,compartilhada:false},friend={nome:'Férias',owner_name:'João',mine:false,compartilhada:true};assert.ok(matches(mine,'SERIES ficcao','mine'));assert.ok(matches(friend,'joao ferias','friends'));assert.ok(!matches(friend,'','mine'));assert.ok(!matches(mine,'','friends'));assert.equal(visibility(mine),'Privada');assert.equal(visibility(friend),'Compartilhada com amigos');assert.equal(mine.compartilhada,false);});
test('mosaic uses at most four actual previews and supports lists with no artwork',()=>{const list={preview:Array.from({length:9},(_,i)=>({nome:String(i),capa:''}))};assert.equal(previews(list).length,4);assert.equal(list.preview.length,9);assert.deepEqual(previews({}),[]);assert.deepEqual(previews({preview:'invalid'}),[]);});
test('collaborative lists are labelled for owners with members and for invited members',()=>{assert.equal(collaborative({members:2}),true);assert.equal(collaborative({member:true}),true);assert.equal(collaborative({members:0,mine:true}),false);assert.equal(visibility({member:true,compartilhada:true}),'Colaborativa');assert.equal(visibility({members:'1'}),'Colaborativa');});
test('a lista em destaque é a sua com mais títulos e ignora listas vazias',async()=>{
 const {featured}=await import('../src/lists-studio.js');
 assert.equal(featured([{id:1,mine:true,count:1},{id:2,mine:false,count:9},{id:3,mine:true,count:4},{id:4,mine:true,count:0}]).id,3);
 assert.equal(featured([{id:2,mine:false,count:9}]).id,2);assert.equal(featured([{id:1,mine:true,count:0}]),null);assert.equal(featured([]),null);
});
