package dev.gamersclt.batcaverna.nativeapp;
import org.json.*;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import java.io.IOException;
import static org.junit.Assert.*;
@RunWith(RobolectricTestRunner.class) @Config(sdk={23,35},manifest=Config.NONE)
public class CollectionBackupTest {
 private static JSONArray items()throws JSONException{return new JSONArray()
  .put(new JSONObject().put("id",1).put("categoria","jogos").put("nome","Hades; \"Edição\" Final").put("status","✅ Zerado").put("data","2026-02-01").put("horas",42.5).put("generos",new JSONArray().put("Ação").put("Roguelike")).put("review","Ótimo\nrecomendo").put("steam_appid",1145360).put("capa_adulta",false))
  .put(new JSONObject().put("id",2).put("categoria","filmes").put("tipo","Anime").put("nome","Frieren").put("horas",JSONObject.NULL));}
 @Test public void csvUsesExcelPortugueseFormatAndRoundTrips()throws Exception{
  String csv=CollectionBackup.toCsv(items());
  assertTrue(csv.startsWith("Categoria;Tipo;Nome;Plataforma;Status"));assertTrue(csv.contains("\"Hades; \"\"Edição\"\" Final\""));assertTrue(csv.contains(";42,5;"));assertTrue(csv.contains("Ação • Roguelike"));
  JSONArray back=CollectionBackup.parse("\uFEFF"+csv,"colecao.csv");
  assertEquals(2,back.length());JSONObject a=back.getJSONObject(0);
  assertEquals("Hades; \"Edição\" Final",a.getString("nome"));assertEquals("42.5",a.getString("horas"));assertEquals(2,a.getJSONArray("generos").length());assertEquals("Ótimo\nrecomendo",a.getString("review"));assertFalse(a.has("id"));
  assertEquals("Anime",back.getJSONObject(1).getString("tipo"));
 }
 @Test public void jsonBackupAndValidation()throws Exception{
  JSONObject data=new JSONObject(CollectionBackup.toJson(items(),"2026-12-13T00:00:00Z"));assertEquals("Caverna dos CLTs",data.getString("app"));assertFalse(data.getJSONArray("items").getJSONObject(0).has("id"));
  JSONArray back=CollectionBackup.parse(data.toString(),"b.json");assertEquals("1145360",back.getJSONObject(0).getString("steam_appid"));
  assertEquals(1,CollectionBackup.parse("[{\"categoria\":\"livros\",\"nome\":\"X\"},{\"categoria\":\"Jogos\",\"nome\":\"Y\"}]","x.json").length());
  try{CollectionBackup.parse("{\"x\":1}","b.json");fail();}catch(IOException e){assertTrue(e.getMessage().contains("não é um backup"));}
  try{CollectionBackup.parse("a;b\n1;2","x.csv");fail();}catch(IOException e){assertTrue(e.getMessage().contains("Categoria e Nome"));}
 }
}
