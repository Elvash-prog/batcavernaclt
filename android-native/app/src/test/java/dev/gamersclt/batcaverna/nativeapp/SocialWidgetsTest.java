package dev.gamersclt.batcaverna.nativeapp;

import org.json.*;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import java.util.List;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk={23,35},manifest=Config.NONE)
public class SocialWidgetsTest {
 private static final long NOW=1765720800000L; // 2025-12-14T14:00:00Z (11h em São Paulo)
 @Test public void nowPlayingShowsHoursAndLastSession()throws Exception{
  JSONObject s=new JSONObject("{\"now_playing\":{\"nome\":\"Split Fiction\",\"status\":\"🎮 Em Progresso\",\"horas\":5.4583,\"last_played\":\"2025-12-13T08:04:40.41+00:00\"}}");
  SocialWidgets.Line l=SocialWidgets.nowPlaying(s,NOW);
  assertEquals("Split Fiction",l.title);assertEquals("Em Progresso · 5h 27min",l.detail);assertEquals("Jogado ontem",l.extra);
  assertEquals("Jogado hoje",SocialWidgets.lastPlayed("2025-12-14T12:00:00Z",NOW));
  assertEquals("Jogado há 3 dias",SocialWidgets.lastPlayed("2025-12-11T15:00:00Z",NOW));
  assertEquals("Nenhum jogo em andamento",SocialWidgets.nowPlaying(new JSONObject(),NOW).title);
  JSONObject backlog=new JSONObject("{\"now_playing\":{\"nome\":\"Split Fiction\",\"status\":\"📌 Backlog\",\"horas\":5.4583}}");
  assertEquals("5h 27min jogadas",SocialWidgets.nowPlaying(backlog,NOW).detail);
 }
 @Test public void clubShowsLeaderDeadlineOrProgress()throws Exception{
  java.util.Calendar today=java.util.Calendar.getInstance();today.clear();today.set(2026,11,5);
  JSONObject open=new JSONObject("{\"club\":{\"nome\":\"CoDeN\",\"month\":\"2026-12\",\"deadline\":\"2026-12-08\",\"open\":true,\"suggestions\":[{\"votes\":1,\"titulo\":{\"nome\":\"Hades\"}},{\"votes\":2,\"titulo\":{\"nome\":\"Hollow Knight\"}}]}}");
  SocialWidgets.Line l=SocialWidgets.club(open,today);
  assertEquals("CLUBE · CODEN",l.label);assertEquals("🗳 Votação de Dezembro",l.title);assertEquals("👑 Hollow Knight · 2 votos",l.detail);assertEquals("⏳ Faltam 3 dias",l.extra);
  JSONObject done=new JSONObject("{\"club\":{\"nome\":\"CoDeN\",\"month\":\"2026-12\",\"open\":false,\"winner\":{\"nome\":\"Resident Evil 4\"},\"progress\":[{\"has\":true,\"status\":\"Zerado\"},{\"has\":true,\"status\":\"Jogando\"}]}}");
  l=SocialWidgets.club(done,today);
  assertEquals("Resident Evil 4",l.title);assertEquals("1 de 2 terminou · 1 jogando",l.extra);assertEquals(50,l.percent);
  assertEquals("Nenhum clube ainda",SocialWidgets.club(new JSONObject(),today).title);
 }
 @Test public void friendsPrioritizeAchievementsWithoutRepeats()throws Exception{
  JSONObject s=new JSONObject("{\"friends\":["
   +"{\"author\":\"Léo\",\"title\":\"GTA VI\",\"status\":\"🎮 Em Progresso\",\"meta\":{\"acao\":\"atualizou\"}},"
   +"{\"author\":\"Léo\",\"title\":\"GTA VI\",\"status\":\"⏸️ Pausado\",\"meta\":{\"acao\":\"atualizou\"}},"
   +"{\"author\":\"Bia\",\"title\":\"Lara Croft Go\",\"status\":\"📌 Backlog\",\"meta\":{\"acao\":\"adicionou\"}},"
   +"{\"author\":\"Rafa\",\"title\":\"Celeste\",\"status\":\"🏆 100% (Platina)\",\"meta\":{\"acao\":\"atualizou\"}}]}");
  List<String> rows=SocialWidgets.friends(s,3);
  assertEquals(3,rows.size());
  assertEquals("🎮 Léo está jogando GTA VI",rows.get(0));
  assertEquals("🏆 Rafa platinou Celeste",rows.get(1));
  assertEquals("📚 Bia adicionou Lara Croft Go",rows.get(2));
  List<SocialWidgets.Friend> tiles=SocialWidgets.friendTiles(s,3);
  assertEquals("Rafa",tiles.get(1).who);assertEquals("platinou",tiles.get(1).verb);assertEquals("Celeste",tiles.get(1).game);assertEquals("🏆",tiles.get(1).icon);
  assertEquals("Celeste",tiles.get(1).item.optString("title"));
  JSONObject mixed=new JSONObject("{\"friends\":[{\"author\":\"Léo\",\"title\":\"A\",\"status\":\"✅ Zerado\"},{\"author\":\"Léo\",\"title\":\"B\",\"status\":\"✅ Zerado\"},{\"author\":\"Bia\",\"title\":\"C\",\"status\":\"📌 Backlog\",\"meta\":{\"acao\":\"adicionou\"}}]}");
  List<SocialWidgets.Friend> varied=SocialWidgets.friendTiles(mixed,3);
  assertEquals("Léo",varied.get(0).who);assertEquals("Bia",varied.get(1).who);assertEquals("B",varied.get(2).game);
 }
 @Test public void widgetColorsFollowTheTheme(){
  android.content.Context c=org.robolectric.RuntimeEnvironment.getApplication();
  NativeTheme.select(c,0);WidgetTheme.Colors dark=WidgetTheme.colors(c);
  assertFalse(NativeTheme.light(c));assertEquals(NativeTheme.text(c),dark.title);assertEquals(WidgetArt.lighten(NativeTheme.accent(c),.15f),dark.label);
  int light=-1;for(int i=0;i<40&&light<0;i++)if(NativeTheme.light(i))light=i;assertTrue(light>=0);
  NativeTheme.select(c,light);WidgetTheme.Colors bright=WidgetTheme.colors(c);
  assertEquals(NativeTheme.text(c),bright.title);assertNotEquals(dark.background,bright.background);
  assertTrue(android.graphics.Color.red(bright.background)>android.graphics.Color.red(bright.title));
 }
}
