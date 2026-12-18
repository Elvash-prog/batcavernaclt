package dev.gamersclt.batcaverna.nativeapp;
import org.json.*;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;
@RunWith(RobolectricTestRunner.class) @Config(sdk={35},manifest=Config.NONE)
public class PublicLinkCardTest {
 private static final String CODE=new String(new char[16]).replace("\0","0a");
 @Test public void acceptsOnlyRandomCodes()throws Exception{
  assertEquals(CODE,PublicLinkCard.token(new JSONArray().put(new JSONObject().put("value",CODE))));
  assertNull(PublicLinkCard.token(new JSONArray()));
  assertNull(PublicLinkCard.token(null));
  assertNull(PublicLinkCard.token(new JSONArray().put(new JSONObject().put("value","../../admin"))));
  assertEquals(PublicLinkCard.BASE+CODE,PublicLinkCard.url(CODE));
  assertNull(PublicLinkCard.url(null));
 }
}
