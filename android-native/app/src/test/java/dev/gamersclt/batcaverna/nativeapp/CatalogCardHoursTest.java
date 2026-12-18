package dev.gamersclt.batcaverna.nativeapp;
import static org.junit.Assert.assertEquals;
import org.junit.Test;
public class CatalogCardHoursTest {
 @Test public void steamHoursAreRoundedForReading(){
  assertEquals("53 h jogadas",CatalogCard.steamHours("53.03333333333333"));
  assertEquals("6,9 h jogadas",CatalogCard.steamHours("6.883333333333334"));
  assertEquals("Nunca jogado",CatalogCard.steamHours("0"));
  assertEquals("Nunca jogado",CatalogCard.steamHours(""));
  assertEquals("30 min jogados",CatalogCard.steamHours("0.5"));
  assertEquals("1.234 h jogadas",CatalogCard.steamHours("1234.4"));
 }
}
