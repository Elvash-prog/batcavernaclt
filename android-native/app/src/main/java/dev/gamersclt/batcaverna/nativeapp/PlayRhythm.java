package dev.gamersclt.batcaverna.nativeapp;
import android.app.AlertDialog;
import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.view.View;
import android.widget.*;
import org.json.*;
import java.text.Normalizer;
import java.util.*;
/** "Seu ritmo" no Início: horas no PC por semana, metas do ano e sorteio do backlog (mesmos dados do Windows). */
final class PlayRhythm {
 private PlayRhythm(){}
 private static String norm(String v){return Normalizer.normalize(v==null?"":v,Normalizer.Form.NFD).replaceAll("\\p{M}","").toLowerCase(Locale.ROOT);}
 private static int yearOf(String v){return v!=null&&v.matches("^[12][0-9]{3}-.*")?Integer.parseInt(v.substring(0,4)):0;}
 static boolean finished(JSONObject g){return norm(g.optString("status")).matches("(?s).*(zerad|platina|100%|conclu|finaliz).*");}
 static boolean backlog(JSONObject g){return norm(g.optString("status")).contains("backlog");}
 static List<String> genres(JSONObject g){List<String> out=new ArrayList<>();JSONArray a=g.optJSONArray("generos");if(a!=null){for(int i=0;i<a.length();i++){String v=a.optString(i).trim();if(!v.isEmpty())out.add(v);}return out;}String raw=g.optString("generos","");if(raw.equals("null"))return out;for(String v:raw.split("\\s*[•,|]\\s*"))if(!v.trim().isEmpty())out.add(v.trim());return out;}
 static String platform(JSONObject g){String p=g.optString("plataforma","");return p.equals("null")?"":p.replaceAll("^[^\\p{L}\\p{N}]+","").trim();}
 static double estimate(JSONObject g){Object raw=g.opt("tempo_est");if(raw==null||raw==JSONObject.NULL)return 0;try{double v=Double.parseDouble(String.valueOf(raw).replace(',','.'));return Double.isNaN(v)||v<0?0:v;}catch(NumberFormatException e){return 0;}}
 /** Curto: até 15 h · Médio: 15 a 40 h · Longo: mais de 40 h (pela estimativa do título). */
 static String duration(JSONObject g){double h=estimate(g);return h<=0?"":h<=15?"curto":h<=40?"medio":"longo";}

 static final class Progress {int year,done,finishGoal,finishPct,backlog,backlogLeft;Integer backlogGoal;}
 static Progress progress(JSONArray games,JSONObject goals,int year){
  Progress p=new Progress();p.year=year;
  for(int i=0;games!=null&&i<games.length();i++){JSONObject g=games.optJSONObject(i);if(g==null)continue;if(finished(g)&&yearOf(g.optString("data"))==year)p.done++;if(backlog(g))p.backlog++;}
  if(goals!=null&&goals.optInt("year")==year&&goals.optInt("finish_goal")>0)p.finishGoal=goals.optInt("finish_goal");
  if(goals!=null&&goals.has("backlog_goal")&&!goals.isNull("backlog_goal"))p.backlogGoal=goals.optInt("backlog_goal");
  p.finishPct=p.finishGoal>0?Math.min(100,Math.round(p.done*100f/p.finishGoal)):0;p.backlogLeft=p.backlogGoal==null?0:Math.max(0,p.backlog-p.backlogGoal);return p;
 }
 /** Valores presentes no backlog, do mais comum para o menos comum. */
 static List<String> options(JSONArray games,boolean genre){
  final Map<String,Integer> count=new LinkedHashMap<>();
  for(int i=0;games!=null&&i<games.length();i++){JSONObject g=games.optJSONObject(i);if(g==null||!backlog(g))continue;List<String> values=genre?genres(g):Collections.singletonList(platform(g));for(String v:values)if(!v.isEmpty()){Integer n=count.get(v);count.put(v,n==null?1:n+1);}}
  List<String> out=new ArrayList<>(count.keySet());Collections.sort(out,new Comparator<String>(){public int compare(String a,String b){int d=count.get(b)-count.get(a);return d!=0?d:a.compareTo(b);}});return out;
 }
 static List<JSONObject> candidates(JSONArray games,String genre,String platform,String duration){
  List<JSONObject> out=new ArrayList<>();
  for(int i=0;games!=null&&i<games.length();i++){JSONObject g=games.optJSONObject(i);if(g==null||!backlog(g))continue;
   if(genre!=null&&!genre.isEmpty()&&!genres(g).contains(genre))continue;if(platform!=null&&!platform.isEmpty()&&!platform.equals(platform(g)))continue;if(duration!=null&&!duration.isEmpty()&&!duration.equals(duration(g)))continue;out.add(g);}
  return out;
 }
 static JSONObject raffle(List<JSONObject> pool,Random random,JSONObject avoid){
  List<JSONObject> list=new ArrayList<>(pool);if(list.size()>1&&avoid!=null){Iterator<JSONObject> it=list.iterator();while(it.hasNext()){JSONObject g=it.next();if(g==avoid||(!avoid.optString("id").isEmpty()&&avoid.optString("id").equals(g.optString("id"))))it.remove();}}
  return list.isEmpty()?null:list.get(random.nextInt(list.size()));
 }
 static String fmt(double h){return h>=10?String.format(new Locale("pt","BR"),"%d h",Math.round(h)):String.format(new Locale("pt","BR"),"%.1f h",h).replace(",0 h"," h");}

 // ——— Interface ———
 static View create(Context c){
  LinearLayout root=new LinearLayout(c);root.setOrientation(LinearLayout.VERTICAL);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,NativeSheet.dp(c,6),0,NativeSheet.dp(c,6));root.setLayoutParams(lp);
  load(c,root);return root;
 }
 private static void load(Context c,LinearLayout root){
  root.removeAllViews();TextView title=NativeSheet.text(c,"Seu ritmo",17,0xffe9e4f2);title.setTypeface(null,Typeface.BOLD);root.addView(title);TextView state=NativeSheet.text(c,"Calculando suas horas e metas…",13,0xff9ca9b8);root.addView(state);
  new AccountRepository(c).playRhythm((rows,error)->{if(error!=null||rows==null){state.setText(error==null?"Resumo indisponível.":error);return;}root.removeView(state);
   JSONObject summary=rows.optJSONObject(0);JSONObject extra=rows.optJSONObject(1);JSONArray games=extra==null?new JSONArray():extra.optJSONArray("games");if(games==null)games=new JSONArray();int year=Retrospective.year(System.currentTimeMillis());
   root.addView(hours(c,summary,year));root.addView(goals(c,root,games,summary==null?null:summary.optJSONObject("goals"),year));root.addView(raffle(c,games));});
 }
 private static LinearLayout card(Context c){LinearLayout v=new LinearLayout(c);v.setOrientation(LinearLayout.VERTICAL);int p=NativeSheet.dp(c,14);v.setPadding(p,NativeSheet.dp(c,12),p,NativeSheet.dp(c,12));v.setBackground(AppStyle.surface(v,NativeTheme.panelDark(c),20));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,NativeSheet.dp(c,6),0,NativeSheet.dp(c,6));v.setLayoutParams(lp);return v;}
 private static TextView eyebrow(Context c,String s){TextView t=NativeSheet.text(c,s,11,NativeTheme.accent(c));t.setTypeface(null,Typeface.BOLD);t.setLetterSpacing(.18f);return t;}
 private static View hours(Context c,JSONObject summary,int year){
  LinearLayout box=card(c);box.addView(eyebrow(c,"HORAS NO PC"));JSONArray weeks=summary==null?null:summary.optJSONArray("weeks");JSONObject years=summary==null?null:summary.optJSONObject("years");JSONObject y=years==null?null:years.optJSONObject(String.valueOf(year));double total=y==null?0:y.optDouble("hours",0);
  TextView big=NativeSheet.text(c,fmt(total)+"  em "+year,24,0xfff3f4f8);big.setTypeface(null,Typeface.BOLD);box.addView(big);
  double[] values=new double[weeks==null?0:weeks.length()];boolean any=total>0;for(int i=0;i<values.length;i++){values[i]=weeks.optJSONObject(i)==null?0:weeks.optJSONObject(i).optDouble("hours",0);if(values[i]>0)any=true;}
  if(values.length>0){box.addView(new Bars(c,values),new LinearLayout.LayoutParams(-1,NativeSheet.dp(c,84)));box.addView(NativeSheet.text(c,"Últimas "+values.length+" semanas · esta semana "+fmt(values[values.length-1]),12,0xff9ca9b8));}
  if(!any)box.addView(NativeSheet.text(c,"Jogue no PC com o BatCaverna aberto no Windows: o tempo é registrado sozinho.",13,0xff9ca9b8));
  return box;
 }
 private static View meter(Context c,int percent){ProgressBar bar=new ProgressBar(c,null,android.R.attr.progressBarStyleHorizontal);bar.setMax(100);bar.setProgress(percent);bar.setProgressTintList(android.content.res.ColorStateList.valueOf(NativeTheme.accent(c)));bar.setLayoutParams(new LinearLayout.LayoutParams(-1,NativeSheet.dp(c,10)));return bar;}
 private static View goals(Context c,LinearLayout root,JSONArray games,JSONObject goals,int year){
  Progress p=progress(games,goals,year);LinearLayout box=card(c);box.addView(eyebrow(c,"METAS DE "+year));
  if(p.finishGoal>0){box.addView(NativeSheet.text(c,"Zerar em "+year+": "+p.done+" de "+p.finishGoal,14,0xfff3f4f8));box.addView(meter(c,p.finishPct));box.addView(NativeSheet.text(c,p.done>=p.finishGoal?"Meta batida! 🎉":"Faltam "+(p.finishGoal-p.done),12,0xff9ca9b8));}
  else box.addView(NativeSheet.text(c,p.done+" zerados em "+year+" · defina quantos quer zerar no ano.",14,0xfff3f4f8));
  if(p.backlogGoal!=null){box.addView(NativeSheet.text(c,"Backlog até "+p.backlogGoal+": "+p.backlog+" na fila",14,0xfff3f4f8));box.addView(meter(c,p.backlog<=p.backlogGoal?100:Math.max(4,Math.round(p.backlogGoal*100f/Math.max(1,p.backlog)))));box.addView(NativeSheet.text(c,p.backlogLeft>0?"Faltam "+p.backlogLeft+" para a meta":"Meta batida! 🎉",12,0xff9ca9b8));}
  else box.addView(NativeSheet.text(c,p.backlog+" jogos no backlog · defina até quantos quer chegar.",14,0xfff3f4f8));
  Button edit=new Button(c);edit.setText(p.finishGoal>0||p.backlogGoal!=null?"Editar metas":"Definir metas");AppStyle.button(edit,false);box.addView(edit);
  edit.setOnClickListener(v->{LinearLayout form=new LinearLayout(c);form.setOrientation(LinearLayout.VERTICAL);int pad=NativeSheet.dp(c,18);form.setPadding(pad,NativeSheet.dp(c,8),pad,0);
   EditText finish=NativeSheet.input(c,"Zerar no ano (ex.: 24)",4);finish.setInputType(InputType.TYPE_CLASS_NUMBER);if(p.finishGoal>0)finish.setText(String.valueOf(p.finishGoal));
   EditText back=NativeSheet.input(c,"Backlog até (ex.: "+Math.max(0,p.backlog-20)+")",6);back.setInputType(InputType.TYPE_CLASS_NUMBER);if(p.backlogGoal!=null)back.setText(String.valueOf(p.backlogGoal));form.addView(finish);form.addView(back);
   new AlertDialog.Builder(c).setTitle("Metas de "+year).setView(form).setNegativeButton("Cancelar",null).setPositiveButton("Salvar",(d,w)->{int f=parse(finish.getText().toString(),0);String b=back.getText().toString().trim();
    new AccountRepository(c).saveGoals(year,f,b.isEmpty()?null:parse(b,0),(rows,error)->{if(error!=null){Toast.makeText(c,error,Toast.LENGTH_LONG).show();return;}load(c,root);});}).show();});
  return box;
 }
 private static int parse(String v,int fallback){try{return Integer.parseInt(v.trim());}catch(NumberFormatException e){return fallback;}}
 private static View raffle(Context c,JSONArray games){
  LinearLayout box=card(c);box.addView(eyebrow(c,"SORTEIO DO BACKLOG"));int total=candidates(games,"","","").size();box.addView(NativeSheet.text(c,total+" jogos na fila",13,0xff9ca9b8));
  List<String> genreList=options(games,true),platformList=options(games,false);if(genreList.size()>40)genreList=genreList.subList(0,40);
  final String[] genreValues=withAny(genreList),platformValues=withAny(platformList),durationValues={"Qualquer duração","Curto (até 15 h)","Médio (15–40 h)","Longo (40 h+)"};final String[] durationKeys={"","curto","medio","longo"};
  Spinner genre=NativeSheet.options(c,label("Gênero",genreValues)),platform=NativeSheet.options(c,label("Plataforma",platformValues)),duration=NativeSheet.options(c,durationValues);box.addView(genre);box.addView(platform);box.addView(duration);
  Button draw=new Button(c);draw.setText("🎲 Sortear");AppStyle.button(draw,true);draw.setEnabled(total>0);box.addView(draw);
  LinearLayout result=new LinearLayout(c);result.setOrientation(LinearLayout.HORIZONTAL);result.setPadding(0,NativeSheet.dp(c,10),0,0);box.addView(result);
  final JSONObject[] last={null};
  View.OnClickListener roll=v->{int gi=genre.getSelectedItemPosition(),pi=platform.getSelectedItemPosition(),di=duration.getSelectedItemPosition();
   List<JSONObject> pool=candidates(games,gi>0?genreValues[gi]:"",pi>0?platformValues[pi]:"",durationKeys[Math.max(0,di)]);last[0]=raffle(pool,new Random(),last[0]);show(c,result,last[0]);};
  draw.setOnClickListener(roll);result.setTag(roll);return box;
 }
 private static String[] withAny(List<String> values){String[] out=new String[values.size()+1];out[0]="";for(int i=0;i<values.size();i++)out[i+1]=values.get(i);return out;}
 private static String[] label(String name,String[] values){String[] out=new String[values.length];for(int i=0;i<values.length;i++)out[i]=i==0?name+": qualquer":values[i];return out;}
 private static void show(Context c,LinearLayout result,JSONObject g){
  result.removeAllViews();if(g==null){result.addView(NativeSheet.text(c,"Nenhum jogo do backlog combina com esses filtros.",13,0xff9ca9b8));return;}
  int w=NativeSheet.dp(c,72);ImageView img=new ImageView(c);img.setScaleType(ImageView.ScaleType.CENTER_CROP);GradientDrawable ph=new GradientDrawable();ph.setCornerRadius(NativeSheet.dp(c,10));ph.setColor(NativeTheme.blend(NativeTheme.panel(c),NativeTheme.accent(c),.3f));img.setBackground(ph);img.setClipToOutline(true);
  result.addView(img,new LinearLayout.LayoutParams(w,w*3/2));MobileArtworkLoader.load(img,g,false,SessionPreferences.get(c).getBoolean(MobileCoverPolicy.preferenceKey(false),false));
  LinearLayout info=new LinearLayout(c);info.setOrientation(LinearLayout.VERTICAL);info.setPadding(NativeSheet.dp(c,12),0,0,0);result.addView(info,new LinearLayout.LayoutParams(0,-2,1));
  info.addView(eyebrow(c,"QUE TAL JOGAR"));TextView name=NativeSheet.text(c,g.optString("nome"),17,0xfff3f4f8);name.setTypeface(null,Typeface.BOLD);info.addView(name);
  List<String> meta=new ArrayList<>();if(!platform(g).isEmpty())meta.add(platform(g));double est=estimate(g);if(est>0)meta.add("~"+fmt(est));List<String> gs=genres(g);if(!gs.isEmpty())meta.add(gs.get(0));info.addView(NativeSheet.text(c,android.text.TextUtils.join(" · ",meta),12,0xff9ca9b8));
  LinearLayout actions=new LinearLayout(c);info.addView(actions);Button open=new Button(c);open.setText("Detalhes");AppStyle.button(open,false);Button again=new Button(c);again.setText("Outro");AppStyle.button(again,false);actions.addView(open);actions.addView(again);
  again.setOnClickListener((View.OnClickListener)result.getTag());
  open.setOnClickListener(v->{open.setEnabled(false);new AccountRepository(c).details(g,(rows,error)->{open.setEnabled(true);if(error!=null){Toast.makeText(c,error,Toast.LENGTH_LONG).show();return;}TitleDetailsDialog.show(c,rows.optJSONObject(0),false,(u,d)->{});});});
 }
 /** Doze barras simples, a última (semana atual) em destaque. */
 static final class Bars extends View {
  private final double[] values;private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);private final RectF rect=new RectF();
  Bars(Context c,double[] values){super(c);this.values=values;setContentDescription("Horas jogadas no PC nas últimas "+values.length+" semanas");}
  @Override protected void onDraw(Canvas canvas){super.onDraw(canvas);if(values.length==0)return;double max=1;for(double v:values)max=Math.max(max,v);float gap=getWidth()*.02f,w=(getWidth()-gap*(values.length-1))/values.length,h=getHeight(),r=Math.min(w/3,NativeSheet.dp(getContext(),5));int accent=NativeTheme.accent(getContext());
   for(int i=0;i<values.length;i++){float bh=values[i]<=0?NativeSheet.dp(getContext(),2):Math.max(NativeSheet.dp(getContext(),5),(float)(values[i]/max*h));float x=i*(w+gap);rect.set(x,h-bh,x+w,h);paint.setColor(i==values.length-1?accent:(accent&0xffffff)|0x73000000);canvas.drawRoundRect(rect,r,r,paint);}
  }
 }
}
