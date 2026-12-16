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
 /** Virada do ano: em janeiro, sem meta do ano novo, resume o ano anterior e sugere a próxima meta. */
 static final class Turn {int year,prev,done,prevGoal,hours,suggestion;boolean hit;}
 static Turn turn(JSONArray games,JSONObject goals,JSONObject years,Calendar now){
  int year=now.get(Calendar.YEAR);if(now.get(Calendar.MONTH)!=Calendar.JANUARY)return null;
  if(goals!=null&&goals.optInt("year")==year&&goals.optInt("finish_goal")>0)return null;
  Turn t=new Turn();t.year=year;t.prev=year-1;
  for(int i=0;games!=null&&i<games.length();i++){JSONObject g=games.optJSONObject(i);if(g!=null&&finished(g)&&yearOf(g.optString("data"))==t.prev)t.done++;}
  t.prevGoal=goals!=null&&goals.optInt("year")==t.prev&&goals.optInt("finish_goal")>0?goals.optInt("finish_goal"):0;t.hit=t.prevGoal>0&&t.done>=t.prevGoal;
  JSONObject y=years==null?null:years.optJSONObject(String.valueOf(t.prev));double h=y==null?0:y.optDouble("hours",0);t.hours=Double.isNaN(h)?0:(int)Math.round(h);
  int base=Math.max(t.done,t.prevGoal);t.suggestion=base>0?Math.min(1000,base+Math.max(1,Math.round(base*.1f))):12;return t;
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
 /** Itens da fila na ordem salva (ignora o que saiu da coleção). */
 static List<JSONObject> queueItems(JSONArray games,JSONArray ids){
  Map<String,JSONObject> byId=new HashMap<>();for(int i=0;games!=null&&i<games.length();i++){JSONObject g=games.optJSONObject(i);if(g!=null)byId.put(g.optString("id"),g);}
  List<JSONObject> out=new ArrayList<>();for(int i=0;ids!=null&&i<ids.length();i++){JSONObject g=byId.get(ids.optString(i));if(g!=null)out.add(g);}return out;
 }
 static List<String> ids(List<JSONObject> items){List<String> out=new ArrayList<>();for(JSONObject g:items)out.add(g.optString("id"));return out;}
 /** Move um id uma posição para cima (-1) ou para baixo (+1). */
 static List<String> move(List<String> ids,String id,int delta){List<String> out=new ArrayList<>(ids);int i=out.indexOf(id),j=i+delta;if(i<0||j<0||j>=out.size())return out;Collections.swap(out,i,j);return out;}
 static final class Comparison {int total,meDone,friendDone,meFirst,friendFirst,meMoreHours,friendMoreHours;}
 private static double num(JSONObject o,String k){Object v=o==null?null:o.opt(k);if(v==null||v==JSONObject.NULL)return 0;try{return Double.parseDouble(String.valueOf(v).replace(',','.'));}catch(NumberFormatException e){return 0;}}
 private static String day(JSONObject o){String d=o==null?"":o.optString("data","");return d.equals("null")?"":d;}
 /** Placar com um amigo: zerados de cada lado, quem zerou primeiro e quem jogou mais. */
 static Comparison compareStats(JSONArray common){
  Comparison r=new Comparison();for(int i=0;common!=null&&i<common.length();i++){JSONObject g=common.optJSONObject(i);if(g==null)continue;JSONObject a=g.optJSONObject("me"),b=g.optJSONObject("friend");if(a==null)a=new JSONObject();if(b==null)b=new JSONObject();r.total++;
   boolean da=finished(a),db=finished(b);if(da)r.meDone++;if(db)r.friendDone++;String xa=day(a),xb=day(b);if(da&&db&&!xa.isEmpty()&&!xb.isEmpty()&&!xa.equals(xb)){if(xa.compareTo(xb)<0)r.meFirst++;else r.friendFirst++;}
   double ha=num(a,"horas"),hb=num(b,"horas");if(ha>hb)r.meMoreHours++;else if(hb>ha)r.friendMoreHours++;}
  return r;
 }
 static String fmt(double h){return h>=10?String.format(new Locale("pt","BR"),"%d h",Math.round(h)):String.format(new Locale("pt","BR"),"%.1f h",h).replace(",0 h"," h");}

 // ——— Interface ———
 static View create(Context c){return create(c,null);}
 static View create(Context c,GoalListener goal){
  LinearLayout root=new LinearLayout(c);root.setOrientation(LinearLayout.VERTICAL);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,NativeSheet.dp(c,6),0,NativeSheet.dp(c,6));root.setLayoutParams(lp);
  root.setTag(goal);load(c,root,goal);return root;
 }
 /** Avisado com o progresso da meta do ano quando o resumo chega (cartão META do Início). */
 interface GoalListener {void goal(Progress progress);}
 private static void load(Context c,LinearLayout root){load(c,root,root.getTag() instanceof GoalListener?(GoalListener)root.getTag():null);}
 private static void load(Context c,LinearLayout root,GoalListener goal){
  root.removeAllViews();TextView title=NativeSheet.text(c,"Seu ritmo",17,0xffe9e4f2);title.setTypeface(null,Typeface.BOLD);root.addView(title);TextView state=NativeSheet.text(c,"Calculando suas horas e metas…",13,0xff9ca9b8);root.addView(state);
  new AccountRepository(c).playRhythm((rows,error)->{if(error!=null||rows==null){state.setText(error==null?"Resumo indisponível.":error);return;}root.removeView(state);
   JSONObject summary=rows.optJSONObject(0);JSONObject extra=rows.optJSONObject(1);JSONArray games=extra==null?new JSONArray():extra.optJSONArray("games");if(games==null)games=new JSONArray();int year=Retrospective.year(System.currentTimeMillis());
   if(goal!=null)goal.goal(progress(games,summary==null?null:summary.optJSONObject("goals"),year));
   JSONObject goalsRow=summary==null?null:summary.optJSONObject("goals");Turn t=turn(games,goalsRow,summary==null?null:summary.optJSONObject("years"),Calendar.getInstance());if(t!=null&&!SessionPreferences.get(c).getBoolean("year_turn_"+t.year,false))root.addView(turnCard(c,root,t,goalsRow));
   root.addView(hours(c,summary,year));root.addView(goals(c,root,games,summary==null?null:summary.optJSONObject("goals"),year));JSONArray queue=summary==null?null:summary.optJSONArray("queue");root.addView(queue(c,root,games,queueItems(games,queue)));View hunt=AchievementHunt.card(c,games);if(hunt!=null)root.addView(hunt);root.addView(raffle(c,root,games,queue));});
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
 private static View turnCard(Context c,LinearLayout root,Turn t,JSONObject goals){
  LinearLayout box=card(c);int gold=0xfff4c44c;GradientDrawable bg=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{NativeTheme.blend(NativeTheme.panelDark(c),gold,.22f),NativeTheme.blend(NativeTheme.panelDark(c),NativeTheme.accent(c),.25f)});bg.setCornerRadius(NativeSheet.dp(c,20));bg.setStroke(NativeSheet.dp(c,1),(gold&0xffffff)|0x77000000);box.setBackground(bg);
  TextView eb=NativeSheet.text(c,"FELIZ "+t.year+"! 🎆",11,gold);eb.setTypeface(null,Typeface.BOLD);eb.setLetterSpacing(.18f);box.addView(eb);
  TextView head=NativeSheet.text(c,"Em "+t.prev+" você zerou "+t.done+(t.done==1?" jogo":" jogos")+(t.hours>0?" e jogou "+t.hours+" h no PC":"")+".",18,0xfff3f4f8);head.setTypeface(null,Typeface.BOLD);head.setPadding(0,NativeSheet.dp(c,4),0,NativeSheet.dp(c,2));box.addView(head);
  if(t.prevGoal>0)box.addView(NativeSheet.text(c,t.hit?"Meta de "+t.prevGoal+" batida! 🎉":"A meta era "+t.prevGoal+".",13,0xffd5dbe5));
  box.addView(NativeSheet.text(c,"Que tal zerar "+t.suggestion+" em "+t.year+"?",14,0xfff3f4f8));
  Button accept=new Button(c);accept.setText("Definir meta de "+t.suggestion);accept.setAllCaps(false);AppStyle.button(accept,true);LinearLayout.LayoutParams ap=new LinearLayout.LayoutParams(-1,-2);ap.setMargins(0,NativeSheet.dp(c,10),0,0);box.addView(accept,ap);
  Button later=new Button(c);later.setText("Agora não");later.setAllCaps(false);AppStyle.button(later,false);box.addView(later,new LinearLayout.LayoutParams(-1,-2));
  accept.setOnClickListener(v->{accept.setEnabled(false);Integer back=goals!=null&&goals.has("backlog_goal")&&!goals.isNull("backlog_goal")?goals.optInt("backlog_goal"):null;
   new AccountRepository(c).saveGoals(t.year,t.suggestion,back,(rows,error)->{if(error!=null){accept.setEnabled(true);Toast.makeText(c,error,Toast.LENGTH_LONG).show();return;}load(c,root);RhythmWidget.refresh(c);});});
  later.setOnClickListener(v->{SessionPreferences.get(c).edit().putBoolean("year_turn_"+t.year,true).apply();root.removeView(box);});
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
 private static void save(Context c,LinearLayout root,List<String> ids){new AccountRepository(c).saveQueue(ids,(rows,error)->{if(error!=null){Toast.makeText(c,error,Toast.LENGTH_LONG).show();return;}load(c,root);});}
 private static ImageView thumb(Context c,JSONObject g,int width){ImageView img=new ImageView(c);img.setScaleType(ImageView.ScaleType.CENTER_CROP);GradientDrawable ph=new GradientDrawable();ph.setCornerRadius(NativeSheet.dp(c,width>60?10:6));ph.setColor(NativeTheme.blend(NativeTheme.panel(c),NativeTheme.accent(c),.3f));img.setBackground(ph);img.setClipToOutline(true);img.setLayoutParams(new LinearLayout.LayoutParams(width,width*4/3));img.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);MobileArtworkLoader.load(img,g,false,SessionPreferences.get(c).getBoolean(MobileCoverPolicy.preferenceKey(false),false));return img;}
 private static TextView icon(Context c,String label,String description){TextView t=NativeSheet.text(c,label,15,0xfff3f4f8);t.setGravity(android.view.Gravity.CENTER);t.setContentDescription(description);GradientDrawable bg=new GradientDrawable();bg.setShape(GradientDrawable.OVAL);bg.setColor((NativeTheme.accent(c)&0xffffff)|0x26000000);t.setBackground(bg);int d=NativeSheet.dp(c,34);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(d,d);lp.setMargins(0,0,NativeSheet.dp(c,6),0);t.setLayoutParams(lp);t.setClickable(true);t.setFocusable(true);return t;}
 private static String meta(JSONObject g){return platform(g)+(estimate(g)>0?(platform(g).isEmpty()?"":" · ")+"~"+fmt(estimate(g)):"");}
 private static void details(Context c,JSONObject g){new AccountRepository(c).details(g,(rows,error)->{if(error!=null){Toast.makeText(c,error,Toast.LENGTH_LONG).show();return;}TitleDetailsDialog.show(c,rows.optJSONObject(0),false,(u,d)->{});});}
 private static View queue(Context c,LinearLayout root,JSONArray games,List<JSONObject> items){
  LinearLayout box=card(c);LinearLayout head=new LinearLayout(c);head.setGravity(android.view.Gravity.CENTER_VERTICAL);head.addView(eyebrow(c,"PRÓXIMOS DA FILA"),new LinearLayout.LayoutParams(0,-2,1));double total=0;for(JSONObject g:items)total+=estimate(g);
  if(!items.isEmpty())head.addView(NativeSheet.text(c,items.size()+(items.size()==1?" jogo":" jogos")+(total>0?" · ~"+fmt(total):""),12,0xff9ca9b8));box.addView(head);
  if(items.isEmpty()){TextView empty=NativeSheet.text(c,"☰  Monte a ordem do que jogar a seguir: adicione jogos do backlog aqui ou pelo sorteio.",13,0xff9ca9b8);empty.setPadding(0,NativeSheet.dp(c,8),0,NativeSheet.dp(c,4));box.addView(empty);}
  final List<String> ids=ids(items);
  if(!items.isEmpty()){final JSONObject g=items.get(0);final String id=g.optString("id");LinearLayout hero=new LinearLayout(c);hero.setGravity(android.view.Gravity.CENTER_VERTICAL);int pad=NativeSheet.dp(c,10);hero.setPadding(pad,pad,pad,pad);GradientDrawable bg=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{(NativeTheme.accent(c)&0xffffff)|0x33000000,(NativeTheme.accent(c)&0xffffff)|0x0d000000});bg.setCornerRadius(NativeSheet.dp(c,14));bg.setStroke(NativeSheet.dp(c,1),(NativeTheme.accent(c)&0xffffff)|0x55000000);hero.setBackground(bg);LinearLayout.LayoutParams hp=new LinearLayout.LayoutParams(-1,-2);hp.setMargins(0,NativeSheet.dp(c,10),0,NativeSheet.dp(c,6));
   hero.addView(thumb(c,g,NativeSheet.dp(c,72)));LinearLayout info=new LinearLayout(c);info.setOrientation(LinearLayout.VERTICAL);info.setPadding(NativeSheet.dp(c,12),0,0,0);hero.addView(info,new LinearLayout.LayoutParams(0,-2,1));
   info.addView(eyebrow(c,"A SEGUIR"));TextView name=NativeSheet.text(c,g.optString("nome"),17,0xfff3f4f8);name.setTypeface(null,Typeface.BOLD);name.setMaxLines(2);name.setEllipsize(android.text.TextUtils.TruncateAt.END);info.addView(name);if(!meta(g).isEmpty())info.addView(NativeSheet.text(c,meta(g),12,0xff9ca9b8));
   LinearLayout tools=new LinearLayout(c);tools.setPadding(0,NativeSheet.dp(c,8),0,0);info.addView(tools);TextView down=icon(c,"↓","Descer "+g.optString("nome")),remove=icon(c,"✕","Tirar "+g.optString("nome")+" da fila");if(items.size()>1)tools.addView(down);tools.addView(remove);
   down.setOnClickListener(v->save(c,root,move(ids,id,1)));remove.setOnClickListener(v->{List<String> next=new ArrayList<>(ids);next.remove(id);save(c,root,next);});
   hero.setOnClickListener(v->details(c,g));box.addView(hero,hp);}
  for(int i=1;i<items.size();i++){final JSONObject g=items.get(i);final String id=g.optString("id");final int index=i;LinearLayout row=new LinearLayout(c);row.setGravity(android.view.Gravity.CENTER_VERTICAL);int pad=NativeSheet.dp(c,6);row.setPadding(pad,pad,pad,pad);row.setBackground(AppStyle.interactive(row,(NativeTheme.panel(c)&0xffffff)|0x80000000,12));LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(-1,-2);rp.setMargins(0,NativeSheet.dp(c,4),0,0);
   TextView pos=NativeSheet.text(c,String.valueOf(i+1),12,0xfff3f4f8);pos.setTypeface(null,Typeface.BOLD);pos.setGravity(android.view.Gravity.CENTER);GradientDrawable dot=new GradientDrawable();dot.setShape(GradientDrawable.OVAL);dot.setColor((NativeTheme.accent(c)&0xffffff)|0x40000000);pos.setBackground(dot);int d=NativeSheet.dp(c,22);LinearLayout.LayoutParams pp=new LinearLayout.LayoutParams(d,d);pp.setMargins(0,0,NativeSheet.dp(c,8),0);row.addView(pos,pp);
   row.addView(thumb(c,g,NativeSheet.dp(c,34)));LinearLayout info=new LinearLayout(c);info.setOrientation(LinearLayout.VERTICAL);info.setPadding(NativeSheet.dp(c,10),0,NativeSheet.dp(c,6),0);TextView name=NativeSheet.text(c,g.optString("nome"),14,0xfff3f4f8);name.setSingleLine(true);name.setEllipsize(android.text.TextUtils.TruncateAt.END);info.addView(name);if(!meta(g).isEmpty())info.addView(NativeSheet.text(c,meta(g),12,0xff9ca9b8));row.addView(info,new LinearLayout.LayoutParams(0,-2,1));
   TextView more=icon(c,"⋮","Opções de "+g.optString("nome"));((LinearLayout.LayoutParams)more.getLayoutParams()).setMargins(0,0,0,0);row.addView(more);
   View.OnClickListener menu=v->{PopupMenu pm=new PopupMenu(c,more);pm.getMenu().add(0,1,0,"Ver detalhes");pm.getMenu().add(0,2,1,"Subir na fila");if(index<items.size()-1)pm.getMenu().add(0,3,2,"Descer na fila");pm.getMenu().add(0,4,3,"Tirar da fila");pm.setOnMenuItemClickListener(m->{switch(m.getItemId()){case 1:details(c,g);break;case 2:save(c,root,move(ids,id,-1));break;case 3:save(c,root,move(ids,id,1));break;default:List<String> next=new ArrayList<>(ids);next.remove(id);save(c,root,next);}return true;});pm.show();};
   row.setOnClickListener(menu);more.setOnClickListener(menu);box.addView(row,rp);}
  final List<JSONObject> choices=new ArrayList<>();for(int i=0;games!=null&&i<games.length();i++){JSONObject g=games.optJSONObject(i);if(g!=null&&backlog(g)&&!ids.contains(g.optString("id")))choices.add(g);}
  Collections.sort(choices,new Comparator<JSONObject>(){public int compare(JSONObject a,JSONObject b){return a.optString("nome").compareToIgnoreCase(b.optString("nome"));}});
  if(ids.size()<20&&!choices.isEmpty()){Button add=new Button(c);add.setText("＋ Adicionar do backlog");add.setAllCaps(false);AppStyle.button(add,false);LinearLayout.LayoutParams ap=new LinearLayout.LayoutParams(-1,-2);ap.setMargins(0,NativeSheet.dp(c,10),0,0);box.addView(add,ap);
   add.setOnClickListener(v->pickBacklog(c,root,ids,choices));}
  return box;
 }
 private static void pickBacklog(Context c,LinearLayout root,List<String> ids,List<JSONObject> choices){
  LinearLayout form=new LinearLayout(c);form.setOrientation(LinearLayout.VERTICAL);int pad=NativeSheet.dp(c,16);form.setPadding(pad,NativeSheet.dp(c,8),pad,0);EditText search=NativeSheet.input(c,"Buscar no backlog ("+choices.size()+")",80);search.setSingleLine(true);form.addView(search);
  ScrollView scroll=new ScrollView(c);LinearLayout list=new LinearLayout(c);list.setOrientation(LinearLayout.VERTICAL);scroll.addView(list);form.addView(scroll,new LinearLayout.LayoutParams(-1,NativeSheet.dp(c,360)));
  final AlertDialog dialog=new AlertDialog.Builder(c).setTitle("Adicionar à fila").setView(form).setNegativeButton("Fechar",null).create();
  Runnable draw=()->{list.removeAllViews();String q=search.getText().toString().trim().toLowerCase(java.util.Locale.ROOT);int shown=0;for(JSONObject g:choices){if(!q.isEmpty()&&!g.optString("nome").toLowerCase(java.util.Locale.ROOT).contains(q))continue;if(++shown>60)break;LinearLayout row=new LinearLayout(c);row.setGravity(android.view.Gravity.CENTER_VERTICAL);int p=NativeSheet.dp(c,6);row.setPadding(p,p,p,p);row.setBackground(AppStyle.interactive(row,NativeTheme.panel(c),10));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,NativeSheet.dp(c,4),0,0);row.addView(thumb(c,g,NativeSheet.dp(c,34)));LinearLayout info=new LinearLayout(c);info.setOrientation(LinearLayout.VERTICAL);info.setPadding(NativeSheet.dp(c,10),0,NativeSheet.dp(c,6),0);TextView name=NativeSheet.text(c,g.optString("nome"),14,NativeTheme.text(c));name.setSingleLine(true);name.setEllipsize(android.text.TextUtils.TruncateAt.END);info.addView(name);if(!meta(g).isEmpty())info.addView(NativeSheet.text(c,meta(g),12,NativeTheme.muted(c)));row.addView(info,new LinearLayout.LayoutParams(0,-2,1));TextView plus=NativeSheet.text(c,"＋",18,NativeTheme.accent(c));row.addView(plus);row.setContentDescription("Adicionar "+g.optString("nome")+" à fila");row.setOnClickListener(v->{dialog.dismiss();List<String> next=new ArrayList<>(ids);next.add(g.optString("id"));save(c,root,next);});list.addView(row,lp);}
   if(shown==0)list.addView(NativeSheet.text(c,"Nenhum jogo encontrado.",13,NativeTheme.muted(c)));};
  search.addTextChangedListener(new android.text.TextWatcher(){public void beforeTextChanged(CharSequence s,int a,int n,int x){}public void afterTextChanged(android.text.Editable e){}public void onTextChanged(CharSequence s,int a,int b,int n){draw.run();}});draw.run();dialog.show();
 }
 /** Tela de comparação com um amigo: placar e lista dos jogos em comum. */
 static void compare(Context c,String friend,String friendName){
  String name=friendName==null||friendName.isEmpty()?"seu amigo":friendName;NativeSheet sheet=new NativeSheet(c,"Você e "+name);TextView state=NativeSheet.text(c,"Comparando bibliotecas…",14,0xffb2a9c1);sheet.body.addView(state);sheet.show();
  new AccountRepository(c).compareLibrary(friend,(rows,error)->{if(!sheet.dialog.isShowing())return;if(error!=null){state.setText(error);return;}JSONObject r=rows==null?null:rows.optJSONObject(0);if(r==null||!r.has("common")){state.setText("Essa comparação só fica disponível entre amigos.");return;}
   sheet.body.removeView(state);JSONArray common=r.optJSONArray("common");Comparison s=compareStats(common);
   tile(c,sheet.body,String.valueOf(s.total),"jogos em comum");tile(c,sheet.body,s.meDone+" × "+s.friendDone,"zerados (você × "+name+")");tile(c,sheet.body,s.meFirst+" × "+s.friendFirst,"quem zerou primeiro");tile(c,sheet.body,s.meMoreHours+" × "+s.friendMoreHours,"quem jogou mais horas");
   sheet.body.addView(NativeSheet.text(c,"Você tem "+r.optInt("mine")+" jogos e "+name+" tem "+r.optInt("theirs")+".",13,0xff9ca9b8));
   for(int i=0;common!=null&&i<common.length();i++){JSONObject g=common.optJSONObject(i);if(g==null)continue;JSONObject a=g.optJSONObject("me"),b=g.optJSONObject("friend");LinearLayout row=new LinearLayout(c);row.setOrientation(LinearLayout.VERTICAL);row.setPadding(0,NativeSheet.dp(c,8),0,NativeSheet.dp(c,8));
    TextView title=NativeSheet.text(c,g.optString("nome"),15,0xfff3effa);title.setTypeface(null,Typeface.BOLD);row.addView(title);row.addView(NativeSheet.text(c,"Você: "+side(a),12,0xffc8c0d6));row.addView(NativeSheet.text(c,name+": "+side(b),12,0xffc8c0d6));sheet.body.addView(row);}
   if(common==null||common.length()==0)sheet.body.addView(NativeSheet.text(c,"Nenhum jogo em comum ainda.",14,0xff9ca9b8));});
 }
 static String side(JSONObject o){if(o==null)return "—";String st=o.optString("status","").replaceAll("^[^\\p{L}\\p{N}]+","");if(st.equals("null"))st="";double h=num(o,"horas");String d=day(o);List<String> parts=new ArrayList<>();parts.add(st.isEmpty()?"—":st);if(h>0)parts.add(fmt(h));if(d.length()>=10)parts.add(d.substring(8,10)+"/"+d.substring(5,7)+"/"+d.substring(2,4));return android.text.TextUtils.join(" · ",parts);}
 private static void tile(Context c,LinearLayout body,String value,String label){LinearLayout box=new LinearLayout(c);box.setOrientation(LinearLayout.VERTICAL);int pad=NativeSheet.dp(c,14);box.setPadding(pad,pad,pad,pad);GradientDrawable bg=new GradientDrawable();bg.setCornerRadius(NativeSheet.dp(c,14));bg.setColor(NativeTheme.blend(NativeTheme.panel(c),NativeTheme.accent(c),.14f));box.setBackground(bg);
  TextView v=NativeSheet.text(c,value,22,0xfff3effa);v.setTypeface(null,Typeface.BOLD);box.addView(v);box.addView(NativeSheet.text(c,label,12,0xffb2a9c1));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,0,0,NativeSheet.dp(c,8));body.addView(box,lp);}
 private static int parse(String v,int fallback){try{return Integer.parseInt(v.trim());}catch(NumberFormatException e){return fallback;}}
 private static View raffle(Context c,LinearLayout root,JSONArray games,JSONArray queue){
  LinearLayout box=card(c);box.addView(eyebrow(c,"SORTEIO DO BACKLOG"));int total=candidates(games,"","","").size();box.addView(NativeSheet.text(c,total+" jogos na fila",13,0xff9ca9b8));
  List<String> genreList=options(games,true),platformList=options(games,false);if(genreList.size()>40)genreList=genreList.subList(0,40);
  final String[] genreValues=withAny(genreList),platformValues=withAny(platformList),durationValues={"Qualquer duração","Curto (até 15 h)","Médio (15–40 h)","Longo (40 h+)"};final String[] durationKeys={"","curto","medio","longo"};
  Spinner genre=NativeSheet.options(c,label("Gênero",genreValues)),platform=NativeSheet.options(c,label("Plataforma",platformValues)),duration=NativeSheet.options(c,durationValues);box.addView(genre);box.addView(platform);box.addView(duration);
  Button draw=new Button(c);draw.setText("🎲 Sortear");AppStyle.button(draw,true);draw.setEnabled(total>0);box.addView(draw);
  LinearLayout result=new LinearLayout(c);result.setOrientation(LinearLayout.HORIZONTAL);result.setPadding(0,NativeSheet.dp(c,10),0,0);box.addView(result);
  final JSONObject[] last={null};
  View.OnClickListener roll=v->{int gi=genre.getSelectedItemPosition(),pi=platform.getSelectedItemPosition(),di=duration.getSelectedItemPosition();
   List<JSONObject> pool=candidates(games,gi>0?genreValues[gi]:"",pi>0?platformValues[pi]:"",durationKeys[Math.max(0,di)]);last[0]=raffle(pool,new Random(),last[0]);show(c,root,result,last[0],queue);};
  draw.setOnClickListener(roll);result.setTag(roll);return box;
 }
 private static String[] withAny(List<String> values){String[] out=new String[values.size()+1];out[0]="";for(int i=0;i<values.size();i++)out[i+1]=values.get(i);return out;}
 private static String[] label(String name,String[] values){String[] out=new String[values.length];for(int i=0;i<values.length;i++)out[i]=i==0?name+": qualquer":values[i];return out;}
 private static void show(Context c,LinearLayout root,LinearLayout result,JSONObject g,JSONArray queue){
  result.removeAllViews();if(g==null){result.addView(NativeSheet.text(c,"Nenhum jogo do backlog combina com esses filtros.",13,0xff9ca9b8));return;}
  int w=NativeSheet.dp(c,72);ImageView img=new ImageView(c);img.setScaleType(ImageView.ScaleType.CENTER_CROP);GradientDrawable ph=new GradientDrawable();ph.setCornerRadius(NativeSheet.dp(c,10));ph.setColor(NativeTheme.blend(NativeTheme.panel(c),NativeTheme.accent(c),.3f));img.setBackground(ph);img.setClipToOutline(true);
  result.addView(img,new LinearLayout.LayoutParams(w,w*3/2));MobileArtworkLoader.load(img,g,false,SessionPreferences.get(c).getBoolean(MobileCoverPolicy.preferenceKey(false),false));
  LinearLayout info=new LinearLayout(c);info.setOrientation(LinearLayout.VERTICAL);info.setPadding(NativeSheet.dp(c,12),0,0,0);result.addView(info,new LinearLayout.LayoutParams(0,-2,1));
  info.addView(eyebrow(c,"QUE TAL JOGAR"));TextView name=NativeSheet.text(c,g.optString("nome"),17,0xfff3f4f8);name.setTypeface(null,Typeface.BOLD);info.addView(name);
  List<String> meta=new ArrayList<>();if(!platform(g).isEmpty())meta.add(platform(g));double est=estimate(g);if(est>0)meta.add("~"+fmt(est));List<String> gs=genres(g);if(!gs.isEmpty())meta.add(gs.get(0));info.addView(NativeSheet.text(c,android.text.TextUtils.join(" · ",meta),12,0xff9ca9b8));
  LinearLayout actions=new LinearLayout(c);info.addView(actions);Button open=new Button(c);open.setText("Detalhes");AppStyle.button(open,false);Button again=new Button(c);again.setText("Outro");AppStyle.button(again,false);Button add=new Button(c);add.setText("＋ Fila");AppStyle.button(add,false);actions.addView(open);actions.addView(add);actions.addView(again);
  final List<String> current=new ArrayList<>();for(int i=0;queue!=null&&i<queue.length();i++)current.add(queue.optString(i));if(current.contains(g.optString("id"))){add.setEnabled(false);add.setText("Na fila ✓");}
  add.setOnClickListener(v->{if(current.size()>=20){Toast.makeText(c,"A fila aceita até 20 jogos.",Toast.LENGTH_LONG).show();return;}add.setEnabled(false);List<String> next=new ArrayList<>(current);next.add(g.optString("id"));save(c,root,next);});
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
