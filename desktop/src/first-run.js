// Primeira abertura neste PC: em vez de uma tela vazia enquanto a biblioteca e as capas chegam,
// mostra "Preparando sua caverna" com as etapas de verdade. Nas próximas vezes o app abre direto.
(()=>{
 if(typeof navigate!=='function'||typeof document==='undefined')return;
 const KEY='bc-first-run-v1';
 const done=()=>{try{return localStorage.getItem(KEY)==='1'}catch{return true}};
 const STEPS=[['account','Conectando à sua conta'],['library','Trazendo sua biblioteca'],['covers','Buscando capas e artes'],['theme','Aplicando seu tema']];
 const BAT='M50 16 C47 10 45 7 43 2 L44.5 12 C36 7.5 25 6.5 12 11 C19 14.5 21.5 20 19.5 27 C25.5 22.5 31.5 24 34 30.5 C38.5 26.5 44.5 27 50 35 C55.5 27 61.5 26.5 66 30.5 C68.5 24 74.5 22.5 80.5 27 C78.5 20 81 14.5 88 11 C75 6.5 64 7.5 55.5 12 L57 2 C55 7 53 10 50 16 Z';
 const wait=ms=>new Promise(r=>setTimeout(r,ms));
 function overlay(){
  const node=document.createElement('section');node.id='firstRun';node.className='first-run';node.setAttribute('role','status');node.setAttribute('aria-live','polite');
  node.innerHTML=`<div class="first-run-box"><div class="first-run-ring"><svg viewBox="0 0 120 120" aria-hidden="true"><circle cx="60" cy="60" r="54"/><circle class="first-run-arc" cx="60" cy="60" r="54" pathLength="100"/></svg><svg class="first-run-bat" viewBox="10 0 80 36" aria-hidden="true"><path d="${BAT}"/></svg></div><h1>Preparando sua caverna</h1><p>Isso só demora assim na primeira vez. Nas próximas, o app abre direto.</p><div class="first-run-card"><ul>${STEPS.map(([k,l])=>`<li data-step="${k}"><i aria-hidden="true"></i><span>${l}</span><small>na fila</small></li>`).join('')}</ul><div class="first-run-bar"><b></b></div></div><small class="first-run-tip">Dica: <strong>Ctrl + K</strong> procura nas Configurações.</small></div>`;
  document.body.append(node);return node;
 }
 function step(node,key,status,info){
  const li=node.querySelector(`[data-step="${key}"]`);if(!li)return;li.dataset.status=status;li.querySelector('small').textContent=info;
  const total=STEPS.length,score=[...node.querySelectorAll('[data-step]')].reduce((s,n)=>s+(n.dataset.status==='done'?1:n.dataset.status==='run'?.5:0),0);
  const pct=Math.round(score/total*100);node.querySelector('.first-run-bar b').style.width=pct+'%';node.querySelector('.first-run-arc').style.strokeDasharray=`${pct} 100`;
 }
 async function covers(node){
  // Acompanha as capas da tela inicial de verdade (carregadas / total), por no máximo 8 s.
  const start=Date.now();
  while(!stopped&&Date.now()-start<8000){
   const images=[...document.querySelectorAll('#content img')].filter(img=>img.getAttribute('src')&&!/icon\.png$/.test(img.getAttribute('src')));
   const ready=images.filter(img=>img.complete).length;
   step(node,'covers','run',images.length?`${ready} de ${images.length}`:'procurando…');
   if(images.length&&ready>=images.length)break;if(!images.length&&Date.now()-start>1500)break;
   await wait(200);
  }
  step(node,'covers','done','pronto');
 }
 // Se a pessoa já começou a usar o app (clicou, digitou ou trocou de tela), a tela sai na hora.
 let running=false,stopped=false;const stop=()=>{stopped=true;};
 const base=navigate;
 navigate=async function(view,...rest){
  const shell=document.querySelector('#appShell');
  if(running)stop();
  if(running||view!=='home'||done()||!shell||!shell.hidden)return base.call(this,view,...rest);
  running=true;stopped=false;const node=overlay();
  step(node,'account','done','pronto');step(node,'library','run','carregando…');
  let result;
  try{result=await base.call(this,view,...rest);}
  catch(error){running=false;node.remove();throw error;}
  // A navegação termina na hora; a tela só acompanha as capas por cima e some sozinha (sem bloquear cliques).
  step(node,'library','done','pronto');
  for(const type of ['pointerdown','keydown','wheel'])window.addEventListener(type,stop,{capture:true,once:true,passive:true});
  void (async()=>{
   try{await covers(node);step(node,'theme','run','aplicando…');if(!stopped)await wait(250);step(node,'theme','done','pronto');try{localStorage.setItem(KEY,'1')}catch{}}
   finally{running=false;for(const type of ['pointerdown','keydown','wheel'])window.removeEventListener(type,stop,{capture:true});await wait(stopped?0:350);node.classList.add('first-run-out');setTimeout(()=>node.remove(),450);}
  })();
  return result;
 };
 window.batcavernaFirstRun={reset:()=>{try{localStorage.removeItem(KEY)}catch{}}};
})();
