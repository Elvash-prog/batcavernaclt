package dev.gamersclt.batcaverna.nativeapp;
import android.content.Context;
import android.widget.*;
final class SettingsSheet {
 static void show(Context c){new Navigator(c).sheet.show();}
 private static final class Navigator {
  final Context c;final NativeSheet sheet;final SettingsMenu menu;final LinearLayout panel;final Button back;int menuY,selected;
  Navigator(Context c){this.c=c;sheet=new NativeSheet(c,"Configurações");back=action(c,"‹  Configurações",false);back.setTag("settings-back");back.setContentDescription("Voltar para todas as configurações");back.setOnClickListener(v->back());back.setTextColor(NativeTheme.textColor(c,NativeTheme.accent(c)));LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(-2,-2);bp.setMargins(0,0,0,NativeSheet.dp(c,4));sheet.controls.addView(back,bp);panel=new LinearLayout(c);panel.setTag("settings-panel");panel.setOrientation(LinearLayout.VERTICAL);panel.setVisibility(android.view.View.GONE);menu=new SettingsMenu(c,this::open,()->{sheet.dialog.dismiss();if(c instanceof MainActivity)((MainActivity)c).logout();});sheet.body.addView(menu);sheet.body.addView(panel);}
  void open(int tab){selected=tab;ScrollView scroll=(ScrollView)sheet.body.getParent();menuY=scroll.getScrollY();menu.setVisibility(android.view.View.GONE);panel.setVisibility(android.view.View.VISIBLE);sheet.controls.setVisibility(android.view.View.VISIBLE);render(c,panel,tab,sheet);android.view.inputmethod.InputMethodManager keyboard=(android.view.inputmethod.InputMethodManager)c.getSystemService(Context.INPUT_METHOD_SERVICE);if(keyboard!=null)keyboard.hideSoftInputFromWindow(menu.getWindowToken(),0);scroll.post(()->scroll.scrollTo(0,0));back.requestFocus();}
  void back(){panel.setVisibility(android.view.View.GONE);menu.setVisibility(android.view.View.VISIBLE);sheet.controls.setVisibility(android.view.View.GONE);ScrollView scroll=(ScrollView)sheet.body.getParent();scroll.post(()->{scroll.scrollTo(0,menuY);android.view.View row=menu.findViewWithTag("settings-category-"+selected);if(row!=null)row.requestFocus();});}
 }
 private static void render(Context c,LinearLayout panel,int tab,NativeSheet sheet){panel.removeAllViews();android.content.SharedPreferences p=SessionPreferences.get(c);
  if(tab==0){String email=p.getString("user_email","");SettingsUi.header(c,panel,"Conta",email.isEmpty()?"Acesso e sessão neste aparelho.":email);
   LinearLayout access=SettingsUi.card(c,panel,"Acesso");
   SettingsUi.row(c,access,"✉️","Alterar e-mail","Enviamos uma confirmação para o novo endereço.",null,false,()->AccountSettingsDialog.show(c,false));
   SettingsUi.row(c,access,"🔑","Alterar senha",null,null,false,()->AccountSettingsDialog.show(c,true));
   LinearLayout session=SettingsUi.card(c,panel,"Sessão");
   SettingsUi.row(c,session,"↪","Sair da conta",null,null,true,()->{sheet.dialog.dismiss();((MainActivity)c).logout();});
   SettingsUi.row(c,session,"🚫","Excluir conta","Apaga a conta, a biblioteca, as listas e as conversas.",null,true,()->confirmDelete(c,sheet)).setTag("settings-delete-account");}
  if(tab==1){SettingsUi.header(c,panel,"Aparência","Tema, letras e como as capas aparecem.");
   // Idioma (neste aparelho) no topo de Aparência; o app recarrega e as descrições dos jogos continuam em português.
   LinearLayout langCard=SettingsUi.card(c,panel,"Idioma · Language");
   android.view.View language=SettingsUi.row(c,langCard,"🌐","Idioma · Language","O app reinicia para aplicar. As descrições dos jogos continuam em português.",I18n.english(c)?"English":"Português (Brasil)",false,()->{I18n.set(c,!I18n.english(c));sheet.dialog.dismiss();if(c instanceof android.app.Activity)((android.app.Activity)c).recreate();});language.setTag("settings-language");
   panel.addView(themeStrip(c,panel,sheet));
   LinearLayout look=SettingsUi.card(c,panel,"Visual");
   android.view.View themes=SettingsUi.row(c,look,"🎨","Tema",null,NativeTheme.LABELS[NativeTheme.index(c)],false,()->render(c,panel,8,sheet));themes.setTag("settings-themes-link");
   Switch scene=new Switch(c);scene.setTag("settings-theme-scene");scene.setChecked(ThemeScene.enabled(c));scene.setOnCheckedChangeListener((b,on)->{if(on==ThemeScene.enabled(c))return;p.edit().putBoolean(ThemeScene.PREF,on).apply();sheet.dialog.dismiss();if(c instanceof MainActivity)((MainActivity)c).applyTheme();});
   SettingsUi.switchRow(c,look,"🏞","Paisagem do tema","Um desenho de fundo que muda com cada tema.",scene);
   FontPreferences.controls(c,SettingsUi.content(c,look));
   LinearLayout covers=SettingsUi.card(c,panel,"Capas");
   android.view.View cardRow=SettingsUi.row(c,covers,"🗂","Layout dos cards","Cards por linha, formato e o que aparece em cada card.",null,false,()->CardLayout.show(c));cardRow.setTag("settings-card-layout");
   LinearLayout filter=SettingsUi.content(c,covers);filter.addView(SensitiveCover.filter(c,null));
   SettingsUi.row(c,covers,"🧹","Limpar cache de imagens","Baixa as capas de novo na próxima vez.",null,false,()->{AccountImageLoader.clear();I18n.toast(c,"Cache limpo",Toast.LENGTH_SHORT).show();});
   LinearLayout profile=SettingsUi.card(c,panel,"Seu perfil");
   String[] labels={"Foto de perfil","Capa do perfil","Fundo do perfil"},fields={"avatar_url","banner_url","fundo"},icons={"🙂","🖼","🌌"};
   for(int i=0;i<labels.length;i++){String field=fields[i];SettingsUi.row(c,profile,icons[i],"Trocar "+labels[i].toLowerCase(I18n.locale()),null,null,false,()->{sheet.dialog.dismiss();((MainActivity)c).chooseImage(field);});}
   boolean hidden=p.getBoolean("hide_background",false);
   SettingsUi.row(c,profile,hidden?"👁":"🙈",hidden?"Mostrar fundo neste aparelho":"Ocultar fundo neste aparelho",null,null,false,()->{p.edit().putBoolean("hide_background",!p.getBoolean("hide_background",false)).apply();sheet.dialog.dismiss();((MainActivity)c).openProfile();});}
  if(tab==2){SettingsUi.header(c,panel,"Notificações","Alertas de mensagens e atividades dos amigos.");
   LinearLayout device=SettingsUi.card(c,panel,"Neste aparelho");
   Switch alerts=new Switch(c);alerts.setChecked(p.getBoolean("native_alerts",true)&&MainActivity.notificationsAllowed(c));alerts.setTag("settings-alerts");
   alerts.setOnCheckedChangeListener((b,on)->{if(!(c instanceof MainActivity))return;MainActivity a=(MainActivity)c;if(on&&p.getBoolean("native_alerts",true)&&!a.notificationsAllowed()){a.askNotificationPermission(true);panel.post(()->render(c,panel,tab,sheet));}else if(on!=p.getBoolean("native_alerts",true)){a.toggleNotifications();panel.post(()->render(c,panel,tab,sheet));}});
   SettingsUi.switchRow(c,device,"🔔","Alertas no aparelho",com.google.firebase.FirebaseApp.getApps(c).isEmpty()?"Alertas indisponíveis neste aparelho.":p.getString("push_status","Alertas disponíveis neste aparelho."),alerts);
   SettingsUi.toggle(c,device,"💬","Atualizar conversas automaticamente","Busca mensagens novas enquanto o app está aberto.","chat_sync",true);
   LinearLayout account=SettingsUi.card(c,panel,"Na sua conta");
   SettingsUi.row(c,account,"🎛","Preferências por categoria","Escolha quais avisos receber: mensagens, amizades, indicações…",null,false,()->CollectionSheet.preferences(c));}
  if(tab==3){SettingsUi.header(c,panel,"Privacidade","Bloqueios, link público e uma cópia de segurança da sua coleção.");
   LinearLayout safety=SettingsUi.card(c,panel,"Segurança");
   SettingsUi.row(c,safety,"🚫","Usuários bloqueados","Quem não pode falar com você nem ver suas atividades.",null,false,()->blocked(c));
   ReportCenter.addRowIfAdmin(c,safety);
   PublicLinkCard.addTo(c,panel);
   LinearLayout backup=SettingsUi.card(c,panel,null);CollectionBackup.addTo(c,SettingsUi.content(c,backup));}
  if(tab==4){SettingsUi.header(c,panel,"Diagnóstico","Relatório técnico sem senhas, tokens, conversas ou dados da biblioteca.");
   LinearLayout report=SettingsUi.card(c,panel,"Relatório");
   SettingsUi.row(c,report,"📤","Compartilhar diagnóstico","Envie para o suporte quando algo der errado.",android.text.format.Formatter.formatShortFileSize(c,NativeDiagnostics.size(c)),false,()->NativeDiagnostics.share((MainActivity)c));
   SettingsUi.row(c,report,"🧹","Limpar histórico",null,null,false,()->{NativeDiagnostics.clear(c);I18n.toast(c,"Histórico de diagnóstico limpo",Toast.LENGTH_SHORT).show();render(c,panel,tab,sheet);});}
  if(tab==5){SettingsUi.header(c,panel,"Atualizações","Mantenha o app em dia com as novidades.");
   LinearLayout app=SettingsUi.card(c,panel,"Aplicativo");
   SettingsUi.row(c,app,"📱","Versão instalada",null,BuildConfig.VERSION_NAME,false,()->AppUpdater.show((android.app.Activity)c));
   SettingsUi.row(c,app,"⬇️","Procurar atualizações","Veja se há uma versão nova e instale.",null,false,()->AppUpdater.show((android.app.Activity)c));}
  if(tab==7){SettingsUi.header(c,panel,"Integrações","Contas de jogos ligadas ao seu perfil.");
   LinearLayout links=SettingsUi.card(c,panel,"Contas conectadas");
   Runnable profile=()->{sheet.dialog.dismiss();if(c instanceof MainActivity)((MainActivity)c).destination(4);};
   SettingsUi.row(c,links,"🎮","Steam","Biblioteca, horas e conquistas.",null,false,profile);
   SettingsUi.row(c,links,"🕹","RetroAchievements","Conquistas dos jogos retrô.",null,false,profile);
   SettingsUi.note(c,panel,"As contas são conectadas e gerenciadas pelo seu perfil.");}
  if(tab==8)ThemeGallery.show(c,panel,()->{sheet.dialog.dismiss();((MainActivity)c).applyTheme();});
  if(tab==6)ProviderCredits.show(c,panel);
  TextView version=NativeSheet.text(c,"Caverna dos CLTs • versão "+BuildConfig.VERSION_NAME,11,NativeTheme.muted(c));version.setGravity(android.view.Gravity.CENTER);version.setPadding(0,NativeSheet.dp(c,22),0,NativeSheet.dp(c,8));panel.addView(version,new LinearLayout.LayoutParams(-1,-2));
 }
 /** Exclusão da conta: pede para digitar EXCLUIR, apaga no servidor e sai do aplicativo. */
 private static void confirmDelete(Context c,NativeSheet sheet){
  LinearLayout box=new LinearLayout(c);box.setOrientation(LinearLayout.VERTICAL);int pad=NativeSheet.dp(c,20);box.setPadding(pad,NativeSheet.dp(c,8),pad,0);
  box.addView(NativeSheet.text(c,"Isso apaga de vez sua conta, biblioteca, listas, conversas, amizades e publicações. Não dá para desfazer.",14,NativeTheme.text(c)));
  box.addView(NativeSheet.text(c,"Digite EXCLUIR para confirmar.",13,NativeTheme.muted(c)));
  android.widget.EditText field=NativeSheet.input(c,"EXCLUIR",10);field.setSingleLine(true);field.setTag("delete-account-confirm");box.addView(field);
  android.app.AlertDialog dialog=new I18n.Alert(c).setTitle("Excluir conta").setView(box).setNegativeButton("Cancelar",null).setPositiveButton("Excluir conta",null).create();
  dialog.setOnShowListener(d->{Button ok=dialog.getButton(android.app.AlertDialog.BUTTON_POSITIVE);ok.setTextColor(0xffef4444);ok.setOnClickListener(v->{
   String typed=field.getText().toString().trim();if(!"EXCLUIR".equals(typed)){field.setError("Digite EXCLUIR");return;}
   ok.setEnabled(false);ok.setText("Excluindo…");
   new AccountRepository(c).deleteAccount(typed,(rows,error)->{if(error!=null){ok.setEnabled(true);ok.setText("Excluir conta");I18n.toast(c,error,Toast.LENGTH_LONG).show();return;}
    dialog.dismiss();sheet.dialog.dismiss();I18n.toast(c,"Conta excluída.",Toast.LENGTH_LONG).show();((MainActivity)c).logout();});});});
  dialog.show();
 }
 private static void blocked(Context c){NativeSheet s=new NativeSheet(c,"Usuários bloqueados");TextView state=NativeSheet.text(c,"Carregando…",13,NativeTheme.muted(c));s.body.addView(state);s.show();new AccountRepository(c).blocked((rows,error)->{if(error!=null){state.setText(error);return;}
  state.setText(rows.length()==0?"Ninguém bloqueado. Quando você bloquear alguém, a pessoa aparece aqui.":rows.length()==1?"1 pessoa bloqueada":rows.length()+" pessoas bloqueadas");if(rows.length()==0)return;
  LinearLayout card=SettingsUi.card(c,s.body,null);
  for(int i=0;i<rows.length();i++){org.json.JSONObject r=rows.optJSONObject(i);String id=r.optString("bloqueado_id");String name=r.optString("nome","");if(name.isEmpty()||"null".equals(name))name="Usuário bloqueado";String shown=name;
   LinearLayout[] row=new LinearLayout[1];row[0]=SettingsUi.row(c,card,"🚫",shown,null,"Desbloquear",false,()->{row[0].setEnabled(false);new AccountRepository(c).unblock(id,(x,e)->{if(e!=null){row[0].setEnabled(true);state.setText(e);return;}row[0].setVisibility(android.view.View.GONE);state.setText(shown+" foi desbloqueado.");});});}
 });}
 private static Button action(Context c,String label,boolean primary){Button b=new Button(c);b.setText(label);AppStyle.button(b,primary);return b;}

 /** Faixa de temas: toque aplica na hora; "Ver todos" abre a galeria com prévia. */
 private static android.view.View themeStrip(Context c,LinearLayout panel,NativeSheet sheet){
  LinearLayout box=new LinearLayout(c);box.setTag("settings-theme-strip");box.setOrientation(LinearLayout.VERTICAL);
  TextView label=NativeSheet.text(c,"TEMA",11,NativeTheme.muted(c));label.setLetterSpacing(.1f);label.setTypeface(null,android.graphics.Typeface.BOLD);box.addView(label);
  HorizontalScrollView scroll=new HorizontalScrollView(c);scroll.setHorizontalScrollBarEnabled(false);LinearLayout row=new LinearLayout(c);row.setOrientation(LinearLayout.HORIZONTAL);scroll.addView(row);
  int current=NativeTheme.index(c);
  for(int i=0;i<NativeTheme.LABELS.length;i++){int theme=i;int[] colors=NativeTheme.colors(i);
   LinearLayout chip=new LinearLayout(c);chip.setOrientation(LinearLayout.VERTICAL);chip.setGravity(android.view.Gravity.CENTER);int pad=NativeSheet.dp(c,8);chip.setPadding(pad,pad,pad,pad);
   android.graphics.drawable.GradientDrawable frame=new android.graphics.drawable.GradientDrawable();frame.setCornerRadius(NativeSheet.dp(c,14));frame.setColor(NativeTheme.panelDark(c));frame.setStroke(NativeSheet.dp(c,i==current?2:1),i==current?NativeTheme.accent(c):NativeTheme.border(c));chip.setBackground(frame);
   android.view.View dot=new android.view.View(c);android.graphics.drawable.GradientDrawable fill=new android.graphics.drawable.GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.TL_BR,new int[]{colors[0],colors[2]});fill.setShape(android.graphics.drawable.GradientDrawable.OVAL);dot.setBackground(fill);chip.addView(dot,new LinearLayout.LayoutParams(NativeSheet.dp(c,28),NativeSheet.dp(c,28)));
   TextView name=NativeSheet.text(c,NativeTheme.LABELS[i],11,NativeTheme.text(c));name.setSingleLine(true);name.setPadding(0,NativeSheet.dp(c,4),0,0);chip.addView(name);
   chip.setFocusable(true);chip.setClickable(true);chip.setTag("settings-theme-"+i);chip.setContentDescription("Tema "+NativeTheme.LABELS[i]+(i==current?", em uso":""));
   chip.setOnClickListener(v->{if(theme==NativeTheme.index(c))return;NativeTheme.select(c,theme);sheet.dialog.dismiss();if(c instanceof MainActivity)((MainActivity)c).applyTheme();});
   LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(NativeSheet.dp(c,76),-2);lp.setMargins(0,0,NativeSheet.dp(c,8),0);row.addView(chip,lp);}
  LinearLayout.LayoutParams sp=new LinearLayout.LayoutParams(-1,-2);sp.setMargins(0,NativeSheet.dp(c,8),0,0);box.addView(scroll,sp);
  Button all=new Button(c);all.setText("Ver todos os "+NativeTheme.LABELS.length+" temas com prévia");all.setAllCaps(false);AppStyle.button(all,false);all.setTag("settings-theme-all");all.setOnClickListener(v->render(c,panel,8,sheet));LinearLayout.LayoutParams ap=new LinearLayout.LayoutParams(-1,-2);ap.setMargins(0,NativeSheet.dp(c,8),0,0);box.addView(all,ap);
  LinearLayout.LayoutParams outer=new LinearLayout.LayoutParams(-1,-2);outer.setMargins(0,NativeSheet.dp(c,4),0,NativeSheet.dp(c,14));box.setLayoutParams(outer);return box;
 }
}
