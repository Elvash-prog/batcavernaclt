package dev.gamersclt.batcaverna.nativeapp;

import android.content.Context;
import android.graphics.*;
import android.view.Gravity;
import android.widget.LinearLayout;

/** Topo da entrada: o mascote do ícone sobre a névoa verde, que some no fundo do formulário. O título fica embaixo. */
final class LoginHero extends LinearLayout {
 static final int TOP=0xff181818,BASE=0xff0f1514;
 // Posição do mascote dentro da arte do ícone (768 x 768).
 private static final float LEFT=166,RIGHT=608,HEAD=187,FEET=576;
 private final Bitmap art;private final Paint paint=new Paint(Paint.FILTER_BITMAP_FLAG|Paint.ANTI_ALIAS_FLAG),fade=new Paint();
 private final Rect source=new Rect();private final RectF target=new RectF();private float unit;
 LoginHero(Context c){super(c);setOrientation(VERTICAL);setGravity(Gravity.BOTTOM);setWillNotDraw(false);BitmapFactory.Options o=new BitmapFactory.Options();o.inScaled=false;Bitmap image=null;try{image=BitmapFactory.decodeResource(getResources(),R.drawable.launcher_art,o);}catch(android.content.res.Resources.NotFoundException ignored){/* A entrada funciona mesmo sem a arte. */}art=image;if(art!=null)unit=art.getWidth()/768f;}
 @Override protected void onDraw(Canvas canvas){
  int w=getWidth(),h=getHeight();if(art==null||w==0||h==0)return;
  float d=getResources().getDisplayMetrics().density,title=getChildCount()>0?getChildAt(0).getTop():h,room=title-28*d;
  if(room<72*d)return;
  float scale=Math.min(room/(FEET-HEAD),Math.min(w,420*d)*.84f/(RIGHT-LEFT));
  float left=w/2f-(LEFT+RIGHT)/2*scale,top=title-20*d-FEET*scale,size=768*scale;
  // As bordas da arte são esticadas para os lados: em telas largas não aparece emenda.
  int px=Math.max(1,Math.round(unit));
  if(left>0){source.set(0,0,px,art.getHeight());target.set(0,top,left+1,top+size);canvas.drawBitmap(art,source,target,paint);source.set(art.getWidth()-px,0,art.getWidth(),art.getHeight());target.set(left+size-1,top,w,top+size);canvas.drawBitmap(art,source,target,paint);}
  source.set(0,0,art.getWidth(),art.getHeight());target.set(left,top,left+size,top+size);canvas.drawBitmap(art,source,target,paint);
  float start=title-24*d;fade.setShader(new LinearGradient(0,start,0,h-8*d,BASE&0xffffff,BASE,Shader.TileMode.CLAMP));canvas.drawRect(0,start,w,h,fade);
 }
}
