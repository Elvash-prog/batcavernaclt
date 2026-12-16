package dev.gamersclt.batcaverna.nativeapp;
import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import org.json.JSONArray;
import org.json.JSONObject;
/** Destaque do Início (repaginada 3.0): o jogo que você está jogando, com arte grande e progresso. */
final class HomeHero {
 private HomeHero(){}
 /** O jogo em andamento mais recente; sem um "jogando", o mais recente da lista. */
 static JSONObject pick(JSONArray games){
  JSONObject first=null;
  for(int i=0;games!=null&&i<games.length();i++){JSONObject g=games.optJSONObject(i);if(g==null||!"jogos".equals(g.optString("categoria","jogos")))continue;if(first==null)first=g;if(playing(g))return g;}
  return first;
 }
 /** "Jogando agora" e "Em progresso" contam como jogo em andamento. */
 static boolean playing(JSONObject game){String group=LibraryStatus.group(game.optString("status"),false);return "Jogando agora".equals(group)||"Em progresso".equals(group);}
 static String stats(JSONObject game){
  StringBuilder out=new StringBuilder();String hours=FriendClubs.hoursText(game.optDouble("horas",0));if(!hours.isEmpty())out.append(hours).append(" jogadas");
  double pct=AchievementHunt.pct(game);if(pct>=0){if(out.length()>0)out.append(" · ");out.append(AchievementHunt.label(pct)).append(" das conquistas");}
  String platform=game.optString("plataforma").replaceAll("[^\\p{L}\\p{N} ]","").trim();if(!platform.isEmpty()&&!"null".equals(platform)){if(out.length()>0)out.append(" · ");out.append(platform);}
  return out.toString();
 }
 static View create(Context c,JSONObject game,Runnable details,Runnable library){
  if(game==null)return null;int dp16=NativeSheet.dp(c,16);
  LinearLayout card=new LinearLayout(c);card.setOrientation(LinearLayout.VERTICAL);card.setBackground(AppStyle.surface(card,NativeTheme.panel(c),24));card.setClipToOutline(true);
  FrameLayout art=new FrameLayout(c);ImageView cover=new ImageView(c);cover.setScaleType(ImageView.ScaleType.CENTER_CROP);cover.setBackgroundColor(NativeTheme.blend(NativeTheme.panel(c),NativeTheme.accent(c),.25f));cover.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
  MobileArtworkLoader.load(cover,game,false,false);art.addView(cover,new FrameLayout.LayoutParams(-1,-1));
  View shade=new View(c);shade.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,new int[]{0x00000000,(NativeTheme.panel(c)&0xffffff)|0xcc000000,NativeTheme.panel(c)}));art.addView(shade,new FrameLayout.LayoutParams(-1,-1));
  LinearLayout titleBox=new LinearLayout(c);titleBox.setOrientation(LinearLayout.VERTICAL);titleBox.setPadding(dp16,0,dp16,NativeSheet.dp(c,6));
  boolean playing=playing(game);TextView eyebrow=NativeSheet.text(c,playing?"JOGANDO AGORA":"CONTINUE DE ONDE PAROU",11,NativeTheme.accent(c));eyebrow.setTypeface(null,Typeface.BOLD);eyebrow.setLetterSpacing(.15f);titleBox.addView(eyebrow);
  TextView title=NativeSheet.text(c,game.optString("nome"),26,NativeTheme.text(c));title.setTypeface(null,Typeface.BOLD);title.setMaxLines(2);title.setEllipsize(android.text.TextUtils.TruncateAt.END);titleBox.addView(title);
  art.addView(titleBox,new FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM));card.addView(art,new LinearLayout.LayoutParams(-1,NativeSheet.dp(c,170)));
  LinearLayout info=new LinearLayout(c);info.setOrientation(LinearLayout.VERTICAL);info.setPadding(dp16,NativeSheet.dp(c,4),dp16,dp16);
  String line=stats(game);if(!line.isEmpty())info.addView(NativeSheet.text(c,line,13,NativeTheme.muted(c)));
  double pct=AchievementHunt.pct(game);if(pct>=0){ProgressBar bar=new ProgressBar(c,null,android.R.attr.progressBarStyleHorizontal);bar.setMax(1000);bar.setProgress((int)Math.round(pct*10));bar.setProgressTintList(android.content.res.ColorStateList.valueOf(NativeTheme.accent(c)));LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(-1,NativeSheet.dp(c,8));bp.setMargins(0,NativeSheet.dp(c,10),0,0);info.addView(bar,bp);}
  LinearLayout actions=new LinearLayout(c);Button open=new Button(c);open.setText("Ver detalhes");open.setAllCaps(false);AppStyle.button(open,true);open.setOnClickListener(v->details.run());
  Button all=new Button(c);all.setText("Biblioteca");all.setAllCaps(false);AppStyle.button(all,false);all.setOnClickListener(v->library.run());
  LinearLayout.LayoutParams op=new LinearLayout.LayoutParams(0,-2,1);op.setMargins(0,0,NativeSheet.dp(c,10),0);actions.addView(open,op);actions.addView(all,new LinearLayout.LayoutParams(-2,-2));
  LinearLayout.LayoutParams ap=new LinearLayout.LayoutParams(-1,-2);ap.setMargins(0,NativeSheet.dp(c,12),0,0);info.addView(actions,ap);card.addView(info);
  card.setContentDescription((playing?"Jogando agora: ":"Continue: ")+game.optString("nome"));
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,0,0,NativeSheet.dp(c,14));card.setLayoutParams(lp);return card;
 }
}
