package dev.gamersclt.batcaverna.nativeapp;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.RemoteViews;
import org.json.JSONArray;
import org.json.JSONObject;

/** Widget "Seu ritmo": meta do ano, próximos da fila, horas da semana no PC e o desafio ativo. */
public final class RhythmWidget extends AppWidgetProvider {
 private static final String PREFS="rhythm_widget";

 /** Textos do widget a partir do resumo (clt_widget_summary). */
 static final class Lines {String title,hours,goal,big,unit,badge,queue,challenge;int percent=-1;}
 static Lines lines(JSONObject s){
  Lines l=new Lines();int year=s.optInt("year",0);l.title=year>0?"SEU RITMO EM "+year:"SEU RITMO";
  double h=s.optDouble("week_hours",0);if(Double.isNaN(h))h=0;l.hours=h>0?PlayRhythm.fmt(h)+" nesta semana":"";
  int done=s.optInt("finished",0),goal=s.isNull("goal")?0:s.optInt("goal",0);
  l.big=String.valueOf(done);
  if(goal>0){l.goal=done+" de "+goal+" zerados"+(done>=goal?" · meta batida":"");l.percent=(int)Math.min(100,Math.round(done*100.0/goal));
   l.unit="de "+goal+" zerados";l.badge=done>=goal?"Meta batida":(goal-done)+(goal-done==1?" falta para a meta":" faltam para a meta");}
  else{l.goal=done+(done==1?" jogo zerado":" jogos zerados")+" no ano";l.unit=done==1?"jogo zerado no ano":"jogos zerados no ano";l.badge="";}
  JSONArray q=s.optJSONArray("queue");StringBuilder names=new StringBuilder();for(int i=0;q!=null&&i<q.length()&&i<3;i++){String n=q.optString(i,"");if(n.isEmpty())continue;if(names.length()>0)names.append(" · ");names.append(n);}
  l.queue=names.length()>0?"A seguir: "+names:"Monte sua fila no app para ver o próximo jogo aqui.";
  JSONObject ch=s.optJSONObject("challenge");int pending=s.optInt("pending",0);
  if(ch!=null){FriendChallenges.Display d=FriendChallenges.describe(ch,System.currentTimeMillis());l.challenge="⚔ "+d.title+" vs "+d.friend+": "+d.me+" × "+d.them;}
  else if(pending>0)l.challenge="⚔ "+pending+(pending==1?" desafio esperando sua resposta":" desafios esperando sua resposta");
  else l.challenge="";
  return l;
 }

 @Override public void onAppWidgetOptionsChanged(Context c,AppWidgetManager manager,int id,android.os.Bundle options){redraw(c);}
 @Override public void onEnabled(Context c){WidgetSync.schedule(c);}
 @Override public void onDisabled(Context c){WidgetSync.cancelIfUnused(c);}
 @Override public void onUpdate(Context c,AppWidgetManager manager,int[] ids){
  draw(c,manager,ids);WidgetSync.schedule(c);
  PendingResult pending=goAsync();Handler main=new Handler(Looper.getMainLooper());final boolean[] finished={false};
  Runnable finish=()->{if(!finished[0]){finished[0]=true;pending.finish();}};
  main.postDelayed(finish,9000);
  fetch(c.getApplicationContext(),finish);
 }

 /** Atualiza os widgets (se houver algum na tela inicial) com dados novos do servidor. */
 static void refresh(Context c){Context app=c.getApplicationContext();ChallengeWidget.refresh(app);if(ids(app).length==0)return;WidgetSync.schedule(app);fetch(app,null);}
 /** Ao sair da conta, o widget volta ao convite para entrar. */
 static void clear(Context c){Context app=c.getApplicationContext();ChallengeWidget.clear(app);app.getSharedPreferences(PREFS,Context.MODE_PRIVATE).edit().clear().apply();draw(app,AppWidgetManager.getInstance(app),ids(app));}
 static void redraw(Context c){ChallengeWidget.redraw(c);draw(c,AppWidgetManager.getInstance(c),ids(c));}
 static int[] ids(Context c){try{return AppWidgetManager.getInstance(c).getAppWidgetIds(new ComponentName(c,RhythmWidget.class));}catch(RuntimeException e){return new int[0];}}
 static void fetch(Context c,Runnable done){
  new AccountRepository(c).widgetSummary((rows,error)->{
   SharedPreferences p=c.getSharedPreferences(PREFS,Context.MODE_PRIVATE);String user=SessionPreferences.get(c).getString("user_id","");
   JSONObject s=rows==null?null:rows.optJSONObject(0);
   if(error==null&&s!=null)p.edit().putString("summary",s.toString()).putString("user",user).putLong("at",System.currentTimeMillis()).apply();
   else if(user.isEmpty())p.edit().clear().apply();
   draw(c,AppWidgetManager.getInstance(c),ids(c));if(done!=null)done.run();
  });
 }
 private static void draw(Context c,AppWidgetManager manager,int[] ids){
  if(ids==null||ids.length==0)return;
  SharedPreferences p=c.getSharedPreferences(PREFS,Context.MODE_PRIVATE);String user=SessionPreferences.get(c).getString("user_id","");
  JSONObject s=null;if(!user.isEmpty()&&user.equals(p.getString("user","")))try{s=new JSONObject(p.getString("summary","{}"));}catch(Exception ignored){}
  for(int id:ids)manager.updateAppWidget(id,view(c,id,s,user));
 }
 /** Monta o widget (também usado pelas capturas de tela do CI). */
 static RemoteViews view(Context c,int id,JSONObject s,String user){
  WidgetTheme.Colors k=WidgetTheme.colors(c);
   RemoteViews v=new RemoteViews(c.getPackageName(),R.layout.widget_rhythm);int[] size=WidgetArt.size(c,id,320,170);
   v.setImageViewBitmap(R.id.widget_bg_image,WidgetArt.themed(c,size[0],size[1],k));
   if(s==null||s.length()==0){
    v.setTextViewText(R.id.widget_title,I18n.t("SEU RITMO"));SocialWidgets.text(v,R.id.widget_hours,"");v.setViewVisibility(R.id.widget_big,View.GONE);
    v.setTextViewText(R.id.widget_goal,I18n.t(user.isEmpty()?"Entre na Caverna dos CLTs":"Abra o app para atualizar"));SocialWidgets.text(v,R.id.widget_badge,"");
    v.setViewVisibility(R.id.widget_meter,View.GONE);v.setTextViewText(R.id.widget_queue,I18n.t(user.isEmpty()?"Sua meta, sua fila e seus desafios aparecem aqui.":"Carregando seu ritmo…"));v.setViewVisibility(R.id.widget_challenge,View.GONE);
   }else{
    Lines l=lines(s);v.setTextViewText(R.id.widget_title,I18n.t(l.title));SocialWidgets.text(v,R.id.widget_hours,l.hours);
    v.setViewVisibility(R.id.widget_big,View.VISIBLE);v.setTextViewText(R.id.widget_big,I18n.t(l.big));v.setTextViewText(R.id.widget_goal,I18n.t(l.unit));SocialWidgets.text(v,R.id.widget_badge,l.badge);
    if(l.percent>=0){v.setViewVisibility(R.id.widget_meter,View.VISIBLE);v.setProgressBar(R.id.widget_meter,100,Math.max(3,l.percent),false);}else v.setViewVisibility(R.id.widget_meter,View.GONE);
    v.setTextViewText(R.id.widget_queue,I18n.t(l.queue));SocialWidgets.text(v,R.id.widget_challenge,l.challenge);
   }
   WidgetTheme.apply(k,v,new int[]{R.id.widget_title},new int[]{R.id.widget_big,R.id.widget_goal},new int[]{R.id.widget_queue},new int[]{R.id.widget_hours},new int[]{R.id.widget_badge,R.id.widget_challenge},R.id.widget_meter);
   Intent open=new Intent(c,MainActivity.class).setFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP);
   v.setOnClickPendingIntent(R.id.widget_root,PendingIntent.getActivity(c,9,open,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE));
   return v;
   }
}
