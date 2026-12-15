package dev.gamersclt.batcaverna.nativeapp;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ShortcutManager;
import org.robolectric.RuntimeEnvironment;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;
@RunWith(RobolectricTestRunner.class) @Config(sdk={35},manifest=Config.NONE)
public class AppShortcutsTest {
 @Test public void shortcutsOpenTheirRoutesAndAreRemovedOnSignOut(){
  Context c=RuntimeEnvironment.getApplication();
  Intent i=AppShortcuts.intent(c,"add");assertEquals("add",i.getStringExtra("widget_route"));assertEquals(MainActivity.class.getName(),i.getComponent().getClassName());
  AppShortcuts.publish(c,true);ShortcutManager m=c.getSystemService(ShortcutManager.class);
  assertEquals(4,m.getDynamicShortcuts().size());String label=null;for(android.content.pm.ShortcutInfo x:m.getDynamicShortcuts())if("bc_add".equals(x.getId()))label=String.valueOf(x.getShortLabel());assertEquals("Registrar jogo",label);
  AppShortcuts.publish(c,false);assertEquals(0,m.getDynamicShortcuts().size());
 }
 @Test public void tileShowsCurrentGameOrIdleText() throws Exception {
  String[] idle=GameTileService.text(null);assertEquals("Jogo atual",idle[0]);assertEquals("0",idle[2]);
  String[] none=GameTileService.text(new JSONObject("{\"now_playing\":null}"));assertEquals("Nada em andamento",none[1]);
  String[] on=GameTileService.text(new JSONObject("{\"now_playing\":{\"nome\":\"Hades\"}}"));assertEquals("Hades",on[0]);assertEquals("Jogando agora",on[1]);assertEquals("1",on[2]);
 }
}
