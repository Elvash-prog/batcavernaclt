package dev.gamersclt.batcaverna.nativeapp;

import android.content.Context;
import android.widget.*;
import java.util.Arrays;
import java.util.List;

/** Denunciar perfis, publicações, comentários e mensagens, e bloquear quem publicou. */
final class ContentReport {
 static final List<String> KINDS=Arrays.asList("user","post","comment","message","group_message","feed");
 static final String[] REASONS={"spam","ofensivo","sexual","violencia","golpe","outro"};
 static final String[] LABELS={"Spam ou propaganda","Ofensa, assédio ou discurso de ódio","Conteúdo sexual","Violência ou ameaça","Golpe ou fraude","Outro motivo"};
 private ContentReport(){}

 /** Título da tela conforme o que está sendo denunciado. */
 static String title(String kind){switch(kind==null?"":kind){case "user":return "Denunciar perfil";case "comment":return "Denunciar comentário";case "message":case "group_message":return "Denunciar mensagem";default:return "Denunciar publicação";}}
 static boolean canReport(String kind,String target,String ownerId,String me){return KINDS.contains(kind)&&ItemEditInput.validId(target)&&ownerId!=null&&!ownerId.isEmpty()&&!ownerId.equals(me);}

 /** Botão discreto "Denunciar" para colocar ao lado de uma publicação ou comentário de outra pessoa. */
 static TextView link(Context c,String kind,String target,String ownerId,String ownerName){
  TextView t=NativeSheet.text(c,"Denunciar",12,NativeTheme.muted(c));t.setTag("report-"+kind+"-"+target);t.setClickable(true);t.setFocusable(true);
  int p=NativeSheet.dp(c,6);t.setPadding(p,p,p,p);t.setContentDescription(title(kind));
  t.setOnClickListener(v->open(c,kind,target,ownerId,ownerName));return t;}

 static void open(Context c,String kind,String target,String ownerId,String ownerName){
  String me=SessionPreferences.get(c).getString("user_id","");
  if(!canReport(kind,target,ownerId,me)){Toast.makeText(c,"Não dá para denunciar este conteúdo.",Toast.LENGTH_LONG).show();return;}
  String who=ownerName==null||ownerName.trim().isEmpty()?"esta pessoa":ownerName.trim();
  NativeSheet sheet=new NativeSheet(c,title(kind));
  TextView intro=NativeSheet.text(c,"A denúncia é anônima: "+who+" não fica sabendo quem denunciou. A equipe da Caverna dos CLTs analisa e pode remover o conteúdo ou a conta.",13,NativeTheme.muted(c));sheet.body.addView(intro);
  RadioGroup reasons=new RadioGroup(c);reasons.setTag("report-reasons");int pad=NativeSheet.dp(c,4);reasons.setPadding(0,pad*2,0,pad*2);
  for(int i=0;i<LABELS.length;i++){RadioButton r=new RadioButton(c);r.setId(android.view.View.generateViewId());r.setText(LABELS[i]);r.setTextColor(NativeTheme.text(c));r.setTextSize(15);r.setPadding(pad,pad*2,pad,pad*2);reasons.addView(r);}
  sheet.body.addView(reasons);
  EditText details=NativeSheet.input(c,"Detalhes (opcional)",500);details.setTag("report-details");sheet.body.addView(details);
  CheckBox block=new CheckBox(c);block.setTag("report-block");block.setText("Bloquear "+who+" também");block.setTextColor(NativeTheme.text(c));sheet.body.addView(block);
  TextView state=NativeSheet.text(c,"",13,NativeTheme.muted(c));sheet.body.addView(state);
  Button send=new Button(c);send.setTag("report-send");send.setText("Enviar denúncia");send.setAllCaps(false);AppStyle.button(send,true);sheet.body.addView(send);
  send.setOnClickListener(v->{int chosen=-1;for(int i=0;i<reasons.getChildCount();i++)if(((RadioButton)reasons.getChildAt(i)).isChecked())chosen=i;if(chosen<0||chosen>=REASONS.length){state.setText("Escolha um motivo.");return;}
   send.setEnabled(false);sheet.busy(true);state.setText("Enviando…");AccountRepository repo=new AccountRepository(c);
   repo.report(kind,target,REASONS[chosen],details.getText().toString().trim(),(rows,error)->{
    if(error!=null){sheet.busy(false);send.setEnabled(true);state.setText(error);return;}
    if(!block.isChecked()){sheet.busy(false);sheet.dialog.dismiss();Toast.makeText(c,"Denúncia enviada. Obrigado por avisar.",Toast.LENGTH_LONG).show();return;}
    repo.block(ownerId,(r,e)->{sheet.busy(false);sheet.dialog.dismiss();Toast.makeText(c,e==null?"Denúncia enviada e "+who+" foi bloqueado.":"Denúncia enviada, mas não deu para bloquear: "+e,Toast.LENGTH_LONG).show();});});});
  sheet.show();}

 /** Bloqueio direto (sem denúncia), com confirmação. */
 static void confirmBlock(Context c,String ownerId,String ownerName,Runnable after){
  if(!ItemEditInput.validId(ownerId))return;String who=ownerName==null||ownerName.trim().isEmpty()?"esta pessoa":ownerName.trim();
  new android.app.AlertDialog.Builder(c).setTitle("Bloquear "+who+"?").setMessage(who+" deixa de ser seu amigo, não pode mais falar com você e não vê suas atividades. Dá para desbloquear em Configurações › Privacidade.")
   .setNegativeButton("Cancelar",null).setPositiveButton("Bloquear",(d,w)->new AccountRepository(c).block(ownerId,(r,e)->{Toast.makeText(c,e==null?who+" foi bloqueado.":e,Toast.LENGTH_LONG).show();if(e==null&&after!=null)after.run();})).show();}
}
