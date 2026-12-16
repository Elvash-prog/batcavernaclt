package dev.gamersclt.batcaverna.nativeapp;

import org.json.*;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class) @Config(sdk=35,manifest=Config.NONE)
public class HomeHeroTest {
 @Test public void prefersTheGameBeingPlayedAndDescribesProgress()throws Exception{
  JSONArray games=new JSONArray()
   .put(new JSONObject().put("nome","Biped").put("categoria","jogos").put("status","📌 Backlog"))
   .put(new JSONObject().put("nome","CONTROL Resonant").put("categoria","jogos").put("status","🎮 Em Progresso").put("horas",12).put("conquistas",71.4).put("plataforma","💻 PC"));
  JSONObject hero=HomeHero.pick(games);
  assertEquals("CONTROL Resonant",hero.optString("nome"));
  assertEquals("12h jogadas · 71,4% das conquistas · PC",HomeHero.stats(hero));
  assertEquals("Biped",HomeHero.pick(new JSONArray().put(games.get(0))).optString("nome"));
  assertNull(HomeHero.pick(new JSONArray()));
 }
 @Test public void continueStripSkipsTheHeroAndMovies()throws Exception{
  JSONObject hero=new JSONObject().put("id","1").put("nome","Hero").put("categoria","jogos");
  JSONArray rows=new JSONArray().put(hero).put(new JSONObject().put("id","2").put("nome","Filme").put("categoria","filmes")).put(new JSONObject().put("id","3").put("nome","Hades").put("categoria","jogos").put("conquistas",80)).put(new JSONObject().put("id","4").put("nome","Celeste").put("categoria","jogos").put("horas",3));
  java.util.List<JSONObject> list=HomeContinue.games(rows,hero,8);
  assertEquals(2,list.size());assertEquals("Hades",list.get(0).optString("nome"));
  assertEquals("80% · quase lá",HomeContinue.caption(list.get(0)));assertEquals("3h jogadas",HomeContinue.caption(list.get(1)));
  assertEquals(1,HomeContinue.games(rows,hero,1).size());
 }
 @Test public void goalCardDescribesTheYear(){
  android.content.Context c=org.robolectric.RuntimeEnvironment.getApplication();PlayRhythm.Progress p=new PlayRhythm.Progress();p.year=2027;p.done=14;p.finishGoal=40;p.finishPct=35;
  android.view.View card=HomeContinue.goal(c,p);assertEquals("14 de 40 jogos zerados",card.getContentDescription().toString());
  assertEquals("Defina sua meta do ano",HomeContinue.goal(c,null).getContentDescription().toString());
 }
}
