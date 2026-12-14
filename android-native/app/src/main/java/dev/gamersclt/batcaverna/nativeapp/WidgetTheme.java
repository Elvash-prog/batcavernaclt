package dev.gamersclt.batcaverna.nativeapp;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.os.Build;
import android.widget.RemoteViews;

/** Cores dos widgets da tela inicial seguindo o tema escolhido no app (paleta e modo claro/escuro). */
final class WidgetTheme {
 private WidgetTheme(){}
 static final class Colors {int background,backgroundEnd,glow,border,accent,label,title,body,muted,highlight,track;boolean dark;}
 /** Cores para widgets sem capa ao fundo: degradê do próprio tema. */
 static Colors colors(Context c){
  Colors k=new Colors();boolean light=NativeTheme.light(c);int accent=NativeTheme.accent(c);k.accent=accent;k.dark=!light;
  if(light){k.background=NativeTheme.blend(NativeTheme.panel(c),accent,.05f);k.backgroundEnd=NativeTheme.blend(NativeTheme.backgroundEnd(c),accent,.16f);k.glow=accent;k.border=NativeTheme.blend(k.background,Color.BLACK,.08f);}
  else{k.background=NativeTheme.blend(NativeTheme.backgroundStart(c),accent,.10f);k.backgroundEnd=NativeTheme.blend(NativeTheme.panel(c),accent,.22f);k.glow=accent;k.border=NativeTheme.blend(k.backgroundEnd,Color.WHITE,.12f);}
  k.label=light?NativeTheme.accentDark(c):WidgetArt.lighten(accent,.15f);k.title=NativeTheme.text(c);
  k.body=NativeTheme.blend(NativeTheme.text(c),k.background,.12f);k.muted=NativeTheme.muted(c);k.highlight=light?0xff9a6300:0xfff2c46d;
  k.track=light?NativeTheme.blend(k.background,Color.BLACK,.10f):0x33ffffff;
  return k;
 }
 /** Cores para widgets com a capa desfocada ao fundo: texto claro, destaque do tema clareado. */
 static Colors media(Context c){
  Colors k=colors(c);k.dark=true;k.label=WidgetArt.lighten(k.accent,NativeTheme.light(c)?.55f:.25f);k.title=Color.WHITE;k.body=0xebffffff;k.muted=0xb8ffffff;k.highlight=0xfff2c46d;k.track=0x40ffffff;
  return k;
 }
 /** Pinta textos e a barra de progresso. */
 static void apply(Colors k,RemoteViews v,int[] labels,int[] titles,int[] bodies,int[] muted,int[] highlights,int meter){
  for(int id:labels)v.setTextColor(id,k.label);for(int id:titles)v.setTextColor(id,k.title);for(int id:bodies)v.setTextColor(id,k.body);
  for(int id:muted)v.setTextColor(id,k.muted);for(int id:highlights)v.setTextColor(id,k.highlight);
  if(meter!=0&&Build.VERSION.SDK_INT>=31){v.setColorStateList(meter,"setProgressTintList",ColorStateList.valueOf(k.dark?WidgetArt.lighten(k.accent,.1f):k.accent));v.setColorStateList(meter,"setProgressBackgroundTintList",ColorStateList.valueOf(k.track));}
 }
 /** Redesenha todos os widgets (ex.: depois de trocar o tema). */
 static void redraw(Context c){Context app=c.getApplicationContext();RhythmWidget.redraw(app);SocialWidgets.drawAll(app);}
}
