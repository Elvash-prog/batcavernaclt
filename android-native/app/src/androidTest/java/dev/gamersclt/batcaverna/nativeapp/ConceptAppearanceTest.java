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

/** Telas do visual 3.0 (Início, Conquistas, Perfil, barra de abas), num processo novo do app:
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
