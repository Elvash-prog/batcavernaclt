package dev.gamersclt.batcaverna.nativeapp;

import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class) @Config(sdk=35,manifest=Config.NONE)
public class SteamArtChoiceTest {
 private static final String POSTER="https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/326360/479648ab/library_600x900.jpg";
 private static final String HEADER="https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/326360/479648ab/header.jpg";
 @Test public void picksOrientationAndFallsBackToTheOther()throws Exception{
  JSONObject both=new JSONObject().put("poster",POSTER).put("landscape",HEADER);
  assertEquals(POSTER,MobileArtworkLoader.steamArtChoice(both,true));
  assertEquals(HEADER,MobileArtworkLoader.steamArtChoice(both,false));
  JSONObject onlyHeader=new JSONObject().put("landscape",HEADER);
  assertEquals(HEADER,MobileArtworkLoader.steamArtChoice(onlyHeader,true));
  assertEquals("",MobileArtworkLoader.steamArtChoice(new JSONObject(),true));
  assertEquals("",MobileArtworkLoader.steamArtChoice(null,false));
  assertEquals("",MobileArtworkLoader.steamArtChoice(new JSONObject().put("poster","javascript:alert(1)"),true));
 }
}
