package dev.gamersclt.batcaverna.nativeapp;
import android.content.Context;
/** Repaginada 3.0: converte cores fixas do visual antigo (lilás) para o tema escolhido. */
final class ThemeTone {
 private ThemeTone(){}
 private static final int[] ACCENTS={0xffa774f3,0xffc8adff,0xffb9a3e2,0xffbbabdb,0xffa99bc7,0xffc6b8ff,0xff9473ee};
 /** Papel da cor antiga: 0 fundo escuro, 1 fundo, 2 destaque, 3 texto, 4 texto suave. */
 static int role(int legacy){
  for(int a:ACCENTS)if(a==legacy)return 2;
  int r=(legacy>>16)&0xff,g=(legacy>>8)&0xff,b=legacy&0xff,max=Math.max(r,Math.max(g,b));
  // Lilás e roxo saturados do visual antigo viram o destaque do tema.
  int min=Math.min(r,Math.min(g,b));if(max>=0x80&&(max-min)*100>=max*22&&b==max&&r>g)return 2;
  if(max<0x50)return r+g+b<0x70?0:1;
  return max>=0xe0?3:4;
 }
 static int of(Context c,int legacy){switch(role(legacy)){case 0:return NativeTheme.panelDark(c);case 1:return NativeTheme.panel(c);case 2:return NativeTheme.accent(c);case 3:return NativeTheme.text(c);default:return NativeTheme.muted(c);}}
}
