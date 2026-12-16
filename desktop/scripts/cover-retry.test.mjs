import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import vm from 'node:vm';
const source=fs.readFileSync(new URL('../src/refinement.js',import.meta.url),'utf8');
const part=source.slice(source.indexOf('const COVER_RETRY_DELAYS='),source.indexOf('function rememberFailedImage'));
function fixture(){
 const images=[],hydrated=[],failedImages=new Map([['k',Date.now()+1e6]]);
 const document={hidden:false,querySelectorAll:()=>images.filter(img=>'coverRetryAt' in img.dataset)};
 const context=vm.createContext({document,failedImages,hydrateCovers:root=>hydrated.push(...root.querySelectorAll())});
 vm.runInContext(part+';globalThis.api={scheduleCoverRetry,retryFailedCovers};',context);
 const img=()=>{const i={isConnected:true,dataset:{},removeAttribute(name){if(name==='data-cover-retry-at')delete this.dataset.coverRetryAt}};images.push(i);return i};
 return {...context.api,document,failedImages,hydrated,img};
}
test('capa que falhou é tentada de novo no tempo certo, no máximo 3 vezes',()=>{
 const f=fixture(),img=f.img(),start=Date.now();
 f.scheduleCoverRetry(img,'https://image.tmdb.org/t/p/w500/a.jpg');
 assert.equal(f.retryFailedCovers(start),0);
 assert.equal(f.retryFailedCovers(start+300001),1);
 assert.equal(img.dataset.cover,'https://image.tmdb.org/t/p/w500/a.jpg');assert.equal(f.hydrated.length,1);assert.equal(f.failedImages.size,0);
 f.scheduleCoverRetry(img,'');f.scheduleCoverRetry(img,'');f.scheduleCoverRetry(img,'');
 assert.equal(img.dataset.coverRetries,'3');
});
test('não tenta com a janela escondida',()=>{
 const f=fixture(),img=f.img();f.scheduleCoverRetry(img,'');f.document.hidden=true;
 assert.equal(f.retryFailedCovers(Date.now()+1e7),0);assert.ok('coverRetryAt' in img.dataset);
});
