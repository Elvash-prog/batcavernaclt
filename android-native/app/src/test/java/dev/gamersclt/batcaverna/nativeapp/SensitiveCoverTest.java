package dev.gamersclt.batcaverna.nativeapp;
import android.widget.ImageView;
import org.json.*;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.Config;
import java.util.concurrent.atomic.AtomicInteger;
import static org.junit.Assert.*;
@RunWith(RobolectricTestRunner.class) @Config(sdk=35,manifest=Config.NONE)
public class SensitiveCoverTest {
 @Before public void owner(){SessionPreferences.get(RuntimeEnvironment.getApplication()).edit().putString("user_id","fixture-one").putBoolean("explicit_content:fixture-one",true).apply();}
 @Test public void explicitArtIsAlwaysHiddenEvenWithTheOldPreference()throws Exception{
  JSONObject item=new JSONObject().put("capa_adulta",true).put("nome","Synthetic explicit");ImageView a=new ImageView(RuntimeEnvironment.getApplication());AtomicInteger loads=new AtomicInteger();
  assertFalse(SensitiveCover.allowed(a.getContext()));SensitiveCover.load(a,item,loads::incrementAndGet);assertEquals(0,loads.get());assertFalse(a.isClickable());assertFalse(a.hasOnClickListeners());
  assertTrue(a.getContentDescription().toString().startsWith("Conteúdo sexual explícito oculto"));
 }
 @Test public void ordinaryCoversLoadAndOnlyExplicitArtworkChoicesAreFiltered()throws Exception{
  ImageView a=new ImageView(RuntimeEnvironment.getApplication());AtomicInteger loads=new AtomicInteger();SensitiveCover.load(a,new JSONObject().put("capa_adulta",false),loads::incrementAndGet);assertEquals(1,loads.get());assertNull(a.getForeground());
  JSONArray rows=new JSONArray().put(new JSONObject().put("url","a").put("nsfw",false)).put(new JSONObject().put("url","b").put("nsfw",true));assertEquals(1,SensitiveCover.filterRows(a.getContext(),rows).length());
  assertTrue(GameFeedModel.title(new JSONObject().put("capa_adulta",true)).getBoolean("capa_adulta"));
 }
}
