package dev.gamersclt.batcaverna.nativeapp;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.*;

/**
 * Layout dos cards da biblioteca neste aparelho: cards por linha, formato das capas e o que aparece
 * em cada card. A biblioteca escuta essas preferências e se redesenha na hora.
 */
final class CardLayout {
 static final String COLUMNS="card_columns",SHOW_TITLE="card_show_title",SHOW_STATUS="card_show_status",SHOW_META="card_show_meta",SHOW_PROGRESS="card_show_progress";
 static final String[] PARTS={SHOW_TITLE,SHOW_STATUS,SHOW_META,SHOW_PROGRESS};
 static final String[] PART_LABELS={"Nome","Status","Plataforma e horas","Conquistas"};
 /** Modelos prontos: nome, cards por linha e o que fica visível (nome, status, detalhes, conquistas). */
 static final Object[][] PRESETS={{"Vitrine",2,new boolean[]{true,true,true,true}},{"Coleção",3,new boolean[]{true,true,false,true}},{"Arquivo",4,new boolean[]{false,true,false,false}}};
 private CardLayout(){}

 static SharedPreferences prefs(Context c){return SessionPreferences.get(c);}
 /** 0 = automático (pela largura da tela e tamanho da letra). */
 static int columnsChoice(Context c){int v=prefs(c).getInt(COLUMNS,0);return v<0||v>4?0:v;}
 static int columns(Context c,int automatic){int v=columnsChoice(c);return v==0?Math.max(1,automatic):v;}
 static boolean shows(Context c,String part){return prefs(c).getBoolean(part,true);}
 static boolean isLayoutKey(String key){return key!=null&&key.startsWith("card_");}
 static void applyPreset(Context c,int index){Object[] p=PRESETS[Math.max(0,Math.min(PRESETS.length-1,index))];boolean[] show=(boolean[])p[2];SharedPreferences.Editor e=prefs(c).edit().putInt(COLUMNS,(Integer)p[1]);for(int i=0;i<PARTS.length;i++)e.putBoolean(PARTS[i],show[i]);e.apply();}
 /** Índice do modelo que corresponde à escolha atual, ou -1 se for um ajuste próprio. */
 static int currentPreset(Context c){for(int i=0;i<PRESETS.length;i++){Object[] p=PRESETS[i];boolean[] show=(boolean[])p[2];if(columnsChoice(c)!=(Integer)p[1])continue;boolean same=true;for(int k=0;k<PARTS.length;k++)if(shows(c,PARTS[k])!=show[k])same=false;if(same)return i;}return -1;}
 static void reset(Context c){SharedPreferences.Editor e=prefs(c).edit().remove(COLUMNS);for(String part:PARTS)e.remove(part);e.apply();}

 static void show(Context c){
  NativeSheet sheet=new NativeSheet(c,"Layout dos cards");LinearLayout body=sheet.body;body.setTag("card-layout-sheet");
  body.addView(NativeSheet.text(c,"Vale para a biblioteca neste aparelho. A prévia muda na hora.",13,NativeTheme.muted(c)));
  LinearLayout preview=new LinearLayout(c);preview.setOrientation(LinearLayout.VERTICAL);preview.setTag("card-layout-preview");int pad=NativeSheet.dp(c,12);preview.setPadding(pad,pad,pad,pad);
  GradientDrawable frame=new GradientDrawable();frame.setColor(NativeTheme.blend(NativeTheme.backgroundEnd(c),NativeTheme.panel(c),.35f));frame.setCornerRadius(NativeSheet.dp(c,18));frame.setStroke(Math.max(1,NativeSheet.dp(c,1)),NativeTheme.border(c));preview.setBackground(frame);
  LinearLayout controls=new LinearLayout(c);controls.setOrientation(LinearLayout.VERTICAL);
  body.addView(preview,margins(c,-1,-2,12,4));body.addView(controls,margins(c,-1,-2,4,0));
  Runnable[] paint=new Runnable[1];
  paint[0]=()->{preview.removeAllViews();controls.removeAllViews();drawPreview(c,preview);
   controls.addView(label(c,"Modelo"));LinearLayout presets=segment(c);int chosen=currentPreset(c);
   for(int i=0;i<PRESETS.length;i++){int index=i;Object[] p=PRESETS[i];presets.addView(choice(c,p[0]+"\n"+p[1]+" por linha",chosen==i,"card-layout-preset-"+i,()->{applyPreset(c,index);paint[0].run();}),weight());}
   controls.addView(presets,margins(c,-1,-2,6,14));
   controls.addView(label(c,"Cards por linha"));LinearLayout columns=segment(c);int current=columnsChoice(c);
   for(int n=0;n<=4;n++){if(n==1)continue;int value=n;columns.addView(choice(c,n==0?"Auto":String.valueOf(n),current==n,"card-layout-columns-"+n,()->{prefs(c).edit().putInt(COLUMNS,value).apply();paint[0].run();}),weight());}
   controls.addView(columns,margins(c,-1,-2,6,14));
   for(int media=0;media<2;media++){boolean isMedia=media==1;String key=MobileCoverPolicy.preferenceKey(isMedia);boolean vertical=prefs(c).getBoolean(key,true);
    controls.addView(label(c,isMedia?"Capas de filmes, séries e animes":"Capas dos jogos"));LinearLayout format=segment(c);
    format.addView(choice(c,"Capa (vertical)",vertical,"card-layout-format-"+media+"-poster",()->{prefs(c).edit().putBoolean(key,true).apply();paint[0].run();}),weight());
    format.addView(choice(c,"Paisagem",!vertical,"card-layout-format-"+media+"-landscape",()->{prefs(c).edit().putBoolean(key,false).apply();paint[0].run();}),weight());
    controls.addView(format,margins(c,-1,-2,6,14));}
   controls.addView(label(c,"No card aparece"));
   for(int i=0;i<PARTS.length;i++){String part=PARTS[i];Switch s=new Switch(c);s.setText(PART_LABELS[i]);s.setTag("card-layout-show-"+part);s.setTextColor(NativeTheme.text(c));s.setTextSize(14);s.setChecked(shows(c,part));s.setMinHeight(NativeSheet.dp(c,44));s.setOnCheckedChangeListener((b,on)->{prefs(c).edit().putBoolean(part,on).apply();preview.post(paint[0]);});controls.addView(s,margins(c,-1,-2,0,0));}
   Button reset=new Button(c);reset.setText("Restaurar padrão");reset.setTag("card-layout-reset");AppStyle.button(reset,false);reset.setOnClickListener(v->{reset(c);paint[0].run();});controls.addView(reset,margins(c,-1,-2,14,0));
  };
  paint[0].run();
  Button done=new Button(c);done.setText("Pronto");AppStyle.button(done,true);done.setOnClickListener(v->sheet.dialog.dismiss());sheet.footer.addView(done,new LinearLayout.LayoutParams(-1,NativeSheet.dp(c,52)));
  sheet.show();
 }

 /** Prévia com cards de exemplo no tamanho proporcional ao da biblioteca. */
 static void drawPreview(Context c,LinearLayout preview){
  int columns=columns(c,ResponsivePolicy.columns(c.getResources().getConfiguration().screenWidthDp-52,c.getResources().getConfiguration().fontScale));
  boolean vertical=prefs(c).getBoolean(MobileCoverPolicy.preferenceKey(false),true);
  String[] names={"Aventura na caverna","Corrida noturna","Mistério antigo","Reino distante","Ilha perdida","Cidade neon","Torre do mago","Última fase"};
  String[] status={"JOGANDO","ZERADO","NA FILA","PLATINADO"};int[] pct={64,100,12,100};
  int count=Math.max(columns,Math.min(8,columns*2));LinearLayout row=null;int gap=NativeSheet.dp(c,8);
  for(int i=0;i<count;i++){if(i%columns==0){row=new LinearLayout(c);LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(-1,-2);rp.setMargins(0,i==0?0:gap,0,0);preview.addView(row,rp);}
   LinearLayout card=new LinearLayout(c);card.setOrientation(LinearLayout.VERTICAL);card.setBackground(AppStyle.shape(card,NativeTheme.panelDark(c),12));card.setClipToOutline(true);
   FrameLayout art=new FrameLayout(c){@Override protected void onMeasure(int w,int h){int width=MeasureSpec.getSize(w);super.onMeasure(w,MeasureSpec.makeMeasureSpec(vertical?width*3/2:width*9/16,MeasureSpec.EXACTLY));}};
   art.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{NativeTheme.blend(NativeTheme.panel(c),NativeTheme.accent(c),.25f+.08f*(i%3)),NativeTheme.blend(NativeTheme.backgroundEnd(c),NativeTheme.accentDark(c),.3f)}));card.addView(art,new LinearLayout.LayoutParams(-1,-2));
   if(shows(c,SHOW_STATUS)){TextView chip=NativeSheet.text(c,status[i%4],8,NativeTheme.onAccent(c));chip.setTypeface(null,Typeface.BOLD);chip.setPadding(NativeSheet.dp(c,5),NativeSheet.dp(c,2),NativeSheet.dp(c,5),NativeSheet.dp(c,2));chip.setBackground(AppStyle.shape(chip,NativeTheme.accent(c),99));FrameLayout.LayoutParams cp=new FrameLayout.LayoutParams(-2,-2,Gravity.TOP|Gravity.START);cp.setMargins(NativeSheet.dp(c,5),NativeSheet.dp(c,5),0,0);art.addView(chip,cp);}
   LinearLayout info=new LinearLayout(c);info.setOrientation(LinearLayout.VERTICAL);int p=NativeSheet.dp(c,columns>3?5:8);info.setPadding(p,p,p,p);
   if(shows(c,SHOW_TITLE)){TextView t=NativeSheet.text(c,names[i%names.length],columns>3?10:12,NativeTheme.text(c));t.setTypeface(null,Typeface.BOLD);t.setMaxLines(2);info.addView(t);}
   if(shows(c,SHOW_META)){TextView m=NativeSheet.text(c,"PC · "+(12+i*7)+" h",columns>3?9:11,NativeTheme.muted(c));m.setSingleLine(true);m.setPadding(0,NativeSheet.dp(c,3),0,0);info.addView(m);}
   if(shows(c,SHOW_PROGRESS))info.addView(ConceptUi.bar(c,pct[i%4],pct[i%4]>=100?ConceptUi.GOLD:NativeTheme.accent(c)),ConceptUi.barParams(c,3,6));
   if(info.getChildCount()>0)card.addView(info);
   LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.setMargins(i%columns==0?0:gap,0,0,0);row.addView(card,lp);
  }
  if(row!=null)for(int fill=count%columns==0?0:columns-count%columns;fill>0;fill--){LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,1,1);lp.setMargins(gap,0,0,0);row.addView(new View(c),lp);}
  TextView summary=NativeSheet.text(c,(columnsChoice(c)==0?"Automático: ":"")+columns+(columns==1?" card":" cards")+" por linha · "+(vertical?"capa vertical":"paisagem"),12,NativeTheme.muted(c));summary.setTag("card-layout-summary");summary.setPadding(0,NativeSheet.dp(c,10),0,0);preview.addView(summary);
 }
 private static TextView label(Context c,String value){TextView t=NativeSheet.text(c,value,13,NativeTheme.text(c));t.setTypeface(null,Typeface.BOLD);return t;}
 private static LinearLayout segment(Context c){LinearLayout s=new LinearLayout(c);s.setOrientation(LinearLayout.HORIZONTAL);int p=NativeSheet.dp(c,4);s.setPadding(p,p,p,p);s.setBackground(AppStyle.shape(s,NativeTheme.panelDark(c),14));return s;}
 private static TextView choice(Context c,String value,boolean selected,String tag,Runnable click){
  TextView t=NativeSheet.text(c,value,13,selected?NativeTheme.onAccent(c):NativeTheme.text(c));t.setGravity(Gravity.CENTER);t.setTag(tag);t.setSelected(selected);t.setMinHeight(NativeSheet.dp(c,44));int p=NativeSheet.dp(c,6);t.setPadding(p,p,p,p);
  if(selected){t.setTypeface(null,Typeface.BOLD);t.setBackground(AppStyle.shape(t,NativeTheme.accent(c),10));}
  t.setClickable(true);t.setFocusable(true);t.setContentDescription(value.replace('\n',' ')+(selected?", selecionado":""));t.setOnClickListener(v->click.run());return t;
 }
 private static LinearLayout.LayoutParams weight(){return new LinearLayout.LayoutParams(0,-2,1);}
 private static LinearLayout.LayoutParams margins(Context c,int w,int h,int top,int bottom){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(w,h);p.setMargins(0,NativeSheet.dp(c,top),0,NativeSheet.dp(c,bottom));return p;}
}
