package dev.gamersclt.batcaverna.nativeapp;
import android.content.Context;
import android.graphics.Typeface;
import android.view.Gravity;
import android.widget.*;
import org.json.*;
final class TitleDetailsDialog {
 interface Change {void done(JSONObject item,boolean deleted);}
 static NativeSheet show(Context c,JSONObject item,boolean media,Change changed){
  if(item==null)return null;
  NativeSheet sheet=new NativeSheet(c,media?"Detalhes do título":"Detalhes do jogo");LinearLayout body=sheet.body;
  boolean writable=!item.optBoolean("_readonly")&&ItemEditInput.validId(item.optString("id",""))&&item.has("updated_at");
  TitleDetailsSummary.Edit editor=field->{sheet.busy(true);new ItemEditorDialog(c,item,media,(updated,deleted)->{sheet.dialog.dismiss();changed.done(updated,false);},()->sheet.busy(false),field);};
  body.addView(TitleDetailsHero.create(c,item,media,!writable));
  if(writable)body.addView(quickActions(c,item,media,editor));
  String steamAppid=item.optString("steam_appid");boolean steam=!media&&steamAppid.matches("[1-9][0-9]{0,9}");
  String[] names=steam?new String[]{"Resumo","Conquistas","Ficha","Notas"}:new String[]{"Resumo","Ficha","Notas"};
  LinearLayout[] pages=new LinearLayout[names.length];for(int i=0;i<pages.length;i++){pages[i]=new LinearLayout(c);pages[i].setOrientation(LinearLayout.VERTICAL);pages[i].setTag("title-page-"+names[i].toLowerCase(java.util.Locale.ROOT));}
  Runnable[] opened=new Runnable[names.length];
  body.addView(tabs(c,names,pages,opened));for(LinearLayout page:pages)body.addView(page);
  // Resumo: progresso e descrição.
  LinearLayout summary=pages[0];
  summary.addView(TitleDetailsSummary.create(c,item,media,writable?editor:null));
  if(media)row(c,summary,"Onde assistir",value(item,"onde","—"));
  if(writable&&media&&!LibraryCategory.classify(item.optString("tipo")).equals("filme")){Button episodes=action(c,"Atualizar episódios",false);summary.addView(episodes);episodes.setOnClickListener(v->JourneySheet.progress(c,item.optString("id")));}
  LinearLayout about=card(c,summary,media?"SOBRE O TÍTULO":"SOBRE O JOGO");
  TextView description=I18n.whole(NativeSheet.text(c,"Buscando descrição no catálogo…",14,ThemeTone.of(c,0xffc4ccd8)));description.setTextIsSelectable(true);description.setMaxLines(6);description.setEllipsize(android.text.TextUtils.TruncateAt.END);about.addView(description);
  Button readMore=action(c,"Ler descrição completa",false);readMore.setVisibility(android.view.View.GONE);about.addView(readMore);readMore.setOnClickListener(v->{boolean expanded=description.getMaxLines()==Integer.MAX_VALUE;description.setMaxLines(expanded?6:Integer.MAX_VALUE);description.setEllipsize(expanded?android.text.TextUtils.TruncateAt.END:null);readMore.setText(expanded?"Ler descrição completa":"Recolher descrição");});
  final LinearLayout[] infoHolder=new LinearLayout[1];
  new AccountRepository(c).catalogDescription(item,media,(rows,error)->{if(!sheet.dialog.isShowing())return;if(error!=null){description.setText("Descrição indisponível no momento.");return;}JSONObject detail=rows==null?null:rows.optJSONObject(0);if(!media&&detail!=null&&infoHolder[0]!=null){String beat=beatSummary(c,detail.optJSONObject("time_to_beat"));if(!beat.isEmpty())row(c,infoHolder[0],"Média para zerar (IGDB)",beat);}String synopsis=detail==null?"":detail.optString(media?"overview":"description_raw");DescriptionCredits.show(description,synopsis.isEmpty()?"Sem descrição disponível no catálogo.":synopsis);description.post(()->{android.text.Layout layout=description.getLayout();if(layout!=null&&layout.getLineCount()>0&&(layout.getLineCount()>6||layout.getEllipsisCount(layout.getLineCount()-1)>0))readMore.setVisibility(android.view.View.VISIBLE);});});
  int next=1;
  // Conquistas da Steam: carregam só quando a aba é aberta.
  if(steam){LinearLayout achievementContent=card(c,pages[next],"CONQUISTAS DA STEAM");boolean[] loaded={false};opened[next]=()->{if(loaded[0])return;loaded[0]=true;achievementContent.addView(NativeSheet.text(c,"Carregando conquistas salvas…",13,0xffbfc8d5));new AccountRepository(c).steamAchievements(item,(rows,error)->{if(!sheet.dialog.isShowing())return;while(achievementContent.getChildCount()>1)achievementContent.removeViewAt(1);if(error!=null){loaded[0]=false;achievementContent.addView(NativeSheet.text(c,error,13,0xffffa8b5));return;}renderSteamAchievements(c,achievementContent,rows==null?null:rows.optJSONObject(0));});};next++;}
  // Ficha: tudo à vista, sem "Mais informações".
  LinearLayout sheetInfo=card(c,pages[next],"FICHA");next++;infoHolder[0]=sheetInfo;
  row(c,sheetInfo,media?"Tipo":"Plataforma",value(item,media?"tipo":"plataforma","—"));row(c,sheetInfo,"Lançamento",value(item,"ano","—"));
  if(media)row(c,sheetInfo,"Duração",value(item,"duracao","—"));else{row(c,sheetInfo,"Prioridade",value(item,"prioridade","—"));row(c,sheetInfo,"Tempo para zerar",value(item,"tempo_est","—"));}
  Object genres=item.opt("generos");if(genres!=null&&genres!=JSONObject.NULL){String list=genres.toString().replace("[","").replace("]","").replace("\"","").trim();if(!list.isEmpty()){TextView g=NativeSheet.text(c,"Gêneros • "+genreList(c,list),13,ThemeTone.of(c,0xffc4b6da));g.setPadding(0,NativeSheet.dp(c,12),0,0);sheetInfo.addView(g);}}
  // Notas: suas anotações, com atalho para escrever.
  LinearLayout notes=card(c,pages[next],"SUAS ANOTAÇÕES");String review=value(item,"review","");
  TextView noteText=NativeSheet.text(c,review.isEmpty()?(writable?"Nenhuma anotação ainda. Guarde aqui onde parou, dicas ou o que achou.":"Sem anotações."):review,14,ThemeTone.of(c,review.isEmpty()?0xff9ca9b8:0xffc4ccd8));noteText.setTextIsSelectable(!review.isEmpty());notes.addView(noteText);
  if(writable){Button write=action(c,review.isEmpty()?"Escrever anotação":"Editar anotação",false);write.setTag("title-write-review");notes.addView(write);write.setOnClickListener(v->editor.open("review"));}
  // Gerenciar fica no fim, longe do toque acidental.
  if(writable){LinearLayout manage=card(c,body,"GERENCIAR");Button remove=action(c,"Excluir da biblioteca",false);remove.setTag("title-delete");remove.setTextColor(NativeTheme.textColor(remove.getContext(),0xffffa8b5));manage.addView(remove);remove.setOnClickListener(v->confirmDelete(c,item,media,sheet,changed));
   Button edit=action(c,"Editar informações",true);sheet.footer.setVisibility(android.view.View.VISIBLE);sheet.footer.addView(edit);edit.setOnClickListener(v->{sheet.busy(true);new ItemEditorDialog(c,item,media,(updated,deleted)->{sheet.dialog.dismiss();changed.done(updated,false);},()->sheet.busy(false));});}
  sheet.show();return sheet;
 }
 /** Atalhos: status, nota, lista e indicar, sem rolar até o fim. */
 private static LinearLayout quickActions(Context c,JSONObject item,boolean media,TitleDetailsSummary.Edit editor){
  LinearLayout bar=new LinearLayout(c);bar.setTag("title-quick-actions");bar.setOrientation(LinearLayout.HORIZONTAL);
  boolean narrow=c.getResources().getConfiguration().fontScale>1.3f||c.getResources().getConfiguration().screenWidthDp<360;
  String[] labels={"Status","Avaliar","Lista","Indicar"};int[] icons={ActionIcon.CHECK,ActionIcon.HEART,ActionIcon.COPY,ActionIcon.SEND};
  Runnable[] runs={()->editor.open("status"),()->editor.open("nota"),()->CollectionSheet.add(c,item.optString("id")),()->CollectionSheet.recommend(c,item.optString("id"))};
  LinearLayout line=bar;
  for(int i=0;i<labels.length;i++){
   if(narrow&&i%2==0){line=new LinearLayout(c);line.setOrientation(LinearLayout.HORIZONTAL);if(bar.getOrientation()==LinearLayout.HORIZONTAL)bar.setOrientation(LinearLayout.VERTICAL);bar.addView(line,new LinearLayout.LayoutParams(-1,-2));}
   Button b=new Button(c);b.setText(labels[i]);b.setAllCaps(false);b.setTag("title-quick-"+labels[i].toLowerCase(java.util.Locale.ROOT));b.setTextSize(12);b.setTextColor(NativeTheme.text(c));b.setMinHeight(NativeSheet.dp(c,56));b.setGravity(Gravity.CENTER);
   b.setBackground(AppStyle.interactive(b,NativeTheme.panelDark(c),14));ActionIcon icon=new ActionIcon(icons[i],NativeTheme.accent(c));icon.setBounds(0,0,NativeSheet.dp(c,18),NativeSheet.dp(c,18));b.setCompoundDrawables(null,icon,null,null);b.setCompoundDrawablePadding(NativeSheet.dp(c,4));b.setPadding(0,NativeSheet.dp(c,8),0,NativeSheet.dp(c,8));
   Runnable run=runs[i];b.setOnClickListener(v->run.run());
   LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.setMargins(i%(narrow?2:4)==0?0:NativeSheet.dp(c,8),narrow&&i>=2?NativeSheet.dp(c,8):0,0,0);line.addView(b,lp);
  }
  LinearLayout.LayoutParams outer=new LinearLayout.LayoutParams(-1,-2);outer.setMargins(0,0,0,NativeSheet.dp(c,14));bar.setLayoutParams(outer);return bar;
 }
 /** Abas em pílula; em tela estreita ou fonte grande quebram em duas linhas. */
 private static LinearLayout tabs(Context c,String[] names,LinearLayout[] pages,Runnable[] opened){
  boolean narrow=c.getResources().getConfiguration().fontScale>1.3f||c.getResources().getConfiguration().screenWidthDp<360;int perRow=narrow?2:names.length;
  LinearLayout box=new LinearLayout(c);box.setTag("title-tabs");box.setOrientation(LinearLayout.VERTICAL);int pad=NativeSheet.dp(c,4);box.setPadding(pad,pad,pad,pad);box.setBackground(AppStyle.shape(box,NativeTheme.panelDark(c),16));
  TextView[] buttons=new TextView[names.length];LinearLayout line=null;
  for(int i=0;i<names.length;i++){
   if(i%perRow==0){line=new LinearLayout(c);line.setOrientation(LinearLayout.HORIZONTAL);box.addView(line,new LinearLayout.LayoutParams(-1,-2));}
   TextView tab=NativeSheet.text(c,names[i],13,NativeTheme.text(c));tab.setGravity(Gravity.CENTER);tab.setMinHeight(NativeSheet.dp(c,44));tab.setTag("title-tab-"+names[i].toLowerCase(java.util.Locale.ROOT));tab.setFocusable(true);tab.setClickable(true);
   buttons[i]=tab;int index=i;tab.setOnClickListener(v->select(c,buttons,pages,opened,index));line.addView(tab,new LinearLayout.LayoutParams(0,-2,1));
  }
  select(c,buttons,pages,opened,0);
  LinearLayout.LayoutParams outer=new LinearLayout.LayoutParams(-1,-2);outer.setMargins(0,0,0,NativeSheet.dp(c,12));box.setLayoutParams(outer);return box;
 }
 private static void select(Context c,TextView[] buttons,LinearLayout[] pages,Runnable[] opened,int index){
  for(int i=0;i<buttons.length;i++){boolean on=i==index;TextView b=buttons[i];b.setSelected(on);b.setTypeface(null,on?Typeface.BOLD:Typeface.NORMAL);b.setTextColor(on?NativeTheme.accent(c):NativeTheme.muted(c));b.setBackground(on?AppStyle.shape(b,NativeTheme.blend(NativeTheme.panelDark(c),NativeTheme.accent(c),.22f),12):null);b.setContentDescription(b.getText()+(on?", aba selecionada":", aba"));pages[i].setVisibility(on?android.view.View.VISIBLE:android.view.View.GONE);}
  if(opened[index]!=null)opened[index].run();
 }
 /** Cartão de seção com título pequeno. */
 private static LinearLayout card(Context c,LinearLayout parent,String title){
  LinearLayout box=new LinearLayout(c);box.setOrientation(LinearLayout.VERTICAL);int pad=NativeSheet.dp(c,14);box.setPadding(pad,pad,pad,pad);box.setBackground(AppStyle.surface(box,NativeTheme.panelDark(c),18));
  TextView label=NativeSheet.text(c,title,11,ThemeTone.of(c,0xffa99bc7));label.setLetterSpacing(.08f);label.setTypeface(null,Typeface.BOLD);box.addView(label);
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,0,0,NativeSheet.dp(c,12));parent.addView(box,lp);return box;
 }
 private static void renderSteamAchievements(Context c,LinearLayout parent,JSONObject data){if(data==null){parent.addView(NativeSheet.text(c,"Nenhuma conquista disponível.",13,0xffbfc8d5));return;}int unlocked=Math.max(0,data.optInt("unlocked")),total=Math.max(unlocked,data.optInt("total"));boolean local=data.optBoolean("local");LinearLayout summary=new LinearLayout(c);summary.setOrientation(LinearLayout.VERTICAL);summary.setPadding(NativeSheet.dp(c,16),NativeSheet.dp(c,14),NativeSheet.dp(c,16),NativeSheet.dp(c,14));summary.setBackground(AppStyle.shape(summary,ThemeTone.of(c,0xff27213a),16));TextView count=NativeSheet.text(c,total>0?unlocked+" de "+total+" desbloqueadas":"Catálogo de conquistas",17,0xfff3f4f8);count.setTypeface(null,Typeface.BOLD);summary.addView(count);if(total>0){ProgressBar progress=new ProgressBar(c,null,android.R.attr.progressBarStyleHorizontal);progress.setMax(total);progress.setProgress(Math.min(unlocked,total));progress.setProgressTintList(android.content.res.ColorStateList.valueOf(NativeTheme.accent(c)));LinearLayout.LayoutParams meter=new LinearLayout.LayoutParams(-1,NativeSheet.dp(c,8));meter.setMargins(0,NativeSheet.dp(c,10),0,NativeSheet.dp(c,8));summary.addView(progress,meter);}String observed=data.optString("observed_at");if(observed.length()>=10)observed=" · sincronizado em "+observed.substring(8,10)+"/"+observed.substring(5,7)+"/"+observed.substring(0,4);summary.addView(NativeSheet.text(c,local?"Progresso salvo pela Caverna dos CLTs no PC"+observed:"O PC ainda não enviou um progresso local para este jogo.",12,local?ThemeTone.of(c,0xffc6b8ff):0xffffd28a));parent.addView(summary);if(data.has("local_error"))parent.addView(NativeSheet.text(c,data.optString("local_error"),12,0xffffd28a));if(data.has("official_error"))parent.addView(NativeSheet.text(c,data.optString("official_error"),12,0xffffd28a));JSONArray list=data.optJSONArray("lista");if(list==null||list.length()==0){parent.addView(NativeSheet.text(c,"Nenhuma conquista encontrada para este jogo.",13,0xffbfc8d5));return;}for(int i=0;i<list.length();i++){JSONObject achievement=list.optJSONObject(i);if(achievement==null)continue;boolean earned=achievement.optBoolean("got");LinearLayout card=new LinearLayout(c);card.setGravity(android.view.Gravity.CENTER_VERTICAL);card.setPadding(NativeSheet.dp(c,12),NativeSheet.dp(c,12),NativeSheet.dp(c,12),NativeSheet.dp(c,12));card.setBackground(AppStyle.shape(card,earned?ThemeTone.of(c,0xff25203a):ThemeTone.of(c,0xff1c202b),16));LinearLayout.LayoutParams cardLayout=new LinearLayout.LayoutParams(-1,-2);cardLayout.setMargins(0,NativeSheet.dp(c,10),0,0);parent.addView(card,cardLayout);ImageView icon=new ImageView(c);icon.setScaleType(ImageView.ScaleType.CENTER_CROP);icon.setAlpha(earned?1f:.45f);card.addView(icon,new LinearLayout.LayoutParams(NativeSheet.dp(c,52),NativeSheet.dp(c,52)));String image=achievement.optString("icon");if(!image.isEmpty())AccountImageLoader.loadAchievement(icon,image,achievement.optString("icon_fallback"));LinearLayout text=new LinearLayout(c);text.setOrientation(LinearLayout.VERTICAL);LinearLayout.LayoutParams textLayout=new LinearLayout.LayoutParams(0,-2,1);textLayout.setMargins(NativeSheet.dp(c,12),0,0,0);card.addView(text,textLayout);TextView name=NativeSheet.text(c,(earned?"✓ ":"")+value(achievement,"nome","Conquista"),15,earned?0xfff3f4f8:ThemeTone.of(c,0xff98a1af));name.setTypeface(null,Typeface.BOLD);text.addView(name);String detail=achievement.optString("desc").trim();String when=achievement.optString("quando").trim();String state=earned?"Desbloqueada"+(when.isEmpty()?"":" em "+when):"Bloqueada";text.addView(NativeSheet.text(c,detail.isEmpty()?state:detail+"\n"+state,12,earned?ThemeTone.of(c,0xffc4ccd8):ThemeTone.of(c,0xff7f8896)));}}
 private static Button action(Context c,String label,boolean primary){Button button=new Button(c);button.setText(label);AppStyle.button(button,primary);return button;}
 private static void confirmDelete(Context c,JSONObject item,boolean media,NativeSheet parent,Change changed){NativeSheet confirm=new NativeSheet(c,"Excluir da biblioteca?");parent.busy(true);confirm.dialog.setOnDismissListener(d->parent.busy(false));confirm.body.addView(NativeSheet.text(c,value(item,"nome","Título"),22,0xfff3f4f8));confirm.body.addView(NativeSheet.text(c,"Este título será removido da sua biblioteca no app e no site. Não há lixeira no app. Isso não remove o jogo da sua conta Steam.",14,0xffbfc8d5));TextView state=NativeSheet.text(c,"",13,0xffffa8b5);confirm.body.addView(state);Button cancel=new Button(c);cancel.setText("Manter na biblioteca");AppStyle.button(cancel,false);cancel.setOnClickListener(v->confirm.dialog.dismiss());confirm.body.addView(cancel);Button erase=new Button(c);erase.setText("Confirmar exclusão");AppStyle.button(erase,true);erase.setBackground(AppStyle.shape(erase,0xff833f58,14));confirm.body.addView(erase);erase.setOnClickListener(v->{confirm.busy(true);erase.setEnabled(false);cancel.setEnabled(false);state.setText("Excluindo…");new AccountRepository(c).deleteItem(item.optString("id",""),media,item.isNull("updated_at")?null:item.optString("updated_at",""),(rows,error)->{confirm.busy(false);if(!confirm.dialog.isShowing())return;if(error!=null){state.setText(error+" Feche e confira a biblioteca antes de tentar novamente.");cancel.setEnabled(true);return;}confirm.dialog.dismiss();parent.dialog.dismiss();I18n.toast(c,"Título removido da biblioteca",android.widget.Toast.LENGTH_SHORT).show();changed.done(item,true);});});confirm.show();}
 /** "História ~15h · Normal ~20h · 100% ~35h" a partir do tempo para zerar do IGDB. */
 static String beatSummary(Context c,JSONObject t){if(t==null)return "";java.util.List<String> parts=new java.util.ArrayList<>();String[][] keys={{"hastily","História"},{"normally","Normal"},{"completely","100%"}};for(String[] k:keys){double h=t.optDouble(k[0],0);if(h>0&&!Double.isNaN(h)){double r=Math.round(h*2)/2.0;String v=r==Math.floor(r)?String.valueOf((long)r):String.valueOf(r).replace('.',I18n.english(c)?'.':',');parts.add(I18n.t(c,k[1])+" ~"+v+"h");}}return android.text.TextUtils.join(" · ",parts);}
 private static void row(Context c,LinearLayout parent,String label,String value){LinearLayout tile=new LinearLayout(c);tile.setOrientation(LinearLayout.VERTICAL);tile.setPadding(NativeSheet.dp(c,14),NativeSheet.dp(c,8),NativeSheet.dp(c,14),NativeSheet.dp(c,8));tile.setBackground(AppStyle.shape(tile,ThemeTone.of(c,0xff201b2b),18));LinearLayout grid=parent.getTag() instanceof LinearLayout?(LinearLayout)parent.getTag():null;int columns=c.getResources().getConfiguration().fontScale>1.3f||c.getResources().getConfiguration().screenWidthDp<360?1:2;if(grid==null||grid.getChildCount()==columns){grid=new LinearLayout(c);parent.addView(grid);parent.setTag(grid);}LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.setMargins(0,NativeSheet.dp(c,10),grid.getChildCount()<columns-1?NativeSheet.dp(c,6):0,0);grid.addView(tile,lp);tile.addView(NativeSheet.text(c,label.toUpperCase(java.util.Locale.ROOT),10,ThemeTone.of(c,0xff9ca9b8)));tile.addView(NativeSheet.text(c,value,16,0xfff3f4f8));}
 private static String value(JSONObject item,String key,String fallback){String value=item.isNull(key)?fallback:item.optString(key,fallback);return value.trim().isEmpty()?fallback:value;}
 /** Cada gênero traduzido separadamente ("Ação, Aventura" → "Action, Adventure"). */
 static String genreList(Context c,String list){StringBuilder b=new StringBuilder();for(String g:list.split(",")){String v=g.trim();if(v.isEmpty())continue;if(b.length()>0)b.append(", ");b.append(I18n.t(c,v));}return b.toString();}
}
