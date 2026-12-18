package dev.gamersclt.batcaverna.nativeapp;

import android.content.Context;
import android.graphics.*;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Primeira abertura neste aparelho: "Preparando sua caverna" com as etapas de verdade (conta,
 * biblioteca, primeiras capas e tema). Nas próximas vezes o app abre direto. Dá para pular.
 */
final class FirstRunView extends FrameLayout {
 static final String KEY="first_run_v1";
 private static final long LIMIT_MS=10000,COVERS_MS=6000;
 private static final String[][] STEPS={{"account","Conectando à sua conta"},{"library","Trazendo sua biblioteca"},{"covers","Buscando capas e artes"},{"theme","Aplicando seu tema"}};
 private final Handler main=new Handler(Looper.getMainLooper());
 private final Ring ring;private final ProgressBar bar;private final LinearLayout list,coverHolder;
 private final float[] progress=new float[STEPS.length];
 private boolean finished;

 static boolean needed(Context c){return !SessionPreferences.get(c).getBoolean(KEY,false);}
 static void reset(Context c){SessionPreferences.get(c).edit().remove(KEY).apply();}

 /** Mostra a tela por cima do app, se for a primeira abertura. */
 static void showIfNeeded(android.app.Activity activity){
  if(!needed(activity)||activity.getWindow().getDecorView().findViewWithTag("first-run")!=null)return;
  FirstRunView view=new FirstRunView(activity);
  activity.addContentView(view,new LayoutParams(-1,-1));view.start();
 }

 FirstRunView(Context c){
  super(c);setTag("first-run");setClickable(true);setFocusable(true);setBackground(new ThemeScene(c));
  setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
  coverHolder=new LinearLayout(c);coverHolder.setAlpha(0f);coverHolder.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);addView(coverHolder,new LayoutParams(-2,-2));
  ScrollView scroll=new ScrollView(c);scroll.setFillViewport(true);addView(scroll,new LayoutParams(-1,-1));
  LinearLayout box=new LinearLayout(c);box.setOrientation(LinearLayout.VERTICAL);box.setGravity(Gravity.CENTER);int pad=dp(28);box.setPadding(pad,pad,pad,pad);scroll.addView(box,new ScrollView.LayoutParams(-1,-1));
  FrameLayout badge=new FrameLayout(c);box.addView(badge,new LinearLayout.LayoutParams(dp(120),dp(120)));
  ring=new Ring(c);badge.addView(ring,new LayoutParams(-1,-1));
  ImageView logo=new ImageView(c);logo.setImageResource(R.drawable.app_logo);logo.setScaleType(ImageView.ScaleType.FIT_CENTER);logo.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);badge.addView(logo,new LayoutParams(dp(68),dp(68),Gravity.CENTER));
  TextView title=NativeSheet.text(c,"Preparando sua caverna",24,NativeTheme.text(c));title.setTypeface(null,Typeface.BOLD);title.setGravity(Gravity.CENTER);box.addView(title,margins(-1,-2,22,8));
  TextView lead=NativeSheet.text(c,"Isso só demora assim na primeira vez. Nas próximas, o app abre direto.",14,NativeTheme.muted(c));lead.setGravity(Gravity.CENTER);box.addView(lead,margins(-1,-2,0,20));
  LinearLayout card=new LinearLayout(c);card.setOrientation(LinearLayout.VERTICAL);int cp=dp(16);card.setPadding(cp,cp,cp,cp);
  android.graphics.drawable.GradientDrawable bg=new android.graphics.drawable.GradientDrawable();bg.setColor((NativeTheme.panel(c)&0xffffff)|0xe6000000);bg.setCornerRadius(dp(20));bg.setStroke(Math.max(1,dp(1)),NativeTheme.border(c));card.setBackground(bg);
  box.addView(card,new LinearLayout.LayoutParams(Math.min(getResources().getDisplayMetrics().widthPixels-dp(56),dp(420)),-2));
  list=new LinearLayout(c);list.setOrientation(LinearLayout.VERTICAL);card.addView(list);
  for(String[] step:STEPS){LinearLayout row=new LinearLayout(c);row.setGravity(Gravity.CENTER_VERTICAL);row.setTag("first-run-"+step[0]);row.setMinimumHeight(dp(40));
   TextView mark=NativeSheet.text(c,"○",16,NativeTheme.muted(c));mark.setGravity(Gravity.CENTER);row.addView(mark,new LinearLayout.LayoutParams(dp(28),-2));
   TextView name=NativeSheet.text(c,step[1],14,NativeTheme.text(c));row.addView(name,new LinearLayout.LayoutParams(0,-2,1));
   TextView state=NativeSheet.text(c,"na fila",12,NativeTheme.muted(c));row.addView(state);list.addView(row);}
  bar=new ProgressBar(c,null,android.R.attr.progressBarStyleHorizontal);bar.setMax(100);bar.setProgressTintList(android.content.res.ColorStateList.valueOf(NativeTheme.accent(c)));card.addView(bar,margins(-1,dp(6),12,0));
  Button skip=new Button(c);skip.setText("Pular");skip.setTag("first-run-skip");AppStyle.button(skip,false);skip.setOnClickListener(v->finish());box.addView(skip,margins(-2,-2,16,0));
 }

 void start(){
  step(0,1f,"pronto");step(1,.5f,"carregando…");
  main.postDelayed(this::finish,LIMIT_MS);
  new AccountRepository(getContext()).profileLibrary((rows,error)->{
   if(finished)return;
   if(error!=null||rows==null){step(1,1f,"vai carregar na biblioteca");step(2,1f,"depois");theme();return;}
   step(1,1f,rows.length()==1?"1 título":rows.length()+" títulos");covers(rows);
  });
 }
 /** Baixa de verdade as primeiras capas (ficam no cache das imagens) e mostra quantas chegaram. */
 private void covers(JSONArray rows){
  boolean vertical=SessionPreferences.get(getContext()).getBoolean(MobileCoverPolicy.preferenceKey(false),true);
  int columns=CardLayout.columns(getContext(),ResponsivePolicy.columns(getResources().getConfiguration().screenWidthDp-52,getResources().getConfiguration().fontScale));
  int width=Math.max(dp(80),(getResources().getDisplayMetrics().widthPixels-dp(52))/Math.max(1,columns)),height=vertical?width*3/2:width*9/16;
  java.util.List<ImageView> views=new java.util.ArrayList<>();int[] failed={0};
  for(int i=0;i<rows.length()&&views.size()<8;i++){JSONObject row=rows.optJSONObject(i);if(row==null)continue;String cover=row.optString("capa",""),appid=row.optString("steam_appid","");if((cover.isEmpty()||cover.equals("null"))&&appid.isEmpty())continue;
   ImageView image=new ImageView(getContext());coverHolder.addView(image,new LinearLayout.LayoutParams(width,height));views.add(image);AccountImageLoader.loadMobile(image,cover,appid,vertical,()->failed[0]++);}
  if(views.isEmpty()){step(2,1f,"nenhuma ainda");theme();return;}
  long begin=System.currentTimeMillis();
  Runnable poll=new Runnable(){public void run(){if(finished)return;int ready=0;for(ImageView v:views)if(v.getDrawable() instanceof android.graphics.drawable.BitmapDrawable)ready++;int total=views.size(),done=ready+failed[0];
   step(2,done/(float)total,ready+" de "+total);
   if(done>=total||System.currentTimeMillis()-begin>COVERS_MS){step(2,1f,ready+" de "+total);theme();return;}main.postDelayed(this,200);}};
  main.post(poll);
 }
 private void theme(){if(finished)return;step(3,1f,NativeTheme.LABELS[NativeTheme.index(getContext())]);main.postDelayed(this::finish,450);}
 private void step(int index,float value,String text){
  progress[index]=value;LinearLayout row=(LinearLayout)list.getChildAt(index);TextView mark=(TextView)row.getChildAt(0),state=(TextView)row.getChildAt(2);
  state.setText(text);boolean done=value>=1f;mark.setText(done?"✓":"◔");mark.setTextColor(done?NativeTheme.accent(getContext()):NativeTheme.muted(getContext()));state.setTextColor(done?NativeTheme.muted(getContext()):NativeTheme.accent(getContext()));
  float total=0;for(float p:progress)total+=p;int pct=Math.round(total/STEPS.length*100);bar.setProgress(pct);ring.set(pct/100f);
  setContentDescription("Preparando sua caverna, "+pct+" por cento");
 }
 void finish(){
  if(finished)return;finished=true;main.removeCallbacksAndMessages(null);SessionPreferences.get(getContext()).edit().putBoolean(KEY,true).apply();
  if(!NativeMotion.enabled(this)){removeSelf();return;}
  animate().alpha(0f).setDuration(320).withEndAction(this::removeSelf).start();
 }
 private void removeSelf(){if(getParent() instanceof android.view.ViewGroup)((android.view.ViewGroup)getParent()).removeView(this);}
 @Override protected void onDetachedFromWindow(){main.removeCallbacksAndMessages(null);animate().cancel();super.onDetachedFromWindow();}
 private LinearLayout.LayoutParams margins(int w,int h,int top,int bottom){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(w,h);p.gravity=Gravity.CENTER_HORIZONTAL;p.setMargins(0,dp(top),0,dp(bottom));return p;}
 private int dp(int n){return NativeSheet.dp(getContext(),n);}

 /** Anel de progresso em volta do logo. */
 private static final class Ring extends View {
  private final Paint track=new Paint(Paint.ANTI_ALIAS_FLAG),arc=new Paint(Paint.ANTI_ALIAS_FLAG);private final RectF box=new RectF();private float value;
  Ring(Context c){super(c);float w=6*c.getResources().getDisplayMetrics().density;track.setStyle(Paint.Style.STROKE);track.setStrokeWidth(w);track.setColor(NativeTheme.border(c));arc.setStyle(Paint.Style.STROKE);arc.setStrokeWidth(w);arc.setStrokeCap(Paint.Cap.ROUND);arc.setColor(NativeTheme.accent(c));}
  void set(float v){value=Math.max(0,Math.min(1,v));invalidate();}
  @Override protected void onDraw(Canvas canvas){float inset=track.getStrokeWidth();box.set(inset,inset,getWidth()-inset,getHeight()-inset);canvas.drawOval(box,track);canvas.drawArc(box,-90,360*value,false,arc);}
 }
}
