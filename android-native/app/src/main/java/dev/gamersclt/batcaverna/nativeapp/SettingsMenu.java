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
 private static final String[] DESCRIPTIONS={"Acesso, e-mail e sessão.","Tema, fontes, capas e imagens do perfil.","Alertas no aparelho, conversas e avisos.","Bloqueios e backup da coleção.","Exportar ou limpar informações técnicas.","Consultar versões e atualizar o aplicativo.","Fornecedores e atribuições do aplicativo.","Steam, RetroAchievements e serviços da coleção.","Escolha entre 21 temas com prévia."};
 private static final String[] ICONS={"👤","🖌","🔔","🔒","🩺","⬇️","ℹ️","🔗","🎨"};
 private static final String[] KEYWORDS={"senha email entrar sair perfil segurança","fonte fontes letras tipografia fundo foto capa tamanho cache filtro pornografia hentai explícito sexual","avisos mensagens som convites alertas conversas sincronizar chat","bloqueados amigos segurança dados","logs erro falhas suporte","versão instalar baixar atualizar","api licenças privacidade créditos fornecedor","steam retro retroachievements igdb tmdb anilist conectar","tema temas cores paleta claro escuro aparência visual"};
 private final List<View> entries=new ArrayList<>(),groups=new ArrayList<>();private final TextView empty;
 SettingsMenu(Context c,Choice choice){super(c);setTag("settings-menu");setOrientation(VERTICAL);setFocusableInTouchMode(true);

  EditText search=NativeSheet.input(c,"🔍  Buscar nas configurações",100);search.setTag("settings-menu-search");search.setContentDescription("Buscar nas configurações");search.setSingleLine(true);addView(search);
  String[] names={"Pessoal","Conexões","Aplicativo e suporte"};int[][] tabs={{0,1,8,2,3},{7},{4,5,6}};
  for(int group=0;group<names.length;group++){LinearLayout box=new LinearLayout(c);box.setOrientation(VERTICAL);groups.add(box);addView(box);
   LinearLayout card=SettingsUi.card(c,box,names[group]);
   for(int tab:tabs[group]){String value=tab==8?NativeTheme.LABELS[NativeTheme.index(c)]:tab==5?"v"+BuildConfig.VERSION_NAME:null;
    LinearLayout row=SettingsUi.row(c,card,ICONS[tab],LABELS[tab],DESCRIPTIONS[tab],value,false,()->choice.open(tab));row.setTag("settings-category-"+tab);row.setContentDescription(LABELS[tab]+". "+DESCRIPTIONS[tab]);entries.add(row);}
  }
  empty=NativeSheet.text(c,"Nenhuma categoria encontrada. Tente outro termo.",14,0xffbfc8d5);empty.setVisibility(GONE);empty.setAccessibilityLiveRegion(ACCESSIBILITY_LIVE_REGION_POLITE);addView(empty);
  search.addTextChangedListener(new android.text.TextWatcher(){public void beforeTextChanged(CharSequence s,int a,int count,int after){}public void afterTextChanged(android.text.Editable e){}public void onTextChanged(CharSequence s,int a,int before,int count){String[] words=fold(s.toString()).split("\\s+");int visible=0;for(View row:entries){int tab=Integer.parseInt(row.getTag().toString().substring("settings-category-".length()));String haystack=fold(LABELS[tab]+" "+DESCRIPTIONS[tab]+" "+KEYWORDS[tab]);boolean show=true;for(String word:words)if(!haystack.contains(word)){show=false;break;}row.setVisibility(show?VISIBLE:GONE);if(show)visible++;}for(View group:groups){boolean show=false;LinearLayout card=(LinearLayout)((LinearLayout)group).getChildAt(1);for(int i=0;i<card.getChildCount();i++)if(card.getChildAt(i).getVisibility()==VISIBLE)show=true;group.setVisibility(show?VISIBLE:GONE);}empty.setVisibility(visible==0?VISIBLE:GONE);}});requestFocus();
 }
 private String fold(String text){return java.text.Normalizer.normalize(text,java.text.Normalizer.Form.NFD).replaceAll("\\p{M}","").toLowerCase(new Locale("pt","BR")).trim();}
}
