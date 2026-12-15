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
 @Test public void queueKeepsSavedOrderAndMovesOneStep()throws Exception{
  List<JSONObject> q=PlayRhythm.queueItems(games(),new JSONArray().put(6).put(4).put(99));
  assertEquals(Arrays.asList("F","D"),names(q));
  assertEquals(Arrays.asList("1","3","2"),PlayRhythm.move(Arrays.asList("1","2","3"),"3",-1));
  assertEquals(Arrays.asList("1","2","3"),PlayRhythm.move(Arrays.asList("1","2","3"),"1",-1));
 }
 @Test public void comparisonCountsFinishesFirstsAndHours()throws Exception{
  JSONArray common=new JSONArray()
   .put(new JSONObject().put("nome","A").put("me",new JSONObject().put("status","✅ Zerado").put("data","2025-01-01").put("horas",30)).put("friend",new JSONObject().put("status","🏆 100% (Platina)").put("data","2026-01-01").put("horas",50)))
   .put(new JSONObject().put("nome","B").put("me",new JSONObject().put("status","📌 Backlog")).put("friend",new JSONObject().put("status","✅ Zerado").put("data","2024-05-05").put("horas",10)))
   .put(new JSONObject().put("nome","C").put("me",new JSONObject().put("status","✅ Zerado").put("data","2026-03-01").put("horas",12)).put("friend",new JSONObject().put("status","✅ Zerado").put("data","2025-03-01").put("horas",12)));
  PlayRhythm.Comparison r=PlayRhythm.compareStats(common);
  assertEquals(3,r.total);assertEquals(2,r.meDone);assertEquals(3,r.friendDone);assertEquals(1,r.meFirst);assertEquals(1,r.friendFirst);assertEquals(0,r.meMoreHours);assertEquals(2,r.friendMoreHours);
  assertEquals("Zerado · 30 h · 01/01/25",PlayRhythm.side(common.getJSONObject(0).getJSONObject("me")));
 }
 @Test public void yearTurnSummarizesLastYearAndSuggestsGoalOnlyInJanuary() throws Exception {
  org.json.JSONArray games=new org.json.JSONArray("[{\"status\":\"✅ Zerado\",\"data\":\"2026-03-01\"},{\"status\":\"🏆 100% (Platina)\",\"data\":\"2026-11-01\"},{\"status\":\"✅ Zerado\",\"data\":\"2027-01-02\"},{\"status\":\"📌 Backlog\"}]");
  java.util.Calendar jan=java.util.Calendar.getInstance();jan.set(2027,java.util.Calendar.JANUARY,5);
  PlayRhythm.Turn t=PlayRhythm.turn(games,new org.json.JSONObject("{\"year\":2026,\"finish_goal\":2}"),new org.json.JSONObject("{\"2026\":{\"hours\":120.4}}"),jan);
  assertEquals(2027,t.year);assertEquals(2026,t.prev);assertEquals(2,t.done);assertEquals(2,t.prevGoal);assertTrue(t.hit);assertEquals(120,t.hours);assertEquals(3,t.suggestion);
  assertNull(PlayRhythm.turn(games,new org.json.JSONObject("{\"year\":2027,\"finish_goal\":5}"),null,jan));
  java.util.Calendar feb=java.util.Calendar.getInstance();feb.set(2027,java.util.Calendar.FEBRUARY,1);assertNull(PlayRhythm.turn(games,null,null,feb));
  assertEquals(12,PlayRhythm.turn(new org.json.JSONArray(),null,null,jan).suggestion);
 }
}
