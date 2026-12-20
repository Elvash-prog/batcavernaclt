// Auditoria do inglês: percorre as telas com o app em inglês e lista textos que ficaram em português.
import fs from 'node:fs';
const PT=/[ãõçáéíóúâêôà]|\b(de|do|da|dos|das|não|você|seu|sua|seus|suas|para|com|sem|jogos?|amigos?|nenhum|nenhuma|ainda|agora|mais|abrir|salvar|voltar|ver|todos|carregando|biblioteca|conquistas|perfil)\b/i;
async function collect(page){
 return page.evaluate(()=>{
  const out=new Set(),skip='[data-i18n-skip],script,style,textarea,.detail-description';
  const visible=el=>{if(!el)return false;const r=el.getBoundingClientRect();if(!r.width&&!r.height)return false;const s=getComputedStyle(el);return s.visibility!=='hidden'&&s.display!=='none'};
  const it=document.createTreeWalker(document.body,NodeFilter.SHOW_TEXT);let n;
  while((n=it.nextNode())){const el=n.parentElement;const text=n.data.replace(/\s+/g,' ').trim();if(!text||!el||el.closest(skip)||!visible(el))continue;out.add(text)}
  for(const el of document.querySelectorAll('[placeholder],[title],[aria-label]')){if(el.closest(skip))continue;for(const a of ['placeholder','title','aria-label']){const v=el.getAttribute(a);if(v)out.add('@'+a+': '+v)}}
  return [...out];
 });
}
export async function testI18n(page){
 const found=new Map();
 const grab=async label=>{for(const text of await collect(page))if(PT.test(text.replace(/^@[a-z-]+: /,''))&&!found.has(text))found.set(text,label)};
 const settle=()=>page.waitForTimeout(700);
 await grab('login/home');
 for(const view of ['home','library','achievements','media','game-feed','social','friends','chat','lists','recommendations','clubs','profile','settings']){
  const nav=page.locator(`[data-view="${view}"]`).first();
  if(!await nav.count())continue;
  await nav.click().catch(()=>{});await settle();await grab(view);
  if(view==='settings'){for(const tab of ['account','appearance','notifications','privacy','integrations','app','support','credits']){const l=page.locator(`[data-v4-link="${tab}"]`);if(await l.count()){await l.click().catch(()=>{});await settle();await grab('settings/'+tab)}}}
  if(view==='profile'){for(const b of await page.locator('.profile-tabs button').all()){await b.click().catch(()=>{});await settle();await grab('profile/tab')}}
  if(view==='library'){const card=page.locator('#content .reference-card, #content .media-card').first();if(await card.count()){await card.click().catch(()=>{});await settle();await grab('details');for(const b of await page.locator('[data-detail-tab]').all()){await b.click().catch(()=>{});await settle();await grab('details/tab')}await page.keyboard.press('Escape');await page.locator('[data-close]').first().click({timeout:1500}).catch(()=>{});await settle()}}
 }
 await page.screenshot({path:'preview/i18n-en-home.png'}).catch(()=>{});
 const lines=[...found].map(([t,where])=>`${where}\t${t}`).sort();
 fs.writeFileSync(process.env.BAT_I18N_REPORT||'preview/i18n-leftovers.txt',lines.join('\n')+'\n');
 console.log(`i18n: ${lines.length} textos em português encontrados`);
}
