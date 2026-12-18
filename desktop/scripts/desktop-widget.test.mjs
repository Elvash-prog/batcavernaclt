import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import {nowPlaying,goal,coverUrl,hours} from '../src/widget-model.js';
const games=[
 {id:1,user_id:'u1',nome:'Hades II',status:'🎮 Em Progresso',updated_at:'2026-12-10T10:00:00Z',horas:18.5,capa:'https://x/y.jpg'},
 {id:2,user_id:'u1',nome:'Celeste',status:'🎮 Em Progresso',updated_at:'2026-12-15T10:00:00Z'},
 {id:3,user_id:'u1',nome:'Balatro',status:'✅ Zerado',data:'2026-03-01'},
 {id:4,user_id:'u1',nome:'Antigo',status:'✅ Zerado',data:'2025-03-01'},
 {id:5,user_id:'u1',nome:'Filme',categoria:'filmes',status:'▶️ Assistindo',updated_at:'2026-12-17T10:00:00Z'},
];
test('jogo do topo: detectado agora vence; aviso velho ou de outra conta cai no último em andamento',()=>{
 const now=Date.parse('2026-12-18T10:00:00Z');
 assert.deepEqual(nowPlaying(games,{owner:'u1',name:'Hades II',at:now-30000},now),{live:true,game:games[0]});
 assert.equal(nowPlaying(games,{owner:'u1',name:'Hades II',at:now-300000},now).game.nome,'Celeste');
 assert.equal(nowPlaying(games,{owner:'u2',name:'Hades II',at:now},now).live,false);
 assert.equal(nowPlaying(games,null,now).game.nome,'Celeste','filmes não entram');
 assert.equal(nowPlaying([],null,now),null);
});
test('meta do ano só com meta do mesmo ano',()=>{
 assert.deepEqual(goal(games,{year:2026,finish_goal:4},2026),{year:2026,empty:false,done:1,target:4,pct:25});
 assert.equal(goal(games,{year:2025,finish_goal:4},2026).empty,true);
 assert.equal(goal(games,null,2026).empty,true);
 assert.equal(goal(games,{year:2026,finish_goal:1},2026).pct,100);
});
test('capas e horas',()=>{
 assert.equal(coverUrl('javascript:alert(1)'),'');assert.equal(coverUrl('/a.jpg'),'https://image.tmdb.org/t/p/w500/a.jpg');
 assert.equal(hours(18.5),'18,5 h jogadas');assert.equal(hours(0),'');
});
test('janela do widget: página própria, capacidade só de arrastar e fecha junto com o programa',()=>{
 const rs=fs.readFileSync(new URL('../src-tauri/src/desktop_widget.rs',import.meta.url),'utf8'),main=fs.readFileSync(new URL('../src-tauri/src/main.rs',import.meta.url),'utf8');
 const cap=JSON.parse(fs.readFileSync(new URL('../src-tauri/capabilities/widget.json',import.meta.url),'utf8'));
 assert.deepEqual(cap.windows,['widget']);assert.deepEqual(cap.permissions,['core:default','core:window:allow-start-dragging']);
 assert.match(rs,/WebviewUrl::App\("widget\.html"/);assert.match(rs,/on_navigation\(super::local_url\)/);assert.match(rs,/always_on_top\(true\)/);assert.match(rs,/skip_taskbar\(true\)/);
 assert.match(main,/if window\.label\(\) != "main" \{ return; \}/);assert.match(main,/WindowEvent::Destroyed = event \{ desktop_widget::close/);
 assert.match(main,/desktop_widget::desktop_widget/);
 assert.ok(fs.readFileSync(new URL('../vite.config.ts',import.meta.url),'utf8').includes("widget:resolve('widget.html')"));
});
