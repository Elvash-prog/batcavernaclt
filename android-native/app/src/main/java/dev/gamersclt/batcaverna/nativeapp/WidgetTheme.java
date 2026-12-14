package dev.gamersclt.batcaverna.nativeapp;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.os.Build;
import android.widget.RemoteViews;

/** Cores dos widgets da tela inicial seguindo o tema escolhido no app (paleta e modo claro/escuro). */
final class WidgetTheme {
 private WidgetTheme(){}
 static final class Colors {int background,label,title,body,muted,highlight,track;}
 static Colors colors(Context c){
  Colors k=new Colors();boolean light=NativeTheme.light(c);int accent=NativeTheme.accent(c);
  k.background=light?NativeTheme.blend(NativeTheme.panel(c),accent,.06f):NativeTheme.blend(NativeTheme.backgroundStart(c),accent,.14f);
  k.label=light?NativeTheme.accentDark(c):accent;k.title=NativeTheme.text(c);
  k.body=light?NativeTheme.blend(NativeTheme.text(c),k.background,.12f):NativeTheme.blend(NativeTheme.text(c),k.background,.1f);
  k.muted=NativeTheme.muted(c);k.highlight=light?0xff9a6300:0xfff2c46d;
  k.track=light?NativeTheme.blend(k.background,Color.BLACK,.12f):NativeTheme.blend(k.background,Color.WHITE,.18f);
  return k;
 }
 /** Pinta o fundo arredondado e os textos. Ids negativos ou ausentes são ignorados. */
 static void apply(Context c,RemoteViews v,int[] labels,int[] titles,int[] bodies,int[] muted,int[] highlights,int meter){
  Colors k=colors(c);
  v.setInt(R.id.widget_bg_image,"setColorFilter",k.background);v.setInt(R.id.widget_bg_image,"setImageAlpha",246);
  for(int id:labels)v.setTextColor(id,k.label);for(int id:titles)v.setTextColor(id,k.title);for(int id:bodies)v.setTextColor(id,k.body);
  for(int id:muted)v.setTextColor(id,k.muted);for(int id:highlights)v.setTextColor(id,k.highlight);
  if(meter!=0&&Build.VERSION.SDK_INT>=31){v.setColorStateList(meter,"setProgressTintList",ColorStateList.valueOf(NativeTheme.accent(c)));v.setColorStateList(meter,"setProgressBackgroundTintList",ColorStateList.valueOf(k.track));}
 }
 /** Redesenha todos os widgets (ex.: depois de trocar o tema). */
 static void redraw(Context c){Context app=c.getApplicationContext();RhythmWidget.redraw(app);SocialWidgets.drawAll(app);}
}
