// Temas vivos: cada tema ganha uma paisagem desenhada no fundo (estalactites na Caverna, ondas no
// Oceano, aurora, pinheiros...). É um único SVG fixo atrás do app, sem filtros; as cores vêm do tema
// (inclusive das cores personalizadas). Quem usa papel de parede continua vendo a própria imagem.
(()=>{
 if(typeof document==='undefined')return;
 const MOTIF={Caverna:'cave','BatCaverna 3.0':'cave',Oceano:'waves',Esmeralda:'crystals',Rubi:'gems','Âmbar':'dunes',Aurora:'aurora','Meia-noite':'stars',Grafite:'peaks',Neon:'grid',Floresta:'pines','Vulcão':'volcano',Gelo:'peaks','Café':'dunes',Claro:'clouds',Sakura:'petals',Lavanda:'petals'};
 const BAT='M50 16 C47 10 45 7 43 2 L44.5 12 C36 7.5 25 6.5 12 11 C19 14.5 21.5 20 19.5 27 C25.5 22.5 31.5 24 34 30.5 C38.5 26.5 44.5 27 50 35 C55.5 27 61.5 26.5 66 30.5 C68.5 24 74.5 22.5 80.5 27 C78.5 20 81 14.5 88 11 C75 6.5 64 7.5 55.5 12 L57 2 C55 7 53 10 50 16 Z';
 const W=1600,H=1000;
 const hex=v=>{const m=/^#?([0-9a-f]{6})$/i.exec(String(v||'').trim());return m?parseInt(m[1],16):null;};
 const rgb=n=>[(n>>16)&255,(n>>8)&255,n&255];
 const mix=(a,b,t)=>{const x=rgb(a),y=rgb(b);return '#'+x.map((v,i)=>Math.round(v*(1-t)+y[i]*t).toString(16).padStart(2,'0')).join('');};
 const rand=seed=>()=>{seed|=0;seed=seed+0x6D2B79F5|0;let t=Math.imul(seed^seed>>>15,1|seed);t=t+Math.imul(t^t>>>7,61|t)^t;return((t^t>>>14)>>>0)/4294967296;};
 const seedOf=s=>[...s].reduce((h,c)=>Math.imul(h^c.charCodeAt(0),16777619),2166136261);

 function draw(motif,c){
  const r=rand(seedOf(motif)),u=(a,b)=>a+r()*(b-a),o=[],{acc,glow,dark,light}=c;
  const tri=(x,y,h,w,fill,op)=>o.push(`<path d="M${x} ${y-h} L${x+w} ${y} L${x-w} ${y} Z" fill="${fill}" fill-opacity="${op}"/>`);
  const dots=(n,maxY,col)=>{for(let i=0;i<n;i++)o.push(`<circle cx="${u(0,W).toFixed(0)}" cy="${u(0,maxY).toFixed(0)}" r="${u(.6,1.8).toFixed(1)}" fill="${col}" fill-opacity="${u(.2,.8).toFixed(2)}"/>`);};
  if(motif==='cave'){
   for(let i=0;i<W/46;i++){const x=i*46+u(-10,10),d=u(.05,.16)*H;o.push(`<path d="M${x-18} 0 L${x+18} 0 L${x+2} ${d.toFixed(0)} Z" fill="${dark}" fill-opacity=".85"/>`);}
   o.push(`<path d="M0 ${H} L0 ${H*.84} Q${W*.2} ${H*.74} ${W*.36} ${H*.86} Q${W*.56} ${H*.94} ${W*.76} ${H*.82} Q${W*.9} ${H*.75} ${W} ${H*.8} L${W} ${H} Z" fill="${dark}" fill-opacity=".9"/>`);
   for(let i=0;i<6;i++){const x=W*(.06+i*.18)+u(-20,20),h=u(.05,.1)*H,y=H*.9,col=i%2?acc:glow;tri(x,y,h,h*.28,col,.7);o.push(`<ellipse cx="${x.toFixed(0)}" cy="${y}" rx="${(h*.9).toFixed(0)}" ry="${(h*.22).toFixed(0)}" fill="${col}" fill-opacity=".16"/>`);}
   for(let i=0;i<2;i++)o.push(`<path d="${BAT}" transform="translate(${(W*u(.62,.85)).toFixed(0)} ${(H*u(.16,.3)).toFixed(0)}) scale(${u(.5,.8).toFixed(2)})" fill="${dark}" fill-opacity=".55"/>`);
  }else if(motif==='waves'){
   o.push(`<circle cx="${W*.82}" cy="${H*.18}" r="70" fill="${acc}" fill-opacity=".35"/>`);
   [.18,.3,.5,.8].forEach((op,i)=>{const y=H*(.7+i*.08),a=H*.03;let d=`M0 ${y}`;for(let k=0;k<8;k++)d+=` Q${W*(k+.5)/8} ${y+(k%2?a:-a)} ${W*(k+1)/8} ${y}`;o.push(`<path d="${d} L${W} ${H} L0 ${H} Z" fill="${i<2?glow:dark}" fill-opacity="${op}"/>`);});
  }else if(motif==='crystals'||motif==='gems'||motif==='peaks'){
   const n=motif==='peaks'?7:11;
   for(let i=0;i<n;i++){const x=W*(i+.5)/n+u(-30,30),h=H*(motif==='peaks'?u(.2,.36):u(.12,.26)),w=h*(motif==='peaks'?.75:.22);tri(x,H,h,w,dark,.9);o.push(`<path d="M${x} ${H-h} L${x+w} ${H} L${x+w*.15} ${H} Z" fill="${i%2?acc:glow}" fill-opacity=".3"/>`);}
   if(motif==='peaks')dots(90,H*.5,light);
  }else if(motif==='dunes'){
   o.push(`<circle cx="${W*.74}" cy="${H*.62}" r="110" fill="${acc}" fill-opacity=".45"/>`);
   [.35,.6,.9].forEach((op,i)=>{const y=H*(.74+i*.08);o.push(`<path d="M0 ${y} Q${W*.3} ${y-H*.08} ${W*.55} ${y} T${W} ${y-H*.03} L${W} ${H} L0 ${H} Z" fill="${i<2?mix(hex(acc),hex(dark),.65):dark}" fill-opacity="${op}"/>`);});
  }else if(motif==='aurora'){
   [glow,acc,glow].forEach((col,i)=>{const y=H*(.12+i*.08);o.push(`<path d="M-40 ${y} C${W*.25} ${y-H*.12} ${W*.45} ${y+H*.16} ${W*.7} ${y} S${W} ${y-H*.08} ${W+40} ${y+H*.04}" stroke="${col}" stroke-opacity="${(.28-i*.06).toFixed(2)}" stroke-width="70" fill="none" stroke-linecap="round"/>`);});
   o.push(`<path d="M0 ${H} L0 ${H*.86} L${W*.18} ${H*.78} L${W*.32} ${H*.86} L${W*.5} ${H*.75} L${W*.7} ${H*.87} L${W*.86} ${H*.79} L${W} ${H*.85} L${W} ${H} Z" fill="${dark}" fill-opacity=".9"/>`);dots(120,H*.6,light);
  }else if(motif==='stars'){
   dots(220,H,light);o.push(`<circle cx="${W*.82}" cy="${H*.2}" r="64" fill="${acc}" fill-opacity=".75"/><circle cx="${W*.82+30}" cy="${H*.2-14}" r="60" fill="${c.bg}"/>`);
  }else if(motif==='grid'){
   const hy=H*.72;o.push(`<circle cx="${W/2}" cy="${hy}" r="180" fill="${glow}" fill-opacity=".25"/><rect y="${hy}" width="${W}" height="${H-hy}" fill="${dark}" fill-opacity=".9"/>`);
   for(let i=-12;i<=12;i++)o.push(`<line x1="${W/2+i*40}" y1="${hy}" x2="${W/2+i*260}" y2="${H}" stroke="${acc}" stroke-opacity=".35"/>`);
   for(let k=1;k<8;k++){const y=hy+(H-hy)*Math.pow(k/8,1.8);o.push(`<line x1="0" y1="${y.toFixed(0)}" x2="${W}" y2="${y.toFixed(0)}" stroke="${acc}" stroke-opacity=".3"/>`);}
  }else if(motif==='pines'){
   [[.4,mix(hex(acc),hex(dark),.7),.7],[.7,mix(hex(acc),hex(dark),.85),.85],[.95,dark,1]].forEach(([op,col,sc],layer)=>{for(let i=0;i<W/40+2;i++){const x=i*42+u(-14,14)-layer*12,h=H*u(.14,.24)*sc,y=H*(.9+layer*.04);tri(x,y,h,h*.22,col,op);}});
   o.push(`<rect y="${H*.97}" width="${W}" height="${H*.03}" fill="${dark}"/>`);
  }else if(motif==='volcano'){
   o.push(`<path d="M${W*.2} ${H} L${W*.44} ${H*.62} L${W*.52} ${H*.6} L${W*.62} ${H*.64} L${W*.86} ${H} Z" fill="${dark}" fill-opacity=".92"/><path d="M${W*.44} ${H*.62} L${W*.52} ${H*.6} L${W*.62} ${H*.64} L${W*.57} ${H*.72} L${W*.52} ${H*.66} L${W*.48} ${H*.74} Z" fill="${acc}" fill-opacity=".65"/>`);
   for(let i=0;i<70;i++)o.push(`<circle cx="${(W*.52+(r()-.5)*W*.5).toFixed(0)}" cy="${(H*u(.1,.58)).toFixed(0)}" r="${u(.8,2.6).toFixed(1)}" fill="${r()<.5?acc:glow}" fill-opacity="${u(.3,.8).toFixed(2)}"/>`);
  }else if(motif==='clouds'){
   for(let i=0;i<5;i++){const x=W*u(.05,.95),y=H*u(.08,.4),s=u(60,120);o.push(`<g fill="${glow}" fill-opacity=".12"><circle cx="${x}" cy="${y}" r="${s}"/><circle cx="${x+s}" cy="${y+10}" r="${s*.8}"/><circle cx="${x-s}" cy="${y+14}" r="${s*.7}"/></g>`);}
  }else if(motif==='petals'){
   o.push(`<path d="M${W} ${H*.06} C${W*.78} ${H*.08} ${W*.66} ${H*.16} ${W*.54} ${H*.14}" stroke="${mix(hex(acc),0x3b2a30,.6)}" stroke-opacity=".5" stroke-width="7" fill="none" stroke-linecap="round"/>`);
   for(let i=0;i<70;i++){const x=u(0,W),y=u(0,H),s=u(4,9);o.push(`<ellipse cx="${x.toFixed(0)}" cy="${y.toFixed(0)}" rx="${s.toFixed(1)}" ry="${(s*.6).toFixed(1)}" transform="rotate(${u(0,180).toFixed(0)} ${x.toFixed(0)} ${y.toFixed(0)})" fill="${r()<.5?glow:acc}" fill-opacity="${u(.25,.6).toFixed(2)}"/>`);}
  }
  return o.join('');
 }

 let layer=null,last='';
 function paint(){
  const root=document.documentElement,css=getComputedStyle(root),preset=root.dataset.preset||'Caverna';
  const motif=MOTIF[preset]||'cave',lightTheme=document.body.classList.contains('light-theme');
  const acc=hex(css.getPropertyValue('--accent'))??0x8b5cf6,glow=hex(css.getPropertyValue('--glow'))??acc,bg=hex(css.getPropertyValue('--bg'))??0x080d17;
  const key=[motif,acc,glow,bg,lightTheme].join('|');
  if(!layer){layer=document.createElement('div');layer.id='themeScene';layer.setAttribute('aria-hidden','true');layer.innerHTML='<i class="theme-scene-glow"></i><svg viewBox="0 0 1600 1000" preserveAspectRatio="xMidYMid slice"></svg>';document.body.prepend(layer);}
  if(key===last)return;last=key;
  const colors={acc:'#'+acc.toString(16).padStart(6,'0'),glow:'#'+glow.toString(16).padStart(6,'0'),bg:'#'+bg.toString(16).padStart(6,'0'),
   dark:lightTheme?mix(bg,acc,.14):mix(bg,0x000000,.45),light:lightTheme?mix(acc,0xffffff,.3):'#ffffff'};
  layer.dataset.motif=motif;layer.querySelector('svg').innerHTML=draw(motif,colors);
 }
 const schedule=(()=>{let queued=false;return()=>{if(queued)return;queued=true;requestAnimationFrame(()=>{queued=false;paint();});};})();
 new MutationObserver(schedule).observe(document.documentElement,{attributes:true,attributeFilter:['data-preset','style']});
 new MutationObserver(schedule).observe(document.body,{attributes:true,attributeFilter:['class']});
 if(document.readyState==='loading')document.addEventListener('DOMContentLoaded',paint,{once:true});else paint();
 window.batcavernaLivingThemes={motif:preset=>MOTIF[preset]||'cave',draw};
})();
