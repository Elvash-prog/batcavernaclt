package dev.gamersclt.batcaverna.nativeapp;
import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Barra de abas única (o mesmo modelo do perfil do amigo), no lugar das listas suspensas de poucas opções. */
final class Segmented extends LinearLayout {
 interface Listener{void selected(int index);}
 private final TextView[] items;private int selected;private Listener listener;

 Segmented(Context c,String[] labels,int initial,String tag){
  super(c);items=new TextView[labels.length];selected=Math.max(0,Math.min(labels.length-1,initial));setTag(tag);
  int p=NativeSheet.dp(c,4);setPadding(p,p,p,p);
  GradientDrawable track=new GradientDrawable();track.setColor(NativeTheme.panelDark(c));track.setCornerRadius(NativeSheet.dp(c,16));track.setStroke(NativeSheet.dp(c,1),NativeTheme.border(c));setBackground(track);
  for(int i=0;i<labels.length;i++){int index=i;TextView t=new TextView(c);t.setText(labels[i]);t.setTag(tag+"-"+i);t.setGravity(Gravity.CENTER);t.setTextSize(13);t.setSingleLine(true);t.setEllipsize(TextUtils.TruncateAt.END);t.setClickable(true);t.setFocusable(true);int px=NativeSheet.dp(c,6);t.setPadding(px,0,px,0);items[i]=t;
   addView(t,new LayoutParams(0,NativeSheet.dp(c,40),Math.max(1f,labels[i].length()/9f)));t.setOnClickListener(v->setSelection(index,true));}
  paint();
  LayoutParams lp=new LayoutParams(-1,-2);lp.topMargin=NativeSheet.dp(c,8);lp.bottomMargin=NativeSheet.dp(c,8);setLayoutParams(lp);
 }
 int getSelectedItemPosition(){return selected;}
 void setSelection(int index){setSelection(index,false);}
 void setSelection(int index,boolean notify){if(index<0||index>=items.length)return;boolean changed=index!=selected;selected=index;paint();if(notify&&changed&&listener!=null)listener.selected(index);}
 void setListener(Listener l){listener=l;}
 TextView item(int index){return items[index];}
 private void paint(){Context c=getContext();for(int i=0;i<items.length;i++){boolean on=i==selected;GradientDrawable g=new GradientDrawable();g.setCornerRadius(NativeSheet.dp(c,12));g.setColor(on?NativeTheme.accent(c):0x00000000);items[i].setBackground(g);items[i].setTextColor(on?NativeTheme.onAccent(c):NativeTheme.muted(c));items[i].setTypeface(null,on?Typeface.BOLD:Typeface.NORMAL);items[i].setSelected(on);items[i].setContentDescription(items[i].getText()+(on?", selecionado":""));}}
}
