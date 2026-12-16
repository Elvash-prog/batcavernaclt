package dev.gamersclt.batcaverna.nativeapp;
import org.json.JSONArray;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;
@RunWith(RobolectricTestRunner.class) @Config(sdk={35},manifest=Config.NONE)
public class AchievementHuntTest {
 @Test public void groupsGamesByAchievementProgress() throws Exception {
  JSONArray games=new JSONArray("[{\"nome\":\"Celeste\",\"categoria\":\"jogos\",\"conquistas\":100,\"updated_at\":\"2026-12-01\"},{\"nome\":\"Hades\",\"categoria\":\"jogos\",\"conquistas\":\"80.50\"},{\"nome\":\"Ori\",\"categoria\":\"jogos\",\"conquistas\":92},{\"nome\":\"Tunic\",\"categoria\":\"jogos\",\"conquistas\":30},{\"nome\":\"Novo\",\"categoria\":\"jogos\",\"conquistas\":0},{\"nome\":\"Sem Steam\",\"categoria\":\"jogos\",\"conquistas\":null},{\"nome\":\"Duna\",\"categoria\":\"filmes\",\"conquistas\":50}]");
  AchievementHunt.Groups g=AchievementHunt.group(games);
  assertEquals(5,g.tracked);assertEquals(1,g.done.size());assertEquals(1,g.untouched);
  assertEquals("Ori",g.near.get(0).optString("nome"));assertEquals("Hades",g.near.get(1).optString("nome"));
  assertEquals("Tunic",g.progress.get(0).optString("nome"));
  assertEquals(61,g.average);
  assertEquals("80,5%",AchievementHunt.label(80.5));assertEquals("100%",AchievementHunt.label(100));assertEquals("30%",AchievementHunt.label(30));
  assertEquals(0,AchievementHunt.group(new JSONArray()).tracked);
 }
}
