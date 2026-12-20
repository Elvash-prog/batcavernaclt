package dev.gamersclt.batcaverna.nativeapp;
import android.content.Context;
import android.graphics.Typeface;
import android.view.*;
import android.widget.*;
import java.util.*;
/** Search locates a category without changing any account or device preference. */
final class SettingsMenu extends LinearLayout {
 interface Choice {void open(int tab);}
 static final String[] LABELS={"Conta","Aparência","Notificações","Privacidade","Diagnóstico","Atualizações","Créditos e serviços","Integrações","Temas"};
 private static final String[] DESCRIPTIONS={"Acesso, e-mail e sessão.","Idioma, tema, fontes, capas e imagens do perfil.","Alertas no aparelho, conversas e avisos.","Bloqueios e backup da coleção.","Exportar ou limpar informações técnicas.","Consultar versões e atualizar o aplicativo.","Fornecedores e atribuições do aplicativo.","Steam, RetroAchievements e serviços da coleção.","Escolha entre 21 temas com prévia."};
 private static final String[] ICONS={"👤","🖌","🔔","🔒","🩺","⬇️","ℹ️","🔗","🎨"};
 private static final String[] KEYWORDS={"senha email entrar sair perfil segurança","idioma language inglês english português fonte fontes letras tipografia fundo foto capa tamanho cache filtro pornografia hentai explícito sexual cards layout colunas paisagem","avisos mensagens som convites alertas conversas sincronizar chat","bloqueados amigos segurança dados","logs erro falhas suporte","versão instalar baixar atualizar","api licenças privacidade créditos fornecedor","steam retro retroachievements igdb tmdb anilist conectar","tema temas cores paleta claro escuro aparência visual"};
 private final List<View> entries=new ArrayList<>(),groups=new ArrayList<>();private final TextView empty;
 SettingsMenu(Context c,Choice choice){this(c,choice,null);}
 SettingsMenu(Context c,Choice choice,Runnable logout){super(c);setTag("settings-menu");setOrientation(VERTICAL);setFocusableInTouchMode(true);
  addView(account(c,choice));
  addView(support(c));

  EditText search=NativeSheet.input(c,"Buscar nas configurações",100);search.setTag("settings-menu-search");search.setContentDescription("Buscar nas configurações");search.setSingleLine(true);addView(search);
  LinearLayout quick=quick(c,choice);addView(quick);
  String[] names={"Pessoal","Contas de jogos","Aplicativo e suporte"};int[][] tabs={{0,1,8,2,3},{7},{4,5,6}};
  for(int group=0;group<names.length;group++){LinearLayout box=new LinearLayout(c);box.setOrientation(VERTICAL);groups.add(box);addView(box);
   LinearLayout card=SettingsUi.card(c,box,names[group]);
   for(int tab:tabs[group]){String value=tab==8?NativeTheme.LABELS[NativeTheme.index(c)]:tab==5?"v"+BuildConfig.VERSION_NAME:null;
    LinearLayout row=SettingsUi.row(c,card,ICONS[tab],LABELS[tab],DESCRIPTIONS[tab],value,false,()->choice.open(tab));row.setTag("settings-category-"+tab);row.setContentDescription(LABELS[tab]+". "+DESCRIPTIONS[tab]);entries.add(row);}
  }
  Button exit=null;if(logout!=null){exit=new Button(c);exit.setText("Sair da conta");exit.setAllCaps(false);exit.setTag("settings-logout");AppStyle.button(exit,false);exit.setTextColor(NativeTheme.textColor(c,0xffffa8b5));exit.setOnClickListener(v->logout.run());LinearLayout.LayoutParams ep=new LinearLayout.LayoutParams(-1,NativeSheet.dp(c,52));ep.setMargins(0,NativeSheet.dp(c,16),0,NativeSheet.dp(c,8));addView(exit,ep);}
  Button exitButton=exit;
  empty=NativeSheet.text(c,"Nenhuma categoria encontrada. Tente outro termo.",14,0xffbfc8d5);empty.setVisibility(GONE);empty.setAccessibilityLiveRegion(ACCESSIBILITY_LIVE_REGION_POLITE);addView(empty);
  search.addTextChangedListener(new android.text.TextWatcher(){public void beforeTextChanged(CharSequence s,int a,int count,int after){}public void afterTextChanged(android.text.Editable e){}public void onTextChanged(CharSequence s,int a,int before,int count){String[] words=fold(s.toString()).split("\\s+");int visible=0;for(View row:entries){int tab=Integer.parseInt(row.getTag().toString().substring("settings-category-".length()));String haystack=fold(LABELS[tab]+" "+DESCRIPTIONS[tab]+" "+KEYWORDS[tab]);boolean show=true;for(String word:words)if(!haystack.contains(word)){show=false;break;}row.setVisibility(show?VISIBLE:GONE);if(show)visible++;}for(View group:groups){boolean show=false;LinearLayout card=(LinearLayout)((LinearLayout)group).getChildAt(1);for(int i=0;i<card.getChildCount();i++)if(card.getChildAt(i).getVisibility()==VISIBLE)show=true;group.setVisibility(show?VISIBLE:GONE);}empty.setVisibility(visible==0?VISIBLE:GONE);boolean searching=!s.toString().trim().isEmpty();quick.setVisibility(searching?GONE:VISIBLE);View kofi=findViewWithTag("settings-kofi");if(kofi!=null)kofi.setVisibility(searching?GONE:VISIBLE);if(exitButton!=null)exitButton.setVisibility(searching?GONE:VISIBLE);}});requestFocus();
 }

 /** Cartão da conta no topo: quem está conectado e atalho para Conta. */
 private static LinearLayout account(Context c,Choice choice){
  String email=SessionPreferences.get(c).getString("user_email","");
  LinearLayout card=new LinearLayout(c);card.setTag("settings-account-card");card.setOrientation(HORIZONTAL);card.setGravity(android.view.Gravity.CENTER_VERTICAL);int pad=NativeSheet.dp(c,14);card.setPadding(pad,pad,pad,pad);
  android.graphics.drawable.GradientDrawable glow=new android.graphics.drawable.GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.TL_BR,new int[]{NativeTheme.blend(NativeTheme.panelDark(c),NativeTheme.accent(c),.24f),NativeTheme.panelDark(c)});glow.setCornerRadius(NativeSheet.dp(c,20));glow.setStroke(NativeSheet.dp(c,1),NativeTheme.blend(NativeTheme.panelDark(c),NativeTheme.accent(c),.4f));card.setBackground(glow);
  TextView avatar=NativeSheet.text(c,email.isEmpty()?"?":email.substring(0,1).toUpperCase(I18n.locale()),20,NativeTheme.onAccent(c));avatar.setGravity(android.view.Gravity.CENTER);avatar.setTypeface(null,Typeface.BOLD);avatar.setBackground(AppStyle.shape(avatar,NativeTheme.accent(c),16));card.addView(avatar,new LayoutParams(NativeSheet.dp(c,52),NativeSheet.dp(c,52)));
  LinearLayout text=new LinearLayout(c);text.setOrientation(VERTICAL);LayoutParams tp=new LayoutParams(0,-2,1);tp.setMargins(NativeSheet.dp(c,12),0,NativeSheet.dp(c,8),0);card.addView(text,tp);
  TextView title=NativeSheet.text(c,"Sua conta",16,NativeTheme.text(c));title.setTypeface(null,Typeface.BOLD);text.addView(title);
  TextView mail=NativeSheet.text(c,email.isEmpty()?"Conectado neste aparelho":email,12,NativeTheme.muted(c));mail.setSingleLine(true);mail.setEllipsize(android.text.TextUtils.TruncateAt.MIDDLE);text.addView(mail);
  TextView open=NativeSheet.text(c,"Conta ›",13,NativeTheme.accent(c));open.setTypeface(null,Typeface.BOLD);card.addView(open);
  card.setFocusable(true);card.setClickable(true);card.setContentDescription("Sua conta. "+(email.isEmpty()?"":email+". ")+"Abrir conta e segurança");card.setOnClickListener(v->choice.open(0));
  LayoutParams lp=new LayoutParams(-1,-2);lp.setMargins(0,0,0,NativeSheet.dp(c,12));card.setLayoutParams(lp);return card;
 }
 static final String KOFI="https://ko-fi.com/elvash";
 /** Apoio pelo Ko-fi: a Caverna dos CLTs não tem anúncios nem assinatura. */
 private static LinearLayout support(Context c){
  LinearLayout card=new LinearLayout(c);card.setTag("settings-kofi");card.setOrientation(HORIZONTAL);card.setGravity(android.view.Gravity.CENTER_VERTICAL);int pad=NativeSheet.dp(c,14);card.setPadding(pad,pad,pad,pad);
  int kofi=0xffff5e5b;android.graphics.drawable.GradientDrawable bg=new android.graphics.drawable.GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.TL_BR,new int[]{NativeTheme.blend(NativeTheme.panelDark(c),kofi,NativeTheme.light(c)?.08f:.16f),NativeTheme.panelDark(c)});bg.setCornerRadius(NativeSheet.dp(c,20));bg.setStroke(NativeSheet.dp(c,1),NativeTheme.blend(NativeTheme.panelDark(c),kofi,.35f));card.setBackground(bg);
  TextView cup=new TextView(c);int cupPad=NativeSheet.dp(c,11);cup.setBackground(new android.graphics.drawable.LayerDrawable(new android.graphics.drawable.Drawable[]{AppStyle.shape(cup,NativeTheme.blend(NativeTheme.panelDark(c),kofi,.25f),14),new android.graphics.drawable.InsetDrawable(new LineIcon(LineIcon.CUP,NativeTheme.light(c)?0xffc0263d:kofi),cupPad)}));cup.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);card.addView(cup,new LayoutParams(NativeSheet.dp(c,46),NativeSheet.dp(c,46)));
  LinearLayout text=new LinearLayout(c);text.setOrientation(VERTICAL);LayoutParams tp=new LayoutParams(0,-2,1);tp.setMargins(NativeSheet.dp(c,12),0,NativeSheet.dp(c,8),0);card.addView(text,tp);
  TextView title=NativeSheet.text(c,"Apoie a Caverna dos CLTs",15,NativeTheme.text(c));title.setTypeface(null,Typeface.BOLD);text.addView(title);
  TextView detail=NativeSheet.text(c,"Sem anúncios e sem assinatura. Se curte o app, um café pelo Ko-fi ajuda a manter tudo no ar.",12,NativeTheme.muted(c));detail.setPadding(0,NativeSheet.dp(c,3),0,0);text.addView(detail);
  TextView open=NativeSheet.text(c,"Ko-fi ›",13,NativeTheme.light(c)?0xffc0263d:kofi);open.setTypeface(null,Typeface.BOLD);card.addView(open);
  card.setFocusable(true);card.setClickable(true);card.setContentDescription("Apoie a Caverna dos CLTs pelo Ko-fi. Abre o navegador.");
  card.setOnClickListener(v->{try{c.startActivity(new android.content.Intent(android.content.Intent.ACTION_VIEW,android.net.Uri.parse(KOFI)).addFlags(c instanceof android.app.Activity?0:android.content.Intent.FLAG_ACTIVITY_NEW_TASK));}catch(android.content.ActivityNotFoundException e){I18n.toast(c,"Nenhum navegador encontrado. Acesse ko-fi.com/elvash",Toast.LENGTH_LONG).show();}});
  LayoutParams lp=new LayoutParams(-1,-2);lp.setMargins(0,0,0,NativeSheet.dp(c,12));card.setLayoutParams(lp);return card;
 }
 /** Atalhos rápidos 2×2: tema, layout dos cards, conversas e versão. */
 private static LinearLayout quick(Context c,Choice choice){
  LinearLayout box=new LinearLayout(c);box.setTag("settings-quick");box.setOrientation(VERTICAL);
  boolean narrow=c.getResources().getConfiguration().fontScale>1.3f||c.getResources().getConfiguration().screenWidthDp<340;
  View[] tiles={
   tile(c,"Tema",NativeTheme.LABELS[NativeTheme.index(c)],"settings-quick-theme",()->choice.open(8)),
   tile(c,"Biblioteca","Layout dos cards","settings-quick-cards",()->CardLayout.show(c)),
   switchTile(c,"Conversas","Sincronizar sozinho","chat_sync",true),
   tile(c,"Aplicativo","Versão "+BuildConfig.VERSION_NAME,"settings-quick-version",()->choice.open(5))};
  LinearLayout line=null;int per=narrow?1:2;
  for(int i=0;i<tiles.length;i++){if(i%per==0){line=new LinearLayout(c);line.setOrientation(HORIZONTAL);LayoutParams rl=new LayoutParams(-1,-2);rl.setMargins(0,i==0?0:NativeSheet.dp(c,8),0,0);box.addView(line,rl);}
   LayoutParams lp=new LayoutParams(0,-1,1);if(i%per!=0)lp.setMargins(NativeSheet.dp(c,8),0,0,0);line.addView(tiles[i],lp);}
  LayoutParams outer=new LayoutParams(-1,-2);outer.setMargins(0,NativeSheet.dp(c,12),0,NativeSheet.dp(c,4));box.setLayoutParams(outer);return box;
 }
 private static LinearLayout tileBase(Context c,String eyebrow,String label){
  LinearLayout t=new LinearLayout(c);t.setOrientation(VERTICAL);int pad=NativeSheet.dp(c,12);t.setPadding(pad,pad,pad,pad);t.setMinimumHeight(NativeSheet.dp(c,76));t.setBackground(AppStyle.interactive(t,NativeTheme.panelDark(c),16));
  t.addView(NativeSheet.text(c,eyebrow,11,NativeTheme.muted(c)));TextView v=NativeSheet.text(c,label,14,NativeTheme.text(c));v.setTypeface(null,Typeface.BOLD);t.addView(v);return t;
 }
 private static View tile(Context c,String eyebrow,String label,String tag,Runnable click){LinearLayout t=tileBase(c,eyebrow,label);t.setTag(tag);t.setFocusable(true);t.setClickable(true);t.setContentDescription(eyebrow+": "+label);t.setOnClickListener(v->click.run());return t;}
 private static View switchTile(Context c,String eyebrow,String label,String key,boolean def){
  LinearLayout t=tileBase(c,eyebrow,label);t.setTag("settings-quick-"+key);Switch s=new Switch(c);s.setChecked(SessionPreferences.get(c).getBoolean(key,def));s.setContentDescription(label);s.setOnCheckedChangeListener((b,on)->SessionPreferences.get(c).edit().putBoolean(key,on).apply());
  LayoutParams sp=new LayoutParams(-2,-2);sp.gravity=android.view.Gravity.END;t.addView(s,0,sp);t.setClickable(true);t.setOnClickListener(v->s.toggle());return t;
 }
 private String fold(String text){return java.text.Normalizer.normalize(text,java.text.Normalizer.Form.NFD).replaceAll("\\p{M}","").toLowerCase(I18n.locale()).trim();}
}
