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
  if(game==null)return null;int dp=NativeSheet.dp(c,1);
  FrameLayout card=new FrameLayout(c);card.setTag("home-hero");GradientDrawable bg=new GradientDrawable();bg.setCornerRadius(24*dp);bg.setColor(NativeTheme.blend(NativeTheme.panel(c),NativeTheme.accent(c),.22f));card.setBackground(bg);card.setClipToOutline(true);
  ImageView cover=new ImageView(c);cover.setScaleType(ImageView.ScaleType.CENTER_CROP);cover.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);MobileArtworkLoader.load(cover,game,false,false);card.addView(cover,new FrameLayout.LayoutParams(-1,-1));
  View shade=new View(c);shade.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,new int[]{0x330b0e15,0x660b0e15,0xe60b0e15,0xfa0b0e15}));card.addView(shade,new FrameLayout.LayoutParams(-1,-1));
  LinearLayout body=new LinearLayout(c);body.setOrientation(LinearLayout.VERTICAL);body.setPadding(18*dp,0,18*dp,18*dp);
  boolean playing=playing(game);TextView eyebrow=NativeSheet.text(c,playing?"JOGANDO AGORA":"CONTINUE DE ONDE PAROU",11,NativeTheme.light(c)?0xff7dd3fc:NativeTheme.accent(c));eyebrow.setTypeface(null,Typeface.BOLD);eyebrow.setLetterSpacing(.16f);body.addView(eyebrow);
  TextView title=NativeSheet.text(c,game.optString("nome"),26,0xffffffff);title.setTypeface(null,Typeface.BOLD);title.setMaxLines(2);title.setEllipsize(android.text.TextUtils.TruncateAt.END);title.setPadding(0,4*dp,0,2*dp);title.setShadowLayer(6*dp,0,dp,0x99000000);body.addView(title);
  String line=stats(game);if(!line.isEmpty()){TextView st=NativeSheet.text(c,line,13,0xffd5dbe6);st.setPadding(0,2*dp,0,0);body.addView(st);}
  double pct=AchievementHunt.pct(game);if(pct>=0)body.addView(new ConceptUi.Bar(c,pct,pct>=100?ConceptUi.GOLD:NativeTheme.accent(c),0x33ffffff),ConceptUi.barParams(c,6,12));
  LinearLayout actions=new LinearLayout(c);Button open=ConceptUi.pill(c,pct>=0?"Ver progresso":"Ver detalhes",true);open.setTag("home-hero-open");open.setOnClickListener(v->details.run());
  Button all=ConceptUi.pill(c,"Biblioteca",false);all.setBackground(AppStyle.interactive(all,0x2effffff,99));all.setTextColor(0xffffffff);all.setOnClickListener(v->library.run());
  LinearLayout.LayoutParams op=new LinearLayout.LayoutParams(-2,-2);op.setMargins(0,0,10*dp,0);actions.addView(open,op);actions.addView(all,new LinearLayout.LayoutParams(-2,-2));
  LinearLayout.LayoutParams ap=new LinearLayout.LayoutParams(-1,-2);ap.setMargins(0,14*dp,0,0);body.addView(actions,ap);
  card.addView(body,new FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM));
  card.setContentDescription((playing?"Jogando agora: ":"Continue: ")+game.optString("nome"));
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,320*dp);lp.setMargins(0,0,0,18*dp);card.setLayoutParams(lp);return card;
 }
}
