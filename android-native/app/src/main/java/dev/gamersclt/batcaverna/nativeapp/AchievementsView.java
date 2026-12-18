package dev.gamersclt.batcaverna.nativeapp;
import android.content.Context;
import android.graphics.*;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import org.json.JSONArray;
import org.json.JSONObject;
/** Aba Conquistas (repaginada 3.0): média, próxima platina e o progresso de cada jogo. */
final class AchievementsView extends ScrollView {
 private final LinearLayout root;private final TextView state;
 AchievementsView(Context c){
  super(c);setFillViewport(true);root=new LinearLayout(c);root.setOrientation(LinearLayout.VERTICAL);int p=dp(16);root.setPadding(p,dp(8),p,dp(24));addView(root,new LayoutParams(-1,-2));
  state=NativeSheet.text(c,"Carregando suas conquistas…",14,0xffbfc8d5);root.addView(state);
  new AccountRepository(c).achievementGames((rows,error)->{if(!isAttachedToWindow()&&getParent()==null)return;if(error!=null||rows==null){state.setText(error==null?"Conquistas indisponíveis no momento.":error);return;}render(rows);});
 }
 /** Monta a tela com dados prontos (prévias e testes visuais), sem consultar a conta. */
 AchievementsView(Context c,JSONArray games){super(c);setFillViewport(true);root=new LinearLayout(c);root.setOrientation(LinearLayout.VERTICAL);int p=dp(20);root.setPadding(p,dp(8),p,dp(28));addView(root,new LayoutParams(-1,-2));state=new TextView(c);render(games);}
 private void render(JSONArray games){
  Context c=getContext();root.removeAllViews();AchievementHunt.Groups g=AchievementHunt.group(games);
  TextView title=ConceptUi.heading(c,"Conquistas",28);title.setPadding(0,dp(4),0,dp(14));root.addView(title);
  if(g.tracked==0){LinearLayout empty=AchievementHunt.panel(c);empty.addView(AchievementHunt.eyebrow(c,"CONQUISTAS"));TextView t=NativeSheet.text(c,"Nenhum progresso ainda",20,0xfff3f4f8);t.setTypeface(null,Typeface.BOLD);empty.addView(t);empty.addView(NativeSheet.text(c,"Vincule sua Steam e sincronize a biblioteca no PC para ver o progresso das conquistas aqui.",14,0xffbfc8d5));root.addView(empty);return;}
  root.addView(summary(c,g));
  JSONObject next=!g.near.isEmpty()?g.near.get(0):!g.progress.isEmpty()?g.progress.get(0):null;
  if(next!=null)root.addView(nextPlatinum(c,next));
  AchievementHunt.section(c,root,"Quase lá",g.near,0);
  AchievementHunt.section(c,root,"Em andamento",g.progress,0);
  AchievementHunt.section(c,root,"Completos",g.done,0);
 }
 /** Anel com a média e quatro números ao lado. */
 private View summary(Context c,AchievementHunt.Groups g){
  LinearLayout box=new LinearLayout(c);box.setGravity(Gravity.CENTER_VERTICAL);int p=dp(18);box.setPadding(p,p,p,p);box.setBackground(ConceptUi.card(c,24));
  Ring ring=new Ring(c,g.average,NativeTheme.accent(c));ring.setContentDescription("Média de "+g.average+"% das conquistas");box.addView(ring,new LinearLayout.LayoutParams(dp(96),dp(96)));
  LinearLayout grid=new LinearLayout(c);grid.setOrientation(LinearLayout.VERTICAL);LinearLayout top=new LinearLayout(c),bottom=new LinearLayout(c);grid.addView(top);grid.addView(bottom);
  stat(c,top,String.valueOf(g.done.size()),g.done.size()==1?"platina":"platinas",0xfffacc15);
  stat(c,top,String.valueOf(g.near.size()),"quase lá",0xfff472b6);
  stat(c,bottom,String.valueOf(g.progress.size()),"em andamento",NativeTheme.text(c));
  stat(c,bottom,String.valueOf(g.untouched),"sem conquistas",NativeTheme.text(c));
  LinearLayout.LayoutParams gp=new LinearLayout.LayoutParams(0,-2,1);gp.setMargins(dp(18),0,0,0);box.addView(grid,gp);
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,dp(4),0,dp(14));box.setLayoutParams(lp);return box;
 }
 private void stat(Context c,LinearLayout grid,String value,String label,int color){
  LinearLayout cell=new LinearLayout(c);cell.setOrientation(LinearLayout.VERTICAL);cell.setPadding(0,dp(4),dp(8),dp(4));
  TextView v=NativeSheet.text(c,value,22,color);v.setTypeface(null,Typeface.BOLD);cell.addView(v);cell.addView(NativeSheet.text(c,label,12,NativeTheme.muted(c)));
  grid.addView(cell,new LinearLayout.LayoutParams(0,-2,1));
 }
 /** Destaque para o jogo mais perto dos 100%. */
 private View nextPlatinum(Context c,JSONObject game){
  LinearLayout wrap=new LinearLayout(c);wrap.setOrientation(LinearLayout.VERTICAL);
  TextView h=ConceptUi.heading(c,"Próxima platina",17);h.setPadding(0,dp(6),0,dp(10));wrap.addView(h);
  double p=AchievementHunt.pct(game);boolean light=NativeTheme.light(c);
  LinearLayout card=new LinearLayout(c);card.setGravity(Gravity.CENTER_VERTICAL);card.setPadding(dp(14),dp(14),dp(14),dp(14));card.setClickable(true);card.setFocusable(true);
  card.setBackground(light?ConceptUi.card(c,NativeTheme.blend(NativeTheme.panel(c),ThemeTone.of(getContext(),0xffa78bfa),.14f),NativeTheme.blend(NativeTheme.panel(c),ThemeTone.of(getContext(),0xffa78bfa),.4f),20):ConceptUi.card(c,ConceptUi.VIOLET_BG,ConceptUi.VIOLET_LINE,20));
  card.addView(ConceptUi.cover(c,game,12,ThemeTone.of(getContext(),0xff3b2a5a)),new LinearLayout.LayoutParams(dp(60),dp(80)));
  LinearLayout info=new LinearLayout(c);info.setOrientation(LinearLayout.VERTICAL);info.setPadding(dp(14),0,0,0);
  TextView name=NativeSheet.text(c,game.optString("nome"),15,NativeTheme.text(c));name.setTypeface(null,Typeface.BOLD);name.setMaxLines(2);name.setEllipsize(android.text.TextUtils.TruncateAt.END);info.addView(name);
  info.addView(new ConceptUi.Bar(c,p,ConceptUi.GOLD,light?NativeTheme.blend(NativeTheme.panel(c),ThemeTone.of(getContext(),0xffa78bfa),.25f):ThemeTone.of(getContext(),0xff2c2448)),ConceptUi.barParams(c,6,8));
  TextView left=NativeSheet.text(c,"Faltam "+AchievementHunt.label(Math.max(0,100-p))+" · "+AchievementHunt.label(p),12,light?NativeTheme.muted(c):ConceptUi.VIOLET_TEXT);left.setPadding(0,dp(8),0,0);info.addView(left);
  card.addView(info,new LinearLayout.LayoutParams(0,-2,1));card.setContentDescription("Próxima platina: "+game.optString("nome")+", "+AchievementHunt.label(p));
  card.setOnClickListener(v->new AccountRepository(c).details(game,(rows,error)->{if(error!=null||rows==null||rows.optJSONObject(0)==null){Toast.makeText(c,error==null?"Não foi possível abrir o jogo.":error,Toast.LENGTH_LONG).show();return;}TitleDetailsDialog.show(c,rows.optJSONObject(0),false,(u,d)->{});}));
  wrap.addView(card,new LinearLayout.LayoutParams(-1,-2));
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,dp(4),0,dp(2));wrap.setLayoutParams(lp);return wrap;
 }
 private int dp(int n){return NativeSheet.dp(getContext(),n);}
 /** Anel de progresso desenhado à mão, com o número no centro. */
 static final class Ring extends View {
  private final int value,color,strokeDp;private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);private final RectF box=new RectF();
  Ring(Context c,int value,int color){this(c,value,color,9);}
  Ring(Context c,int value,int color,int strokeDp){super(c);this.value=Math.max(0,Math.min(100,value));this.color=color;this.strokeDp=strokeDp;}
  @Override protected void onDraw(Canvas canvas){
   float d=getResources().getDisplayMetrics().density,size=Math.min(getWidth(),getHeight()),stroke=Math.min(strokeDp*d,size/6f);box.set(stroke/2,stroke/2,size-stroke/2,size-stroke/2);
   paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(stroke);paint.setStrokeCap(Paint.Cap.ROUND);paint.setColor(NativeTheme.blend(NativeTheme.panel(getContext()),NativeTheme.text(getContext()),.12f));canvas.drawArc(box,0,360,false,paint);
   paint.setColor(color);if(value>0)canvas.drawArc(box,-90,360f*value/100f,false,paint);
   paint.setStyle(Paint.Style.FILL);paint.setColor(NativeTheme.text(getContext()));paint.setTextSize(Math.min(22*d,size*.26f));paint.setTypeface(Typeface.DEFAULT_BOLD);paint.setTextAlign(Paint.Align.CENTER);
   canvas.drawText(value+"%",size/2f,size/2f-(paint.descent()+paint.ascent())/2f,paint);
  }
 }
}
