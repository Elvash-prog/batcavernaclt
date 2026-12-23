(()=>{'use strict';
 // Reduz imagens antes do envio: menos espera para quem envia e menos tráfego para quem vê.
 const read=file=>new Promise((ok,no)=>{const r=new FileReader();r.onload=()=>ok(String(r.result));r.onerror=()=>no(Error('Não foi possível ler a imagem.'));r.readAsDataURL(file)});
 const named=(name,mime)=>String(name||'imagem').replace(/\.[a-z0-9]+$/i,'')+'.'+(mime==='image/png'?'png':mime==='image/jpeg'?'jpg':'webp');
 async function shrink(file,{edge=1600,quality=.82,keepBelow=300000}={}){
  const original=await read(file),kept={data:original,mime:file?.type||'',name:file?.name||'imagem',base64:original.split(',')[1]};
  if(!file||!/^image\/(png|jpeg|webp)$/.test(file.type))return kept;
  const image=new Image();image.src=original;try{await image.decode()}catch{return kept}
  const ratio=Math.min(1,edge/image.naturalWidth,edge/image.naturalHeight);
  if(ratio===1&&file.size<=keepBelow)return kept;
  const canvas=document.createElement('canvas');canvas.width=Math.max(1,Math.round(image.naturalWidth*ratio));canvas.height=Math.max(1,Math.round(image.naturalHeight*ratio));
  canvas.getContext('2d').drawImage(image,0,0,canvas.width,canvas.height);
  const data=canvas.toDataURL('image/webp',quality),mime=data.slice(5,data.indexOf(';'));
  if(data.length>=original.length&&ratio===1)return kept;
  return {data,mime,name:named(file.name,mime),base64:data.split(',')[1]};
 }
 window.BatImageShrink={shrink,named};
})();
