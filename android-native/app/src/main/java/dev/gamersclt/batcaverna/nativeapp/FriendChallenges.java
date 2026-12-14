package dev.gamersclt.batcaverna.nativeapp;
import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Typeface;
import android.text.InputType;
import android.view.View;
import android.widget.*;
import org.json.*;
import java.util.*;

/** Desafios entre amigos: cartão no Início, lista completa (notificação) e criação pelo perfil do amigo. */
final class FriendChallenges {
 private FriendChallenges(){}
 static final String[] KINDS={"finish","platinum","hours"};
 static final String[] KIND_LABELS={"Zerar jogos","Platinar jogos","Horas jogadas no PC"};
 static final int[] DAYS={7,14,30,90};
 private static final long DAY=86400000L;

 /** Resumo de um desafio para exibição (mesmo texto do Windows). */
 static final class Display {String friend,title,status,me,them;int mePct,themPct;boolean scored;List<String> actions=new ArrayList<>();}
 private static double num(JSONObject o,String k){if(o==null||o.isNull(k))return 0;double v=o.optDouble(k,0);return Double.isNaN(v)||Double.isInfinite(v)?0:v;}
 static String score(double v,String kind){if("hours".equals(kind)){double r=Math.round(v*10)/10.0;return (r==Math.floor(r)?String.valueOf((long)r):String.valueOf(r).replace('.',','))+" h";}return String.valueOf(Math.round(v));}
 /** Dias (ou horas) que faltam até o fim do prazo. */
 static String timeLeft(String ends,long now){
  long t=parse(ends);if(t<=0)return "";long ms=t-now;if(ms<=0)return "Prazo encerrado";long d=(ms+DAY-1)/DAY;if(d>1)return d+" dias restantes";long h=Math.max(1,(ms+3599999L)/3600000L);return h>=24?"1 dia restante":h+" h restantes";
 }
 static long parse(String iso){
  if(iso==null||iso.length()<19||iso.equals("null"))return 0;
  try{java.text.SimpleDateFormat f=new java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss",Locale.ROOT);f.setTimeZone(TimeZone.getTimeZone("UTC"));long base=f.parse(iso.substring(0,19)).getTime();
   String rest=iso.substring(19).replaceAll("^\\.[0-9]+","");if(rest.isEmpty()||rest.equals("Z"))return base;int sign=rest.charAt(0)=='-'?-1:1;String[] hm=rest.substring(1).split(":");int oh=Integer.parseInt(hm[0]),om=hm.length>1?Integer.parseInt(hm[1]):0;return base-sign*(oh*3600000L+om*60000L);}
  catch(Exception e){return 0;}
 }
 static Display describe(JSONObject ch,long now){
  Display v=new Display();JSONObject p=ch.optJSONObject("friend_profile");v.friend=p==null||p.optString("nome","").isEmpty()?"Amigo":p.optString("nome");
  String label=ch.optString("label","");v.title=label.isEmpty()?"":Character.toUpperCase(label.charAt(0))+label.substring(1);
  String kind=ch.optString("kind"),status=ch.optString("status"),role=ch.optString("role"),result=ch.isNull("result")?"":ch.optString("result","");double target=num(ch,"target"),me=num(ch,"me"),them=num(ch,"friend");
  v.me=score(me,kind);v.them=score(them,kind);v.mePct=target>0?(int)Math.min(100,Math.round(me/target*100)):0;v.themPct=target>0?(int)Math.min(100,Math.round(them/target*100)):0;
  v.scored="active".equals(status)||"finished".equals(status);
  switch(status){
   case "pending":v.status="opponent".equals(role)?v.friend+" desafiou você":"Aguardando "+v.friend+" aceitar";if("opponent".equals(role)){v.actions.add("accept");v.actions.add("decline");}else v.actions.add("cancel");break;
   case "active":v.status=timeLeft(ch.optString("ends_at"),now);v.actions.add("giveup");break;
   case "finished":v.status="won".equals(result)?"Você venceu! 🏆":"lost".equals(result)?v.friend+" venceu":"Empate";break;
   case "declined":v.status="Recusado";break;
   case "cancelled":v.status="Cancelado";break;
   default:v.status="";
  }
  return v;
 }

 // ——— Interface ———
 private static LinearLayout card(Context c){LinearLayout v=new LinearLayout(c);v.setOrientation(LinearLayout.VERTICAL);int p=NativeSheet.dp(c,14);v.setPadding(p,NativeSheet.dp(c,12),p,NativeSheet.dp(c,12));v.setBackground(AppStyle.surface(v,NativeTheme.panelDark(c),20));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,NativeSheet.dp(c,6),0,NativeSheet.dp(c,6));v.setLayoutParams(lp);return v;}
 private static TextView eyebrow(Context c,String s){TextView t=NativeSheet.text(c,s,11,NativeTheme.accent(c));t.setTypeface(null,Typeface.BOLD);t.setLetterSpacing(.18f);return t;}
 private static View meter(Context c,int percent,boolean mine){ProgressBar bar=new ProgressBar(c,null,android.R.attr.progressBarStyleHorizontal);bar.setMax(100);bar.setProgress(percent);bar.setProgressTintList(android.content.res.ColorStateList.valueOf(mine?NativeTheme.accent(c):0xff8a93a3));return bar;}

 /** Cartão "Desafios" do Início (some quando não há desafios). */
 static View create(Context c){LinearLayout box=card(c);box.setVisibility(View.GONE);fill(c,box,true);return box;}
 private static void fill(Context c,LinearLayout box,boolean compact){
  new AccountRepository(c).challenges((rows,error)->{box.removeAllViews();if(error!=null||rows==null||rows.length()==0){if(!compact){box.setVisibility(View.VISIBLE);box.addView(NativeSheet.text(c,error!=null?error:"Nenhum desafio ainda. Desafie um amigo pelo perfil dele.",13,0xff9ca9b8));}else box.setVisibility(View.GONE);return;}
   box.setVisibility(View.VISIBLE);int waiting=0,open=0;for(int i=0;i<rows.length();i++){JSONObject ch=rows.optJSONObject(i);if(ch==null)continue;String s=ch.optString("status");if("pending".equals(s)||"active".equals(s))open++;if("pending".equals(s)&&"opponent".equals(ch.optString("role")))waiting++;}
   if(compact&&open==0){box.setVisibility(View.GONE);return;}
   box.addView(eyebrow(c,"DESAFIOS"));box.addView(NativeSheet.text(c,waiting>0?waiting+(waiting==1?" convite para responder":" convites para responder"):open+" em andamento",12,0xff9ca9b8));
   int shown=0;for(int i=0;i<rows.length();i++){JSONObject ch=rows.optJSONObject(i);if(ch==null)continue;String s=ch.optString("status");if(compact&&!"pending".equals(s)&&!"active".equals(s))continue;if(compact&&shown>=3)break;box.addView(row(c,ch,()->fill(c,box,compact)));shown++;}
  });
 }
 private static View row(Context c,JSONObject ch,Runnable reload){
  Display d=describe(ch,System.currentTimeMillis());LinearLayout row=new LinearLayout(c);row.setOrientation(LinearLayout.VERTICAL);row.setPadding(0,NativeSheet.dp(c,10),0,NativeSheet.dp(c,4));
  TextView title=NativeSheet.text(c,d.title,15,0xfff3f4f8);title.setTypeface(null,Typeface.BOLD);row.addView(title);row.addView(NativeSheet.text(c,"vs "+d.friend,12,0xff9ca9b8));
  if(d.scored){for(int k=0;k<2;k++){boolean mine=k==0;LinearLayout line=new LinearLayout(c);line.setGravity(android.view.Gravity.CENTER_VERTICAL);line.setPadding(0,NativeSheet.dp(c,4),0,0);
   TextView who=NativeSheet.text(c,mine?"Você":d.friend,12,0xffc8c0d6);who.setSingleLine(true);who.setEllipsize(android.text.TextUtils.TruncateAt.END);line.addView(who,new LinearLayout.LayoutParams(NativeSheet.dp(c,72),-2));
   line.addView(meter(c,mine?d.mePct:d.themPct,mine),new LinearLayout.LayoutParams(0,NativeSheet.dp(c,10),1));TextView val=NativeSheet.text(c,mine?d.me:d.them,13,0xfff3f4f8);val.setTypeface(null,Typeface.BOLD);val.setPadding(NativeSheet.dp(c,8),0,0,0);line.addView(val);row.addView(line);}}
  LinearLayout foot=new LinearLayout(c);foot.setGravity(android.view.Gravity.CENTER_VERTICAL);foot.setPadding(0,NativeSheet.dp(c,4),0,0);TextView st=NativeSheet.text(c,d.status,12,"won".equals(ch.optString("result"))?0xff6ee7a8:0xff9ca9b8);foot.addView(st,new LinearLayout.LayoutParams(0,-2,1));
  String id=ch.optString("id");
  for(String a:d.actions){Button b=new Button(c);b.setText("accept".equals(a)?"Aceitar":"decline".equals(a)?"Recusar":"cancel".equals(a)?"Cancelar":"Desistir");AppStyle.button(b,"accept".equals(a));b.setMinWidth(0);b.setMinimumWidth(0);foot.addView(b);
   b.setOnClickListener(v->{Runnable go=()->{b.setEnabled(false);AccountRepository.Callback done=(rows,error)->{if(error!=null){b.setEnabled(true);Toast.makeText(c,error,Toast.LENGTH_LONG).show();return;}reload.run();RhythmWidget.refresh(c);};
     if("accept".equals(a)||"decline".equals(a))new AccountRepository(c).respondChallenge(id,"accept".equals(a),done);else new AccountRepository(c).cancelChallenge(id,done);};
    if("giveup".equals(a)||"cancel".equals(a))new AlertDialog.Builder(c).setMessage("giveup".equals(a)?"Desistir deste desafio?":"Cancelar este desafio?").setNegativeButton("Voltar",null).setPositiveButton("Confirmar",(dlg,w)->go.run()).show();else go.run();});}
  row.addView(foot);return row;
 }
 /** Todos os desafios (aberto pela notificação). */
 static void showAll(Context c){NativeSheet sheet=new NativeSheet(c,"Desafios");LinearLayout box=new LinearLayout(c);box.setOrientation(LinearLayout.VERTICAL);sheet.body.addView(box);box.addView(NativeSheet.text(c,"Carregando desafios…",13,0xff9ca9b8));sheet.show();fill(c,box,false);}

 /** Novo desafio a partir do perfil do amigo. */
 static void create(Context c,String friend,String friendName){
  String name=friendName==null||friendName.isEmpty()?"amigo":friendName;LinearLayout form=new LinearLayout(c);form.setOrientation(LinearLayout.VERTICAL);int pad=NativeSheet.dp(c,18);form.setPadding(pad,NativeSheet.dp(c,8),pad,0);
  Spinner kind=new Spinner(c);kind.setAdapter(new ArrayAdapter<>(c,android.R.layout.simple_spinner_dropdown_item,KIND_LABELS));form.addView(kind);
  EditText target=NativeSheet.input(c,"Quantos jogos",3);target.setInputType(InputType.TYPE_CLASS_NUMBER);target.setText("3");form.addView(target);
  String[] dayLabels=new String[DAYS.length];for(int i=0;i<DAYS.length;i++)dayLabels[i]=DAYS[i]+" dias";Spinner days=new Spinner(c);days.setAdapter(new ArrayAdapter<>(c,android.R.layout.simple_spinner_dropdown_item,dayLabels));days.setSelection(2);form.addView(days);
  TextView rule=NativeSheet.text(c,"",12,0xff9ca9b8);rule.setPadding(0,NativeSheet.dp(c,8),0,0);form.addView(rule);
  kind.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){public void onItemSelected(AdapterView<?> p,View v,int pos,long id){boolean hours=pos==2;target.setHint(hours?"Quantas horas":"Quantos jogos");if(hours&&number(target.getText().toString())<5)target.setText("10");if(!hours&&number(target.getText().toString())>100)target.setText("3");
    rule.setText((hours?"Conta o tempo registrado pelo BatCaverna no PC durante o prazo.":"Conta os jogos com data de conclusão dentro do prazo.")+" Vence quem tiver mais quando o prazo acabar ou quem bater a meta primeiro.");}public void onNothingSelected(AdapterView<?> p){}});
  new AlertDialog.Builder(c).setTitle("Desafiar "+name).setView(form).setNegativeButton("Cancelar",null).setPositiveButton("Enviar desafio",(d,w)->{
   new AccountRepository(c).createChallenge(friend,KINDS[kind.getSelectedItemPosition()],number(target.getText().toString()),DAYS[days.getSelectedItemPosition()],(rows,error)->Toast.makeText(c,error!=null?error:"Desafio enviado! Ele aparece no seu Início.",Toast.LENGTH_LONG).show());}).show();
 }
 private static int number(String v){try{return Integer.parseInt(v.trim());}catch(NumberFormatException e){return 0;}}
}
