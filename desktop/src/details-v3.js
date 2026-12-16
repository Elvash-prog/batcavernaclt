// Detalhes 3.0: a capa do título vira um fundo desfocado no topo da ficha.
(()=>{'use strict';
 /** URL utilizável como fundo (ignora o ícone provisório e esquemas inesperados). */
 function backdrop(src){const s=String(src||'');if(!s||/(^|\/)icon\.png$/.test(s))return '';return /^(https?:|data:image\/|blob:|asset:|tauri:)/i.test(s)?s:'';}
 window.BatDetailsV3={backdrop};
 if(typeof document==='undefined'||!document.body)return;
 const decorate=modal=>{if(modal.dataset.v3)return;modal.dataset.v3='1';modal.classList.add('detail-v3');
  const img=modal.querySelector('.detail-poster img');if(!img)return;
  const apply=()=>{const url=backdrop(img.currentSrc||img.src);if(url)modal.style.setProperty('--detail-art',`url("${url.replace(/"/g,'%22')}")`);};
  apply();img.addEventListener('load',apply);new MutationObserver(apply).observe(img,{attributes:true,attributeFilter:['src']});};
 new MutationObserver(()=>document.querySelectorAll('.reference-detail:not([data-v3])').forEach(decorate)).observe(document.body,{childList:true,subtree:true});
})();
