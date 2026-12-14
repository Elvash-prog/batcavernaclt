package dev.gamersclt.batcaverna.nativeapp;
import android.appwidget.AppWidgetManager;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.Bundle;

/** Fundos e capas dos widgets desenhados no tamanho real de cada um (cantos arredondados em qualquer Android). */
final class WidgetArt {
 private WidgetArt(){}
 /** Escala usada nos bitmaps: nítida o bastante e leve para a tela inicial. */
 static float scale(Context c){return Math.min(c.getResources().getDisplayMetrics().density,2f);}
 /** Tamanho do widget em dp (largura em retrato, altura máxima), com um padrão se o launcher não informar. */
 static int[] size(Context c,int id,int defW,int defH){
  try{Bundle o=AppWidgetManager.getInstance(c).getAppWidgetOptions(id);int w=o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH,0),h=o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT,0);
   return new int[]{w>40?w:defW,h>40?h:defH};}catch(RuntimeException e){return new int[]{defW,defH};}
 }
 /** Fundo com degradê do tema e um brilho suave da cor de destaque. */
 static Bitmap themed(Context c,int wDp,int hDp,WidgetTheme.Colors k){
  float s=scale(c);int w=clamp(wDp*s,900),h=clamp(hDp*s,900);Bitmap out=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);Canvas canvas=new Canvas(out);
  RectF r=new RectF(0,0,w,h);float radius=22*s;Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
  p.setShader(new LinearGradient(0,0,w,h,k.background,k.backgroundEnd,Shader.TileMode.CLAMP));canvas.drawRoundRect(r,radius,radius,p);
  p.setShader(new RadialGradient(w*.92f,h*.05f,Math.max(w,h)*.75f,(k.glow&0x00ffffff)|0x55000000,k.glow&0x00ffffff,Shader.TileMode.CLAMP));canvas.drawRoundRect(r,radius,radius,p);
  border(canvas,r,radius,s,k.border);return out;
 }
 /** Fundo "de mídia": a capa desfocada e escurecida, com um toque da cor do tema. */
 static Bitmap media(Context c,int wDp,int hDp,Bitmap cover,WidgetTheme.Colors k){
  if(cover==null)return themed(c,wDp,hDp,k);
  float s=scale(c);int w=clamp(wDp*s,900),h=clamp(hDp*s,900);Bitmap out=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);Canvas canvas=new Canvas(out);
  RectF r=new RectF(0,0,w,h);float radius=22*s;
  // Desfoque barato: reduz a capa a poucos pixels e amplia com filtro.
  int tiny=Math.max(4,Math.round(12f*cover.getWidth()/Math.max(1,cover.getHeight())));Bitmap small=Bitmap.createScaledBitmap(cover,tiny,12,true);Bitmap blurred=Bitmap.createScaledBitmap(small,Math.max(1,w/4),Math.max(1,h/4),true);
  Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);BitmapShader shader=new BitmapShader(blurred,Shader.TileMode.CLAMP,Shader.TileMode.CLAMP);
  Matrix m=new Matrix();float fit=Math.max((float)w/blurred.getWidth(),(float)h/blurred.getHeight());m.setScale(fit,fit);m.postTranslate((w-blurred.getWidth()*fit)/2f,(h-blurred.getHeight()*fit)/2f);shader.setLocalMatrix(m);p.setShader(shader);canvas.drawRoundRect(r,radius,radius,p);
  p.setShader(null);p.setColor(0x8c0b0a12);canvas.drawRoundRect(r,radius,radius,p);
  p.setShader(new LinearGradient(0,0,w,0,0xcc0b0a12,0x330b0a12,Shader.TileMode.CLAMP));canvas.drawRoundRect(r,radius,radius,p);
  p.setShader(new RadialGradient(w*.95f,h,Math.max(w,h)*.8f,(k.glow&0x00ffffff)|0x44000000,k.glow&0x00ffffff,Shader.TileMode.CLAMP));canvas.drawRoundRect(r,radius,radius,p);
  border(canvas,r,radius,s,0x33ffffff);if(small!=cover)small.recycle();return out;
 }
 /** Capa recortada no tamanho pedido (centralizada) com cantos arredondados. */
 static Bitmap cover(Context c,Bitmap src,int wDp,int hDp,int radiusDp){
  if(src==null)return null;float s=scale(c);int w=clamp(wDp*s,600),h=clamp(hDp*s,600);Bitmap out=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);Canvas canvas=new Canvas(out);
  Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);BitmapShader shader=new BitmapShader(src,Shader.TileMode.CLAMP,Shader.TileMode.CLAMP);
  Matrix m=new Matrix();float fit=Math.max((float)w/src.getWidth(),(float)h/src.getHeight());m.setScale(fit,fit);m.postTranslate((w-src.getWidth()*fit)/2f,(h-src.getHeight()*fit)/2f);shader.setLocalMatrix(m);p.setShader(shader);
  canvas.drawRoundRect(new RectF(0,0,w,h),radiusDp*s,radiusDp*s,p);return out;
 }
 /** Quadro vazio arredondado para quando não há capa. */
 static Bitmap placeholder(Context c,int wDp,int hDp,int radiusDp,int color){
  float s=scale(c);int w=clamp(wDp*s,600),h=clamp(hDp*s,600);Bitmap out=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);Canvas canvas=new Canvas(out);Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);p.setColor(color);
  canvas.drawRoundRect(new RectF(0,0,w,h),radiusDp*s,radiusDp*s,p);return out;
 }
 private static void border(Canvas canvas,RectF r,float radius,float s,int color){Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(Math.max(1f,s));p.setColor(color);RectF in=new RectF(r);in.inset(s/2f,s/2f);canvas.drawRoundRect(in,radius,radius,p);}
 private static int clamp(float v,int max){return Math.max(8,Math.min(max,Math.round(v)));}
 static int lighten(int color,float amount){return NativeTheme.blend(color,Color.WHITE,amount);}
}
