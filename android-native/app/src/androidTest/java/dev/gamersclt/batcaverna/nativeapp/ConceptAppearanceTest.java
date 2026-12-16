package dev.gamersclt.batcaverna.nativeapp;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Intent;
import android.graphics.Bitmap;
import android.view.View;
import android.widget.*;
import androidx.test.platform.app.InstrumentationRegistry;
import java.io.File;
import java.io.FileOutputStream;
import org.junit.Test;
import static org.junit.Assert.*;

/** Telas do visual 3.0 (Início, Conquistas, Perfil, Biblioteca, barra de abas), num processo novo do app:
 *  somadas às capturas antigas elas esgotavam a GPU simulada do emulador. */
public final class ConceptAppearanceTest {
 private Instrumentation getInstrumentation(){return InstrumentationRegistry.getInstrumentation();}
 @Test public void conceptScreens() throws Exception {
  Intent intent=new Intent(getInstrumentation().getTargetContext(),MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
  Activity activity=getInstrumentation().startActivitySync(intent);
  try {
   getInstrumentation().waitForIdleSync();
   // Desenho por software: a GPU simulada do emulador cai com estas telas (no aparelho não acontece).
   getInstrumentation().runOnMainSync(()->activity.findViewById(android.R.id.content).setLayerType(View.LAYER_TYPE_SOFTWARE,null));
   MobileArtworkLoader.previewOffline=true;
   final org.json.JSONArray conceptGames=new org.json.JSONArray("[{\"id\":\"c1\",\"nome\":\"Hollow Knight: Silksong\",\"categoria\":\"jogos\",\"status\":\"🎮 Jogando\",\"horas\":12,\"conquistas\":71,\"plataforma\":\"💻 PC\"},{\"id\":\"c2\",\"nome\":\"Celeste\",\"categoria\":\"jogos\",\"status\":\"🎮 Em Progresso\",\"conquistas\":75.6},{\"id\":\"c3\",\"nome\":\"Hades II\",\"categoria\":\"jogos\",\"status\":\"🎮 Em Progresso\",\"conquistas\":45},{\"id\":\"c4\",\"nome\":\"Elden Ring\",\"categoria\":\"jogos\",\"status\":\"✅ Zerado\",\"conquistas\":100},{\"id\":\"c5\",\"nome\":\"Dave the Diver\",\"categoria\":\"jogos\",\"status\":\"🎮 Em Progresso\",\"horas\":4,\"conquistas\":88},{\"id\":\"c6\",\"nome\":\"Balatro\",\"categoria\":\"jogos\",\"status\":\"🎮 Em Progresso\",\"conquistas\":22}]");
   final LinearLayout[] conceptHome=new LinearLayout[1];
   getInstrumentation().runOnMainSync(()->{conceptHome[0]=new LinearLayout(activity);conceptHome[0].setOrientation(LinearLayout.VERTICAL);conceptHome[0].setPadding(36,24,36,36);ScrollView scroll=new ScrollView(activity);scroll.setBackgroundColor(NativeTheme.backgroundEnd(activity));scroll.addView(conceptHome[0]);activity.setContentView(scroll);});
   getInstrumentation().waitForIdleSync();android.util.Log.i("BatVisual","conceito: base");
   getInstrumentation().runOnMainSync(()->{try{conceptHome[0].addView(new DashboardBanner(activity,new org.json.JSONObject().put("nome","Gamer Clássico"),()->{}));}catch(Exception e){throw new AssertionError(e);}});
   getInstrumentation().waitForIdleSync();android.util.Log.i("BatVisual","conceito: cabeçalho");
   final org.json.JSONObject conceptHero=HomeHero.pick(conceptGames);
   getInstrumentation().runOnMainSync(()->conceptHome[0].addView(HomeHero.create(activity,conceptHero,()->{},()->{})));
   getInstrumentation().waitForIdleSync();android.util.Log.i("BatVisual","conceito: destaque");
   getInstrumentation().runOnMainSync(()->conceptHome[0].addView(HomeContinue.strip(activity,HomeContinue.games(conceptGames,conceptHero,8),g->{},()->{})));
   getInstrumentation().waitForIdleSync();android.util.Log.i("BatVisual","conceito: capas");
   getInstrumentation().runOnMainSync(()->{PlayRhythm.Progress goal=new PlayRhythm.Progress();goal.year=2027;goal.done=14;goal.finishGoal=40;goal.finishPct=35;conceptHome[0].addView(HomeContinue.goal(activity,goal));});
   getInstrumentation().waitForIdleSync();android.util.Log.i("BatVisual","conceito: meta");
   getInstrumentation().waitForIdleSync();capture(activity,"inicio-conceito-android");
   getInstrumentation().runOnMainSync(()->{AchievementsView view=new AchievementsView(activity,conceptGames);view.setBackgroundColor(NativeTheme.backgroundEnd(activity));activity.setContentView(view);});
   getInstrumentation().waitForIdleSync();capture(activity,"conquistas-android");
   getInstrumentation().runOnMainSync(()->{try{org.json.JSONObject me=new org.json.JSONObject().put("nome","Gamer Clássico").put("slug","gamerclassico").put("status_personalizado","online").put("bio","Caçador de platinas e fã de metroidvania.").put("jogos_destaque",new org.json.JSONArray().put("Hollow Knight: Silksong").put("Celeste").put("Elden Ring")).put("conquistas_destaque",new org.json.JSONArray().put("0"));NativeProfileView view=new NativeProfileView(activity,me,conceptGames);view.setBackground(NativeTheme.background(activity));activity.setContentView(view);}catch(Exception e){throw new AssertionError(e);}});
   getInstrumentation().waitForIdleSync();capture(activity,"perfil-android");
   final AccountDataView[] library=new AccountDataView[1];
   getInstrumentation().runOnMainSync(()->{library[0]=new AccountDataView(activity,false,0);library[0].setBackgroundColor(NativeTheme.backgroundEnd(activity));activity.setContentView(library[0]);});
   final boolean[] libraryLoading={true};long libraryDeadline=android.os.SystemClock.uptimeMillis()+5000;
   while(libraryLoading[0]&&android.os.SystemClock.uptimeMillis()<libraryDeadline){getInstrumentation().waitForIdleSync();getInstrumentation().runOnMainSync(()->{try{java.lang.reflect.Field f=AccountDataView.class.getDeclaredField("loading");f.setAccessible(true);libraryLoading[0]=f.getBoolean(library[0]);}catch(Exception e){throw new AssertionError(e);}});if(libraryLoading[0])Thread.sleep(20);}
   getInstrumentation().runOnMainSync(()->{try{
    String fresh=new java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'",java.util.Locale.ROOT){{setTimeZone(java.util.TimeZone.getTimeZone("UTC"));}}.format(new java.util.Date());
    org.json.JSONArray rows=new org.json.JSONArray(conceptGames.toString());rows.put(new org.json.JSONObject().put("id","c-novo").put("nome","Blue Prince").put("categoria","jogos").put("status","📌 Backlog").put("plataforma","PC").put("created_at",fresh));
    for(String name:new String[]{"all","loaded","loading","loadError"}){java.lang.reflect.Field f=AccountDataView.class.getDeclaredField(name);f.setAccessible(true);f.set(library[0],name.equals("all")?rows:name.equals("loaded")?Boolean.TRUE:name.equals("loading")?Boolean.FALSE:"");}
    for(String name:new String[]{"feedback","currentSteam","overview"}){java.lang.reflect.Field f=AccountDataView.class.getDeclaredField(name);f.setAccessible(true);((LinearLayout)f.get(library[0])).removeAllViews();}
    for(String method:new String[]{"rebuildFilters","render"}){java.lang.reflect.Method m=AccountDataView.class.getDeclaredMethod(method);m.setAccessible(true);m.invoke(library[0]);}
    assertNotNull(library[0].findViewWithTag("library-badge"));assertNotNull(library[0].findViewWithTag("library-add"));
   }catch(Exception e){throw new AssertionError(e);}});
   getInstrumentation().waitForIdleSync();android.util.Log.i("BatVisual","conceito: biblioteca");capture(activity,"biblioteca-android");
   getInstrumentation().runOnMainSync(()->{SessionPreferences.get(activity).edit().putBoolean("authenticated",false).apply();HomeView nav=new HomeView(activity);activity.setContentView(nav);nav.navigate(14);});
   getInstrumentation().waitForIdleSync();capture(activity,"abas-android");
  } finally { MobileArtworkLoader.previewOffline=false;getInstrumentation().runOnMainSync(activity::finish); }
 }
 private void capture(Activity activity,String name) throws Exception {capture(activity.findViewById(android.R.id.content),name);}
 private void capture(View content,String name) throws Exception {
  android.util.Log.i("BatVisual","capturando "+name+" "+content.getWidth()+"x"+content.getHeight());
  // Capture the app view itself; emulator launcher/system dialogs are separate windows.
  final Bitmap[] pixels=new Bitmap[1];
  getInstrumentation().runOnMainSync(()->{
   pixels[0]=Bitmap.createBitmap(content.getWidth(),content.getHeight(),Bitmap.Config.ARGB_8888);
   content.draw(new android.graphics.Canvas(pixels[0]));
  });
  Bitmap image=pixels[0];assertNotNull(image);
  File directory=new File(getInstrumentation().getTargetContext().getFilesDir(),"mobile-previews");assertTrue(directory.isDirectory()||directory.mkdirs());
  try(FileOutputStream out=new FileOutputStream(new File(directory,name+".png"))){assertTrue(image.compress(Bitmap.CompressFormat.PNG,100,out));}finally{image.recycle();}
 }}
