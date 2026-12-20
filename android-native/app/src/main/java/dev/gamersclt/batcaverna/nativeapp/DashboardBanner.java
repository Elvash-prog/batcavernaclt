package dev.gamersclt.batcaverna.nativeapp;

import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.widget.*;
import org.json.JSONObject;

/** Cabeçalho do Início 3.0: avatar, "Boa tarde" sobre o nome e o atalho de busca na coleção. */
final class DashboardBanner extends FrameLayout {
 final TextView level;
 final ProgressBar progress;
 /** "Bom dia", "Boa tarde" ou "Boa noite" conforme a hora local. */
 static String greeting(int hour){return hour>=5&&hour<12?"Bom dia":hour>=12&&hour<18?"Boa tarde":"Boa noite";}
 static String initial(String name){String n=name==null?"":name.trim();return n.isEmpty()?"B":n.substring(0,n.offsetByCodePoints(0,1)).toUpperCase(new java.util.Locale("pt","BR"));}
 DashboardBanner(Context c,JSONObject profile,Runnable browse){
  super(c);setTag("dashboard-banner");int dp=NativeSheet.dp(c,1);
  String name=profile==null||profile.isNull("nome")?"":profile.optString("nome").trim();
  LinearLayout row=new LinearLayout(c);row.setGravity(Gravity.CENTER_VERTICAL);addView(row,new FrameLayout.LayoutParams(-1,-2));
  FrameLayout avatar=new FrameLayout(c);GradientDrawable circle=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{NativeTheme.accent(c),NativeTheme.blend(NativeTheme.accent(c),ThemeTone.of(getContext(),0xff7c3aed),.6f)});circle.setShape(GradientDrawable.OVAL);avatar.setBackground(circle);avatar.setClipToOutline(true);avatar.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
  TextView letter=NativeSheet.text(c,initial(name),18,ThemeTone.of(getContext(),0xff07111c));letter.setTypeface(null,Typeface.BOLD);letter.setGravity(Gravity.CENTER);avatar.addView(letter,new FrameLayout.LayoutParams(-1,-1));
  ImageView photo=new ImageView(c);photo.setScaleType(ImageView.ScaleType.CENTER_CROP);avatar.addView(photo,new FrameLayout.LayoutParams(-1,-1));if(profile!=null)AccountImageLoader.load(photo,profile.optString("avatar_url",""));
  row.addView(avatar,new LinearLayout.LayoutParams(46*dp,46*dp));
  LinearLayout names=new LinearLayout(c);names.setOrientation(LinearLayout.VERTICAL);names.setPadding(12*dp,0,8*dp,0);
  TextView hello=ConceptUi.muted(c,greeting(java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)),13);hello.setTag("dashboard-greeting");names.addView(hello);
  TextView title=ConceptUi.heading(c,name.isEmpty()?"Bem-vindo à Caverna dos CLTs":name,20);title.setTag("dashboard-name");title.setPadding(0,3*dp,0,0);names.addView(title);
  level=NativeSheet.text(c,"",11,NativeTheme.accent(c));level.setVisibility(GONE);level.setPadding(0,3*dp,0,0);names.addView(level);
  progress=new ProgressBar(c,null,android.R.attr.progressBarStyleHorizontal);progress.setMax(100);progress.setVisibility(GONE);
  row.addView(names,new LinearLayout.LayoutParams(0,-2,1));
  ImageButton search=new ImageButton(c);search.setTag("dashboard-explore");search.setImageResource(android.R.drawable.ic_menu_search);search.setColorFilter(NativeTheme.text(c));search.setContentDescription("Explorar minha coleção");
  GradientDrawable bubble=new GradientDrawable();bubble.setShape(GradientDrawable.OVAL);bubble.setColor(NativeTheme.panel(c));bubble.setStroke(dp,NativeTheme.blend(NativeTheme.panel(c),NativeTheme.text(c),.1f));search.setBackground(bubble);search.setOnClickListener(v->browse.run());row.addView(search,new LinearLayout.LayoutParams(44*dp,44*dp));
  setContentDescription(hello.getText()+", "+title.getText());
  LinearLayout.LayoutParams outer=new LinearLayout.LayoutParams(-1,-2);outer.setMargins(0,4*dp,0,16*dp);setLayoutParams(outer);
 }
}
