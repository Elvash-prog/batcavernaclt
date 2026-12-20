package dev.gamersclt.batcaverna.nativeapp;
import android.content.Context;
import android.graphics.Typeface;
import android.view.*;
import android.widget.*;
import org.json.*;
/** Indicações entre amigos em cards (capa, quem indicou, tipo, mensagem e ações), como no PC e nas Listas. */
final class RecommendationList extends LinearLayout {
 interface Actions {void recommend();void accept(JSONObject row);void keep(JSONObject row);void dismiss(JSONObject row);void filter(int tab,int category);}
 static final String[] CATEGORIES={"Tudo","Jogos","Filmes","Séries","Animes"};
 private final JSONArray rows;private final Actions actions;private final LinearLayout cards,tabs,chips;private final TextView count;private int tab,category;
 static int category(JSONObject title){String type=title.optString("tipo").toLowerCase(java.util.Locale.ROOT);return "jogos".equals(title.optString("categoria"))?1:type.contains("anime")?4:(type.contains("serie")||type.contains("série"))?3:2;}
 static String kind(JSONObject title){return CATEGORIES[category(title)].replaceAll("s$","");}
 /** Recebidas pendentes e todas as enviadas; recebidas já respondidas saem da lista. */
 static boolean visible(JSONObject row,int tab,int category){JSONObject t=row.optJSONObject("titulo");if(t==null)return false;boolean received=row.optBoolean("received");if(tab==0&&(!received||!RecommendationInput.pending(row)))return false;if(tab==1&&received)return false;return category==0||category(t)==category;}
 RecommendationList(Context c,JSONArray rows,int tab,int category,Actions actions){super(c);this.rows=rows;this.actions=actions;this.tab=tab;this.category=category;setTag("recommendation-list");setOrientation(VERTICAL);
  TextView title=NativeSheet.text(c,"Indicações",26,NativeTheme.text(c));title.setTypeface(null,Typeface.BOLD);addView(title);
  addView(NativeSheet.text(c,"O que seus amigos acham que você vai curtir, e o que você indicou para eles.",13,NativeTheme.muted(c)),margins(-1,-2,2,12));
  Button recommend=new Button(c);recommend.setText("Indicar um título");recommend.setTag("recommendation-new");AppStyle.button(recommend,true);recommend.setOnClickListener(v->actions.recommend());addView(recommend,new LayoutParams(-1,-2));
  tabs=new LinearLayout(c);tabs.setPadding(dp(4),dp(4),dp(4),dp(4));tabs.setBackground(AppStyle.shape(tabs,NativeTheme.panelDark(c),14));addView(tabs,margins(-1,-2,14,8));
  HorizontalScrollView scroll=new HorizontalScrollView(c);scroll.setHorizontalScrollBarEnabled(false);chips=new LinearLayout(c);scroll.addView(chips);addView(scroll,margins(-1,-2,0,8));
  count=NativeSheet.text(c,"",12,NativeTheme.muted(c));count.setTag("recommendation-count");count.setAccessibilityLiveRegion(ACCESSIBILITY_LIVE_REGION_POLITE);addView(count,margins(-1,-2,0,8));
  cards=new LinearLayout(c);cards.setOrientation(VERTICAL);addView(cards);draw();
 }
 private void draw(){Context c=getContext();tabs.removeAllViews();chips.removeAllViews();cards.removeAllViews();
  String[] names={"Recebidas","Enviadas"};for(int i=0;i<2;i++){int index=i;boolean on=tab==i;TextView t=NativeSheet.text(c,names[i]+" ("+total(i)+")",14,on?NativeTheme.onAccent(c):NativeTheme.muted(c));t.setGravity(Gravity.CENTER);t.setMinHeight(dp(44));t.setTag("recommendation-tab-"+i);t.setSelected(on);if(on){t.setTypeface(null,Typeface.BOLD);t.setBackground(AppStyle.shape(t,NativeTheme.accent(c),10));}t.setClickable(true);t.setFocusable(true);t.setContentDescription(names[i]+(on?", selecionado":""));t.setOnClickListener(v->{tab=index;draw();});tabs.addView(t,new LayoutParams(0,-2,1));}
  for(int i=0;i<CATEGORIES.length;i++){int index=i;boolean on=category==i;TextView chip=NativeSheet.text(c,CATEGORIES[i],13,on?NativeTheme.onAccent(c):NativeTheme.text(c));chip.setTag("recommendation-category-"+i);chip.setSelected(on);chip.setGravity(Gravity.CENTER);chip.setMinHeight(dp(40));chip.setPadding(dp(14),0,dp(14),0);chip.setBackground(AppStyle.shape(chip,on?NativeTheme.accent(c):NativeTheme.panelDark(c),99));chip.setClickable(true);chip.setFocusable(true);chip.setOnClickListener(v->{category=index;draw();});LayoutParams lp=new LayoutParams(-2,-2);lp.setMargins(0,0,dp(8),0);chips.addView(chip,lp);}
  int shown=0;for(int i=0;i<rows.length();i++){JSONObject row=rows.optJSONObject(i);if(row==null||!visible(row,tab,category))continue;shown++;cards.addView(card(row));}
  count.setText(shown==1?"1 indicação":shown+" indicações");
  if(shown==0){LinearLayout empty=new LinearLayout(c);empty.setOrientation(VERTICAL);empty.setTag("recommendation-empty");empty.setPadding(dp(18),dp(20),dp(18),dp(20));empty.setBackground(AppStyle.shape(empty,NativeTheme.panel(c),18));TextView head=NativeSheet.text(c,tab==0?"Nenhuma indicação esperando você":"Você ainda não indicou nada"+(category==0?"":" nessa categoria"),17,NativeTheme.text(c));head.setTypeface(null,Typeface.BOLD);empty.addView(head);empty.addView(NativeSheet.text(c,tab==0?"Quando um amigo indicar algo, aparece aqui.":"Escolha um título da sua biblioteca e mande para um amigo.",13,NativeTheme.muted(c)),margins(-1,-2,6,0));cards.addView(empty);}
  actions.filter(tab,category);
 }
 private int total(int which){int n=0;for(int i=0;i<rows.length();i++){JSONObject row=rows.optJSONObject(i);if(row!=null&&visible(row,which,0))n++;}return n;}
 private View card(JSONObject row){Context c=getContext();JSONObject t=row.optJSONObject("titulo");boolean received=row.optBoolean("received");String who=received?row.optString("sender_name","Amigo"):row.optString("recipient_name","amigo");
  LinearLayout card=new LinearLayout(c);card.setTag("recommendation-card-"+row.optString("id"));card.setOrientation(VERTICAL);card.setBackground(AppStyle.shape(card,NativeTheme.panel(c),18));card.setPadding(dp(12),dp(12),dp(12),dp(12));LayoutParams outer=new LayoutParams(-1,-2);outer.setMargins(0,0,0,dp(12));card.setLayoutParams(outer);
  LinearLayout top=new LinearLayout(c);card.addView(top);
  FrameLayout cover=new FrameLayout(c);cover.setBackground(AppStyle.shape(cover,NativeTheme.soft(c),12));cover.setClipToOutline(true);TextView initial=NativeSheet.text(c,t.optString("nome","?").isEmpty()?"?":t.optString("nome").substring(0,1),24,NativeTheme.accent(c));initial.setGravity(Gravity.CENTER);cover.addView(initial,new FrameLayout.LayoutParams(-1,-1));
  if(!t.optString("capa").isEmpty()){ImageView image=new ImageView(c);image.setScaleType(ImageView.ScaleType.CENTER_CROP);cover.addView(image,new FrameLayout.LayoutParams(-1,-1));SensitiveCover.load(image,t,()->AccountImageLoader.load(image,t.optString("capa")));}
  cover.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);top.addView(cover,new LayoutParams(dp(76),dp(114)));
  LinearLayout info=new LinearLayout(c);info.setOrientation(VERTICAL);LayoutParams ip=new LayoutParams(0,-2,1);ip.setMargins(dp(12),0,0,0);top.addView(info,ip);
  LinearLayout meta=new LinearLayout(c);meta.setGravity(Gravity.CENTER_VERTICAL);info.addView(meta);
  TextView from=NativeSheet.text(c,(received?"De ":"Para ")+who,12,NativeTheme.muted(c));from.setSingleLine(true);from.setEllipsize(android.text.TextUtils.TruncateAt.END);meta.addView(from,new LayoutParams(0,-2,1));
  TextView kind=NativeSheet.text(c,kind(t),11,NativeTheme.accent(c));kind.setPadding(dp(8),dp(3),dp(8),dp(3));kind.setBackground(AppStyle.shape(kind,NativeTheme.soft(c),99));meta.addView(kind);
  TextView name=NativeSheet.text(c,t.optString("nome","Título"),17,NativeTheme.text(c));name.setTypeface(null,Typeface.BOLD);name.setMaxLines(2);name.setEllipsize(android.text.TextUtils.TruncateAt.END);info.addView(name,margins(-1,-2,6,4));
  String message=row.optString("mensagem","").trim();TextView quote=NativeSheet.text(c,message.isEmpty()?"Sem mensagem.":"“"+message+"”",13,message.isEmpty()?NativeTheme.muted(c):NativeTheme.text(c));if(!message.isEmpty())I18n.skip(quote);quote.setMaxLines(4);quote.setEllipsize(android.text.TextUtils.TruncateAt.END);info.addView(quote);
  if(!received){String state=row.optString("estado","");TextView status=NativeSheet.text(c,status(state),11,NativeTheme.muted(c));status.setPadding(0,dp(6),0,0);info.addView(status);}
  card.setContentDescription((received?"Indicação de ":"Indicação para ")+who+": "+t.optString("nome")+", "+kind(t)+(message.isEmpty()?"":". "+message));
  if(received){LinearLayout buttons=new LinearLayout(c);card.addView(buttons,margins(-1,-2,10,0));
   buttons.addView(action("Adicionar",true,"recommendation-accept",()->actions.accept(row)),new LayoutParams(0,-2,1.3f));
   LayoutParams mid=new LayoutParams(0,-2,1);mid.setMargins(dp(6),0,dp(6),0);buttons.addView(action("Guardar",false,"recommendation-keep",()->actions.keep(row)),mid);
   buttons.addView(action("Dispensar",false,"recommendation-dismiss",()->actions.dismiss(row)),new LayoutParams(0,-2,1));}
  return card;
 }
 static String status(String state){switch(state==null?"":state){case "interesse":return "Seu amigo se interessou";case "dispensada":return "Seu amigo dispensou";default:return "Esperando resposta";}}
 private Button action(String label,boolean primary,String tag,Runnable click){Button b=new Button(getContext());b.setText(label);b.setTag(tag);b.setAllCaps(false);AppStyle.button(b,primary);b.setMinHeight(dp(44));b.setOnClickListener(v->click.run());return b;}
 private LayoutParams margins(int w,int h,int top,int bottom){LayoutParams p=new LayoutParams(w,h);p.setMargins(0,dp(top),0,dp(bottom));return p;}
 private int dp(int n){return NativeSheet.dp(getContext(),n);}
}
