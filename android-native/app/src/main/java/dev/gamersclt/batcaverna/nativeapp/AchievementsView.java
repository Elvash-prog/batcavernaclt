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
 private void render(JSONArray games){
  Context c=getContext();root.removeAllViews();AchievementHunt.Groups g=AchievementHunt.group(games);
  if(g.tracked==0){LinearLayout empty=AchievementHunt.panel(c);empty.addView(AchievementHunt.eyebrow(c,"CONQUISTAS"));TextView t=NativeSheet.text(c,"Nenhum progresso ainda",20,0xfff3f4f8);t.setTypeface(null,Typeface.BOLD);empty.addView(t);empty.addView(NativeSheet.text(c,"Vincule sua Steam e sincronize a biblioteca no PC para ver o progresso das conquistas aqui.",14,0xffbfc8d5));root.addView(empty);return;}
  root.addView(summary(c,g));
  JSONObject next=!g.near.isEmpty()?g.near.get(0):!g.progress.isEmpty()?g.progress.get(0):null;
  if(next!=null)root.addView(nextPlatinum(c,next));
  AchievementHunt.section(c,root,"🔥 Quase lá",g.near,0);
  AchievementHunt.section(c,root,"🎯 Em andamento",g.progress,0);
  AchievementHunt.section(c,root,"🏆 Completos",g.done,0);
 }
 /** Anel com a média e quatro números ao lado. */
 private View summary(Context c,AchievementHunt.Groups g){
  LinearLayout box=new LinearLayout(c);box.setGravity(Gravity.CENTER_VERTICAL);int p=dp(18);box.setPadding(p,p,p,p);box.setBackground(AppStyle.surface(box,NativeTheme.panel(c),24));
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
  TextView h=NativeSheet.text(c,"Próxima platina",17,NativeTheme.text(c));h.setTypeface(null,Typeface.BOLD);h.setPadding(0,0,0,dp(8));wrap.addView(h);
  View row=AchievementHunt.row(c,game,"FALTAM "+AchievementHunt.label(Math.max(0,100-AchievementHunt.pct(game)))+" PARA 100%");
  row.setBackground(AppStyle.interactive(row,NativeTheme.blend(NativeTheme.panel(c),0xffa78bfa,.16f),20));wrap.addView(row,new LinearLayout.LayoutParams(-1,-2));
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,0,0,dp(4));wrap.setLayoutParams(lp);return wrap;
 }
 private int dp(int n){return NativeSheet.dp(getContext(),n);}
 /** Anel de progresso desenhado à mão, com o número no centro. */
 static final class Ring extends View {
  private final int value,color;private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);private final RectF box=new RectF();
  Ring(Context c,int value,int color){super(c);this.value=Math.max(0,Math.min(100,value));this.color=color;}
  @Override protected void onDraw(Canvas canvas){
   float d=getResources().getDisplayMetrics().density,stroke=9*d,size=Math.min(getWidth(),getHeight());box.set(stroke/2,stroke/2,size-stroke/2,size-stroke/2);
   paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(stroke);paint.setStrokeCap(Paint.Cap.ROUND);paint.setColor(NativeTheme.blend(NativeTheme.panel(getContext()),NativeTheme.text(getContext()),.12f));canvas.drawArc(box,0,360,false,paint);
   paint.setColor(color);if(value>0)canvas.drawArc(box,-90,360f*value/100f,false,paint);
   paint.setStyle(Paint.Style.FILL);paint.setColor(NativeTheme.text(getContext()));paint.setTextSize(22*d);paint.setTypeface(Typeface.DEFAULT_BOLD);paint.setTextAlign(Paint.Align.CENTER);
   canvas.drawText(value+"%",size/2f,size/2f-(paint.descent()+paint.ascent())/2f,paint);
  }
 }
}
