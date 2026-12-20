package dev.gamersclt.batcaverna.nativeapp;
import org.junit.Test;
import static org.junit.Assert.*;
public class ReportCenterTest {
 @Test public void labelsMatchTheServerValues(){
  assertEquals("Publicação",ReportCenter.kindLabel("post"));assertEquals("Mensagem de grupo",ReportCenter.kindLabel("group_message"));assertEquals("Perfil",ReportCenter.kindLabel("user"));
  assertEquals("Spam ou propaganda",ReportCenter.reasonLabel("spam"));assertEquals("Golpe ou fraude",ReportCenter.reasonLabel("golpe"));
  assertEquals("Aberta",ReportCenter.statusLabel("aberta"));assertEquals("Analisada",ReportCenter.statusLabel("analisada"));assertEquals("Descartada",ReportCenter.statusLabel("descartada"));
  assertEquals(4,ReportCenter.FILTERS.length);}
}
