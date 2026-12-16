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
}
