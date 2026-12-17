package dev.gamersclt.batcaverna.nativeapp;

import static org.junit.Assert.*;

import android.content.Context;
import android.content.res.Configuration;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

/** Detalhes organizados em abas, com atalhos que abrem o campo certo do editor. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk=35,manifest=Config.NONE)
public class TitleDetailsOrganizationTest {
 @Test public void tabsShowOnePageAtATimeAndLoadLazily() throws Exception {
  for(Context c:new Context[]{context(412,1),context(320,1.6f)}){
   String[] names={"Resumo","Conquistas","Ficha","Notas"};LinearLayout[] pages=new LinearLayout[names.length];for(int i=0;i<pages.length;i++)pages[i]=new LinearLayout(c);
   int[] loads={0};Runnable[] opened=new Runnable[names.length];opened[1]=()->loads[0]++;
   java.lang.reflect.Method tabs=TitleDetailsDialog.class.getDeclaredMethod("tabs",Context.class,String[].class,LinearLayout[].class,Runnable[].class);tabs.setAccessible(true);
   LinearLayout box=(LinearLayout)tabs.invoke(null,c,names,pages,opened);
   assertVisible(pages,0);assertEquals(0,loads[0]);
   TextView conquistas=box.findViewWithTag("title-tab-conquistas");assertTrue(conquistas.performClick());assertVisible(pages,1);assertEquals(1,loads[0]);assertTrue(conquistas.isSelected());
   assertTrue(box.findViewWithTag("title-tab-ficha").performClick());assertVisible(pages,2);assertFalse(conquistas.isSelected());
  }
 }
 @Test public void quickActionsOpenTheMatchingEditorField() throws Exception {
  Context c=context(412,1);JSONObject item=new JSONObject().put("id","00000000-0000-0000-0000-000000000001").put("nome","Control");String before=item.toString();String[] selected={""};
  java.lang.reflect.Method quick=TitleDetailsDialog.class.getDeclaredMethod("quickActions",Context.class,JSONObject.class,boolean.class,TitleDetailsSummary.Edit.class);quick.setAccessible(true);
  LinearLayout bar=(LinearLayout)quick.invoke(null,c,item,false,(TitleDetailsSummary.Edit)key->selected[0]=key);
  assertTrue(bar.findViewWithTag("title-quick-status").performClick());assertEquals("status",selected[0]);
  assertTrue(bar.findViewWithTag("title-quick-avaliar").performClick());assertEquals("nota",selected[0]);
  assertNotNull(bar.findViewWithTag("title-quick-lista"));assertNotNull(bar.findViewWithTag("title-quick-indicar"));assertEquals(before,item.toString());
 }
 @Test public void statusBadgeSitsOnTheCover() throws Exception {
  LinearLayout hero=TitleDetailsHero.create(context(412,1),new JSONObject().put("nome","Control").put("status","Zerado").put("generos","[\"Ação\",\"Tiro\"]"),false,false);
  View chip=hero.findViewWithTag("title-details-status"),art=hero.findViewWithTag("title-details-artwork");
  assertSame(art,chip.getParent());assertNotNull(hero.findViewWithTag("title-details-genres"));
 }
 private void assertVisible(LinearLayout[] pages,int index){for(int i=0;i<pages.length;i++)assertEquals("página "+i,i==index?View.VISIBLE:View.GONE,pages[i].getVisibility());}
 private Context context(int width,float scale){Context app=RuntimeEnvironment.getApplication();Configuration config=new Configuration(app.getResources().getConfiguration());config.screenWidthDp=width;config.fontScale=scale;return app.createConfigurationContext(config);}
}
