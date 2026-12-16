package dev.gamersclt.batcaverna.nativeapp;
import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.*;
/** "Caça às conquistas": progresso de conquistas da Steam de todos os jogos, do mais perto de 100% ao mais longe. */
final class AchievementHunt {
 private AchievementHunt(){}
 static final class Groups {final List<JSONObject> near=new ArrayList<>(),progress=new ArrayList<>(),done=new ArrayList<>();int untouched,tracked,average;}
 static double pct(JSONObject g){if(g==null||g.isNull("conquistas"))return -1;double v=g.optDouble("conquistas",-1);return Double.isNaN(v)?-1:Math.max(0,Math.min(100,v));}
 /** Separa os jogos com progresso: quase lá (75%+), em andamento e completos (100%). */
 static Groups group(JSONArray games){
  Groups out=new Groups();double sum=0;
  for(int i=0;games!=null&&i<games.length();i++){JSONObject g=games.optJSONObject(i);if(g==null||!"jogos".equals(g.optString("categoria","jogos")))continue;double p=pct(g);if(p<0)continue;
   out.tracked++;sum+=p;if(p>=100)out.done.add(g);else if(p>=75)out.near.add(g);else if(p>0)out.progress.add(g);else out.untouched++;}
  Comparator<JSONObject> byPct=(a,b)->{int c=Double.compare(pct(b),pct(a));return c!=0?c:a.optString("nome").compareToIgnoreCase(b.optString("nome"));};
  Collections.sort(out.near,byPct);Collections.sort(out.progress,byPct);
  Collections.sort(out.done,(a,b)->{int c=b.optString("updated_at").compareTo(a.optString("updated_at"));return c!=0?c:a.optString("nome").compareToIgnoreCase(b.optString("nome"));});
  out.average=out.tracked==0?0:(int)Math.round(sum/out.tracked);return out;
 }
 static String label(double p){return p>=100?"100%":(Math.round(p*10)/10.0+"%").replace(".0%","%").replace('.',',');}
 /** Cartão do Início: média, completos e o jogo mais perto de 100%. */
 static View card(Context c,JSONArray games){
  Groups g=group(games);if(g.tracked==0)return null;
  LinearLayout box=panel(c);box.addView(eyebrow(c,"CAÇA ÀS CONQUISTAS"));
  TextView big=NativeSheet.text(c,g.average+"% de média",22,0xfff3f4f8);big.setTypeface(null,Typeface.BOLD);box.addView(big);
  box.addView(NativeSheet.text(c,g.done.size()+(g.done.size()==1?" jogo completo":" jogos completos")+" · "+g.tracked+" com conquistas",12,0xff9ca9b8));
  JSONObject next=!g.near.isEmpty()?g.near.get(0):!g.progress.isEmpty()?g.progress.get(0):null;
  if(next!=null){View row=row(c,next,next==(g.near.isEmpty()?null:g.near.get(0))?"MAIS PERTO DOS 100%":"SEU MELHOR PROGRESSO");LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,NativeSheet.dp(c,10),0,0);box.addView(row,lp);}
  Button all=new Button(c);all.setText("Ver todas as conquistas");all.setAllCaps(false);AppStyle.button(all,false);LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(-1,-2);bp.setMargins(0,NativeSheet.dp(c,10),0,0);box.addView(all,bp);
  all.setOnClickListener(v->show(c,games));return box;
 }
 /** Tela completa, com as três seções. */
 static void show(Context c,JSONArray games){
  Groups g=group(games);NativeSheet sheet=new NativeSheet(c,"Caça às conquistas");
  LinearLayout head=panel(c);TextView big=NativeSheet.text(c,g.average+"%",34,0xfff3f4f8);big.setTypeface(null,Typeface.BOLD);head.addView(eyebrow(c,"MÉDIA DE CONQUISTAS"));head.addView(big);
  head.addView(NativeSheet.text(c,g.done.size()+" completos · "+g.near.size()+" quase lá · "+g.progress.size()+" em andamento",13,0xffc9d0dc));
  if(g.untouched>0)head.addView(NativeSheet.text(c,g.untouched+(g.untouched==1?" jogo ainda sem nenhuma conquista.":" jogos ainda sem nenhuma conquista."),12,0xff9ca9b8));
  sheet.body.addView(head);
  section(c,sheet.body,"🔥 Quase lá",g.near,0);
  section(c,sheet.body,"🎯 Em andamento",g.progress,0);
  section(c,sheet.body,"🏆 Completos",g.done,30);
  if(g.tracked==0)sheet.body.addView(NativeSheet.text(c,"Vincule sua Steam e sincronize a biblioteca no PC para ver o progresso das conquistas aqui.",14,0xffbfc8d5));
  sheet.show();
 }
 private static void section(Context c,LinearLayout parent,String title,List<JSONObject> list,int max){
  if(list.isEmpty())return;TextView h=NativeSheet.text(c,title+"  ·  "+list.size(),15,0xfff3f4f8);h.setTypeface(null,Typeface.BOLD);h.setPadding(0,NativeSheet.dp(c,16),0,NativeSheet.dp(c,4));parent.addView(h);
  int n=max>0?Math.min(max,list.size()):list.size();for(int i=0;i<n;i++){LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,NativeSheet.dp(c,6),0,0);parent.addView(row(c,list.get(i),null),lp);}
 }
 private static View row(Context c,JSONObject g,String eyebrow){
  double p=pct(g);LinearLayout row=new LinearLayout(c);row.setGravity(Gravity.CENTER_VERTICAL);int pad=NativeSheet.dp(c,8);row.setPadding(pad,pad,NativeSheet.dp(c,12),pad);
  row.setBackground(AppStyle.interactive(row,(NativeTheme.panel(c)&0xffffff)|0xcc000000,14));
  ImageView img=new ImageView(c);int w=NativeSheet.dp(c,44);img.setScaleType(ImageView.ScaleType.CENTER_CROP);GradientDrawable ph=new GradientDrawable();ph.setCornerRadius(NativeSheet.dp(c,8));ph.setColor(NativeTheme.blend(NativeTheme.panel(c),NativeTheme.accent(c),.3f));img.setBackground(ph);img.setClipToOutline(true);img.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
  MobileArtworkLoader.load(img,g,false,SessionPreferences.get(c).getBoolean(MobileCoverPolicy.preferenceKey(false),false));row.addView(img,new LinearLayout.LayoutParams(w,w*4/3));
  LinearLayout info=new LinearLayout(c);info.setOrientation(LinearLayout.VERTICAL);info.setPadding(NativeSheet.dp(c,12),0,0,0);
  if(eyebrow!=null)info.addView(eyebrow(c,eyebrow));
  TextView name=NativeSheet.text(c,g.optString("nome"),15,0xfff3f4f8);name.setSingleLine(true);name.setEllipsize(android.text.TextUtils.TruncateAt.END);info.addView(name);
  ProgressBar bar=new ProgressBar(c,null,android.R.attr.progressBarStyleHorizontal);bar.setMax(1000);bar.setProgress((int)Math.round(p*10));bar.setProgressTintList(android.content.res.ColorStateList.valueOf(p>=100?0xfff4c44c:NativeTheme.accent(c)));
  LinearLayout.LayoutParams mp=new LinearLayout.LayoutParams(-1,NativeSheet.dp(c,8));mp.setMargins(0,NativeSheet.dp(c,6),0,NativeSheet.dp(c,2));info.addView(bar,mp);
  info.addView(NativeSheet.text(c,label(p)+(p>=100?" · completo":" das conquistas"),12,p>=100?0xfff4c44c:0xff9ca9b8));
  row.addView(info,new LinearLayout.LayoutParams(0,-2,1));
  row.setContentDescription(g.optString("nome")+", "+label(p)+" das conquistas");
  row.setOnClickListener(v->new AccountRepository(c).details(g,(rows,error)->{if(error!=null||rows==null||rows.optJSONObject(0)==null){Toast.makeText(c,error==null?"Não foi possível abrir o jogo.":error,Toast.LENGTH_LONG).show();return;}TitleDetailsDialog.show(c,rows.optJSONObject(0),false,(u,d)->{});}));
  return row;
 }
 private static LinearLayout panel(Context c){LinearLayout v=new LinearLayout(c);v.setOrientation(LinearLayout.VERTICAL);int p=NativeSheet.dp(c,14);v.setPadding(p,NativeSheet.dp(c,12),p,NativeSheet.dp(c,12));v.setBackground(AppStyle.surface(v,NativeTheme.panelDark(c),20));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,NativeSheet.dp(c,6),0,NativeSheet.dp(c,6));v.setLayoutParams(lp);return v;}
 private static TextView eyebrow(Context c,String s){TextView t=NativeSheet.text(c,s,11,NativeTheme.accent(c));t.setTypeface(null,Typeface.BOLD);t.setLetterSpacing(.18f);return t;}
}
