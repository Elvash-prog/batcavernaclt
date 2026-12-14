package dev.gamersclt.batcaverna.nativeapp;
import org.json.*;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;
@RunWith(RobolectricTestRunner.class) @Config(sdk={23,35},manifest=Config.NONE)
public class GameFeedReactionsTest {
 @Test public void reactionsCountAndMine()throws Exception{
  JSONObject row=new JSONObject().put("reactions",new JSONObject().put("🔥",2).put("❤️",1)).put("my_reaction","🔥");
  assertEquals(2,GameFeedModel.count(row,"🔥"));assertEquals(0,GameFeedModel.count(row,"👏"));assertEquals("🔥",GameFeedModel.mine(row));
 }
 @Test public void legacyLikeCountsAsHeart()throws Exception{
  JSONObject row=new JSONObject().put("liked",true).put("like_count",3);
  assertEquals(3,GameFeedModel.count(row,"❤️"));assertEquals("❤️",GameFeedModel.mine(row));
 }
 @Test public void achievementsAreHighlighted()throws Exception{
  assertEquals("platinum",GameFeedModel.highlight(new JSONObject().put("status","🏆 100% (Platina)")));
  assertEquals("finished",GameFeedModel.highlight(new JSONObject().put("status","✅ Zerado")));
  assertEquals("",GameFeedModel.highlight(new JSONObject().put("status","📌 Backlog")));
 }
}
