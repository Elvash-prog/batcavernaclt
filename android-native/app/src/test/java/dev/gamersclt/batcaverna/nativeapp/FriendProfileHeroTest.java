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
public class FriendProfileHeroTest {
 private static JSONObject g(String nome,String status,String data,String updated,double horas)throws JSONException{
  return new JSONObject().put("nome",nome).put("categoria","jogos").put("status",status).put("data",data==null?JSONObject.NULL:data).put("updated_at",updated).put("horas",horas);
 }
 @Test public void heroPicksCurrentGameRecentFinishesAndTotals()throws Exception{
  JSONArray lib=new JSONArray()
   .put(g("Velho","🎮 Em Progresso",null,"2026-01-01T00:00:00Z",3))
   .put(g("Atual","🎮 Em Progresso",null,"2026-12-10T00:00:00Z",5.5))
   .put(g("Hades","✅ Zerado","2026-03-01","2026-03-01T00:00:00Z",30))
   .put(g("Celeste","🏆 100% (Platina)","2026-11-20","2026-11-20T00:00:00Z",20))
   .put(g("Fila","📌 Backlog",null,"2026-12-12T00:00:00Z",0))
   .put(new JSONObject().put("nome","Duna").put("categoria","filmes").put("status","✅ Assistido"));
  assertEquals("Atual",FriendProfileHero.nowPlaying(lib).optString("nome"));
  List<JSONObject> done=FriendProfileHero.recentDone(lib,10);
  assertEquals(2,done.size());assertEquals("Celeste",done.get(0).optString("nome"));assertEquals("Hades",done.get(1).optString("nome"));
  assertArrayEquals(new long[]{5,2,1,59,1},FriendProfileHero.stats(lib));
  assertNull(FriendProfileHero.nowPlaying(new JSONArray()));
 }
}
