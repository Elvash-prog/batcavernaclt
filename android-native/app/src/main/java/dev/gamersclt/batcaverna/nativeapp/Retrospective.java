package dev.gamersclt.batcaverna.nativeapp;
import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.widget.*;
import org.json.*;
import java.util.*;

/** Retrospectiva do ano: só em dezembro. Os números saem da coleção; o cartão é salvo na galeria. */
final class Retrospective {
 private Retrospective(){}
 static final String[] MONTHS={"Janeiro","Fevereiro","Março","Abril","Maio","Junho","Julho","Agosto","Setembro","Outubro","Novembro","Dezembro"};

 static boolean available(long now){Calendar c=Calendar.getInstance();c.setTimeInMillis(now);return c.get(Calendar.MONTH)==Calendar.DECEMBER;}
 static int year(long now){Calendar c=Calendar.getInstance();c.setTimeInMillis(now);return c.get(Calendar.YEAR);}
 private static int yearOf(String value){return value!=null&&value.matches("^[12][0-9]{3}-[0-9]{2}.*")?Integer.parseInt(value.substring(0,4)):0;}
 private static int monthOf(String value){return value!=null&&value.matches("^[12][0-9]{3}-[0-9]{2}.*")?Integer.parseInt(value.substring(5,7))-1:-1;}
 /** Data de conclusão salva; sem ela o título não entra como zerado no ano. */
 private static String date(JSONObject item){String d=item.optString("data","");return d.equals("null")?"":d;}
 static double hours(JSONObject item){Object raw=item.opt("horas");if(raw==null||raw==JSONObject.NULL)return 0;try{double v=Double.parseDouble(String.valueOf(raw).replace(',','.'));return Double.isNaN(v)||Double.isInfinite(v)||v<0?0:v;}catch(NumberFormatException e){return 0;}}
 /** Nota em escala 0–6: Lenda vale 6; estrelas contam 1 cada e ½ vale meia. */
 static double score(String nota){String t=nota==null?"":nota;if(t.matches("(?is).*(lenda|goty).*"))return 6;int stars=0;for(int i=t.indexOf("⭐");i>=0;i=t.indexOf("⭐",i+1))stars++;double s=stars+(t.contains("½")?.5:0);if(s>0)return s;String l=t.toLowerCase(Locale.ROOT);
  if(l.contains("obra-prima"))return 5;if(l.contains("excelente"))return 4.5;if(l.contains("muito bom"))return 4;if(l.matches(".*\\bbom\\b.*"))return 3.5;if(l.matches(".*\\bok\\b.*"))return 3;if(l.contains("fraco"))return 2;if(l.contains("ruim"))return 1;return 0;}
 /** Jogos online (MMO, MOBA, battle royale…) ficam fora das horas e dos mais jogados. */
 private static final java.util.regex.Pattern ONLINE=java.util.regex.Pattern.compile("\\b(mmo|mmorpg|massively|multijogador massivo|moba|battle royale|online)\\b",java.util.regex.Pattern.CASE_INSENSITIVE|java.util.regex.Pattern.UNICODE_CASE);
 static boolean online(JSONObject item){return ONLINE.matcher(item.optString("generos","")).find()||ONLINE.matcher(item.optString("nome","")).find();}
 private static String group(JSONObject item){return LibraryStatus.group(item.optString("status"),false);}
 private static boolean done(JSONObject item,boolean media){return LibraryStatus.finished(item.optString("status"),media);}

 static final class Summary {int year,finished,platinum,started,abandoned,media;double hours;final List<JSONObject> mostPlayed=new ArrayList<>(),completed=new ArrayList<>(),bestRated=new ArrayList<>();JSONObject longest;String genre="",platform="",busiestMonth="";int busiestCount;Social social;}

 static Summary compute(JSONArray rows,int year){
  Summary s=new Summary();s.year=year;List<JSONObject> active=new ArrayList<>();Map<String,Double> genres=new LinkedHashMap<>();Map<String,Integer> platforms=new LinkedHashMap<>();int[] months=new int[12];
  for(int i=0;rows!=null&&i<rows.length();i++){JSONObject item=rows.optJSONObject(i);if(item==null)continue;boolean game="jogos".equals(item.optString("categoria"));
   if(!game){if(done(item,true)&&yearOf(date(item))==year)s.media++;continue;}
   boolean touched=false;for(String f:new String[]{"data","inicio","updated_at","created_at"})if(yearOf(item.optString(f,""))==year)touched=true;
   if(yearOf(item.optString("inicio","").isEmpty()?item.optString("created_at",""):item.optString("inicio",""))==year)s.started++;
   if(!touched)continue;String g=group(item);if(g.toLowerCase(Locale.ROOT).startsWith("abandon"))s.abandoned++;
   // Tudo que é "do ano" olha só para os jogos zerados ou platinados naquele ano.
   if(!(done(item,false)&&yearOf(date(item))==year))continue;
   active.add(item);if(!online(item))s.hours+=hours(item);s.completed.add(item);if(g.equals("Platinados"))s.platinum++;else s.finished++;int m=monthOf(date(item));if(m>=0)months[m]++;
   for(String name:item.optString("generos","").replaceAll("[\\[\\]\"]","").split("\\s*[•,|]\\s*")){String n=name.trim();if(!n.isEmpty()){Double old=genres.get(n);genres.put(n,(old==null?0:old)+Math.max(1,hours(item)));}}
   String p=item.optString("plataforma","").replaceAll("^[^\\p{L}\\p{N}]+","").trim();if(!p.isEmpty()){Integer old=platforms.get(p);platforms.put(p,(old==null?0:old)+1);}
  }
  for(JSONObject g:active)if(hours(g)>0&&!online(g))s.mostPlayed.add(g);Collections.sort(s.mostPlayed,(a,b)->Double.compare(hours(b),hours(a)));while(s.mostPlayed.size()>5)s.mostPlayed.remove(5);
  for(JSONObject g:active)if(score(g.optString("nota"))>0)s.bestRated.add(g);Collections.sort(s.bestRated,(a,b)->{int c=Double.compare(score(b.optString("nota")),score(a.optString("nota")));return c!=0?c:Double.compare(hours(b),hours(a));});while(s.bestRated.size()>5)s.bestRated.remove(5);
  Collections.sort(s.completed,(a,b)->date(a).compareTo(date(b)));for(JSONObject g:s.completed)if(!online(g)&&(s.longest==null||hours(g)>hours(s.longest)))s.longest=g;
  double best=0;for(Map.Entry<String,Double> e:genres.entrySet())if(e.getValue()>best){best=e.getValue();s.genre=e.getKey();}
  int most=0;for(Map.Entry<String,Integer> e:platforms.entrySet())if(e.getValue()>most){most=e.getValue();s.platform=e.getKey();}
  for(int m=0;m<12;m++)if(months[m]>s.busiestCount){s.busiestCount=months[m];s.busiestMonth=MONTHS[m];}
  return s;
 }
 /** Números do capítulo "Seu ano com os amigos"; só entra o que for maior que zero. */
 static final class Social {final List<String[]> stats=new ArrayList<>();String partner="",partnerAvatar="",emoji="";int reactions,wins;boolean isEmpty(){return stats.isEmpty()&&partner.isEmpty();}}
 static Social social(JSONObject j){
  Social s=new Social();if(j==null)return s;
  s.reactions=j.optInt("reactions_received",0);s.emoji=j.isNull("top_emoji")?"":j.optString("top_emoji","");int given=j.optInt("reactions_given",0),fresh=j.optInt("new_friends",0);
  int duels=j.optInt("challenges",0);s.wins=j.optInt("challenge_wins",0);int rounds=j.optInt("club_rounds",0),picks=j.optInt("club_wins",0),votes=j.optInt("votes",0),sent=j.optInt("recs_sent",0),got=j.optInt("recs_received",0);
  if(s.reactions>0)s.stats.add(new String[]{s.reactions+(s.emoji.isEmpty()?"":" "+s.emoji),s.reactions==1?"reação recebida":"reações recebidas"});
  if(given>0)s.stats.add(new String[]{String.valueOf(given),given==1?"reação enviada":"reações enviadas"});
  if(fresh>0)s.stats.add(new String[]{String.valueOf(fresh),fresh==1?"amigo novo":"amigos novos"});
  if(duels>0)s.stats.add(new String[]{s.wins+" de "+duels,duels==1?"desafio vencido":"desafios vencidos"});
  if(rounds>0)s.stats.add(new String[]{String.valueOf(rounds),rounds==1?"mês de clube":"meses de clube"});
  if(picks>0)s.stats.add(new String[]{String.valueOf(picks),picks==1?"sugestão sua venceu":"sugestões suas venceram"});
  if(votes>0)s.stats.add(new String[]{String.valueOf(votes),votes==1?"voto no clube":"votos no clube"});
  if(sent>0)s.stats.add(new String[]{String.valueOf(sent),sent==1?"recomendação enviada":"recomendações enviadas"});
  if(got>0)s.stats.add(new String[]{String.valueOf(got),got==1?"recomendação recebida":"recomendações recebidas"});
  JSONObject p=j.optJSONObject("partner");if(p!=null){s.partner=p.optString("nome","");s.partnerAvatar=p.isNull("avatar_url")?"":p.optString("avatar_url","");}
  return s;
 }
 /** Linha curta para o cartão salvo: "❤️ 12 reações · ⚔ 2 desafios vencidos · 🤝 Ana". */
 static String socialLine(Social s){
  if(s==null)return "";List<String> parts=new ArrayList<>();
  if(s.reactions>0)parts.add((s.emoji.isEmpty()?"❤️":s.emoji)+" "+s.reactions+(s.reactions==1?" reação":" reações"));
  if(s.wins>0)parts.add("⚔ "+s.wins+(s.wins==1?" desafio vencido":" desafios vencidos"));
  if(!s.partner.isEmpty())parts.add("🤝 "+s.partner);
  return android.text.TextUtils.join(" · ",parts);
 }
 static String fmtHours(double h){return String.format(new Locale("pt","BR"),"%,d h",Math.round(h));}

 // Convite no Início.
 static View invite(Context c){
  int year=year(System.currentTimeMillis());LinearLayout box=new LinearLayout(c);box.setOrientation(LinearLayout.VERTICAL);box.setTag("retrospective-invite");box.setFocusable(true);box.setClickable(true);
  int pad=NativeSheet.dp(c,18);box.setPadding(pad,pad,pad,pad);GradientDrawable bg=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{NativeTheme.blend(NativeTheme.panel(c),NativeTheme.accent(c),.32f),NativeTheme.panel(c)});bg.setCornerRadius(NativeSheet.dp(c,18));bg.setStroke(NativeSheet.dp(c,1),NativeTheme.blend(NativeTheme.panel(c),NativeTheme.accent(c),.5f));box.setBackground(bg);
  TextView tag=NativeSheet.text(c,"CHEGOU",11,NativeTheme.accent(c));tag.setLetterSpacing(.25f);box.addView(tag);
  TextView title=NativeSheet.text(c,"Sua Retrospectiva "+year,20,0xfff3effa);title.setTypeface(null,Typeface.BOLD);title.setPadding(0,NativeSheet.dp(c,4),0,NativeSheet.dp(c,4));box.addView(title);
  box.addView(NativeSheet.text(c,"Mais jogados, zerados do ano e um cartão para salvar ›",13,0xffb2a9c1));
  box.setContentDescription("Sua Retrospectiva "+year+". Abrir");box.setOnClickListener(v->show(c));
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,NativeSheet.dp(c,12),0,NativeSheet.dp(c,4));box.setLayoutParams(lp);return box;
 }

 // Tela da Retrospectiva.
 static void show(Context c){
  int year=year(System.currentTimeMillis());NativeSheet sheet=new NativeSheet(c,"Retrospectiva "+year);TextView state=NativeSheet.text(c,"Montando sua retrospectiva…",14,0xffb2a9c1);sheet.body.addView(state);sheet.show();
  new AccountRepository(c).retrospectiveItems((rows,error)->{if(error!=null){state.setText(error);return;}sheet.body.removeView(state);Summary s=compute(rows,year);render(c,sheet.body,s,null);
   new AccountRepository(c).retrospectiveSocial(year,(social,socialError)->{if(!sheet.dialog.isShowing()||socialError!=null||social==null)return;s.social=social(social.optJSONObject(0));if(sheet.body.getChildCount()>0)sheet.body.addView(socialSection(c,s.social),1);});});
 }
 /** Retrospectiva de um amigo (mesma conta, sem salvar imagem). */
 static void showFriend(Context c,String friend,String name){
  int year=year(System.currentTimeMillis());String who=name==null||name.isEmpty()?"seu amigo":name;NativeSheet sheet=new NativeSheet(c,"Retrospectiva de "+who);TextView state=NativeSheet.text(c,"Montando a retrospectiva…",14,0xffb2a9c1);sheet.body.addView(state);sheet.show();
  new AccountRepository(c).friendRetrospectiveItems(friend,(rows,error)->{if(!sheet.dialog.isShowing())return;if(error!=null){state.setText(error);return;}sheet.body.removeView(state);render(c,sheet.body,compute(rows,year),who);});
 }
 private static void render(Context c,LinearLayout body,Summary s,String owner){
  LinearLayout hero=new LinearLayout(c);hero.setOrientation(LinearLayout.VERTICAL);int pad=NativeSheet.dp(c,20);hero.setPadding(pad,pad,pad,pad);
  GradientDrawable bg=new GradientDrawable(GradientDrawable.Orientation.TR_BL,new int[]{NativeTheme.blend(NativeTheme.panel(c),NativeTheme.accent(c),.38f),NativeTheme.backgroundEnd(c)});bg.setCornerRadius(NativeSheet.dp(c,20));hero.setBackground(bg);
  TextView tag=NativeSheet.text(c,owner==null?"RETROSPECTIVA":"RETROSPECTIVA DE "+owner.toUpperCase(new Locale("pt","BR")),11,NativeTheme.accent(c));tag.setLetterSpacing(.3f);hero.addView(tag);
  TextView big=NativeSheet.text(c,String.valueOf(s.year),64,0xfff3effa);big.setTypeface(null,Typeface.BOLD);hero.addView(big);
  hero.addView(NativeSheet.text(c,owner==null?"Seu ano em jogos, histórias e conquistas.":"O ano de "+owner+" em jogos.",14,0xffb2a9c1));
  GridLayout stats=new GridLayout(c);stats.setColumnCount(2);stats.setPadding(0,NativeSheet.dp(c,18),0,NativeSheet.dp(c,6));
  String[][] values={{String.valueOf(s.finished+s.platinum),"zerados"},{String.valueOf(s.platinum),"platinados"},{fmtHours(s.hours),"em jogos de história"},{String.valueOf(s.started),"começados"}};
  for(String[] v:values){LinearLayout cell=new LinearLayout(c);cell.setOrientation(LinearLayout.VERTICAL);cell.setPadding(0,NativeSheet.dp(c,6),NativeSheet.dp(c,24),NativeSheet.dp(c,6));TextView n=NativeSheet.text(c,v[0],30,0xfff3effa);n.setTypeface(null,Typeface.BOLD);cell.addView(n);cell.addView(NativeSheet.text(c,v[1],13,0xffb2a9c1));GridLayout.LayoutParams lp=new GridLayout.LayoutParams(GridLayout.spec(GridLayout.UNDEFINED),GridLayout.spec(GridLayout.UNDEFINED,1f));lp.width=0;stats.addView(cell,lp);}
  hero.addView(stats);
  Button save=new Button(c);save.setText("Salvar como imagem");save.setTag("retrospective-save");AppStyle.button(save,true);TextView status=NativeSheet.text(c,"",12,0xffb2a9c1);if(owner==null){hero.addView(save);hero.addView(status);}
  body.addView(hero);
  Map<JSONObject,ImageView> covers=new LinkedHashMap<>();
  section(c,body,"Mais jogados",s.mostPlayed,covers,g->fmtHours(hours(g)));
  section(c,body,"Zerados em "+s.year,s.completed,covers,g->group(g).equals("Platinados")?"Platina":"Zerado");
  section(c,body,"Melhor avaliados",s.bestRated,covers,g->g.optString("nota").replaceAll("^[^\\p{L}]+",""));
  TextView facts=NativeSheet.text(c,owner==null?"Seu perfil":"Perfil de "+owner,18,0xfff3effa);facts.setTypeface(null,Typeface.BOLD);facts.setPadding(0,NativeSheet.dp(c,22),0,NativeSheet.dp(c,8));body.addView(facts);
  if(!s.genre.isEmpty())fact(c,body,"Gênero favorito",s.genre);if(!s.platform.isEmpty())fact(c,body,"Plataforma",s.platform);
  if(!s.busiestMonth.isEmpty())fact(c,body,"Mês mais ativo",s.busiestMonth+" · "+s.busiestCount+" zerados");if(s.longest!=null)fact(c,body,"Jornada mais longa",s.longest.optString("nome")+" · "+fmtHours(hours(s.longest)));
  fact(c,body,"Filmes, séries e animes",s.media+" concluídos");
  if(s.mostPlayed.isEmpty()&&s.completed.isEmpty())body.addView(NativeSheet.text(c,owner==null?"Ainda não há jogos com datas em "+s.year+". Atualize status e datas na biblioteca para montar a retrospectiva.":owner+" ainda não tem jogos com datas de conclusão em "+s.year+".",13,0xffb2a9c1));
  save.setOnClickListener(v->{save.setEnabled(false);status.setText("Gerando imagem…");try{Bitmap card=card(c,s,covers);String where=saveImage(c,card,s.year);status.setText("Imagem salva em "+where);}catch(Exception e){status.setText("Não foi possível salvar a imagem.");}finally{save.setEnabled(true);}});
 }
 interface Caption {String of(JSONObject g);}
 private static void section(Context c,LinearLayout body,String title,List<JSONObject> games,Map<JSONObject,ImageView> covers,Caption caption){
  if(games.isEmpty())return;TextView h=NativeSheet.text(c,title,18,0xfff3effa);h.setTypeface(null,Typeface.BOLD);h.setPadding(0,NativeSheet.dp(c,22),0,NativeSheet.dp(c,10));body.addView(h);
  HorizontalScrollView scroll=new HorizontalScrollView(c);scroll.setHorizontalScrollBarEnabled(false);LinearLayout row=new LinearLayout(c);scroll.addView(row);body.addView(scroll);
  int w=NativeSheet.dp(c,112);for(JSONObject g:games){LinearLayout item=new LinearLayout(c);item.setOrientation(LinearLayout.VERTICAL);item.setContentDescription(g.optString("nome")+", "+caption.of(g));
   ImageView img=new ImageView(c);img.setScaleType(ImageView.ScaleType.CENTER_CROP);GradientDrawable ph=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{NativeTheme.blend(NativeTheme.panel(c),NativeTheme.accent(c),.3f),NativeTheme.panel(c)});ph.setCornerRadius(NativeSheet.dp(c,12));img.setBackground(ph);img.setClipToOutline(true);
   item.addView(img,new LinearLayout.LayoutParams(w,w*3/2));MobileArtworkLoader.load(img,g,false,SessionPreferences.get(c).getBoolean(MobileCoverPolicy.preferenceKey(false),false));if(!covers.containsKey(g))covers.put(g,img);
   TextView name=NativeSheet.text(c,g.optString("nome"),14,0xfff3effa);name.setTypeface(null,Typeface.BOLD);name.setSingleLine(true);name.setEllipsize(android.text.TextUtils.TruncateAt.END);name.setPadding(0,NativeSheet.dp(c,8),0,0);item.addView(name,new LinearLayout.LayoutParams(w,-2));
   String cap=caption.of(g);boolean plat=cap.startsWith("Platina"),fin=cap.startsWith("Zerado"),hrs=cap.endsWith(" h");
   TextView sub=NativeSheet.text(c,(plat?"🏆 ":fin?"✓ ":hrs?"⏱ ":"")+cap,12,plat?0xfff5d77a:fin?0xff6ee7a8:0xfff3effa);sub.setTypeface(null,Typeface.BOLD);sub.setSingleLine(true);sub.setEllipsize(android.text.TextUtils.TruncateAt.END);
   int px=NativeSheet.dp(c,9),py=NativeSheet.dp(c,4);sub.setPadding(px,py,px,py);GradientDrawable pill=new GradientDrawable();pill.setCornerRadius(NativeSheet.dp(c,999));pill.setColor(plat?0x24f5d77a:fin?0x216ee7a8:(NativeTheme.accent(c)&0xffffff)|0x38000000);sub.setBackground(pill);
   LinearLayout.LayoutParams sp=new LinearLayout.LayoutParams(-2,-2);sp.topMargin=NativeSheet.dp(c,6);item.addView(sub,sp);
   // Toque abre os detalhes só para leitura.
   item.setClickable(true);item.setFocusable(true);item.setOnClickListener(v->{try{JSONObject view=new JSONObject(g.toString());view.put("_readonly",true);TitleDetailsDialog.show(c,view,false,(i,d)->{});}catch(JSONException ignored){}});
   LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-2,-2);lp.setMargins(0,0,NativeSheet.dp(c,12),0);row.addView(item,lp);}
 }
 /** Capítulo "Seu ano com os amigos": parceiro do ano em destaque e uma grade com os números. */
 static View socialSection(Context c,Social s){
  LinearLayout box=new LinearLayout(c);box.setOrientation(LinearLayout.VERTICAL);box.setTag("retrospective-social");int pad=NativeSheet.dp(c,18);box.setPadding(pad,pad,pad,pad);
  GradientDrawable bg=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{NativeTheme.blend(NativeTheme.panel(c),NativeTheme.accent(c),.18f),NativeTheme.panel(c)});bg.setCornerRadius(NativeSheet.dp(c,18));box.setBackground(bg);
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,NativeSheet.dp(c,18),0,0);box.setLayoutParams(lp);
  TextView tag=NativeSheet.text(c,"SEU ANO COM OS AMIGOS",11,NativeTheme.accent(c));tag.setLetterSpacing(.25f);box.addView(tag);
  if(s.isEmpty()){box.addView(NativeSheet.text(c,"Reaja ao feed, entre num clube ou desafie um amigo e este capítulo ganha vida no ano que vem.",13,0xffb2a9c1));return box;}
  if(!s.partner.isEmpty()){
   LinearLayout row=new LinearLayout(c);row.setGravity(android.view.Gravity.CENTER_VERTICAL);row.setPadding(0,NativeSheet.dp(c,8),0,NativeSheet.dp(c,6));
   ImageView avatar=new ImageView(c);avatar.setImageResource(R.drawable.app_logo);avatar.setScaleType(ImageView.ScaleType.CENTER_CROP);GradientDrawable round=new GradientDrawable();round.setShape(GradientDrawable.OVAL);round.setColor(NativeTheme.blend(NativeTheme.panel(c),NativeTheme.accent(c),.4f));avatar.setBackground(round);avatar.setClipToOutline(true);
   int size=NativeSheet.dp(c,52);row.addView(avatar,new LinearLayout.LayoutParams(size,size));if(!s.partnerAvatar.isEmpty())AccountImageLoader.load(avatar,s.partnerAvatar);
   LinearLayout names=new LinearLayout(c);names.setOrientation(LinearLayout.VERTICAL);names.setPadding(NativeSheet.dp(c,14),0,0,0);
   names.addView(NativeSheet.text(c,"Parceiro do ano",12,0xfff5d77a));TextView who=NativeSheet.text(c,s.partner,20,0xfff3effa);who.setTypeface(null,Typeface.BOLD);names.addView(who);
   names.addView(NativeSheet.text(c,"Quem mais trocou reações, desafios e dicas com você",12,0xffb2a9c1));row.addView(names,new LinearLayout.LayoutParams(0,-2,1f));box.addView(row);
   box.setContentDescription("Parceiro do ano: "+s.partner);
  }
  GridLayout grid=new GridLayout(c);grid.setColumnCount(2);grid.setPadding(0,NativeSheet.dp(c,6),0,0);
  for(String[] v:s.stats){LinearLayout cell=new LinearLayout(c);cell.setOrientation(LinearLayout.VERTICAL);cell.setPadding(0,NativeSheet.dp(c,6),NativeSheet.dp(c,12),NativeSheet.dp(c,6));
   TextView n=NativeSheet.text(c,v[0],24,0xfff3effa);n.setTypeface(null,Typeface.BOLD);cell.addView(n);cell.addView(NativeSheet.text(c,v[1],12,0xffb2a9c1));
   GridLayout.LayoutParams gp=new GridLayout.LayoutParams(GridLayout.spec(GridLayout.UNDEFINED),GridLayout.spec(GridLayout.UNDEFINED,1f));gp.width=0;grid.addView(cell,gp);}
  box.addView(grid);return box;
 }
 private static void fact(Context c,LinearLayout body,String label,String value){LinearLayout box=new LinearLayout(c);box.setOrientation(LinearLayout.VERTICAL);int pad=NativeSheet.dp(c,14);box.setPadding(pad,pad,pad,pad);GradientDrawable bg=new GradientDrawable();bg.setCornerRadius(NativeSheet.dp(c,14));bg.setColor(NativeTheme.panel(c));box.setBackground(bg);
  box.addView(NativeSheet.text(c,label.toUpperCase(new Locale("pt","BR")),11,0xffb2a9c1));TextView v=NativeSheet.text(c,value,17,0xfff3effa);v.setTypeface(null,Typeface.BOLD);v.setPadding(0,NativeSheet.dp(c,4),0,0);box.addView(v);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,0,0,NativeSheet.dp(c,8));body.addView(box,lp);}

 // Cartão story 9:16 (1620×2880) nas cores do tema: números, mais jogados, grade dos zerados e perfil.
 static Bitmap card(Context c,Summary s,Map<JSONObject,ImageView> covers){
  final int W=1080,H=1920;final float S=1.5f;Bitmap out=Bitmap.createBitmap(Math.round(W*S),Math.round(H*S),Bitmap.Config.ARGB_8888);Canvas x=new Canvas(out);x.scale(S,S);
  int accent=NativeTheme.accent(c),text=NativeTheme.light(c)?ThemeTone.of(c,0xff242033):0xfff3effa,muted=NativeTheme.light(c)?0xff62596f:0xffb2a9c1;
  Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);p.setShader(new LinearGradient(0,0,W,H,NativeTheme.panel(c),NativeTheme.backgroundEnd(c),Shader.TileMode.CLAMP));x.drawRect(0,0,W,H,p);
  p.setShader(new RadialGradient(W*.85f,140,700,(accent&0xffffff)|0x66000000,accent&0xffffff,Shader.TileMode.CLAMP));x.drawRect(0,0,W,H,p);p.setShader(null);
  Paint t=new Paint(Paint.ANTI_ALIAS_FLAG);Typeface bold=Typeface.create(Typeface.DEFAULT,Typeface.BOLD);
  t.setColor(accent);t.setTextSize(28);t.setTypeface(bold);x.drawText("RETROSPECTIVA BATCAVERNA",80,130,t);
  t.setColor(text);t.setTextSize(230);x.drawText(String.valueOf(s.year),66,350,t);
  String[][] stats={{String.valueOf(s.finished+s.platinum),"zerados"},{String.valueOf(s.platinum),"platinados"},{fmtHours(s.hours),"em jogos de história"},{String.valueOf(s.started),"começados"}};
  for(int i=0;i<4;i++){float cx=80+(i%2)*470,cy=480+(i/2)*150;t.setColor(text);t.setTextSize(76);t.setTypeface(bold);x.drawText(stats[i][0],cx,cy,t);t.setColor(muted);t.setTextSize(30);t.setTypeface(Typeface.DEFAULT);x.drawText(stats[i][1],cx,cy+44,t);}
  float y=820;
  if(!s.mostPlayed.isEmpty()){t.setColor(text);t.setTextSize(38);t.setTypeface(bold);x.drawText("Mais jogados",80,y,t);float cw=170,ch=255,gap=17;
   for(int i=0;i<Math.min(5,s.mostPlayed.size());i++){JSONObject g=s.mostPlayed.get(i);float px=80+i*(cw+gap);poster(x,covers.get(g),px,y+30,cw,ch,16,accent);t.setColor(text);t.setTextSize(22);t.setTypeface(bold);x.drawText(ellipsize(t,g.optString("nome"),cw),px,y+30+ch+34,t);t.setColor(muted);t.setTextSize(20);t.setTypeface(Typeface.DEFAULT);x.drawText(fmtHours(hours(g)),px,y+30+ch+62,t);}
   y+=30+255+150;}
  if(!s.completed.isEmpty()){int total=s.completed.size(),shown=Math.min(total,total>16?15:16);t.setColor(text);t.setTextSize(38);t.setTypeface(bold);String title="Zerados em "+s.year;x.drawText(title,80,y,t);float tw=t.measureText(title);t.setColor(muted);t.setTextSize(26);t.setTypeface(Typeface.DEFAULT);x.drawText(total+" jogos",80+tw+20,y,t);
   int cols=8;float gap=12,cw=(W-160-gap*(cols-1))/cols,ch=cw*1.5f;
   for(int i=0;i<shown;i++){float px=80+(i%cols)*(cw+gap),py=y+30+(i/cols)*(ch+gap);poster(x,covers.get(s.completed.get(i)),px,py,cw,ch,10,accent);}
   if(total>shown){int i=shown;float px=80+(i%cols)*(cw+gap),py=y+30+(i/cols)*(ch+gap);Paint box=new Paint(Paint.ANTI_ALIAS_FLAG);box.setColor((accent&0xffffff)|0x40000000);x.drawRoundRect(new RectF(px,py,px+cw,py+ch),10,10,box);t.setColor(text);t.setTextSize(30);t.setTypeface(bold);t.setTextAlign(Paint.Align.CENTER);x.drawText("+"+(total-shown),px+cw/2,py+ch/2+10,t);t.setTextAlign(Paint.Align.LEFT);}
   y+=30+(float)Math.ceil(Math.min(16,total)/(double)cols)*(ch+gap)+70;}
  List<String[]> facts=new ArrayList<>();if(!s.genre.isEmpty())facts.add(new String[]{"Gênero favorito",s.genre});if(!s.busiestMonth.isEmpty())facts.add(new String[]{"Mês mais ativo",s.busiestMonth});if(s.longest!=null)facts.add(new String[]{"Jornada mais longa",s.longest.optString("nome")});
  float fy=Math.max(y,H-230);for(int i=0;i<facts.size();i++){float cx=80+i*310;t.setColor(muted);t.setTextSize(24);t.setTypeface(Typeface.DEFAULT);x.drawText(facts.get(i)[0],cx,fy,t);t.setColor(text);t.setTextSize(32);t.setTypeface(bold);x.drawText(ellipsize(t,facts.get(i)[1],290),cx,fy+42,t);}
  String friends=socialLine(s.social);
  if(!friends.isEmpty()&&fy+110<H-80){t.setColor(accent);t.setTextSize(22);t.setTypeface(bold);x.drawText("COM OS AMIGOS",80,fy+110,t);t.setColor(text);t.setTextSize(30);x.drawText(ellipsize(t,friends,W-160),80,fy+150,t);}
  t.setColor(muted);t.setTextSize(22);t.setTypeface(bold);x.drawText("Caverna dos CLTs",80,H-60,t);
  return out;
 }
 private static void poster(Canvas x,ImageView view,float px,float py,float cw,float ch,float r,int accent){
  RectF rect=new RectF(px,py,px+cw,py+ch);Path clip=new Path();clip.addRoundRect(rect,r,r,Path.Direction.CW);x.save();x.clipPath(clip);Paint ph=new Paint();ph.setColor((accent&0xffffff)|0x33000000);x.drawRect(rect,ph);
  if(view!=null&&view.getDrawable()!=null&&view.getDrawable().getIntrinsicWidth()>0){android.graphics.drawable.Drawable d=view.getDrawable();int iw=d.getIntrinsicWidth(),ih=d.getIntrinsicHeight();float sc=Math.max(cw/iw,ch/ih);int dw=Math.round(iw*sc),dh=Math.round(ih*sc);int left=Math.round(px+(cw-dw)/2f),top=Math.round(py+(ch-dh)/2f);android.graphics.Rect old=d.copyBounds();d.setBounds(left,top,left+dw,top+dh);d.draw(x);d.setBounds(old);}
  x.restore();
 }
 private static String ellipsize(Paint p,String value,float width){String t=value==null?"":value;if(p.measureText(t)<=width)return t;while(t.length()>1&&p.measureText(t+"…")>width)t=t.substring(0,t.length()-1);return t+"…";}

 /** Grava o PNG em Imagens/Caverna dos CLTs (Android 10+) ou na pasta de imagens do app. */
 static String saveImage(Context c,Bitmap bitmap,int year)throws java.io.IOException{
  String name="BatCaverna-Retrospectiva-"+year+"-"+System.currentTimeMillis()+".png";
  if(android.os.Build.VERSION.SDK_INT>=29){android.content.ContentValues v=new android.content.ContentValues();v.put(android.provider.MediaStore.Images.Media.DISPLAY_NAME,name);v.put(android.provider.MediaStore.Images.Media.MIME_TYPE,"image/png");v.put(android.provider.MediaStore.Images.Media.RELATIVE_PATH,"Pictures/Caverna dos CLTs");v.put(android.provider.MediaStore.Images.Media.IS_PENDING,1);
   android.content.ContentResolver r=c.getContentResolver();android.net.Uri uri=r.insert(android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI,v);if(uri==null)throw new java.io.IOException("sem destino");
   try(java.io.OutputStream o=r.openOutputStream(uri)){if(o==null||!bitmap.compress(Bitmap.CompressFormat.PNG,100,o))throw new java.io.IOException("falha");}v.clear();v.put(android.provider.MediaStore.Images.Media.IS_PENDING,0);r.update(uri,v,null,null);return "Imagens › Caverna dos CLTs";}
  java.io.File dir=c.getExternalFilesDir(android.os.Environment.DIRECTORY_PICTURES);if(dir==null)dir=c.getFilesDir();java.io.File file=new java.io.File(dir,name);try(java.io.FileOutputStream o=new java.io.FileOutputStream(file)){if(!bitmap.compress(Bitmap.CompressFormat.PNG,100,o))throw new java.io.IOException("falha");}return file.getAbsolutePath();
 }
}
