package dev.gamersclt.batcaverna.nativeapp;
import android.content.Context;
import org.json.*;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;
@RunWith(RobolectricTestRunner.class) @Config(sdk={35},manifest=Config.NONE)
public class LibraryCacheTest {
 @Test public void savesPerAccountAndClears()throws Exception{
  Context c=RuntimeEnvironment.getApplication();
  JSONArray rows=new JSONArray().put(new JSONObject().put("id",1).put("nome","Celeste"));
  LibraryCache.writeNow(c,"user-a",new JSONObject().put("user","user-a").put("saved_at",1234L).put("rows",rows).toString());
  LibraryCache.Snapshot s=LibraryCache.readNow(c,"user-a");
  assertNotNull(s);assertEquals("Celeste",s.rows.getJSONObject(0).getString("nome"));assertEquals(1234L,s.savedAt);
  assertNull("outra conta não vê a cópia",LibraryCache.readNow(c,"user-b"));
  assertNull(LibraryCache.readNow(c,""));
  LibraryCache.clearNow(c);assertNull(LibraryCache.readNow(c,"user-a"));
 }
 @Test public void corruptedCopyIsDiscarded(){
  Context c=RuntimeEnvironment.getApplication();
  LibraryCache.writeNow(c,"user-c","{quebrado");assertNull(LibraryCache.readNow(c,"user-c"));assertFalse(LibraryCache.file(c,"user-c").exists());
 }
 @Test public void describesWhenTheCopyWasSaved(){
  java.util.Calendar now=java.util.Calendar.getInstance();now.set(2026,11,18,15,0,0);
  java.util.Calendar a=(java.util.Calendar)now.clone();a.set(java.util.Calendar.HOUR_OF_DAY,9);a.set(java.util.Calendar.MINUTE,5);
  assertEquals("hoje às 09:05",LibraryCache.when(a.getTimeInMillis(),now.getTimeInMillis()));
  a.add(java.util.Calendar.DAY_OF_MONTH,-1);assertEquals("ontem às 09:05",LibraryCache.when(a.getTimeInMillis(),now.getTimeInMillis()));
  a.add(java.util.Calendar.DAY_OF_MONTH,-5);assertEquals("12/12 às 09:05",LibraryCache.when(a.getTimeInMillis(),now.getTimeInMillis()));
 }
}
