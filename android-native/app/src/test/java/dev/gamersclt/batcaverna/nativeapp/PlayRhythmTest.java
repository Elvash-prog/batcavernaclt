package dev.gamersclt.batcaverna.nativeapp;
import org.json.*;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import java.util.*;
import static org.junit.Assert.*;
@RunWith(RobolectricTestRunner.class) @Config(sdk={23,35},manifest=Config.NONE)
public class PlayRhythmTest {
 private static JSONArray games()throws JSONException{return new JSONArray()
  .put(new JSONObject().put("id",1).put("nome","A").put("status","✅ Zerado").put("data","2026-02-01"))
  .put(new JSONObject().put("id",2).put("nome","B").put("status","🏆 100% (Platina)").put("data","2026-06-01"))
  .put(new JSONObject().put("id",3).put("nome","C").put("status","✅ Zerado").put("data","2025-06-01"))
  .put(new JSONObject().put("id",4).put("nome","D").put("status","📌 Backlog").put("generos",new JSONArray().put("RPG").put("Ação")).put("plataforma","💻 PC").put("tempo_est",60))
  .put(new JSONObject().put("id",5).put("nome","E").put("status","📌 Backlog").put("generos",new JSONArray().put("Plataforma")).put("plataforma","🎮 PlayStation 5").put("tempo_est",8))
  .put(new JSONObject().put("id",6).put("nome","F").put("status","📌 Backlog").put("generos","RPG").put("plataforma","💻 PC"))
  .put(new JSONObject().put("id",7).put("nome","G").put("status","🎮 Em Progresso").put("generos","RPG").put("plataforma","💻 PC"));}
 private static List<String> names(List<JSONObject> rows){List<String> out=new ArrayList<>();for(JSONObject r:rows)out.add(r.optString("nome"));return out;}
 @Test public void goalsCountYearFinishesAndBacklog()throws Exception{
  PlayRhythm.Progress p=PlayRhythm.progress(games(),new JSONObject().put("year",2026).put("finish_goal",4).put("backlog_goal",1),2026);
  assertEquals(2,p.done);assertEquals(4,p.finishGoal);assertEquals(50,p.finishPct);assertEquals(3,p.backlog);assertEquals(Integer.valueOf(1),p.backlogGoal);assertEquals(2,p.backlogLeft);
  PlayRhythm.Progress old=PlayRhythm.progress(games(),new JSONObject().put("year",2025).put("finish_goal",10).put("backlog_goal",JSONObject.NULL),2026);
  assertEquals(0,old.finishGoal);assertNull(old.backlogGoal);
 }
 @Test public void raffleUsesBacklogAndFilters()throws Exception{
  JSONArray g=games();
  assertEquals(Arrays.asList("PC","PlayStation 5"),PlayRhythm.options(g,false));assertEquals("RPG",PlayRhythm.options(g,true).get(0));
  assertEquals(Arrays.asList("D","F"),names(PlayRhythm.candidates(g,"RPG","","")));
  assertEquals(Collections.singletonList("E"),names(PlayRhythm.candidates(g,"","","curto")));
  assertEquals(Collections.singletonList("D"),names(PlayRhythm.candidates(g,"","PC","longo")));
  assertNull(PlayRhythm.raffle(PlayRhythm.candidates(g,"Terror","",""),new Random(1),null));
  List<JSONObject> rpg=PlayRhythm.candidates(g,"RPG","","");assertEquals("F",PlayRhythm.raffle(rpg,new Random(1),rpg.get(0)).optString("nome"));
  assertEquals("1,5 h",PlayRhythm.fmt(1.5));assertEquals("2 h",PlayRhythm.fmt(2));assertEquals("43 h",PlayRhythm.fmt(43.4));
 }
}
