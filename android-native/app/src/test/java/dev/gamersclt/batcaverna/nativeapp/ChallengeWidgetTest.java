package dev.gamersclt.batcaverna.nativeapp;

import org.json.*;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk={23,35},manifest=Config.NONE)
public class ChallengeWidgetTest {
 private static final long NOW=1765720800000L; // 2025-12-14T14:00:00Z
 private static JSONObject ch(String status,String role)throws JSONException{
  return new JSONObject().put("status",status).put("role",role).put("kind","finish").put("target",4).put("me",1).put("friend",2).put("label","zerar 4 jogos em 14 dias")
   .put("friend_profile",new JSONObject().put("nome","Ana")).put("ends_at","2025-12-20T14:00:00Z");
 }
 @Test public void activeChallengeComesFirstWithBothScores()throws Exception{
  JSONArray list=new JSONArray().put(ch("pending","opponent")).put(ch("active","creator")).put(ch("active","creator"));
  ChallengeWidget.Lines l=ChallengeWidget.lines(list,NOW);
  assertFalse(l.empty);assertTrue(l.scored);assertEquals("DESAFIO · VS ANA",l.label);assertEquals("Zerar 4 jogos em 14 dias",l.title);
  assertEquals("1",l.me);assertEquals("2",l.them);assertEquals(25,l.mePct);assertEquals(50,l.themPct);assertEquals("Ana",l.friend);
  assertEquals("+1 desafio ativo",l.footer);assertTrue(l.status.contains("dias"));
 }
 @Test public void pendingAndEmptyStates()throws Exception{
  ChallengeWidget.Lines p=ChallengeWidget.lines(new JSONArray().put(ch("pending","opponent")),NOW);
  assertEquals("DESAFIO PENDENTE",p.label);assertFalse(p.scored);assertEquals("Toque para aceitar ou recusar",p.footer);assertEquals("Ana desafiou você",p.status);
  ChallengeWidget.Lines none=ChallengeWidget.lines(new JSONArray().put(ch("declined","creator")),NOW);
  assertTrue(none.empty);assertEquals("Nenhum desafio ativo",none.title);
 }
}
