package dev.gamersclt.batcaverna.nativeapp;

import android.content.Context;
import android.view.View;
import android.widget.*;
import org.json.JSONArray;
import org.json.JSONObject;

/** Central de denúncias, só para a equipe (clt_launcher_admins). */
final class ReportCenter {
 private ReportCenter(){}
 static final String[][] FILTERS={{"aberta","Abertas"},{"analisada","Analisadas"},{"descartada","Descartadas"},{"todas","Todas"}};

 static String kindLabel(String kind){switch(kind==null?"":kind){case "user":return "Perfil";case "post":return "Publicação";case "comment":return "Comentário";case "message":return "Mensagem";case "group_message":return "Mensagem de grupo";default:return "Feed";}}
 static String reasonLabel(String reason){for(int i=0;i<ContentReport.REASONS.length;i++)if(ContentReport.REASONS[i].equals(reason))return ContentReport.LABELS[i];return reason==null?"":reason;}
 static String statusLabel(String status){return "analisada".equals(status)?"Analisada":"descartada".equals(status)?"Descartada":"Aberta";}

 /** Adiciona "Central de denúncias" ao cartão, se a conta for da equipe. */
 static void addRowIfAdmin(Context c,LinearLayout card){new AccountRepository(c).reportsAdmin("is_admin",new JSONObject(),(rows,error)->{
  JSONObject first=rows==null?null:rows.optJSONObject(0);if(error!=null||first==null||!first.optBoolean("admin"))return;
  SettingsUi.row(c,card,"🚩","Central de denúncias","Veja o que foi denunciado e remova conteúdo.",null,false,()->open(c));});}

 static void open(Context c){
  NativeSheet sheet=new NativeSheet(c,"Central de denúncias");
  LinearLayout filters=new LinearLayout(c);filters.setOrientation(LinearLayout.HORIZONTAL);HorizontalScrollView scroll=new HorizontalScrollView(c);scroll.setHorizontalScrollBarEnabled(false);scroll.addView(filters);sheet.body.addView(scroll);
  TextView state=NativeSheet.text(c,"Carregando…",13,NativeTheme.muted(c));state.setTag("report-center-state");sheet.body.addView(state);
  LinearLayout list=new LinearLayout(c);list.setOrientation(LinearLayout.VERTICAL);list.setTag("report-center-list");sheet.body.addView(list);
  String[] current={"aberta"};Button[] tabs=new Button[FILTERS.length];
  Runnable[] load=new Runnable[1];
  load[0]=()->{for(int i=0;i<tabs.length;i++)AppStyle.button(tabs[i],FILTERS[i][0].equals(current[0]));state.setText("Carregando…");list.removeAllViews();
   new AccountRepository(c).reportsAdmin("list",json("status",current[0]),(rows,error)->{
    if(error!=null){state.setText(error);return;}
    int n=rows==null?0:rows.length();state.setText(n==0?"Nenhuma denúncia aqui.":n==1?"1 denúncia":n+" denúncias");
    for(int i=0;i<n;i++){JSONObject r=rows.optJSONObject(i);if(r!=null)list.addView(card(c,r,load[0]));}});};
  for(int i=0;i<FILTERS.length;i++){Button b=new Button(c);b.setText(FILTERS[i][1]);b.setAllCaps(false);b.setTag("report-filter-"+FILTERS[i][0]);String value=FILTERS[i][0];b.setOnClickListener(v->{current[0]=value;load[0].run();});
   LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-2,-2);p.setMargins(0,0,NativeSheet.dp(c,6),NativeSheet.dp(c,8));filters.addView(b,p);tabs[i]=b;}
  sheet.show();load[0].run();}

 private static JSONObject json(String k,Object v){try{return new JSONObject().put(k,v);}catch(Exception e){return new JSONObject();}}
 private static JSONObject json(long id,String k,Object v){JSONObject o=json("id",id);try{if(k!=null)o.put(k,v);}catch(Exception ignored){}return o;}

 private static View card(Context c,JSONObject r,Runnable reload){
  LinearLayout box=new LinearLayout(c);box.setOrientation(LinearLayout.VERTICAL);android.graphics.drawable.GradientDrawable bg=new android.graphics.drawable.GradientDrawable();bg.setColor(NativeTheme.panel(c));bg.setCornerRadius(NativeSheet.dp(c,16));bg.setStroke(NativeSheet.dp(c,1),NativeTheme.border(c));box.setBackground(bg);
  long id=r.optLong("id");box.setTag("report-card-"+id);int pad=NativeSheet.dp(c,12);box.setPadding(pad,pad,pad,pad);
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,0,0,NativeSheet.dp(c,10));box.setLayoutParams(lp);
  String kind=r.optString("kind");
  box.addView(NativeSheet.text(c,kindLabel(kind)+" · "+reasonLabel(r.optString("reason"))+" · "+statusLabel(r.optString("status")),12,NativeTheme.muted(c)));
  String who=r.optString("reported_name","Usuário")+" denunciado por "+r.optString("reporter_name","alguém");int against=r.optInt("against_user");if(against>1)who+=" · "+against+" denúncias contra essa pessoa";
  box.addView(NativeSheet.text(c,who,14,NativeTheme.text(c)));
  String snap=r.isNull("snapshot")?"":r.optString("snapshot");if(!snap.isEmpty()){TextView q=NativeSheet.text(c,"“"+snap+"”",14,NativeTheme.text(c));q.setPadding(0,NativeSheet.dp(c,6),0,0);box.addView(q);}
  String details=r.isNull("details")?"":r.optString("details");if(!details.isEmpty())box.addView(NativeSheet.text(c,"Detalhes: "+details,13,NativeTheme.muted(c)));
  LinearLayout actions=new LinearLayout(c);actions.setOrientation(LinearLayout.VERTICAL);actions.setPadding(0,NativeSheet.dp(c,8),0,0);box.addView(actions);
  AccountRepository repo=new AccountRepository(c);
  if(!"user".equals(kind))actions.addView(action(c,"Remover conteúdo",true,"report-remove-"+id,()->new android.app.AlertDialog.Builder(c).setTitle("Remover conteúdo?").setMessage("O conteúdo é apagado para todos e o autor recebe um aviso. Não dá para desfazer.").setNegativeButton("Cancelar",null)
   .setPositiveButton("Remover",(d,w)->repo.reportsAdmin("remove_content",json(id,null,null),(rows,e)->{JSONObject f=rows==null?null:rows.optJSONObject(0);Toast.makeText(c,e!=null?e:f!=null&&f.optBoolean("removed")?"Conteúdo removido.":"O conteúdo já não existia; denúncia marcada como analisada.",Toast.LENGTH_LONG).show();if(e==null)reload.run();})).show()));
  String owner=r.isNull("reported_user_id")?"":r.optString("reported_user_id");String me=SessionPreferences.get(c).getString("user_id","");
  if(!owner.isEmpty()&&!owner.equals(me))actions.addView(action(c,"Bloquear "+r.optString("reported_name",""),false,"report-block-"+id,()->ContentReport.confirmBlock(c,owner,r.optString("reported_name",""),null)));
  String status=r.optString("status");
  for(String[] s:new String[][]{{"analisada","Marcar analisada"},{"descartada","Descartar"},{"aberta","Reabrir"}}){if(s[0].equals(status))continue;
   actions.addView(action(c,s[1],false,"report-status-"+s[0]+"-"+id,()->repo.reportsAdmin("set_status",json(id,"status",s[0]),(rows,e)->{if(e!=null)Toast.makeText(c,e,Toast.LENGTH_LONG).show();else reload.run();})));}
  return box;}

 private static Button action(Context c,String label,boolean danger,String tag,Runnable run){Button b=new Button(c);b.setText(label);b.setAllCaps(false);b.setTag(tag);AppStyle.button(b,danger);b.setOnClickListener(v->run.run());
  LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.setMargins(0,0,0,NativeSheet.dp(c,6));b.setLayoutParams(p);return b;}
}
