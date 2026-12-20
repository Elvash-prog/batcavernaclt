// Tradutor puro (sem DOM): texto exato, padrões com {} e símbolos/números em volta.
const SYMBOL=/^([^\p{L}\p{N}]*?\s*)([\p{L}\p{N}].*?)(\s*[^\p{L}\p{N}%)»”"'’]*)$/su;
const esc=s=>s.replace(/[.*+?^${}()|[\]\\]/g,'\\$&');

export function createTranslator(table){
 const exact=new Map(),patterns=[],cache=new Map();
 for(const [pt,en] of Object.entries(table)){
  if(!pt||!en)continue;
  if(!/\{[^}]*\}/.test(pt)){exact.set(pt,en);continue}
  const slots=[];
  const source=pt.split(/(\{[^}]*\})/).map(part=>/^\{[^}]*\}$/.test(part)?(slots.push(part),'(.+?)'):esc(part)).join('');
  const literal=pt.replace(/\{[^}]*\}/g,'').replace(/\s+/g,' ').trim();
  if(literal.replace(/[^\p{L}]/gu,'').length<3)continue; // "{} · {}" e parecidos não dizem nada sozinhos
  const parts=en.split(/(\{[^}]*\})/);
  patterns.push({numeric:/^\{\}\s\S+$/.test(pt),re:new RegExp('^'+source+'$','s'),hint:pt.split(/\{[^}]*\}/).sort((a,b)=>b.length-a.length)[0],slots,parts,weight:literal.length});
 }
 patterns.sort((a,b)=>b.weight-a.weight);
 const word=s=>exact.get(s)??exact.get(s.replace(/\s+/g,' '));
 function fill(p,values){
  // Os nomes ({error}) seguem o nome; os {} vazios seguem a ordem.
  let i=0;const named={};p.slots.forEach((s,k)=>{if(s!=='{}')named[s]=values[k]});
  const plain=values.filter((_,k)=>p.slots[k]==='{}');
  return p.parts.map(part=>part==='{}'?plain[i++]??'':/^\{[^}]+\}$/.test(part)?(named[part]??part):part).join('');
 }
 function core(text,depth,whole=false){
  const hit=word(text);if(hit!==undefined)return hit;
  // Rótulo em MAIÚSCULAS ("PLATAFORMA"): procura "Plataforma"/"plataforma" e devolve em maiúsculas.
  if(text.length>2&&text===text.toUpperCase()&&text!==text.toLowerCase()){const low=text.toLowerCase();const up=word(low.charAt(0).toUpperCase()+low.slice(1))??word(low);if(up!==undefined)return up.toUpperCase()}
  if(depth>2||whole)return null;
  for(const p of patterns){
   if(p.hint&&!text.includes(p.hint))continue;
   const m=p.re.exec(text);if(!m)continue;
   if(p.numeric&&!/^[\d.,%+]+$/.test(m[1]))continue; // "{} jogos" só com número na frente
   return fill(p,m.slice(1).map(v=>translate(v,depth+1)));
  }
  return null;
 }
 function translate(text,depth=0,whole=false){
  if(typeof text!=='string'||!/\p{L}/u.test(text))return text;
  const key=(whole?'\u0001':'')+text;
  if(depth===0&&cache.has(key))return cache.get(key);
  const lead=text.match(/^\s*/)[0],tail=text.match(/\s*$/)[0],body=text.trim();
  let out=core(body,depth,whole);
  if(out==null){
   // Emoji ou símbolo na frente/atrás: "🏆 Platina", "Salvar →".
   const m=SYMBOL.exec(body);
   if(m&&(m[1]||m[3])){const inner=core(m[2],depth,whole);if(inner!=null)out=m[1]+inner+m[3]}
  }
  if(out==null){
   // Número solto: "Jogando (3)", "3 jogos", "Nível 4".
   const m=/^(.*?\p{L}.*?)(\s*(?:\(\d[\d.,]*\)|[·•:]\s*\d[\d.,%]*))$/u.exec(body);
   if(m&&!whole){const inner=core(m[1],depth);if(inner!=null)out=inner+m[2]}
  }
  if(out==null&&!whole){
   // "3 de 10" e afins.
   const m=/^(\d[\d.,]*%?) de (\d[\d.,]*%?)$/.exec(body);if(m)out=m[1]+' of '+m[2];
  }
  if(out==null&&!whole&&depth<2&&/\s[·•]\s|\s[·•]$/.test(body)){
   // Partes separadas por " · ": "2 sugestões · 1 voto ·", "CLUBE · VOTAÇÃO DE DEZEMBRO".
   const parts=body.split(/(\s*[·•]\s*)/);let changed=false;
   const done=parts.map((p,i)=>{if(i%2||!p)return p;const t=translate(p,depth+1);if(t!==p)changed=true;return t});
   if(changed)out=done.join('');
  }
  if(out==null&&depth===0&&!whole&&/[.!?]\s+\S/.test(body)){
   // Frases coladas em sequência: traduz cada uma que existir no dicionário.
   const pieces=body.split(/(?<=[.!?…])\s+/);
   if(pieces.length>1){let changed=false;const done=pieces.map(s=>{const t=core(s,depth+1);if(t!=null){changed=true;return t}return s});if(changed)out=done.join(' ')}
  }
  const result=out==null?text:lead+out+tail;
  if(depth===0){if(cache.size>5000)cache.clear();cache.set(key,result)}
  return result;
 }
 return translate;
}
