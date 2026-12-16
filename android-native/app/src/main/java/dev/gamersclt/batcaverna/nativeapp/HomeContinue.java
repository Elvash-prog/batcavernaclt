package dev.gamersclt.batcaverna.nativeapp;
import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;
/** Início 3.0: "Continue de onde parou" em capas e o cartão da meta do ano, como no conceito. */
final class HomeContinue {
 private HomeContinue(){}
 interface Open {void open(JSONObject game);}
 /** Jogos em andamento (até {@code max}), sem repetir o destaque. */
 static List<JSONObject> games(JSONArray rows,JSONObject skip,int max){
  List<JSONObject> out=new ArrayList<>();String skipId=skip==null?"":skip.optString("id");
  for(int i=0;rows!=null&&i<rows.length()&&out.size()<max;i++){JSONObject g=rows.optJSONObject(i);if(g==null||!"jogos".equals(g.optString("categoria","jogos")))continue;if(!skipId.isEmpty()&&skipId.equals(g.optString("id")))continue;if(skip!=null&&skipId.isEmpty()&&g==skip)continue;out.add(g);}
  return out;
 }
 /** Texto sob a capa: "75,6% · quase lá", "45%" ou as horas jogadas. */
 static String caption(JSONObject g){double p=AchievementHunt.pct(g);if(p>=100)return "🏆 100%";if(p>=75)return AchievementHunt.label(p)+" · quase lá";if(p>=0)return AchievementHunt.label(p);String h=FriendClubs.hoursText(g.optDouble("horas",0));return h.isEmpty()?"Em andamento":h+" jogadas";}
 /** Filmes, séries e animes em andamento ("Assistindo agora"). */
 static List<JSONObject> media(JSONArray rows,int max){
  List<JSONObject> out=new ArrayList<>();
  for(int i=0;rows!=null&&i<rows.length()&&out.size()<max;i++){JSONObject m=rows.optJSONObject(i);if(m==null||"jogos".equals(m.optString("categoria","jogos")))continue;if(!"Assistindo".equals(LibraryStatus.group(m.optString("status"),true)))continue;out.add(m);}
  return out;
 }
 static View strip(Context c,List<JSONObject> games,Open open,Runnable all){return strip(c,"Continue de onde parou","Ver todos os jogos",games,false,open,all);}
 static View mediaStrip(Context c,List<JSONObject> items,Open open,Runnable all){return strip(c,"Assistindo agora","Ver todos os filmes e séries",items,true,open,all);}
 private static String mediaCaption(JSONObject m){String t=LibraryCategory.classify(m.optString("tipo"));return t.equals("anime")?"Anime":t.equals("serie")?"Série":"Filme";}
 private static View strip(Context c,String heading,String allLabel,List<JSONObject> games,boolean media,Open open,Runnable all){
  if(games.isEmpty())return null;int dp=NativeSheet.dp(c,1);
  LinearLayout wrap=new LinearLayout(c);wrap.setOrientation(LinearLayout.VERTICAL);
  LinearLayout head=new LinearLayout(c);head.setGravity(Gravity.CENTER_VERTICAL);head.addView(ConceptUi.heading(c,heading,17),new LinearLayout.LayoutParams(0,-2,1));
  TextView more=NativeSheet.text(c,"Ver tudo",13,NativeTheme.accent(c));more.setPadding(12*dp,10*dp,0,10*dp);more.setOnClickListener(v->all.run());more.setContentDescription(allLabel);head.addView(more);wrap.addView(head);
  HorizontalScrollView scroll=new HorizontalScrollView(c);scroll.setHorizontalScrollBarEnabled(false);scroll.setClipToPadding(false);LinearLayout row=new LinearLayout(c);row.setPadding(0,6*dp,0,4*dp);scroll.addView(row);
  for(JSONObject g:games){LinearLayout tile=new LinearLayout(c);tile.setOrientation(LinearLayout.VERTICAL);tile.setClickable(true);tile.setFocusable(true);
   FrameLayout poster=new FrameLayout(c);poster.addView(ConceptUi.cover(c,g,14,NativeTheme.blend(NativeTheme.panel(c),NativeTheme.accent(c),.3f),media),new FrameLayout.LayoutParams(-1,-1));
   View shade=new View(c);GradientDrawable sh=new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,new int[]{0x00000000,0x00000000,0xd9000000});sh.setCornerRadius(14*dp);shade.setBackground(sh);poster.addView(shade,new FrameLayout.LayoutParams(-1,-1));
   TextView name=NativeSheet.text(c,g.optString("nome"),12,0xffffffff);name.setTypeface(null,Typeface.BOLD);name.setMaxLines(2);name.setEllipsize(android.text.TextUtils.TruncateAt.END);name.setPadding(8*dp,0,8*dp,8*dp);poster.addView(name,new FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM));
   tile.addView(poster,new LinearLayout.LayoutParams(104*dp,138*dp));
   double p=media?-1:AchievementHunt.pct(g);if(p>=0)tile.addView(ConceptUi.bar(c,p,p>=100?ConceptUi.GOLD:NativeTheme.accent(c)),ConceptUi.barParams(c,3,8));
   String capText=media?mediaCaption(g):caption(g);TextView cap=NativeSheet.text(c,capText,11,p>=75&&p<100?ConceptUi.PINK:NativeTheme.muted(c));cap.setSingleLine(true);cap.setEllipsize(android.text.TextUtils.TruncateAt.END);cap.setPadding(0,6*dp,0,0);tile.addView(cap,new LinearLayout.LayoutParams(104*dp,-2));
   tile.setContentDescription(g.optString("nome")+", "+capText);tile.setOnClickListener(v->open.open(g));
   LinearLayout.LayoutParams tp=new LinearLayout.LayoutParams(-2,-2);tp.setMargins(0,0,12*dp,0);row.addView(tile,tp);}
  wrap.addView(scroll,new LinearLayout.LayoutParams(-1,-2));
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,4*dp,0,14*dp);wrap.setLayoutParams(lp);return wrap;
 }
 /** Cartão "META 2027": anel com a porcentagem, jogos zerados e quanto falta. */
 static View goal(Context c,PlayRhythm.Progress p){
  int dp=NativeSheet.dp(c,1);LinearLayout card=new LinearLayout(c);card.setGravity(Gravity.CENTER_VERTICAL);card.setPadding(16*dp,14*dp,16*dp,14*dp);card.setBackground(ConceptUi.card(c,20));
  boolean has=p!=null&&p.finishGoal>0;AchievementsView.Ring ring=new AchievementsView.Ring(c,has?p.finishPct:0,ConceptUi.GOLD,12);ring.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);card.addView(ring,new LinearLayout.LayoutParams(48*dp,48*dp));
  LinearLayout info=new LinearLayout(c);info.setOrientation(LinearLayout.VERTICAL);info.setPadding(14*dp,0,0,0);
  int year=p==null?Retrospective.year(System.currentTimeMillis()):p.year;info.addView(AchievementHunt.eyebrow(c,"META "+year));
  TextView title=NativeSheet.text(c,has?p.done+" de "+p.finishGoal+" jogos zerados":"Defina sua meta do ano",15,NativeTheme.text(c));title.setTypeface(null,Typeface.BOLD);title.setPadding(0,3*dp,0,2*dp);info.addView(title);
  info.addView(ConceptUi.muted(c,has?(p.done>=p.finishGoal?"Meta batida! 🎉":"Faltam "+(p.finishGoal-p.done)+" para bater a meta"):"Escolha quantos jogos quer zerar em \"Seu ritmo\".",12));
  card.addView(info,new LinearLayout.LayoutParams(0,-2,1));card.setContentDescription(title.getText()+"");
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,0,0,14*dp);card.setLayoutParams(lp);return card;
 }
}
