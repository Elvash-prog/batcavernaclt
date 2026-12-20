package dev.gamersclt.batcaverna.nativeapp;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;
/** O tradutor do Android precisa dar o mesmo resultado que o do PC (desktop/src/i18n-core.js). */
@RunWith(RobolectricTestRunner.class) @Config(sdk={35},manifest=Config.NONE)
public class I18nTranslatorTest {
 private static I18nTranslator load()throws Exception{
  Path p=Paths.get("../../i18n/i18n-en.json");if(!Files.exists(p))p=Paths.get("../i18n/i18n-en.json");
  JSONObject o=new JSONObject(new String(Files.readAllBytes(p),StandardCharsets.UTF_8));Map<String,String> m=new HashMap<>();
  for(Iterator<String> it=o.keys();it.hasNext();){String k=it.next();m.put(k,o.getString(k));}
  return new I18nTranslator(m);
 }
 @Test public void matchesDesktopTranslator()throws Exception{
  I18nTranslator t=load();
  assertEquals("Library",t.translate("Biblioteca"));
  assertEquals("Settings",t.translate("Configurações"));
  assertEquals("Beaten",t.translate("Zerado"));
  assertEquals("3 games",t.translate("3 jogos"));
  assertEquals("1 game",t.translate("1 jogo"));
  assertEquals("Fim de semana",t.translate("Fim de semana"));
  assertEquals("5 of 12",t.translate("5 de 12"));
  assertEquals("Club of the Month",t.translate("Clube do mês"));
  assertEquals("✓ Saved",t.translate("✓ Salvo"));
  assertEquals("Playing (4)",t.translate("Jogando (4)"));
  assertEquals("Friends · 3",t.translate("Amigos · 3"));
  assertEquals("Sign out",t.translate("Sair"));
  assertEquals("New version of Caverna dos CLTs",t.translate("Nova versão da Caverna dos CLTs"));
  assertEquals("Caverna dos CLTs",t.translate("Caverna dos CLTs"));
  assertEquals("Texto que ninguém traduziu",t.translate("Texto que ninguém traduziu"));
  assertEquals("Restoring… 500 of 1200",t.translate("Restaurando… 500 de 1200"));
  assertEquals("by you · 3 votes",t.translate("por você · 3 votos"));
  assertEquals("New messages (4) ↓",t.translate("Novas mensagens (4) ↓"));
  assertEquals("Automatic: 3 cards per row · vertical cover",t.translate("Automático: 3 cards por linha · capa vertical"));
  assertEquals("• Game #2: Hades · 3 of 5 finished",t.translate("• 2º jogo: Hades · 3 de 5 terminaram"));
  assertEquals("• December 2026 (game #2): Hades",t.translate("• dezembro de 2026 (2º jogo): Hades"));
  assertEquals("In 2025 you beat 12 games and played 340 h on PC.",t.translate("Em 2025 você zerou 12 jogos e jogou 340 h no PC."));
  assertEquals("3 of 10 friends",t.translate("3 de 10 amigos"));
  assertEquals("📚 Story Rich",t.translate("📚 Rico em História"));
  assertEquals("Version 1.1.0 is available. Tap to open the app and update.",t.translate("A versão 1.1.0 já está disponível. Toque para abrir o app e atualizar."));
  assertEquals("Hades → Ana, Bia and 2 more",t.translate("Hades → Ana, Bia e mais 2"));
  assertEquals("The club is already full (30 people).",t.translate("O clube já está cheio (30 pessoas)."));
 }
 @Test public void wholeModeOnlyTranslatesFullSentences()throws Exception{
  I18nTranslator t=load();
  assertEquals("Library",t.translate("Biblioteca",0,true));
  assertEquals("3 jogos",t.translate("3 jogos",0,true));
  assertEquals("Um jogo de ação. Muito bom.",t.translate("Um jogo de ação. Muito bom.",0,true));
 }
}
