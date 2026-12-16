package dev.gamersclt.batcaverna.nativeapp;
/** Selo da capa na Biblioteca 3.0: JOGANDO, 75%, ZERADO, NOVO... (null quando a capa fica limpa). */
final class LibraryBadge {
 enum Tone {ACCENT,GOLD,PINK,VIOLET}
 static final long NEW_WINDOW_MS=14L*24*60*60*1000;
 final String text;final Tone tone;
 private LibraryBadge(String text,Tone tone){this.text=text;this.tone=tone;}
 /** @param pct progresso das conquistas (negativo quando não há); @param created epoch do cadastro (0 se desconhecido). */
 static LibraryBadge of(String group,double pct,long created,long now,boolean media){
  String g=group==null?"":group;
  if(media){
   if(g.equals("Assistindo"))return new LibraryBadge("ASSISTINDO",Tone.ACCENT);
   if(g.equals("Assistidos"))return new LibraryBadge("ASSISTIDO",Tone.GOLD);
   if(g.equals("Favoritos"))return new LibraryBadge("FAVORITO",Tone.PINK);
  }else{
   if(g.equals("Platinados"))return new LibraryBadge("PLATINADO",Tone.GOLD);
   if(g.equals("Zerados"))return new LibraryBadge("ZERADO",Tone.GOLD);
   if(g.equals("Jogando agora")||g.equals("Em progresso")){
    if(pct>0&&pct<100)return new LibraryBadge(AchievementHunt.label(pct),pct>=75?Tone.PINK:Tone.ACCENT);
    return new LibraryBadge("JOGANDO",Tone.ACCENT);
   }
  }
  if(created>0&&now>=created&&now-created<=NEW_WINDOW_MS)return new LibraryBadge("NOVO",Tone.VIOLET);
  return null;
 }
}
