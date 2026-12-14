package dev.gamersclt.batcaverna.nativeapp;
import org.json.*;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;
@RunWith(RobolectricTestRunner.class) @Config(sdk={23,35},manifest=Config.NONE)
public class FriendChallengesTest {
 private static final long NOW=FriendChallenges.parse("2026-12-14T12:00:00Z");
 @Test public void parsesServerTimestamps(){
  assertEquals(NOW,FriendChallenges.parse("2026-12-14T09:00:00.123456-03:00"));
  assertEquals(NOW,FriendChallenges.parse("2026-12-14T12:00:00+00:00"));
  assertEquals(0,FriendChallenges.parse("null"));
 }
 @Test public void timeLeftUsesDaysThenHours(){
  assertEquals("3 dias restantes",FriendChallenges.timeLeft("2026-12-17T12:00:00Z",NOW));
  assertEquals("3 h restantes",FriendChallenges.timeLeft("2026-12-14T15:00:00Z",NOW));
  assertEquals("Prazo encerrado",FriendChallenges.timeLeft("2026-12-13T12:00:00Z",NOW));
 }
 @Test public void pendingAndFinishedTexts()throws Exception{
  JSONObject base=new JSONObject().put("kind","finish").put("target",3).put("label","zerar 3 jogos em 30 dias").put("status","pending").put("friend_profile",new JSONObject().put("nome","Ana"));
  FriendChallenges.Display received=FriendChallenges.describe(new JSONObject(base.toString()).put("role","opponent"),NOW);
  assertEquals("Ana desafiou você",received.status);assertEquals("Zerar 3 jogos em 30 dias",received.title);assertEquals(2,received.actions.size());assertFalse(received.scored);
  FriendChallenges.Display sent=FriendChallenges.describe(new JSONObject(base.toString()).put("role","creator"),NOW);
  assertEquals("Aguardando Ana aceitar",sent.status);assertEquals("cancel",sent.actions.get(0));
  FriendChallenges.Display won=FriendChallenges.describe(new JSONObject(base.toString()).put("status","finished").put("result","won").put("me",3).put("friend",1),NOW);
  assertEquals("Você venceu! 🏆",won.status);assertEquals(100,won.mePct);assertEquals(33,won.themPct);
 }
 @Test public void hoursScoreUsesDecimalComma()throws Exception{
  FriendChallenges.Display d=FriendChallenges.describe(new JSONObject().put("kind","hours").put("target",10).put("status","active").put("role","creator").put("me",2.5).put("friend",12).put("ends_at","2026-12-20T12:00:00Z"),NOW);
  assertEquals("2,5 h",d.me);assertEquals("12 h",d.them);assertEquals(25,d.mePct);assertEquals(100,d.themPct);assertEquals("giveup",d.actions.get(0));
 }
 @Test public void widgetLines()throws Exception{
  JSONObject s=new JSONObject().put("year",2026).put("finished",12).put("goal",24).put("week_hours",3.4).put("queue",new JSONArray().put("Control").put("Hades II")).put("pending",1);
  RhythmWidget.Lines l=RhythmWidget.lines(s);
  assertEquals("SEU RITMO EM 2026",l.title);assertEquals("12 de 24 zerados",l.goal);assertEquals("12",l.big);assertEquals("de 24 zerados",l.unit);assertEquals("12 faltam para a meta",l.badge);assertEquals(50,l.percent);assertEquals("A seguir: Control · Hades II",l.queue);assertEquals("3.4 h nesta semana".replace('.',','),l.hours);
  assertTrue(l.challenge.contains("1 desafio esperando"));
  RhythmWidget.Lines empty=RhythmWidget.lines(new JSONObject().put("year",2026).put("finished",1).put("goal",JSONObject.NULL));
  assertEquals("1 jogo zerado no ano",empty.goal);assertEquals("jogo zerado no ano",empty.unit);assertEquals("",empty.badge);assertEquals(-1,empty.percent);assertEquals("",empty.challenge);
 }
}
