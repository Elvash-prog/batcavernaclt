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
