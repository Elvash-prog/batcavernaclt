package dev.gamersclt.batcaverna.nativeapp;
import org.json.*;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;
@RunWith(RobolectricTestRunner.class) @Config(sdk={35},manifest=Config.NONE)
public class UpdateWatchTest {
 @Test public void picksHighestPublishedAndroidRelease()throws Exception{
  JSONArray r=new JSONArray()
   .put(new JSONObject().put("tag_name","desktop-v9.9.9"))
   .put(new JSONObject().put("tag_name","android-v2.3.10"))
   .put(new JSONObject().put("tag_name","android-v2.3.9"))
   .put(new JSONObject().put("tag_name","android-v3.0.0").put("draft",true))
   .put(new JSONObject().put("tag_name","android-v2.4.0").put("prerelease",true));
  assertEquals("2.3.10",UpdateWatch.latest(r));
  assertTrue(UpdateWatch.version("2.3.10")>UpdateWatch.version("2.3.9"));
  assertEquals(-1,UpdateWatch.version("2.3"));
  assertNull(UpdateWatch.latest(new JSONArray()));
 }
}
