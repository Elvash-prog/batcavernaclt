package dev.gamersclt.batcaverna.nativeapp;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.RemoteViews;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.json.JSONArray;
import org.json.JSONObject;

/** Widgets "Jogando agora", "Clube do mês" e "Amigos": uma busca (clt_widget_social) alimenta os três. */
final class SocialWidgets {
 private SocialWidgets(){}
 private static final String PREFS="social_widgets";
 private static final ExecutorService IO=Executors.newSingleThreadExecutor();
 private static final Handler MAIN=new Handler(Looper.getMainLooper());
 /** Capas já baixadas nesta execução do app (chave: url). */
 private static final android.util.LruCache<String,Bitmap> COVERS=new android.util.LruCache<>(12);

 // ---- Textos (testáveis) ----
 static final class Line {String label="",title="",detail="",extra="";int percent=-1;}

 private static String fold(String v){return Normalizer.normalize(v==null?"":v,Normalizer.Form.NFD).replaceAll("\\p{M}","").toLowerCase(Locale.ROOT);}
 /** "Jogado hoje", "Jogado ontem", "Jogado há 3 dias". */
 static String lastPlayed(String iso,long now){
  if(iso==null||!iso.matches("\\d{4}-\\d{2}-\\d{2}T.*"))return "";
  try{java.text.SimpleDateFormat f=new java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss",Locale.ROOT);f.setTimeZone(java.util.TimeZone.getTimeZone("UTC"));long at=f.parse(iso.substring(0,19)).getTime();
   java.util.TimeZone tz=java.util.TimeZone.getTimeZone("America/Sao_Paulo");long days=(now+tz.getOffset(now))/86400000L-(at+tz.getOffset(at))/86400000L;
   if(days<=0)return "Jogado hoje";if(days==1)return "Jogado ontem";return "Jogado há "+days+" dias";}catch(Exception e){return "";}
 }
 static Line nowPlaying(JSONObject s,long now){try{return nowPlayingLine(s,now);}catch(org.json.JSONException e){Line l=new Line();l.label="JOGANDO AGORA";return l;}}
 private static Line nowPlayingLine(JSONObject s,long now)throws org.json.JSONException{
  Line l=new Line();l.label="JOGANDO AGORA";JSONObject g=s==null?null:s.optJSONObject("now_playing");
  if(g==null){l.title="Nenhum jogo em andamento";l.detail="Marque um jogo como \"Jogando\" ou abra um pelo PC.";return l;}
  l.title=g.optString("nome","Jogo");
  String status=g.optString("status","").replaceAll("^[^\\p{L}\\d]+","").trim();String hours=FriendClubs.hoursText(g.optDouble("horas",0));
  String stage=FriendClubs.stage(new JSONObject().put("has",true).put("status",g.optString("status","")));
  // "Backlog"/"Na fila" não descreve um jogo que a pessoa acabou de jogar: aí mostramos só as horas.
  if(!"playing".equals(stage)&&!"finished".equals(stage)&&!"platinum".equals(stage))status="";
  l.detail=status.isEmpty()?(hours.isEmpty()?"":hours+" jogadas"):hours.isEmpty()?status:status+" · "+hours;
  l.extra=lastPlayed(g.optString("last_played",""),now);
  return l;
 }
 static Line club(JSONObject s,java.util.Calendar today){
  Line l=new Line();JSONObject k=s==null?null:s.optJSONObject("club");
  if(k==null){l.label="CLUBE DO MÊS";l.title="Nenhum clube ainda";l.detail="Crie um clube e chame os amigos para escolher o jogo do mês.";return l;}
  String month=FriendClubs.monthLabel(k.optString("month"));l.label=("CLUBE · "+k.optString("nome","Clube")).toUpperCase(new Locale("pt","BR"));
  if(k.optBoolean("open")){
   List<JSONObject> rows=FriendClubs.ranked(k.optJSONArray("suggestions"));l.title="Votação de "+month;
   if(rows.isEmpty())l.detail="Ninguém sugeriu ainda. Seja o primeiro!";
   else{JSONObject top=rows.get(0);JSONObject t=top.optJSONObject("titulo");int v=top.optInt("votes",0);String rank=FriendClubs.rankLabel(rows,0);
    l.detail=("👑".equals(rank)?"👑 ":"Na frente: ")+(t==null?"Jogo":t.optString("nome","Jogo"))+" · "+v+(v==1?" voto":" votos");}
   String left=FriendClubs.deadlineText(k.optString("deadline"),today);l.extra=left.isEmpty()?"":"⏳ "+left;
  }else{
   JSONObject w=k.optJSONObject("winner");l.title=w==null?"Jogo de "+month:w.optString("nome","Jogo do mês");
   int[] sum=FriendClubs.summary(k.optJSONArray("progress"));
   l.detail="Jogo de "+month;l.extra=sum[0]==0?"":sum[3]+" de "+sum[0]+(sum[3]==1?" terminou":" terminaram")+(sum[2]>0?" · "+sum[2]+" jogando":"");
   if(sum[0]>0)l.percent=(int)Math.round(sum[3]*100.0/sum[0]);
  }
  return l;
 }
 static String icon(String action){switch(action){case "Platinou":return "🏆";case "Zerou":return "✅";case "Começou a jogar":return "🎮";case "Recomenda":return "👍";case "Pausou":return "⏸";default:return "📚";}}
 /** Uma atividade de amigo pronta para o widget. */
 static final class Friend {String who="",verb="",game="",icon="";JSONObject item;}
 /** Até {@code max} atividades dos amigos, sem repetir o mesmo jogo da mesma pessoa e priorizando jogando/zerou/platinou. */
 static List<Friend> friendTiles(JSONObject s,int max){
  List<Friend> best=new ArrayList<>(),rest=new ArrayList<>();HashSet<String> seen=new HashSet<>();JSONArray rows=s==null?null:s.optJSONArray("friends");
  for(int i=0;rows!=null&&i<rows.length();i++){JSONObject r=rows.optJSONObject(i);if(r==null)continue;String who=r.optString("author","Amigo"),game=r.optString("title","");if(game.isEmpty()||!seen.add(fold(who)+"|"+fold(game)))continue;
   String action=GameFeedModel.action(r);Friend f=new Friend();f.who=who;f.game=game;f.icon=icon(action);f.item=r;
   f.verb=action.equals("Atualizou na biblioteca")||action.equals("Adicionou à biblioteca")?"adicionou":action.equals("Começou a jogar")?"está jogando":action.toLowerCase(new Locale("pt","BR"));
   (action.equals("Platinou")||action.equals("Zerou")||action.equals("Começou a jogar")?best:rest).add(f);}
  // Primeiro uma atividade por pessoa; só depois repete quem já apareceu.
  List<Friend> all=new ArrayList<>(best);all.addAll(rest);List<Friend> out=new ArrayList<>(),later=new ArrayList<>();HashSet<String> people=new HashSet<>();
  for(Friend f:all)(people.add(fold(f.who))?out:later).add(f);out.addAll(later);
  return out.size()>max?new ArrayList<>(out.subList(0,max)):out;
 }
 /** Versão em texto ("🏆 Rafa platinou Celeste"), usada na acessibilidade. */
 static List<String> friends(JSONObject s,int max){List<String> out=new ArrayList<>();for(Friend f:friendTiles(s,max))out.add(f.icon+" "+f.who+" "+f.verb+" "+f.game);return out;}

 // ---- Busca e cache ----
 /** Quando os dados sociais foram buscados pela última vez (0 se nunca). */
 static long cachedAt(Context c){return c.getSharedPreferences(PREFS,Context.MODE_PRIVATE).getLong("at",0);}
 static JSONObject cached(Context c){SharedPreferences p=c.getSharedPreferences(PREFS,Context.MODE_PRIVATE);String user=SessionPreferences.get(c).getString("user_id","");
  if(user.isEmpty()||!user.equals(p.getString("user","")))return null;try{return new JSONObject(p.getString("data","{}"));}catch(Exception e){return null;}}
 private static final Class<?>[] PROVIDERS={NowPlayingWidget.class,ClubWidget.class,FriendsWidget.class};
 private static boolean any(Context c){for(Class<?> k:PROVIDERS)if(ids(c,k).length>0)return true;return false;}
 static int[] ids(Context c,Class<?> k){try{return AppWidgetManager.getInstance(c).getAppWidgetIds(new ComponentName(c,k));}catch(RuntimeException e){return new int[0];}}
 /** Atualiza os widgets na tela inicial (se houver) com dados novos. */
 static void refresh(Context c){Context app=c.getApplicationContext();if(any(app)){WidgetSync.schedule(app);fetch(app,null);}}
 /** Ao sair da conta, os widgets voltam ao convite para entrar. */
 static void clear(Context c){Context app=c.getApplicationContext();app.getSharedPreferences(PREFS,Context.MODE_PRIVATE).edit().clear().apply();COVERS.evictAll();drawAll(app);}
 static void fetch(Context c,Runnable done){
  new AccountRepository(c).widgetSocial((rows,error)->{
   SharedPreferences p=c.getSharedPreferences(PREFS,Context.MODE_PRIVATE);String user=SessionPreferences.get(c).getString("user_id","");
   JSONObject s=rows==null?null:rows.optJSONObject(0);
   if(error==null&&s!=null)p.edit().putString("data",s.toString()).putString("user",user).putLong("at",System.currentTimeMillis()).apply();else if(user.isEmpty())p.edit().clear().apply();
   drawAll(c);loadCovers(c,done);
  });
 }
 static void drawAll(Context c){NowPlayingWidget.draw(c);ClubWidget.draw(c);FriendsWidget.draw(c);GameTileService.update(c);}

 // ---- Capas ----
 private static JSONObject coverItem(Context c,JSONObject s,String which){
  if(s==null)return null;JSONObject item;
  if("now".equals(which))item=s.optJSONObject("now_playing");
  else{JSONObject k=s.optJSONObject("club");if(k==null)return null;if(k.optBoolean("open")){List<JSONObject> r=FriendClubs.ranked(k.optJSONArray("suggestions"));item=r.isEmpty()?null:r.get(0).optJSONObject("titulo");}else item=k.optJSONObject("winner");}
  if(item==null||item.optString("capa").isEmpty()||(SensitiveCover.marked(item)&&!SensitiveCover.allowed(c)))return null;return item;
 }
 static Bitmap cover(Context c,String which){JSONObject item=coverItem(c,cached(c),which);return item==null?null:COVERS.get(item.optString("capa"));}
 /** Capa já baixada de um item qualquer (ex.: atividade de amigo), respeitando o filtro adulto. */
 static Bitmap coverOf(Context c,JSONObject item){if(item==null||item.optString("capa").isEmpty()||(SensitiveCover.marked(item)&&!SensitiveCover.allowed(c)))return null;return COVERS.get(item.optString("capa"));}
 private static void loadCovers(Context c,Runnable done){
  JSONObject s=cached(c);List<JSONObject> wanted=new ArrayList<>();for(String w:new String[]{"now","club"}){JSONObject i=coverItem(c,s,w);if(i!=null&&COVERS.get(i.optString("capa"))==null)wanted.add(i);}
  for(Friend f:friendTiles(s,FriendsWidget.TILES))if(f.item!=null&&!f.item.optString("capa").isEmpty()&&COVERS.get(f.item.optString("capa"))==null&&!(SensitiveCover.marked(f.item)&&!SensitiveCover.allowed(c)))wanted.add(f.item);
  if(wanted.isEmpty()){if(done!=null)done.run();return;}
  IO.execute(()->{for(JSONObject i:wanted){Bitmap b=AccountImageLoader.widgetCover(c,i.optString("capa"),i.optString("steam_appid",""));if(b!=null)COVERS.put(i.optString("capa"),b);}
   MAIN.post(()->{drawAll(c);if(done!=null)done.run();});});
 }

 // ---- Desenho comum ----
 static void bind(Context c,RemoteViews v,int root,String route,int request){
  Intent open=new Intent(c,MainActivity.class).setFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP).putExtra("widget_route",route);
  v.setOnClickPendingIntent(root,PendingIntent.getActivity(c,request,open,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE));
 }
 /** Fundo e capa dos widgets de jogo: com capa, fundo desfocado e texto claro; sem capa, o degradê do tema. */
 static void paintCover(Context c,RemoteViews v,int id,Bitmap cover,int title,int detail,int extra,int meter){
  int[] size=WidgetArt.size(c,id,320,130);WidgetTheme.Colors k=cover!=null?WidgetTheme.media(c):WidgetTheme.colors(c);
  v.setImageViewBitmap(R.id.widget_bg_image,cover!=null?WidgetArt.media(c,size[0],size[1],cover,k):WidgetArt.themed(c,size[0],size[1],k));
  int coverH=Math.max(64,Math.min(124,size[1]-28)),coverW=Math.round(coverH*0.75f);
  if(cover!=null){v.setImageViewBitmap(R.id.widget_cover,WidgetArt.cover(c,cover,coverW,coverH,14));v.setViewVisibility(R.id.widget_cover,View.VISIBLE);}
  else v.setImageViewBitmap(R.id.widget_cover,WidgetArt.placeholder(c,coverW,coverH,14,k.dark?0x26ffffff:0x14000000));
  WidgetTheme.apply(k,v,new int[]{R.id.widget_label},new int[]{title},new int[]{detail},new int[0],new int[]{extra},meter);
 }
 static String signedOut(Context c){return SessionPreferences.get(c).getString("user_id","").isEmpty()?"Entre na Caverna dos CLTs para ver aqui.":"Abra o app para atualizar.";}
 static void text(RemoteViews v,int id,String value){v.setTextViewText(id,value==null?"":value);v.setViewVisibility(id,value==null||value.isEmpty()?View.GONE:View.VISIBLE);}

 /** Base dos três widgets: ao atualizar, desenha o que há em cache e busca dados novos. */
 abstract static class Base extends AppWidgetProvider {
  @Override public void onEnabled(Context c){WidgetSync.schedule(c);}
  @Override public void onDisabled(Context c){WidgetSync.cancelIfUnused(c);}
  @Override public void onUpdate(Context c,AppWidgetManager manager,int[] ids){
   drawAll(c);WidgetSync.schedule(c);PendingResult pending=goAsync();final boolean[] finished={false};
   Runnable finish=()->{if(!finished[0]){finished[0]=true;pending.finish();}};
   MAIN.postDelayed(finish,9000);fetch(c.getApplicationContext(),finish);
  }
  @Override public void onAppWidgetOptionsChanged(Context c,AppWidgetManager manager,int id,android.os.Bundle options){drawAll(c);}
 }
}
