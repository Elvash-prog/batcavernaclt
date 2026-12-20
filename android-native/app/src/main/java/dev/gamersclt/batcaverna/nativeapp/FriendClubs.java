package dev.gamersclt.batcaverna.nativeapp;

import android.content.Context;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import org.json.*;
import java.text.Normalizer;
import java.util.*;

/** Clube do jogo do mês: amigos sugerem jogos, votam e acompanham o progresso juntos. Quando alguém zera o jogo da vez,
 * pode abrir a votação do próximo; o ranking e os prêmios contam os jogos do clube zerados por membro. */
final class FriendClubs {
 interface Rows{void render(JSONArray rows);}
 private final Context c;private final AccountRepository repo;private final NativeSheet sheet;private final String owner;
 private TextView state;private int generation;private boolean saving;private String focus;
 private FriendClubs(Context context,String id){c=context;repo=new AccountRepository(c);owner=SessionPreferences.get(c).getString("user_id","");focus=id==null?"":id;sheet=new NativeSheet(c,"Clube do mês");sheet.show();}
 static void showAll(Context c,String id){new FriendClubs(c,id).load();}

 // ---- Regras de exibição (testáveis) ----
 private static String fold(String v){return Normalizer.normalize(v==null?"":v,Normalizer.Form.NFD).replaceAll("\\p{M}","").toLowerCase(Locale.ROOT);}
 static String stage(JSONObject row){if(row==null||!row.optBoolean("has"))return "missing";String s=fold(row.optString("status"));if(s.contains("platin")||s.contains("100"))return "platinum";if(s.contains("zerad")||s.contains("finaliz")||s.contains("conclu")||s.contains("terminad"))return "finished";if(s.contains("jogando")||s.contains("playing")||s.contains("andamento")||s.contains("progresso"))return "playing";return "library";}
 static String stageLabel(JSONObject row){String proof=row==null?"":row.optString("proof");String mark="steam".equals(proof)?" · ✔ Steam":"pc".equals(proof)?" · ✔ medido no PC":"club".equals(proof)?" · ✔ confirmado pelo clube":"";return stageBase(row)+mark;}
 static String stageBase(JSONObject row){if(row!=null&&row.optBoolean("pending"))return "⏳ Aguardando confirmação";if(row!=null&&row.optBoolean("replay")&&"playing".equals(stage(row)))return "🔁 Rejogando";switch(stage(row)){case "platinum":return "Platinou";case "finished":return "Zerou";case "playing":return "Jogando";case "library":return "Na biblioteca";default:return "Ainda não tem";}}
 static String monthLabel(String value){if(value==null||!value.matches("\\d{4}-\\d{2}.*"))return "";int m=Integer.parseInt(value.substring(5,7));if(m<1||m>12)return "";String name=new java.text.DateFormatSymbols(I18n.locale()).getMonths()[m-1];return name.isEmpty()?"":Character.toUpperCase(name.charAt(0))+name.substring(1);}
 static String deadlineText(String value,java.util.Calendar now){if(value==null||!value.matches("\\d{4}-\\d{2}-\\d{2}.*"))return "";java.util.Calendar end=java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"));end.clear();end.set(Integer.parseInt(value.substring(0,4)),Integer.parseInt(value.substring(5,7))-1,Integer.parseInt(value.substring(8,10)));java.util.Calendar today=java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"));today.clear();today.set(now.get(java.util.Calendar.YEAR),now.get(java.util.Calendar.MONTH),now.get(java.util.Calendar.DAY_OF_MONTH));long days=Math.round((end.getTimeInMillis()-today.getTimeInMillis())/86400000d);if(days<=0)return "Termina hoje";return days==1?"Falta 1 dia":"Faltam "+days+" dias";}
 static String hoursText(double h){if(Double.isNaN(h)||Double.isInfinite(h)||h<=0)return "";long total=Math.round(h*60);if(total<60)return Math.max(1,total)+"min";long hh=total/60,mm=total%60;return hh>=100||mm==0?String.format(I18n.locale(),"%,dh",hh):hh+"h "+mm+"min";}
 static String rankLabel(List<JSONObject> rows,int index){if(index<0||index>=rows.size())return "";int v=rows.get(index).optInt("votes",0);boolean unique=index==0&&v>0&&(rows.size()<2||rows.get(1).optInt("votes",0)<v);return unique?"👑":(index+1)+"º";}
 static String shortDate(String value){return value!=null&&value.matches("\\d{4}-\\d{2}-\\d{2}.*")?value.substring(8,10)+"/"+value.substring(5,7):"";}
 /** Sugestões por votos (empate: ordem de chegada). */
 static List<JSONObject> ranked(JSONArray rows){List<JSONObject> out=new ArrayList<>();if(rows!=null)for(int i=0;i<rows.length();i++){JSONObject r=rows.optJSONObject(i);if(r!=null)out.add(r);}List<JSONObject> copy=new ArrayList<>(out);Collections.sort(out,(a,b)->{int d=b.optInt("votes",0)-a.optInt("votes",0);return d!=0?d:copy.indexOf(a)-copy.indexOf(b);});return out;}
 /** Resumo do progresso coletivo: {pessoas, têm o jogo, jogando, terminaram}. */
 static int[] summary(JSONArray progress){int[] out=new int[4];if(progress==null)return out;for(int i=0;i<progress.length();i++){JSONObject r=progress.optJSONObject(i);if(r==null)continue;out[0]++;String s=stage(r);if(!"missing".equals(s))out[1]++;if("playing".equals(s))out[2]++;if("finished".equals(s)||"platinum".equals(s))out[3]++;}return out;}

 /** Jogos já escolhidos neste mês (apps antigos do servidor só mandam "winner"). */
 static List<JSONObject> games(JSONObject k){List<JSONObject> out=new ArrayList<>();JSONArray g=k.optJSONArray("games");if(g!=null)for(int i=0;i<g.length();i++){JSONObject x=g.optJSONObject(i);if(x!=null)out.add(x);}
  if(out.isEmpty()&&k.optJSONObject("winner")!=null){try{out.add(new JSONObject().put("round",1).put("titulo",k.optJSONObject("winner")).put("progress",k.optJSONArray("progress")==null?new JSONArray():k.optJSONArray("progress")));}catch(JSONException ignored){}}return out;}
 static String awardLabel(String kind){switch(kind==null?"":kind){case "first":return "Primeiro a zerar";case "platinum":return "Zerou e platinou";case "top":return "Mais zerados do mês";default:return "Prêmio";}}
 static String awardIcon(String kind){switch(kind==null?"":kind){case "first":return "🥇";case "platinum":return "🏆";case "top":return "👑";default:return "🎖️";}}
 static String plural(int n,String one,String many){return n+" "+(n==1?one:many);}

 // ---- Interface ----
 private boolean active(){return sheet.dialog.isShowing()&&owner.equals(SessionPreferences.get(c).getString("user_id",""));}
 private int reset(String message){generation++;sheet.body.removeAllViews();state=NativeSheet.status(c,message,13,0xffd7cbe7);sheet.body.addView(state);return generation;}
 private TextView text(String value,int size){TextView t=NativeSheet.text(c,value,size,0xffd7cbe7);sheet.body.addView(t);return t;}
 private Button button(String label,boolean primary,Runnable click){Button b=new Button(c);b.setText(label);b.setAllCaps(false);AppStyle.button(b,primary);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,dp(4),0,0);sheet.body.addView(b,lp);b.setOnClickListener(v->{if(active()&&!saving)click.run();});return b;}
 private int dp(int n){return NativeSheet.dp(c,n);}
 private static JSONObject data(Object... pairs){JSONObject d=new JSONObject();try{for(int i=0;i+1<pairs.length;i+=2)d.put(String.valueOf(pairs[i]),pairs[i+1]);}catch(JSONException e){throw new IllegalArgumentException(e);}return d;}
 private void request(String action,JSONObject args,Rows done){if(!active()||saving)return;saving=true;sheet.busy(true);int g=generation;state.setText("Salvando…");repo.clubs(action,args,(rows,error)->{saving=false;sheet.busy(false);if(!active()||g!=generation)return;if(error!=null){state.setText(error);return;}done.render(rows);});}

 private void load(){int g=reset("Carregando clubes…");repo.clubs("invites",new JSONObject(),(invites,inviteError)->{if(!active()||g!=generation)return;JSONArray invitations=inviteError==null&&invites!=null?invites:new JSONArray();repo.clubs("mine",new JSONObject(),(rows,error)->{if(!active()||g!=generation)return;if(error!=null){state.setText(error);button("Tentar novamente",false,this::load);return;}state.setText("");
  JSONObject chosen=null;for(int i=0;i<rows.length();i++){JSONObject k=rows.optJSONObject(i);if(k!=null&&k.optString("id").equals(focus))chosen=k;}
  if(chosen==null&&rows.length()==1&&invitations.length()==0)chosen=rows.optJSONObject(0);
  if(chosen!=null){club(chosen,rows.length()>1||invitations.length()>0);return;}
  TextView title=text("Clube do jogo do mês",22);title.setTypeface(null,Typeface.BOLD);text("Cada mês, cada pessoa sugere um jogo, o clube vota até o dia 7 e todo mundo joga junto. Quando alguém zerar, abre-se a votação do próximo.",13);
  for(int i=0;i<invitations.length();i++){JSONObject v=invitations.optJSONObject(i);if(v!=null)inviteCard(v);}
  if(rows.length()==0)text("Você ainda não participa de nenhum clube. Crie um e convide seus amigos.",14);
  for(int i=0;i<rows.length();i++){JSONObject k=rows.optJSONObject(i);if(k==null)continue;boolean pending=k.optBoolean("open")&&!voted(k);button(k.optString("nome")+(pending?"  •  vote!":k.optBoolean("open")?"  •  votação aberta":"  •  "+(k.optJSONObject("winner")==null?"jogo escolhido":k.optJSONObject("winner").optString("nome","jogo escolhido"))),false,()->{focus=k.optString("id");club(k,true);});}
  button("+ Criar clube",true,()->name(null));});});}
 /** Convite pendente: a pessoa só entra no clube depois de aceitar. */
 private void inviteCard(JSONObject v){String id=v.optString("club_id");LinearLayout box=new LinearLayout(c);box.setOrientation(LinearLayout.VERTICAL);box.setPadding(dp(14),dp(12),dp(14),dp(12));box.setBackground(AppStyle.shape(box,NativeTheme.soft(c),14));
  TextView kicker=NativeSheet.text(c,"CONVITE PARA CLUBE",11,NativeTheme.accent(c));kicker.setTypeface(null,Typeface.BOLD);box.addView(kicker);
  TextView t=NativeSheet.text(c,v.optString("invited_by","Um amigo")+" convidou você para o clube “"+v.optString("nome","Clube")+"”",15,NativeTheme.text(c));t.setTypeface(null,Typeface.BOLD);box.addView(t);int n=v.optInt("members",1);
  box.addView(NativeSheet.text(c,n+(n==1?" membro":" membros")+" · ao aceitar, você sugere e vota no jogo do mês",12,NativeTheme.muted(c)));
  LinearLayout actions=new LinearLayout(c);actions.setOrientation(LinearLayout.HORIZONTAL);actions.setPadding(0,dp(8),0,0);
  Button no=new Button(c);no.setText("Recusar");no.setAllCaps(false);AppStyle.button(no,false);Button yes=new Button(c);yes.setText("Aceitar");yes.setAllCaps(false);AppStyle.button(yes,true);
  LinearLayout.LayoutParams half=new LinearLayout.LayoutParams(0,-2,1);LinearLayout.LayoutParams half2=new LinearLayout.LayoutParams(0,-2,1);half2.setMargins(dp(8),0,0,0);actions.addView(no,half);actions.addView(yes,half2);box.addView(actions);
  no.setOnClickListener(x->{if(active()&&!saving)request("decline",data("club_id",id),r->load());});
  yes.setOnClickListener(x->{if(active()&&!saving)request("accept",data("club_id",id),r->{focus=id;load();});});
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,dp(8),0,dp(4));sheet.body.addView(box,lp);}
 private static boolean voted(JSONObject k){JSONArray s=k.optJSONArray("suggestions");if(s!=null)for(int i=0;i<s.length();i++)if(s.optJSONObject(i)!=null&&s.optJSONObject(i).optBoolean("my_vote"))return true;return false;}

 private void name(JSONObject k){reset(k==null?"Novo clube":"Renomear clube");EditText input=NativeSheet.input(c,"Nome do clube",40);if(k!=null)input.setText(k.optString("nome"));sheet.body.addView(input);
  button(k==null?"Criar clube":"Salvar",true,()->{String n=input.getText().toString().trim();if(n.length()<2){state.setText("Dê um nome de 2 a 40 letras ao clube.");return;}request(k==null?"create":"rename",data("club_id",k==null?"":k.optString("id"),"nome",n),rows->{JSONObject r=rows.optJSONObject(0);if(k==null&&r!=null)focus=r.optString("id");load();});});
  button("Voltar",false,this::load);}

 private void club(JSONObject k,boolean many){int g=reset("");String id=k.optString("id");boolean mine=k.optBoolean("owner");
  TextView title=text(k.optString("nome"),22);title.setTypeface(null,Typeface.BOLD);
  JSONArray members=k.optJSONArray("members");StringBuilder names=new StringBuilder();int count=members==null?0:members.length();for(int i=0;i<Math.min(count,4);i++){if(i>0)names.append(", ");names.append(members.optJSONObject(i).optString("nome","Amigo"));}if(count>4)names.append(" e mais ").append(count-4);
  text("👥 "+count+" de "+k.optInt("max_members",30)+" membros: "+names,12);
  if(mine)button("👥 Membros do clube",false,()->members(k));else button("Sair do clube",false,()->confirm("Sair deste clube?","Você deixa de votar e de aparecer no progresso.",()->request("leave",data("club_id",id),r->{focus="";load();})));
  JSONArray waiting=k.optJSONArray("pending");if(mine&&waiting!=null&&waiting.length()>0){text("Convites aguardando resposta:",12);for(int i=0;i<waiting.length();i++){JSONObject p=waiting.optJSONObject(i);if(p==null)continue;String pid=p.optString("id");button("✕ Cancelar convite de "+p.optString("nome","Amigo"),false,()->request("cancel_invite",data("club_id",id,"user_id",pid),r->load()));}}
  String month=monthLabel(k.optString("month"));
  if(k.optBoolean("open")){
   List<JSONObject> rows=ranked(k.optJSONArray("suggestions"));int total=0;boolean suggested=false;for(JSONObject s:rows){total+=s.optInt("votes",0);if(s.optBoolean("mine"))suggested=true;}
   boolean extra=k.optInt("round",1)>1;TextView head=text(extra?"Votação do próximo jogo":"Votação de "+month,17);head.setTypeface(null,Typeface.BOLD);head.setPadding(0,dp(14),0,dp(2));
   text(rows.isEmpty()?"Ninguém sugeriu ainda.":rows.size()+(rows.size()==1?" sugestão":" sugestões")+" · "+total+(total==1?" voto":" votos"),12);
   String left=deadlineText(k.optString("deadline"),java.util.Calendar.getInstance());if(!left.isEmpty()){TextView d=text("⏳ "+left+" · fecha "+shortDate(k.optString("deadline")),12);d.setTextColor(0xfff2c46d);d.setTypeface(null,Typeface.BOLD);}
   if(rows.isEmpty()){TextView e=text("Seja o primeiro a sugerir um jogo para "+month.toLowerCase(I18n.locale())+".",13);e.setGravity(Gravity.CENTER);e.setPadding(dp(12),dp(18),dp(12),dp(18));e.setBackground(AppStyle.shape(e,NativeTheme.panel(c),12));}
   for(int i=0;i<rows.size();i++)sheet.body.addView(suggestion(k,rows.get(i),total,rankLabel(rows,i)));
   button(suggested?"Trocar minha sugestão":"+ Sugerir jogo",true,()->suggest(k));
   if(mine&&!rows.isEmpty())button("Encerrar votação",false,()->confirm("Encerrar a votação?","A sugestão mais votada vira o jogo do mês e todos recebem um aviso.",()->request("close_vote",data("club_id",id),r->load())));
   if(mine&&extra)button("Cancelar votação",false,()->confirm("Cancelar esta votação?","As sugestões desta votação serão apagadas.",()->request("cancel_vote",data("club_id",id),r->load())));
  }
  List<JSONObject> played=games(k);
  if(!k.optBoolean("open")&&!played.isEmpty()){
   JSONObject game=played.get(played.size()-1);JSONObject w=game.optJSONObject("titulo");if(w==null)w=new JSONObject();JSONArray gameProgress=game.optJSONArray("progress");
   LinearLayout hero=new LinearLayout(c);hero.setOrientation(LinearLayout.HORIZONTAL);hero.setPadding(0,dp(14),0,dp(8));hero.setGravity(Gravity.CENTER_VERTICAL);
   hero.addView(cover(w),new LinearLayout.LayoutParams(dp(96),dp(128)));
   LinearLayout info=new LinearLayout(c);info.setOrientation(LinearLayout.VERTICAL);info.setPadding(dp(14),0,0,0);
   info.addView(NativeSheet.text(c,(played.size()>1?game.optInt("round",1)+"º ":"")+"JOGO DE "+month.toUpperCase(I18n.locale()),11,NativeTheme.accent(c)));TextView n=NativeSheet.text(c,w.optString("nome","Jogo do mês"),20,NativeTheme.text(c));n.setTypeface(null,Typeface.BOLD);n.setPadding(0,dp(4),0,dp(4));info.addView(n);
   int[] sum=summary(gameProgress);info.addView(NativeSheet.text(c,sum[1]+" de "+sum[0]+" têm o jogo · "+sum[2]+" jogando · "+sum[3]+(sum[3]==1?" terminou":" terminaram"),12,NativeTheme.muted(c)));
   if(sum[0]>0){ProgressBar meter=new ProgressBar(c,null,android.R.attr.progressBarStyleHorizontal);meter.setMax(sum[0]);meter.setProgress(sum[3]);meter.setSecondaryProgress(sum[2]+sum[3]);meter.setContentDescription(sum[3]+" de "+sum[0]+" terminaram");LinearLayout.LayoutParams mp=new LinearLayout.LayoutParams(-1,dp(8));mp.setMargins(0,dp(8),0,0);info.addView(meter,mp);}
   hero.addView(info,new LinearLayout.LayoutParams(0,-2,1));sheet.body.addView(hero);
   if(gameProgress!=null)for(int i=0;i<gameProgress.length();i++){JSONObject p=gameProgress.optJSONObject(i);if(p==null)continue;double h=p.optDouble("horas",0);progressRow(p,h);}
   text("Horas contadas desde que o jogo foi escolhido. Quem já tinha zerado começa do zero aqui e registra quando terminar de novo.",12);
   String rr=String.valueOf(game.optInt("round",1));
   if(gameProgress!=null)for(int i=0;i<gameProgress.length();i++){JSONObject p=gameProgress.optJSONObject(i);if(p==null)continue;boolean me=owner.equals(p.optString("id"));
    if(me&&p.optBoolean("replay")&&!p.optBoolean("pending")){double goal=p.optDouble("meta_horas",0),pc=p.optDouble("pc_horas",0);if(goal>0)text(pc>=goal?"Horas no PC suficientes: conta na hora.":"No PC: "+hours(pc)+" de "+hours(goal)+" para contar sem confirmação.",12);
     button("Zerei de novo",false,()->request("replay_finish",data("club_id",id,"round",rr,"platinum","false"),r->{replayToast(r,false);load();}));
     button("Platinei de novo",false,()->request("replay_finish",data("club_id",id,"round",rr,"platinum","true"),r->{replayToast(r,true);load();}));}
    else if(!me&&p.optBoolean("pending")){String pid=p.optString("id");button("Confirmar que "+p.optString("nome","Amigo")+(p.optBoolean("claim_platinum")?" platinou":" zerou"),true,()->request("confirm_finish",data("club_id",id,"round",rr,"user_id",pid),r->{I18n.toast(c,"Confirmado!",android.widget.Toast.LENGTH_SHORT).show();load();}));}}
   if(k.optBoolean("can_open_vote"))button("Votar no próximo jogo",true,()->confirm("Votar no próximo jogo?","Todos poderão sugerir e votar no próximo jogo do clube. A votação fica aberta por 3 dias.",()->request("open_vote",data("club_id",id),r->load())));
   else text("Quando alguém zerar "+w.optString("nome","o jogo")+", poderá abrir a votação do próximo jogo.",12);
  }
  List<JSONObject> earlier=k.optBoolean("open")?played:played.subList(0,Math.max(0,played.size()-1));
  if(!earlier.isEmpty()){TextView h=text(k.optBoolean("open")?"Jogos deste mês":"Jogos anteriores deste mês",15);h.setTypeface(null,Typeface.BOLD);h.setPadding(0,dp(14),0,dp(2));for(int i=earlier.size()-1;i>=0;i--){JSONObject x=earlier.get(i);int[] sum=summary(x.optJSONArray("progress"));JSONObject t=x.optJSONObject("titulo");text("• "+x.optInt("round",1)+"º jogo: "+(t==null?"":t.optString("nome"))+" · "+sum[3]+" de "+sum[0]+(sum[3]==1?" terminou":" terminaram"),13);}}
  LinearLayout awards=new LinearLayout(c);awards.setOrientation(LinearLayout.VERTICAL);sheet.body.addView(awards);
  repo.clubMonthAwards(id,(list,error)->{if(!active()||g!=generation||error!=null||list==null||list.length()==0)return;TextView h=NativeSheet.text(c,"Destaques de "+month,15,NativeTheme.text(c));h.setTypeface(null,Typeface.BOLD);h.setPadding(0,dp(14),0,dp(2));awards.addView(h);
   for(int i=0;i<list.length();i++){JSONObject a=list.optJSONObject(i);if(a==null)continue;String kind=a.optString("kind");JSONObject t=a.optJSONObject("titulo");int n=a.optInt("total",0);
    awards.addView(NativeSheet.text(c,awardIcon(kind)+" "+("top".equals(kind)?"Lidera o mês":awardLabel(kind))+": "+a.optString("nome","Amigo")+" · "+("top".equals(kind)?plural(n,"jogo zerado","jogos zerados"):t==null?"":t.optString("nome")),13,NativeTheme.text(c)));}
   awards.addView(NativeSheet.text(c,"Os prêmios aparecem no perfil de cada membro. O de mais zerados é confirmado quando o mês termina.",11,NativeTheme.muted(c)));});
  JSONArray ranking=k.optJSONArray("ranking");if(ranking!=null&&ranking.length()>0){TextView h=text("Ranking do clube",15);h.setTypeface(null,Typeface.BOLD);h.setPadding(0,dp(14),0,dp(2));text("3 pontos por jogo zerado e mais 2 pela platina.",11);
   int place=0;double lastPoints=-1,lastHours=-1;for(int i=0;i<ranking.length();i++){JSONObject r=ranking.optJSONObject(i);if(r==null)continue;int pts=r.optInt("pontos",0);double hrs=r.optDouble("horas",0);if(pts!=lastPoints||hrs!=lastHours)place=i+1;lastPoints=pts;lastHours=hrs;int z=r.optInt("zerados",0),pl=r.optInt("platinas",0);
    TextView row=text(place+"º  "+r.optString("nome","Amigo")+" · "+plural(pts,"ponto","pontos")+" ("+plural(z,"zerado","zerados")+", "+plural(pl,"platina","platinas")+")",13);if(place==1&&pts>0){row.setTypeface(null,Typeface.BOLD);row.setTextColor(NativeTheme.accent(c));}}}
  JSONArray history=k.optJSONArray("history");if(history!=null&&history.length()>0){TextView h=text("Meses anteriores",15);h.setTypeface(null,Typeface.BOLD);h.setPadding(0,dp(14),0,dp(2));for(int i=0;i<history.length();i++){JSONObject x=history.optJSONObject(i);if(x!=null)text("• "+monthLabel(x.optString("month"))+(x.optInt("round",1)>1?" ("+x.optInt("round",1)+"º jogo)":"")+": "+(x.optJSONObject("titulo")==null?"":x.optJSONObject("titulo").optString("nome")),13);}}
  TextView gap=text("",6);gap.setPadding(0,dp(8),0,0);
  if(mine){button("+ Convidar amigo",false,()->invite(k,0));button("Renomear",false,()->name(k));button("Excluir clube",false,()->confirm("Excluir este clube?","O clube, as sugestões e o histórico serão apagados para todos.",()->request("leave",data("club_id",id),r->{focus="";load();})));}
  if(many)button("← Todos os clubes",false,()->{focus="";load();});
  else button("+ Criar outro clube",false,()->name(null));
 }
 /** Dono do clube: lista os membros e permite remover alguém. */
 private void members(JSONObject k){reset("");String id=k.optString("id");TextView title=text("Membros de "+k.optString("nome"),20);title.setTypeface(null,Typeface.BOLD);
  JSONArray m=k.optJSONArray("members");int shown=0;if(m!=null)for(int i=0;i<m.length();i++){JSONObject p=m.optJSONObject(i);if(p==null||p.optBoolean("owner"))continue;shown++;String pid=p.optString("id"),nm=p.optString("nome","Amigo");
   LinearLayout row=new LinearLayout(c);row.setOrientation(LinearLayout.HORIZONTAL);row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(dp(12),dp(6),dp(6),dp(6));row.setBackground(AppStyle.shape(row,NativeTheme.panel(c),12));
   TextView n=NativeSheet.text(c,nm,14,NativeTheme.text(c));n.setTypeface(null,Typeface.BOLD);n.setSingleLine(true);row.addView(n,new LinearLayout.LayoutParams(0,-2,1));
   Button remove=new Button(c);remove.setText("Remover");remove.setAllCaps(false);AppStyle.button(remove,false);remove.setMinWidth(0);remove.setMinimumWidth(0);remove.setPadding(dp(12),0,dp(12),0);row.addView(remove,new LinearLayout.LayoutParams(-2,dp(40)));
   remove.setOnClickListener(v->{if(active()&&!saving)confirm("Remover "+nm+"?",nm+" deixa de votar e de aparecer no progresso do clube.",()->request("leave",data("club_id",id,"user_id",pid),r->{focus=id;load();}));});
   LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,dp(6),0,0);sheet.body.addView(row,lp);}
  if(shown==0)text("Só você está no clube por enquanto. Convide amigos para votar juntos.",13);
  button("Voltar ao clube",false,()->club(k,false));}
 private void replayToast(JSONArray r,boolean plat){JSONObject first=r==null?null:r.optJSONObject(0);boolean pending=first!=null&&first.optBoolean("pending");I18n.toast(c,pending?"Pedido enviado: alguém do clube precisa confirmar.":plat?"Platina registrada no clube!":"Zerada registrada no clube!",android.widget.Toast.LENGTH_SHORT).show();}
 private static String hours(double h){long m=Math.round(h*60);if(m<60)return m+"min";long hh=m/60,mm=m%60;return mm==0?hh+"h":hh+"h "+mm+"min";}
 private void progressRow(JSONObject p,double h){LinearLayout row=new LinearLayout(c);row.setOrientation(LinearLayout.HORIZONTAL);row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(dp(12),dp(10),dp(12),dp(10));row.setBackground(AppStyle.shape(row,NativeTheme.panel(c),12));TextView n=NativeSheet.text(c,p.optString("nome","Amigo"),14,NativeTheme.text(c));n.setTypeface(null,Typeface.BOLD);n.setSingleLine(true);row.addView(n,new LinearLayout.LayoutParams(0,-2,1));String st=stage(p);int color="platinum".equals(st)?0xff7dd3fc:"finished".equals(st)?0xff4ade80:"playing".equals(st)?0xfff2c46d:NativeTheme.muted(c);TextView tag=NativeSheet.text(c,stageLabel(p)+(hoursText(h).isEmpty()?"":" · "+hoursText(h)),12,color);tag.setTypeface(null,Typeface.BOLD);row.addView(tag);row.setAlpha("missing".equals(st)?0.6f:1f);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,dp(6),0,0);sheet.body.addView(row,lp);}
 private View suggestion(JSONObject k,JSONObject s,int total,String rank){LinearLayout row=new LinearLayout(c);row.setOrientation(LinearLayout.HORIZONTAL);row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(dp(8),dp(8),dp(8),dp(8));boolean mineVote=s.optBoolean("my_vote");row.setBackground(AppStyle.interactive(row,mineVote?NativeTheme.soft(c):NativeTheme.panel(c),12));TextView badge=NativeSheet.text(c,rank,"👑".equals(rank)?18:12,"👑".equals(rank)?0xfff2c46d:NativeTheme.muted(c));badge.setTypeface(null,Typeface.BOLD);badge.setGravity(Gravity.CENTER);row.addView(badge,new LinearLayout.LayoutParams(dp(28),-2));
  JSONObject t=s.optJSONObject("titulo");if(t==null)t=new JSONObject();row.addView(cover(t),new LinearLayout.LayoutParams(dp(48),dp(64)));
  LinearLayout info=new LinearLayout(c);info.setOrientation(LinearLayout.VERTICAL);info.setPadding(dp(10),0,dp(8),0);TextView n=NativeSheet.text(c,t.optString("nome","Jogo"),14,NativeTheme.text(c));n.setTypeface(null,Typeface.BOLD);n.setMaxLines(2);info.addView(n);int votes=s.optInt("votes",0);
  info.addView(NativeSheet.text(c,"por "+(s.optBoolean("mine")?"você":s.optString("user_name","Amigo"))+" · "+votes+(votes==1?" voto":" votos"),12,NativeTheme.muted(c)));
  ProgressBar bar=new ProgressBar(c,null,android.R.attr.progressBarStyleHorizontal);bar.setMax(100);bar.setProgress(total>0?votes*100/total:0);LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(-1,dp(8));bp.setMargins(0,dp(6),0,0);info.addView(bar,bp);
  row.addView(info,new LinearLayout.LayoutParams(0,-2,1));
  Button vote=new Button(c);vote.setText(mineVote?"✓ Seu voto":"Votar");vote.setAllCaps(false);AppStyle.button(vote,mineVote);vote.setMinWidth(0);vote.setMinimumWidth(0);vote.setPadding(dp(12),0,dp(12),0);row.addView(vote,new LinearLayout.LayoutParams(-2,dp(40)));
  vote.setOnClickListener(v->{if(!active()||saving||mineVote)return;focus=k.optString("id");request("vote",data("club_id",k.optString("id"),"suggestion_id",s.optString("id")),r->load());});
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,dp(6),0,0);row.setLayoutParams(lp);return row;}
 private View cover(JSONObject t){FrameLayout art=new FrameLayout(c);art.setBackgroundColor(NativeTheme.soft(c));art.setClipToOutline(true);TextView fallback=NativeSheet.text(c,"◇",18,NativeTheme.accent(c));fallback.setGravity(Gravity.CENTER);art.addView(fallback,new FrameLayout.LayoutParams(-1,-1));
  if(!t.optString("capa").isEmpty()){ImageView image=new ImageView(c);image.setScaleType(ImageView.ScaleType.CENTER_CROP);art.addView(image,new FrameLayout.LayoutParams(-1,-1));SensitiveCover.load(image,t,()->AccountImageLoader.load(image,t.optString("capa")));}return art;}
 private void suggest(JSONObject k){int g=reset("Carregando seus jogos…");repo.profileLibrary((rows,error)->{if(!active()||g!=generation)return;if(error!=null){state.setText(error);button("Voltar",false,()->club(k,false));return;}state.setText("Escolha um jogo da sua biblioteca para sugerir em "+monthLabel(k.optString("month"))+".");
  EditText search=NativeSheet.input(c,"Buscar jogo",120);sheet.body.addView(search);LinearLayout results=new LinearLayout(c);results.setOrientation(LinearLayout.VERTICAL);sheet.body.addView(results);
  Runnable render=()->{results.removeAllViews();String q=fold(search.getText().toString());int count=0;for(int i=0;i<rows.length();i++){JSONObject r=rows.optJSONObject(i);if(r==null||!"jogos".equals(r.optString("categoria"))||!fold(r.optString("nome")).contains(q))continue;if(++count>80)break;Button b=new Button(c);b.setText(r.optString("nome"));b.setAllCaps(false);AppStyle.button(b,false);results.addView(b,new LinearLayout.LayoutParams(-1,-2));b.setOnClickListener(v->{if(!active()||saving)return;focus=k.optString("id");request("suggest",data("club_id",k.optString("id"),"item_id",r.optString("id")),x->load());});}if(count==0)results.addView(NativeSheet.text(c,"Nenhum jogo encontrado.",13,NativeTheme.muted(c)));};
  search.addTextChangedListener(new android.text.TextWatcher(){public void beforeTextChanged(CharSequence s,int a,int b,int d){}public void onTextChanged(CharSequence s,int a,int b,int d){}public void afterTextChanged(android.text.Editable e){render.run();}});render.run();
  button("Voltar ao clube",false,()->club(k,false));});}
 private void invite(JSONObject k,int offset){int g=reset("Carregando amigos…");Set<String> taken=new HashSet<>();JSONArray m=k.optJSONArray("members");if(m!=null)for(int i=0;i<m.length();i++)taken.add(m.optJSONObject(i).optString("id"));JSONArray pend=k.optJSONArray("pending");if(pend!=null)for(int i=0;i<pend.length();i++)taken.add(pend.optJSONObject(i).optString("id"));
  repo.friends(offset,(rows,error)->{if(!active()||g!=generation)return;if(error!=null){state.setText(error);return;}int shown=0;for(int i=0;i<rows.length();i++){JSONObject f=rows.optJSONObject(i);if(f==null||taken.contains(f.optString("id")))continue;shown++;String fid=f.optString("id");button("+ "+f.optString("nome","Amigo"),false,()->{focus=k.optString("id");request("invite",data("club_id",k.optString("id"),"friend_id",fid),r->{I18n.toast(c,"Convite enviado. A pessoa entra no clube quando aceitar.",android.widget.Toast.LENGTH_LONG).show();load();});});}
   state.setText(shown==0?"Nenhum amigo disponível nesta página.":"Escolha quem você quer convidar. A pessoa recebe um convite e entra no clube se aceitar.");if(offset>0)button("Anteriores",false,()->invite(k,Math.max(0,offset-50)));if(rows.length()==50)button("Próximos",false,()->invite(k,offset+50));button("Voltar ao clube",false,()->club(k,false));});}
 private void confirm(String title,String message,Runnable action){new I18n.Alert(c).setTitle(title).setMessage(message).setNegativeButton("Cancelar",null).setPositiveButton("Confirmar",(d,w)->{if(active())action.run();}).show();}
}
