// Idioma da interface. O app é escrito em português; em inglês, os textos da tela são trocados
// pelo dicionário (i18n/i18n-en.json, o mesmo do Android) assim que aparecem. Conteúdo de usuários (mensagens, posts, bios)
// e descrições do catálogo ficam como estão: marque com data-i18n-skip.
import dict from '../../i18n/i18n-en.json';
import {createTranslator} from './i18n-core.js';

const KEY='bc-language-v1';
export function languagePreference(){try{const v=localStorage.getItem(KEY);return v==='en'||v==='pt'?v:'pt'}catch{return 'pt'}}
export function setLanguage(lang){try{localStorage.setItem(KEY,lang==='en'?'en':'pt')}catch{}}

const ORIG=new WeakMap(); // nó de texto -> [original, traduzido]
const ATTRS=['placeholder','title','aria-label','alt','data-tooltip'];
const SKIP='[data-i18n-skip],script,style,textarea,code,pre,[contenteditable=""],[contenteditable=true]';
const english=languagePreference()==='en';
const t=english?createTranslator(dict):s=>s;

function skipped(node){const el=node.nodeType===1?node:node.parentElement;return !!el?.closest?.(SKIP)}
function textNode(node){
 if(skipped(node))return;
 const data=node.data,known=ORIG.get(node);
 if(known&&known[1]===data)return;
 // Descrições do catálogo e textos longos de terceiros: só frase inteira, nunca pedaço por pedaço.
 const out=t(data,0,!!node.parentElement?.closest('.detail-description,[data-i18n-whole]'));
 if(out!==data){ORIG.set(node,[data,out]);node.data=out}else ORIG.delete(node);
}
function attrs(el){
 if(el.closest?.(SKIP))return;
 for(const name of ATTRS){const v=el.getAttribute?.(name);if(!v)continue;const out=t(v);if(out!==v){el.dataset['i18n'+name.replace(/[^a-z]/g,'')]=v;el.setAttribute(name,out)}}
 if(el.tagName==='INPUT'&&/^(button|submit|reset)$/i.test(el.type)&&el.value){const out=t(el.value);if(out!==el.value)el.value=out}
}
function walk(root){
 if(root.nodeType===3){textNode(root);return}
 if(root.nodeType!==1&&root.nodeType!==11)return;
 if(root.nodeType===1){if(root.closest(SKIP))return;attrs(root)}
 const it=document.createTreeWalker(root,NodeFilter.SHOW_ELEMENT|NodeFilter.SHOW_TEXT,{acceptNode:n=>n.nodeType===1&&n.matches(SKIP)?NodeFilter.FILTER_REJECT:NodeFilter.FILTER_ACCEPT});
 let n=it.nextNode();while(n){if(n.nodeType===3)textNode(n);else attrs(n);n=it.nextNode()}
}

// Texto original (em português) de um elemento, para o código que decide algo pelo que está escrito na tela.
function ptText(el){
 if(!el)return '';if(!english)return el.textContent||'';
 if(el.nodeType===3){const k=ORIG.get(el);return k&&k[1]===el.data?k[0]:el.data}
 let out='';const it=document.createTreeWalker(el,NodeFilter.SHOW_TEXT);let n=it.nextNode();
 while(n){const k=ORIG.get(n);out+=k&&k[1]===n.data?k[0]:n.data;n=it.nextNode()}
 return out;
}

function patchLocales(){
 const swap=l=>(l===undefined||/^pt(-BR)?$/i.test(String(Array.isArray(l)?l[0]:l)))?'en-GB':l;
 const wrap=(proto,name)=>{const base=proto[name];proto[name]=function(locale,...rest){return base.call(this,swap(locale),...rest)}};
 wrap(Number.prototype,'toLocaleString');
 for(const name of ['toLocaleString','toLocaleDateString','toLocaleTimeString'])wrap(Date.prototype,name);
 for(const name of ['DateTimeFormat','NumberFormat','RelativeTimeFormat','PluralRules','ListFormat']){
  const Base=Intl[name];if(!Base)continue;
  const Wrapped=function(locale,options){return new Base(swap(locale),options)};
  Wrapped.prototype=Base.prototype;Wrapped.supportedLocalesOf=Base.supportedLocalesOf;Intl[name]=Wrapped;
 }
 for(const name of ['alert','confirm','prompt']){const base=window[name];if(typeof base==='function')window[name]=function(message,...rest){return base.call(this,t(String(message??'')),...rest)}}
}

function start(){
 document.documentElement.lang='en';
 patchLocales();
 const title=document.querySelector('title');if(title)title.textContent=t(title.textContent);
 walk(document.documentElement);
 new MutationObserver(list=>{
  for(const m of list){
   if(m.type==='characterData')textNode(m.target);
   else if(m.type==='attributes'){if(m.target.nodeType===1)attrs(m.target)}
   else for(const n of m.addedNodes)walk(n);
  }
 }).observe(document.documentElement,{subtree:true,childList:true,characterData:true,attributes:true,attributeFilter:[...ATTRS,'value']});
}

// O lado nativo (notificações do Windows e menu da bandeja) segue o mesmo idioma.
const native=lang=>{try{return Promise.resolve(window.__TAURI__?.core?.invoke('set_language',{lang})).catch(()=>{})}catch{return Promise.resolve()}};
window.batI18n={lang:english?'en':'pt',t,ptText,async set(lang){setLanguage(lang);await native(lang==='en'?'en':'pt');location.reload()}};
void native(english?'en':'pt');
if(english&&typeof document!=='undefined')start();
