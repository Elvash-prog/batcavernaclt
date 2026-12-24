(()=>{'use strict';
 // Diz se a pessoa está usando a janela. Minimizada, na bandeja ou atrás de um jogo por mais de
 // 2 minutos conta como parada: as consultas de reserva ao servidor esperam a pessoa voltar.
 const IDLE=120000;
 function create({now,hasFocus,hidden,woke}){
  let last=now();
  return {
   awake(){if(hidden())return false;if(hasFocus()){last=now();return true}return now()-last<IDLE},
   blurred(){last=now()},
   focused(){const away=now()-last;last=now();if(away>=IDLE)woke()}
  };
 }
 const activity=create({now:()=>Date.now(),hasFocus:()=>document.hasFocus(),hidden:()=>document.hidden,woke:()=>window.dispatchEvent(new Event('batcaverna:awake'))});
 window.addEventListener('blur',()=>activity.blurred());window.addEventListener('focus',()=>activity.focused());
 window.BatActivity={create,awake:()=>activity.awake()};
})();
