package dev.gamersclt.batcaverna.nativeapp;
import static org.junit.Assert.*;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
@RunWith(RobolectricTestRunner.class)
@Config(sdk=35,manifest=Config.NONE)
public class SocialOverviewTest {
 private static JSONObject meta(String status,String game,long at)throws Exception{return new JSONObject().put("phx_ref",status+game).put("status",status).put("jogo",game).put("jogo_fonte","pc").put("online_at",at);}
 @Test public void onlineStripKeepsOnlyVisibleFriendsWithTheirGame()throws Exception{
  long now=1_000_000L;
  JSONArray friends=new JSONArray()
   .put(new JSONObject().put("id","a").put("nome","Lucas"))
   .put(new JSONObject().put("id","b").put("nome","Bia"))
   .put(new JSONObject().put("id","c").put("nome","Rafa"))
   .put(new JSONObject().put("id","d").put("nome","Perfil indisponível").put("unavailable",true));
  JSONObject peers=new JSONObject()
   .put("a",new JSONObject().put("metas",new JSONArray().put(meta("online","Forza Horizon 6",now))))
   .put("b",new JSONObject().put("metas",new JSONArray().put(meta("invisivel","",now))))
   .put("d",new JSONObject().put("metas",new JSONArray().put(meta("online","",now))));
  List<SocialOverviewView.Online> list=SocialOverviewView.online(friends,peers,now);
  assertEquals(1,list.size());assertEquals("Lucas",list.get(0).name);assertTrue(list.get(0).activity.contains("Forza Horizon 6"));
  assertTrue(SocialOverviewView.online(null,peers,now).isEmpty());
 }
 @Test public void avatarInitialsAreSafe(){assertEquals("L",SocialOverviewView.initial("lucas"));assertEquals("?",SocialOverviewView.initial("  "));assertEquals("?",SocialOverviewView.initial(null));}
}
