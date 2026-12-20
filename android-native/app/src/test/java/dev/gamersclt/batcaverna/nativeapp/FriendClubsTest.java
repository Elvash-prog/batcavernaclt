package dev.gamersclt.batcaverna.nativeapp;

import org.json.*;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import java.util.List;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk={23,35},manifest=Config.NONE)
public class FriendClubsTest {
 @Test public void stagesFollowLibraryStatus()throws Exception{
  assertEquals("missing",FriendClubs.stage(new JSONObject().put("has",false)));
  assertEquals("platinum",FriendClubs.stage(new JSONObject().put("has",true).put("status","🏆 100% (Platina)")));
  assertEquals("finished",FriendClubs.stage(new JSONObject().put("has",true).put("status","✅ Zerado")));
  assertEquals("playing",FriendClubs.stage(new JSONObject().put("has",true).put("status","🎮 Em Progresso")));
  assertEquals("library",FriendClubs.stage(new JSONObject().put("has",true).put("status","📌 Backlog")));
  assertEquals("Ainda não tem",FriendClubs.stageLabel(new JSONObject()));
 }
 @Test public void datesAndRankingAreReadable()throws Exception{
  assertEquals("Dezembro",FriendClubs.monthLabel("2026-12"));
  assertEquals("08/12",FriendClubs.shortDate("2026-12-08"));
  List<JSONObject> r=FriendClubs.ranked(new JSONArray("[{\"id\":\"a\",\"votes\":1},{\"id\":\"b\",\"votes\":2},{\"id\":\"c\",\"votes\":2}]"));
  assertEquals("b",r.get(0).optString("id"));assertEquals("c",r.get(1).optString("id"));assertEquals("a",r.get(2).optString("id"));
  int[] s=FriendClubs.summary(new JSONArray("[{\"has\":true,\"status\":\"Jogando\"},{\"has\":true,\"status\":\"Zerado\"},{\"has\":false}]"));
  assertArrayEquals(new int[]{3,2,1,1},s);
 }
 @Test public void countdownAndLeaderAreFriendly()throws Exception{
  java.util.Calendar now=java.util.Calendar.getInstance();now.clear();now.set(2026,11,5,15,0);
  assertEquals("Faltam 3 dias",FriendClubs.deadlineText("2026-12-08",now));
  assertEquals("Falta 1 dia",FriendClubs.deadlineText("2026-12-06",now));
  assertEquals("Termina hoje",FriendClubs.deadlineText("2026-12-05",now));
  assertEquals("",FriendClubs.deadlineText("",now));
  List<JSONObject> r=FriendClubs.ranked(new JSONArray("[{\"votes\":2},{\"votes\":1}]"));
  assertEquals("👑",FriendClubs.rankLabel(r,0));assertEquals("2º",FriendClubs.rankLabel(r,1));
  List<JSONObject> tie=FriendClubs.ranked(new JSONArray("[{\"votes\":1},{\"votes\":1}]"));
  assertEquals("1º",FriendClubs.rankLabel(tie,0));
 }
 @Test public void hoursReadLikeAClock(){
  assertEquals("2h 40min",FriendClubs.hoursText(2.6666667));assertEquals("15min",FriendClubs.hoursText(0.25));
  assertEquals("12h",FriendClubs.hoursText(12));assertEquals("150h",FriendClubs.hoursText(150.4));assertEquals("",FriendClubs.hoursText(0));
 }
 @Test public void monthGamesFallBackToWinnerFromOlderServers()throws Exception{
  JSONObject old=new JSONObject().put("winner",new JSONObject().put("nome","Hades")).put("progress",new JSONArray().put(new JSONObject().put("has",true)));
  List<JSONObject> g=FriendClubs.games(old);assertEquals(1,g.size());assertEquals("Hades",g.get(0).getJSONObject("titulo").getString("nome"));assertEquals(1,g.get(0).getJSONArray("progress").length());
  JSONObject now=new JSONObject().put("games",new JSONArray().put(new JSONObject().put("round",1)).put(new JSONObject().put("round",2))).put("winner",new JSONObject().put("nome","Celeste"));
  assertEquals(2,FriendClubs.games(now).size());assertTrue(FriendClubs.games(new JSONObject()).isEmpty());
 }
 @Test public void awardNames()throws Exception{
  assertEquals("Primeiro a zerar",FriendClubs.awardLabel("first"));assertEquals("Zerou e platinou",FriendClubs.awardLabel("platinum"));assertEquals("Mais zerados do mês",FriendClubs.awardLabel("top"));
  assertEquals("1 jogo zerado",FriendClubs.plural(1,"jogo zerado","jogos zerados"));assertEquals("3 jogos zerados",FriendClubs.plural(3,"jogo zerado","jogos zerados"));
  assertEquals(2,ClubAwardsCard.total(new JSONObject().put("totals",new JSONObject().put("first",2)),"first"));assertEquals(0,ClubAwardsCard.total(null,"top"));
 }
}
