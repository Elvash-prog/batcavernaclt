package dev.gamersclt.batcaverna.nativeapp;
import android.app.*;
import android.view.*;
import android.widget.*;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowDialog;
import static org.junit.Assert.*;
@RunWith(RobolectricTestRunner.class) @Config(sdk={23,35},manifest=Config.NONE)
public class ContentReportTest {
 static final String OTHER="11111111-2222-3333-4444-555555555555",ME="99999999-8888-7777-6666-555555555555";
 @Test public void onlyOtherPeoplesContentCanBeReported(){
  assertTrue(ContentReport.canReport("post","42",OTHER,ME));
  assertTrue(ContentReport.canReport("user",OTHER,OTHER,ME));
  assertFalse(ContentReport.canReport("post","42",ME,ME));
  assertFalse(ContentReport.canReport("post","abc",OTHER,ME));
  assertFalse(ContentReport.canReport("photo","42",OTHER,ME));
  assertFalse(ContentReport.canReport("post","42","",ME));
  assertEquals(ContentReport.REASONS.length,ContentReport.LABELS.length);}
 @Test public void sheetAsksForAReasonBeforeSending(){Activity a=Robolectric.buildActivity(Activity.class).setup().get();SessionPreferences.get(a).edit().putString("user_id",ME).commit();
  TextView link=ContentReport.link(a,"comment","7",OTHER,"Bruno");assertEquals("report-comment-7",link.getTag());assertTrue(link.performClick());
  View root=ShadowDialog.getLatestDialog().getWindow().getDecorView();RadioGroup reasons=root.findViewWithTag("report-reasons");assertEquals(ContentReport.LABELS.length,reasons.getChildCount());
  CheckBox block=root.findViewWithTag("report-block");assertTrue(block.getText().toString().contains("Bruno"));assertFalse(block.isChecked());
  Button send=root.findViewWithTag("report-send");send.performClick();assertTrue(send.isEnabled());assertNotNull(findText(root,"Escolha um motivo."));
  ShadowDialog.getLatestDialog().dismiss();a.finish();}
 private View findText(View v,String text){if(v instanceof TextView&&text.contentEquals(((TextView)v).getText()))return v;if(v instanceof ViewGroup)for(int i=0;i<((ViewGroup)v).getChildCount();i++){View f=findText(((ViewGroup)v).getChildAt(i),text);if(f!=null)return f;}return null;}
}
