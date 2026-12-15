package dev.gamersclt.batcaverna.nativeapp;
import android.app.Activity;
import android.graphics.Bitmap;
import org.json.*;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.Config;
import java.util.*;
import static org.junit.Assert.*;
@RunWith(RobolectricTestRunner.class) @Config(sdk={23,35},manifest=Config.NONE)
public class RetrospectiveTest {
 private static JSONObject game(String nome,String status,String data,Object horas,String nota)throws JSONException{return new JSONObject().put("nome",nome).put("categoria","jogos").put("status",status).put("data",data).put("horas",horas).put("nota",nota).put("generos","RPG • Ação").put("plataforma","💻 PC");}
 @Test public void socialChapterKeepsOnlyWhatHappened()throws JSONException{
  JSONObject j=new JSONObject().put("reactions_received",12).put("top_emoji","🔥").put("reactions_given",1).put("new_friends",0).put("challenges",3).put("challenge_wins",2).put("club_rounds",0).put("partner",new JSONObject().put("nome","Ana").put("avatar_url",JSONObject.NULL));
  Retrospective.Social s=Retrospective.social(j);
  assertEquals(3,s.stats.size());assertEquals("12 🔥",s.stats.get(0)[0]);assertEquals("reações recebidas",s.stats.get(0)[1]);assertEquals("reação enviada",s.stats.get(1)[1]);assertEquals("2 de 3",s.stats.get(2)[0]);
  assertEquals("Ana",s.partner);assertEquals("",s.partnerAvatar);
  assertEquals("🔥 12 reações · ⚔ 2 desafios vencidos · 🤝 Ana",Retrospective.socialLine(s));
  assertTrue(Retrospective.social(new JSONObject().put("reactions_received",0).put("top_emoji",JSONObject.NULL)).isEmpty());
  assertEquals("",Retrospective.socialLine(null));
 }
 @Test public void onlyDecemberShowsTheRetrospective(){Calendar c=Calendar.getInstance();c.set(2026,Calendar.DECEMBER,1);assertTrue(Retrospective.available(c.getTimeInMillis()));c.set(2026,Calendar.NOVEMBER,30);assertFalse(Retrospective.available(c.getTimeInMillis()));}
 @Test public void ratingsBecomeComparableScores(){assertEquals(6,Retrospective.score("💎 Lenda (GOTY)"),0);assertEquals(4.5,Retrospective.score("⭐⭐⭐⭐½ Excelente"),0);assertEquals(4.5,Retrospective.score("❤️ Excelente"),0);assertEquals(0,Retrospective.score("Sem avaliação"),0);}
 @Test public void yearSummaryUsesStatusDatesHoursAndRatings()throws JSONException{
  JSONArray rows=new JSONArray().put(game("A","✅ Zerado","2026-03-10",40,"⭐⭐⭐⭐ Muito bom")).put(game("B","🏆 100% (Platina)","2026-03-22","80,5","💎 Lenda (GOTY)")).put(game("D","✅ Zerado","2025-12-30",99,""))
   .put(new JSONObject().put("nome","C").put("categoria","jogos").put("status","🎮 Em Progresso").put("inicio","2026-07-01").put("horas",12))
   .put(new JSONObject().put("nome","F").put("categoria","filmes").put("status","✅ Assistido").put("data","2026-02-01"));
  Retrospective.Summary s=Retrospective.compute(rows,2026);
  assertEquals(1,s.finished);assertEquals(1,s.platinum);assertEquals(1,s.started);assertEquals(121,Math.round(s.hours));assertEquals(1,s.media);
  assertEquals("B",s.mostPlayed.get(0).optString("nome"));assertEquals("A",s.completed.get(0).optString("nome"));assertEquals("B",s.bestRated.get(0).optString("nome"));
  assertEquals("B",s.longest.optString("nome"));assertEquals("RPG",s.genre);assertEquals("PC",s.platform);assertEquals("Março",s.busiestMonth);
 }
 @Test public void shareCardIsStoryFormatAndDrawsWithoutCovers()throws JSONException{Activity a=Robolectric.buildActivity(Activity.class).setup().get();Retrospective.Summary s=Retrospective.compute(new JSONArray().put(game("A","✅ Zerado","2026-03-10",40,"")),2026);Bitmap b=Retrospective.card(a,s,new HashMap<>());assertEquals(1620,b.getWidth());assertEquals(2880,b.getHeight());a.finish();}
 @Test public void onlineGamesStayOutOfHoursAndMostPlayed()throws JSONException{
  JSONArray rows=new JSONArray().put(game("Warspear Online","✅ Zerado","2026-05-01",1197,"").put("generos","RPG • Massively Multiplayer")).put(game("Guild Wars 2","✅ Zerado","2026-06-01",432,"").put("generos","MMORPG")).put(game("Elden Ring","✅ Zerado","2026-04-01",200,"").put("generos","RPG"));
  Retrospective.Summary s=Retrospective.compute(rows,2026);assertEquals(200,Math.round(s.hours));assertEquals(1,s.mostPlayed.size());assertEquals("Elden Ring",s.mostPlayed.get(0).optString("nome"));assertEquals("Elden Ring",s.longest.optString("nome"));assertEquals(3,s.finished);
 }
 @Test public void finishedWithoutCompletionDateIsNotCountedInTheYear()throws JSONException{
  JSONArray rows=new JSONArray().put(game("Com data","✅ Zerado","2026-02-01",10,"")).put(new JSONObject().put("nome","Sem data").put("categoria","jogos").put("status","✅ Zerado").put("updated_at","2026-11-01T00:00:00Z").put("horas",99));
  Retrospective.Summary s=Retrospective.compute(rows,2026);assertEquals(1,s.finished);assertEquals(1,s.completed.size());assertEquals(10,Math.round(s.hours));
 }
}
