package dev.gamersclt.batcaverna.nativeapp;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;
@RunWith(RobolectricTestRunner.class) @Config(sdk={35},manifest=Config.NONE)
public class LibraryBadgeTest {
 private static final long NOW=1_800_000_000_000L,DAY=24L*60*60*1000;
 @Test public void gamesShowProgressFinishAndNewBadges(){
  assertEquals("JOGANDO",LibraryBadge.of("Jogando agora",-1,0,NOW,false).text);
  LibraryBadge pct=LibraryBadge.of("Em progresso",75.6,0,NOW,false);assertEquals("75,6%",pct.text);assertEquals(LibraryBadge.Tone.PINK,pct.tone);
  assertEquals(LibraryBadge.Tone.ACCENT,LibraryBadge.of("Em progresso",45,0,NOW,false).tone);
  assertEquals("JOGANDO",LibraryBadge.of("Em progresso",100,0,NOW,false).text);
  assertEquals("ZERADO",LibraryBadge.of("Zerados",100,0,NOW,false).text);
  assertEquals(LibraryBadge.Tone.GOLD,LibraryBadge.of("Platinados",-1,0,NOW,false).tone);
  assertEquals("NOVO",LibraryBadge.of("Backlog",-1,NOW-3*DAY,NOW,false).text);
  assertNull(LibraryBadge.of("Backlog",-1,NOW-30*DAY,NOW,false));
  assertNull(LibraryBadge.of("Backlog",-1,0,NOW,false));
  assertNull("datas no futuro não viram NOVO",LibraryBadge.of("Backlog",-1,NOW+DAY,NOW,false));
 }
 @Test public void mediaUsesItsOwnWords(){
  assertEquals("ASSISTINDO",LibraryBadge.of("Assistindo",-1,0,NOW,true).text);
  assertEquals("ASSISTIDO",LibraryBadge.of("Assistidos",-1,0,NOW,true).text);
  assertEquals("NOVO",LibraryBadge.of("Para assistir",-1,NOW-DAY,NOW,true).text);
  assertNull(LibraryBadge.of("Para assistir",-1,0,NOW,true));
 }
}
