package dev.gamersclt.batcaverna.nativeapp;
import android.app.*;
import android.view.*;
import android.widget.*;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowDialog;
import static org.junit.Assert.*;
/** 2.3.1: perfil do amigo com abas segmentadas e editor com a capa ao lado das ações. */
@RunWith(RobolectricTestRunner.class) @Config(sdk={23,35},manifest=Config.NONE)
public class SocialRefreshTest {
 @Test public void friendProfileTabsAreSegmentedWithoutEmoji()throws Exception{
  Activity a=Robolectric.buildActivity(Activity.class).setup().get();
  new FriendProfileSheet(a,new JSONObject().put("id","f1").put("nome","Luna"));
  View root=ShadowDialog.getLatestDialog().getWindow().getDecorView();
  TextView first=root.findViewWithTag("friend-tab-0"),movies=root.findViewWithTag("friend-tab-2");
  assertTrue(first.isSelected());assertFalse(movies.isSelected());
  for(int i=0;i<4;i++){String label=((TextView)root.findViewWithTag("friend-tab-"+i)).getText().toString();assertTrue(label,label.matches("[\\p{L} ]+"));}
  movies.performClick();assertTrue(movies.isSelected());assertFalse(first.isSelected());
  ShadowDialog.getLatestDialog().dismiss();a.finish();
 }
 @Test public void editorKeepsCoverBesideActionsAndHidesTheLink()throws Exception{
  Activity a=Robolectric.buildActivity(Activity.class).setup().get();
  new ItemEditorDialog(a,new JSONObject().put("id","m1").put("nome","Duna").put("categoria","filmes").put("capa","https://example.com/a.jpg"),true,(r,d)->{},()->{});
  View root=ShadowDialog.getLatestDialog().getWindow().getDecorView();
  LinearLayout row=root.findViewWithTag("editor-cover-row");assertNotNull(row);assertNotNull(row.findViewWithTag("editor-catalog-search"));assertNotNull(row.findViewWithTag("editor-cover-pick"));
  View link=root.findViewWithTag("editor-cover-link");assertEquals(View.GONE,link.getVisibility());
  root.findViewWithTag("editor-cover-link-toggle").performClick();assertEquals(View.VISIBLE,link.getVisibility());
  ShadowDialog.getLatestDialog().dismiss();a.finish();
 }
 @Test public void statusLabelsUseADotInsteadOfEmoji(){for(String label:ProfileStatus.LABELS)assertTrue(label,label.startsWith("● "));}
}
