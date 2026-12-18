package dev.gamersclt.batcaverna.nativeapp;
import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.*;

/** Peças visuais das configurações: cabeçalho, cartões agrupados, linhas com ícone e interruptores. */
final class SettingsUi {
 private SettingsUi(){}
 static final int DANGER_LIGHT=0xffc0263d,DANGER_DARK=0xffff8fa1;
 private static int dp(Context c,int n){return NativeSheet.dp(c,n);}
 static int danger(Context c){return NativeTheme.light(c)?DANGER_LIGHT:DANGER_DARK;}

 /** Título grande da seção com uma linha de apoio. */
 static void header(Context c,LinearLayout panel,String title,String subtitle){
  TextView t=new TextView(c);t.setText(title);t.setTextSize(24);t.setTypeface(null,Typeface.BOLD);t.setTextColor(NativeTheme.text(c));t.setIncludeFontPadding(false);t.setPadding(0,dp(c,4),0,dp(c,4));if(android.os.Build.VERSION.SDK_INT>=28)t.setAccessibilityHeading(true);panel.addView(t);
  if(subtitle!=null&&!subtitle.isEmpty()){TextView s=new TextView(c);s.setText(subtitle);s.setTextSize(13);s.setTextColor(NativeTheme.muted(c));s.setPadding(0,dp(c,2),0,dp(c,6));panel.addView(s);}
 }
 /** Cartão arrondado com divisórias entre as linhas; {@code title} aparece acima, em versalete. */
 static LinearLayout card(Context c,LinearLayout panel,String title){
  if(title!=null&&!title.isEmpty()){TextView t=new TextView(c);t.setText(title.toUpperCase(new java.util.Locale("pt","BR")));t.setTextSize(11);t.setLetterSpacing(.12f);t.setTypeface(null,Typeface.BOLD);t.setPadding(dp(c,4),dp(c,18),0,dp(c,8));t.setTextColor(NativeTheme.textColor(c,NativeTheme.accent(c)));panel.addView(t);}
  LinearLayout box=new LinearLayout(c);box.setOrientation(LinearLayout.VERTICAL);
  GradientDrawable bg=new GradientDrawable();bg.setColor(NativeTheme.panel(c));bg.setCornerRadius(dp(c,20));bg.setStroke(dp(c,1),NativeTheme.border(c));box.setBackground(bg);box.setClipToOutline(true);
  GradientDrawable line=new GradientDrawable();line.setColor(NativeTheme.border(c));line.setSize(1,Math.max(1,dp(c,1)/2));box.setDividerDrawable(line);box.setShowDividers(LinearLayout.SHOW_DIVIDER_MIDDLE);box.setDividerPadding(dp(c,14));
  panel.addView(box,new LinearLayout.LayoutParams(-1,-2));return box;
 }
 /** Quadradinho colorido com um emoji, usado como ícone das linhas. */
 static TextView icon(Context c,String emoji,boolean danger){
  TextView i=new TextView(c);i.setText(emoji);i.setTextSize(16);i.setGravity(Gravity.CENTER);i.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
  GradientDrawable bg=new GradientDrawable();bg.setCornerRadius(dp(c,10));bg.setColor(danger?NativeTheme.blend(NativeTheme.panel(c),danger(c),.16f):NativeTheme.blend(NativeTheme.panel(c),NativeTheme.accent(c),.18f));
  String line=LineIcon.forEmoji(emoji);if(line==null){i.setBackground(bg);return i;}
  // Ícone de traço no lugar do emoji (mesmo desenho em qualquer aparelho).
  i.setText("");int pad=dp(c,8);i.setBackground(new android.graphics.drawable.LayerDrawable(new android.graphics.drawable.Drawable[]{bg,new android.graphics.drawable.InsetDrawable(new LineIcon(line,danger?danger(c):NativeTheme.blend(NativeTheme.text(c),NativeTheme.accent(c),.45f)),pad)}));i.setTag("line-icon-"+line);return i;
 }
 /** Linha tocável: ícone, título, descrição opcional, valor opcional e seta. */
 static LinearLayout row(Context c,LinearLayout card,String emoji,String label,String detail,String value,boolean danger,Runnable click){
  LinearLayout row=new LinearLayout(c){public CharSequence getAccessibilityClassName(){return Button.class.getName();}};
  row.setOrientation(LinearLayout.HORIZONTAL);row.setGravity(Gravity.CENTER_VERTICAL);row.setMinimumHeight(dp(c,detail==null||detail.isEmpty()?56:64));row.setPadding(dp(c,14),dp(c,10),dp(c,12),dp(c,10));
  row.setFocusable(true);row.setClickable(true);row.setBackground(AppStyle.interactive(row,NativeTheme.panel(c),0));
  if(emoji!=null&&!emoji.isEmpty())row.addView(icon(c,emoji,danger),new LinearLayout.LayoutParams(dp(c,34),dp(c,34)));
  LinearLayout texts=new LinearLayout(c);texts.setOrientation(LinearLayout.VERTICAL);texts.setPadding(emoji==null||emoji.isEmpty()?0:dp(c,12),0,dp(c,8),0);
  TextView l=new TextView(c);l.setText(label);l.setTextSize(15);l.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));l.setTextColor(danger?danger(c):NativeTheme.text(c));texts.addView(l);
  if(detail!=null&&!detail.isEmpty()){TextView d=new TextView(c);d.setText(detail);d.setTextSize(12);d.setTextColor(NativeTheme.muted(c));d.setPadding(0,dp(c,2),0,0);texts.addView(d);}
  row.addView(texts,new LinearLayout.LayoutParams(0,-2,1));
  if(value!=null&&!value.isEmpty()){TextView v=new TextView(c);v.setText(value);v.setTextSize(13);v.setTextColor(NativeTheme.muted(c));v.setMaxLines(1);v.setEllipsize(android.text.TextUtils.TruncateAt.END);v.setMaxWidth(dp(c,140));v.setPadding(0,0,dp(c,6),0);row.addView(v);}
  if(!danger){TextView chevron=new TextView(c);chevron.setText("›");chevron.setTextSize(22);chevron.setTextColor(NativeTheme.muted(c));chevron.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);row.addView(chevron);}
  row.setContentDescription(label+(detail==null||detail.isEmpty()?"":". "+detail)+(value==null||value.isEmpty()?"":". "+value));
  row.setOnClickListener(v->{if(click!=null)click.run();});card.addView(row,new LinearLayout.LayoutParams(-1,-2));return row;
 }
 /** Linha com interruptor ligado a uma preferência do aparelho. */
 static Switch toggle(Context c,LinearLayout card,String emoji,String label,String detail,String key,boolean def){
  Switch s=new Switch(c);s.setChecked(SessionPreferences.get(c).getBoolean(key,def));s.setOnCheckedChangeListener((b,on)->SessionPreferences.get(c).edit().putBoolean(key,on).apply());
  switchRow(c,card,emoji,label,detail,s);return s;
 }
 /** Coloca um interruptor já configurado numa linha com ícone e texto (tocar na linha alterna). */
 static LinearLayout switchRow(Context c,LinearLayout card,String emoji,String label,String detail,Switch s){
  LinearLayout row=new LinearLayout(c);row.setOrientation(LinearLayout.HORIZONTAL);row.setGravity(Gravity.CENTER_VERTICAL);row.setMinimumHeight(dp(c,detail==null||detail.isEmpty()?56:64));row.setPadding(dp(c,14),dp(c,10),dp(c,12),dp(c,10));
  if(emoji!=null&&!emoji.isEmpty())row.addView(icon(c,emoji,false),new LinearLayout.LayoutParams(dp(c,34),dp(c,34)));
  LinearLayout texts=new LinearLayout(c);texts.setOrientation(LinearLayout.VERTICAL);texts.setPadding(emoji==null||emoji.isEmpty()?0:dp(c,12),0,dp(c,8),0);texts.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
  TextView l=new TextView(c);l.setText(label);l.setTextSize(15);l.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));l.setTextColor(NativeTheme.text(c));texts.addView(l);
  if(detail!=null&&!detail.isEmpty()){TextView d=new TextView(c);d.setText(detail);d.setTextSize(12);d.setTextColor(NativeTheme.muted(c));d.setPadding(0,dp(c,2),0,0);texts.addView(d);}
  row.addView(texts,new LinearLayout.LayoutParams(0,-2,1));
  s.setText("");s.setContentDescription(label);s.setThumbTintList(android.content.res.ColorStateList.valueOf(0xffffffff));
  s.setTrackTintList(new android.content.res.ColorStateList(new int[][]{new int[]{android.R.attr.state_checked},new int[]{}},new int[]{NativeTheme.accent(c),NativeTheme.border(c)}));
  row.addView(s);row.setOnClickListener(v->s.toggle());card.addView(row,new LinearLayout.LayoutParams(-1,-2));return row;
 }
 /** Área livre dentro de um cartão (para seletores e textos longos). */
 static LinearLayout content(Context c,LinearLayout card){LinearLayout box=new LinearLayout(c);box.setOrientation(LinearLayout.VERTICAL);box.setPadding(dp(c,14),dp(c,8),dp(c,14),dp(c,12));card.addView(box,new LinearLayout.LayoutParams(-1,-2));return box;}
 /** Texto de apoio abaixo de um cartão. */
 static TextView note(Context c,LinearLayout panel,String text){TextView t=new TextView(c);t.setText(text);t.setTextSize(12);t.setTextColor(NativeTheme.muted(c));t.setPadding(dp(c,6),dp(c,8),dp(c,6),0);panel.addView(t);return t;}
}
