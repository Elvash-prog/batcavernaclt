package dev.gamersclt.batcaverna.nativeapp;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import org.json.JSONObject;
/** Peças visuais do conceito BatCaverna 3.0: barras finas, capas arredondadas, cartões e títulos. */
final class ConceptUi {
 private ConceptUi(){}
 static final int GOLD=0xfffacc15,PINK=0xfff472b6,VIOLET_BG=0xff1a1530,VIOLET_LINE=0xff3b2f63,VIOLET_TEXT=0xffb8b0d6;
 static int dp(Context c,int v){return NativeSheet.dp(c,v);}
 /** Cartão do conceito: fundo do tema com borda sutil. */
 static GradientDrawable card(Context c,int fill,int stroke,int radiusDp){GradientDrawable g=new GradientDrawable();g.setColor(fill);g.setCornerRadius(dp(c,radiusDp));g.setStroke(Math.max(1,dp(c,1)),stroke);return g;}
 static GradientDrawable card(Context c,int radiusDp){return card(c,NativeTheme.panel(c),NativeTheme.blend(NativeTheme.panel(c),NativeTheme.text(c),.09f),radiusDp);}
 /** Fundo das linhas de lista (um pouco mais escuro que o cartão). */
 static GradientDrawable rowCard(Context c){int base=NativeTheme.blend(NativeTheme.panelDark(c),NativeTheme.panel(c),.55f);return card(c,base,NativeTheme.blend(base,NativeTheme.text(c),.07f),16);}
 static TextView heading(Context c,String text,int sp){TextView t=NativeSheet.text(c,text,sp,NativeTheme.text(c));t.setTypeface(Typeface.create("sans-serif",Typeface.BOLD));t.setIncludeFontPadding(false);return t;}
 static TextView muted(Context c,String text,int sp){TextView t=NativeSheet.text(c,text,sp,NativeTheme.muted(c));t.setIncludeFontPadding(false);return t;}
 /** Capa com cantos arredondados e cor de espera enquanto a arte carrega. */
 static ImageView cover(Context c,JSONObject item,int radiusDp,int placeholder){return cover(c,item,radiusDp,placeholder,false);}
 static ImageView cover(Context c,JSONObject item,int radiusDp,int placeholder,boolean media){
  ImageView img=new ImageView(c);img.setScaleType(ImageView.ScaleType.CENTER_CROP);GradientDrawable ph=new GradientDrawable();ph.setCornerRadius(dp(c,radiusDp));ph.setColor(placeholder);img.setBackground(ph);img.setClipToOutline(true);img.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
  if(item!=null)MobileArtworkLoader.load(img,item,media,true);return img;
 }
 /** Barra de progresso fina e arredondada (o ProgressBar do sistema varia muito entre aparelhos). */
 static final class Bar extends View {
  private float pct;private final int fill,track;private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);private final RectF box=new RectF();
  Bar(Context c,double pct,int fill,int track){super(c);this.pct=(float)Math.max(0,Math.min(100,pct));this.fill=fill;this.track=track;setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);}
  float value(){return pct;}
  @Override protected void onDraw(Canvas canvas){float h=getHeight(),w=getWidth(),r=h/2f;paint.setColor(track);box.set(0,0,w,h);canvas.drawRoundRect(box,r,r,paint);if(pct<=0)return;paint.setColor(fill);box.set(0,0,Math.max(h,w*pct/100f),h);canvas.drawRoundRect(box,r,r,paint);}
 }
 static Bar bar(Context c,double pct,int fill){return new Bar(c,pct,fill,NativeTheme.blend(NativeTheme.panel(c),NativeTheme.text(c),.12f));}
 static LinearLayout.LayoutParams barParams(Context c,int heightDp,int topDp){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,dp(c,heightDp));p.setMargins(0,dp(c,topDp),0,0);return p;}
 /** Botão em pílula: cheio na cor de destaque ou discreto. */
 static Button pill(Context c,String text,boolean primary){
  Button b=new Button(c);b.setText(text);b.setAllCaps(false);b.setTextSize(14);b.setTypeface(null,Typeface.BOLD);b.setMinHeight(dp(c,44));b.setMinimumHeight(dp(c,44));b.setPadding(dp(c,18),0,dp(c,18),0);b.setStateListAnimator(null);
  int fill=primary?NativeTheme.accent(c):NativeTheme.blend(NativeTheme.panel(c),NativeTheme.text(c),.08f);
  b.setBackground(AppStyle.interactive(b,fill,99));b.setTextColor(primary?(NativeTheme.light(c)?0xffffffff:0xff07111c):NativeTheme.text(c));return b;
 }
 /** Linha "título ... valor" usada nas listas de progresso. */
 static LinearLayout titleLine(Context c,String title,String value,int valueColor){
  LinearLayout line=new LinearLayout(c);line.setGravity(Gravity.CENTER_VERTICAL);
  TextView name=NativeSheet.text(c,title,14,NativeTheme.text(c));name.setTypeface(null,Typeface.BOLD);name.setSingleLine(true);name.setEllipsize(android.text.TextUtils.TruncateAt.END);name.setIncludeFontPadding(false);line.addView(name,new LinearLayout.LayoutParams(0,-2,1));
  TextView v=NativeSheet.text(c,value,13,valueColor);v.setIncludeFontPadding(false);v.setPadding(dp(c,10),0,0,0);line.addView(v);return line;
 }
}
