package dev.gamersclt.batcaverna.nativeapp;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.RemoteViews;
import org.json.JSONArray;
import org.json.JSONObject;

/** Widget "Desafio": você contra o amigo, com as duas barras de progresso e o prazo. */
public final class ChallengeWidget extends AppWidgetProvider {
 private static final String PREFS="challenge_widget";

 /** Textos do widget a partir da lista de clt_my_challenges. */
 static final class Lines {String label="DESAFIO",title="",status="",me="",them="",friend="Amigo",footer="";int mePct,themPct;boolean scored,empty=true;}
 /** Escolhe o desafio mais relevante: ativo, depois pendente, depois o último encerrado. */
 static JSONObject pick(JSONArray list){
  if(list==null)return null;String[] order={"active","pending","finished"};
  for(String st:order)for(int i=0;i<list.length();i++){JSONObject ch=list.optJSONObject(i);if(ch!=null&&st.equals(ch.optString("status")))return ch;}
  return null;
 }
 static Lines lines(JSONArray list,long now){
  Lines l=new Lines();JSONObject ch=pick(list);
  if(ch==null){l.title="Nenhum desafio ativo";l.status="";l.footer="Desafie um amigo pelo perfil dele no app.";return l;}
  FriendChallenges.Display d=FriendChallenges.describe(ch,now);l.empty=false;l.friend=d.friend;l.title=d.title.isEmpty()?"Desafio com "+d.friend:d.title;l.status=d.status;
  l.me=d.me;l.them=d.them;l.mePct=d.mePct;l.themPct=d.themPct;l.scored=d.scored;
  String st=ch.optString("status");l.label="active".equals(st)?"DESAFIO · VS "+d.friend.toUpperCase(I18n.locale()):"pending".equals(st)?"DESAFIO PENDENTE":"DESAFIO ENCERRADO";
  int active=0;for(int i=0;i<list.length();i++){JSONObject x=list.optJSONObject(i);if(x!=null&&"active".equals(x.optString("status")))active++;}
  if("pending".equals(st))l.footer="opponent".equals(ch.optString("role"))?"Toque para aceitar ou recusar":"Esperando a resposta";
  else if(active>1)l.footer="+"+(active-1)+(active==2?" desafio ativo":" desafios ativos");
  return l;
 }

 @Override public void onEnabled(Context c){WidgetSync.schedule(c);}
 @Override public void onDisabled(Context c){WidgetSync.cancelIfUnused(c);}
 @Override public void onAppWidgetOptionsChanged(Context c,AppWidgetManager manager,int id,android.os.Bundle options){redraw(c);}
 @Override public void onUpdate(Context c,AppWidgetManager manager,int[] ids){
  redraw(c);WidgetSync.schedule(c);
  PendingResult pending=goAsync();Handler main=new Handler(Looper.getMainLooper());final boolean[] finished={false};
  Runnable finish=()->{if(!finished[0]){finished[0]=true;pending.finish();}};
  main.postDelayed(finish,9000);fetch(c.getApplicationContext(),finish);
 }
 static int[] ids(Context c){try{return AppWidgetManager.getInstance(c).getAppWidgetIds(new ComponentName(c,ChallengeWidget.class));}catch(RuntimeException e){return new int[0];}}
 static void refresh(Context c){Context app=c.getApplicationContext();if(ids(app).length==0)return;fetch(app,null);}
 static void clear(Context c){Context app=c.getApplicationContext();app.getSharedPreferences(PREFS,Context.MODE_PRIVATE).edit().clear().apply();redraw(app);}
 static void fetch(Context c,Runnable done){
  new AccountRepository(c).challenges((rows,error)->{
   SharedPreferences p=c.getSharedPreferences(PREFS,Context.MODE_PRIVATE);String user=SessionPreferences.get(c).getString("user_id","");
   if(error==null&&rows!=null)p.edit().putString("list",rows.toString()).putString("user",user).apply();else if(user.isEmpty())p.edit().clear().apply();
   redraw(c);if(done!=null)done.run();
  });
 }
 static void redraw(Context c){
  int[] ids=ids(c);if(ids.length==0)return;AppWidgetManager manager=AppWidgetManager.getInstance(c);
  SharedPreferences p=c.getSharedPreferences(PREFS,Context.MODE_PRIVATE);String user=SessionPreferences.get(c).getString("user_id","");
  JSONArray list=null;if(!user.isEmpty()&&user.equals(p.getString("user","")))try{list=new JSONArray(p.getString("list","[]"));}catch(Exception ignored){}
  Lines l;if(list==null){l=new Lines();l.title="Caverna dos CLTs";l.footer=SocialWidgets.signedOut(c);}else l=lines(list,System.currentTimeMillis());
  for(int id:ids)manager.updateAppWidget(id,view(c,id,l));
 }
 /** Monta o widget (também usado pelas capturas de tela do CI). */
 static RemoteViews view(Context c,int id,Lines l){
  WidgetTheme.Colors k=WidgetTheme.colors(c);
   RemoteViews v=new RemoteViews(c.getPackageName(),R.layout.widget_challenge);int[] size=WidgetArt.size(c,id,320,170);
   v.setImageViewBitmap(R.id.widget_bg_image,WidgetArt.themed(c,size[0],size[1],k));
   v.setTextViewText(R.id.widget_label,I18n.t(l.label));SocialWidgets.text(v,R.id.widget_hours,l.status);v.setTextViewText(R.id.widget_title,I18n.t(l.title));
   v.setViewVisibility(R.id.widget_versus,l.empty||!l.scored?View.GONE:View.VISIBLE);
   if(!l.empty&&l.scored){
    v.setTextViewText(R.id.widget_me_score,I18n.t(l.me));v.setProgressBar(R.id.widget_meter,100,Math.max(3,l.mePct),false);
    v.setTextViewText(R.id.widget_them_name,I18n.t(l.friend));v.setTextViewText(R.id.widget_them_score,I18n.t(l.them));v.setProgressBar(R.id.widget_them_meter,100,Math.max(3,l.themPct),false);
   }
   SocialWidgets.text(v,R.id.widget_extra,l.footer);
   WidgetTheme.apply(k,v,new int[]{R.id.widget_label},new int[]{R.id.widget_title,R.id.widget_me_score,R.id.widget_them_score},new int[]{R.id.widget_me_name,R.id.widget_them_name},new int[]{R.id.widget_hours,R.id.widget_extra},new int[0],R.id.widget_meter);
   SocialWidgets.bind(c,v,R.id.widget_root,"challenges",24);return v;
   }
}
