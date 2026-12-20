import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
const read=file=>fs.readFileSync(new URL('../src/'+file,import.meta.url),'utf8');

test('visual refinado carrega por último e sobrepõe as camadas anteriores',()=>{
 const main=read('main.tsx');
 assert.ok(main.indexOf("import './refined-shell.css'")>main.indexOf("import './card-layout.css'"));
 assert.match(main,/\{name:'Visual refinado',src:refinedShell\},\{name:'Retrospectiva do ano',src:retrospective\},\{name:'Seu ritmo',src:rhythm\},\{name:'Backup da coleção',src:backup\},\{name:'Desafios entre amigos',src:challenges\},\{name:'Etiquetas do editor',src:genrePicker\},\{name:'Regras do clube do mês',src:clubsModel\},\{name:'Clube do jogo do mês',src:clubs\},\{name:'Perfil do amigo',src:friendProfile\},\{name:'Aba Conquistas',src:achievementsView\},\{name:'Resumo social',src:socialOverview\},\{name:'Início 3.0',src:homeV3\},\{name:'Detalhes 3.0',src:detailsV3\},\{name:'Biblioteca 4.0',src:libraryV4\},\{name:'Detalhes 4.0',src:detailsV4\},\{name:'Conversas 4.0',src:chatV4\},\{name:'Configurações 4.0',src:settingsV4\},\{name:'Temas vivos',src:livingThemes\},\{name:'Primeira abertura',src:firstRun\},\{name:'Denúncias, bloqueios e regras',src:safety\}\n?\];/);
});
test('painel de amigos fixável e acessível, com botão fora do rodapé redesenhado',()=>{
 const js=read('refined-shell.js'),css=read('refined-shell.css');
 for(const marker of ["aria-controls","aria-expanded","toggleAttribute('inert'","foot.before(button)"])assert.ok(js.includes(marker),marker);
 assert.match(css,/friends-open \.app-shell \{ grid-template-columns: var\(--sidebar\) minmax\(0, 1fr\) min\(320px, 30vw\)/);
 assert.deepEqual([...new Set(css.match(/#[0-9a-f]{3,8}\b/gi))],['#4ade80'],'só o verde de online é fixo; o resto vem do tema');
});
test('versão aparece com um único v',()=>{
 assert.doesNotMatch(read('journey.js'),/<small>v<span id="appVersion">/);
});
