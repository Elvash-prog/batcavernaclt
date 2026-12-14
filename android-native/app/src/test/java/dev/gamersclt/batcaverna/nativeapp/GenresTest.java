package dev.gamersclt.batcaverna.nativeapp;
import static org.junit.Assert.*;
import java.util.Arrays;
import org.junit.Test;
public class GenresTest {
 @Test public void synonymsBecomeOneCanonicalName(){
  assertEquals(Arrays.asList("⚔️ Ação","🧭 Aventura"),Genres.normalize(Arrays.asList("Action","⚔️ Ação","Ação","Adventure","🧭 Aventura")));
  assertEquals("🤝 Cooperativo",Genres.canonical("Co-op Online"));
  assertEquals("👻 Terror",Genres.canonical("Horror"));
  assertEquals("📜 RPG",Genres.canonical("Role-playing (RPG)"));
  assertEquals("🌐 MMO",Genres.canonical("Multijogador Massivo"));
 }
 @Test public void unknownGenresAreKeptOnce(){
  assertEquals(Arrays.asList("Algo Novo","🧩 Puzzle"),Genres.normalize(Arrays.asList("Algo  Novo","algo novo"," ","Puzzle")));
 }
 @Test public void editorOptionsAreCanonical(){
  for(String name:Genres.GAME)assertEquals(name,Genres.canonical(name));
  for(String name:Genres.MEDIA)assertEquals(name,Genres.canonical(name));
 }
}
