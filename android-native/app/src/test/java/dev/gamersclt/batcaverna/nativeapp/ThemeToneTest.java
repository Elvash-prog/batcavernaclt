package dev.gamersclt.batcaverna.nativeapp;
import static org.junit.Assert.*;
import android.app.Activity;
import android.widget.LinearLayout;
import android.widget.TextView;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
@RunWith(RobolectricTestRunner.class)
@Config(sdk=35,manifest=Config.NONE)
public class ThemeToneTest {
 @Test public void legacyLilacColorsMapToThemeRoles(){
  assertEquals(0,ThemeTone.role(0xff161621));assertEquals(1,ThemeTone.role(0xff302b41));assertEquals(2,ThemeTone.role(0xffa99bc7));
  assertEquals(3,ThemeTone.role(0xfff5f1ff));assertEquals(4,ThemeTone.role(0xffa6a1b8));
 }
 @Test public void themedColorsFollowTheSelectedTheme(){Activity a=Robolectric.buildActivity(Activity.class).setup().get();
  assertEquals(NativeTheme.accent(a),ThemeTone.of(a,0xffa774f3));assertEquals(NativeTheme.panelDark(a),ThemeTone.of(a,0xff161621));}
 @Test public void detailsHeroShowsTheStatusChip()throws Exception{Activity a=Robolectric.buildActivity(Activity.class).setup().get();
  LinearLayout hero=TitleDetailsHero.create(a,new JSONObject().put("nome","Hades").put("status","✅ Zerado"),false,false);
  TextView chip=hero.findViewWithTag("title-details-status");assertNotNull(chip);assertEquals("✅ Zerado",chip.getText().toString());
  assertNull(TitleDetailsHero.create(a,new JSONObject().put("nome","Hades"),false,false).findViewWithTag("title-details-status"));}
}
