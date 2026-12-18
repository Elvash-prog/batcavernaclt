package dev.gamersclt.batcaverna.nativeapp;

import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import java.util.Random;

/**
 * Paisagem do tema ("temas vivos"): céu em dois tons, brilho na cor de destaque e uma silhueta
 * própria de cada tema (caverna, ondas, cristais…), igual à do PC. Os desenhos são montados uma vez
 * por tamanho de tela e ficam discretos, para não atrapalhar a leitura. Enfeites soltos (estrelas,
 * pétalas, joias, nuvens) ficam só na faixa do alto, em pouca quantidade, para não parecerem sujeira
 * entre os cartões.
 */
final class ThemeScene extends Drawable {
 static final String PREF="theme_scene";
 private static final String[][] MOTIFS={{"caverna","cave"},{"batcaverna","cave"},{"oceano","waves"},{"esmeralda","crystals"},{"rubi","gems"},{"vinho","gems"},{"ambar","dunes"},{"cafe","dunes"},{"aurora","aurora"},{"meia-noite","stars"},{"cobalto","stars"},{"grafite","peaks"},{"gelo","peaks"},{"neon","grid"},{"floresta","pines"},{"oliva","pines"},{"vulcao","volcano"},{"claro","clouds"},{"perola","clouds"},{"menta","clouds"},{"sakura","petals"},{"lavanda","petals"}};
 static String motif(String key){for(String[] m:MOTIFS)if(m[0].equals(key))return m[1];return "cave";}
 static boolean enabled(Context c){return SessionPreferences.get(c).getBoolean(PREF,true);}

 private final String motif;private final int accent,accentDark,top,bottom;private final boolean light;private final float density;
 private final Paint sky=new Paint(),glow=new Paint(Paint.ANTI_ALIAS_FLAG),far=new Paint(Paint.ANTI_ALIAS_FLAG),near=new Paint(Paint.ANTI_ALIAS_FLAG),dots=new Paint(Paint.ANTI_ALIAS_FLAG),lines=new Paint(Paint.ANTI_ALIAS_FLAG),lava=new Paint(Paint.ANTI_ALIAS_FLAG);
 private final Path farPath=new Path(),nearPath=new Path(),dotPath=new Path(),linePath=new Path();
 private float glowX,glowY,glowR;

 ThemeScene(Context c){this(NativeTheme.KEYS[NativeTheme.index(c)],NativeTheme.colors(NativeTheme.index(c)),NativeTheme.light(c),c.getResources().getDisplayMetrics().density);}
 ThemeScene(String key,int[] colors,boolean light,float density){
  motif=motif(key);accent=colors[0];accentDark=colors[1];top=colors[2];bottom=colors[3];this.light=light;this.density=density;
  far.setColor(silhouette(.10f,light?0x55:0x99));near.setColor(silhouette(.04f,light?0x80:0xdd));
  dots.setColor((light?accentDark:NativeTheme.blend(accent,Color.WHITE,.55f))&0xffffff|(light?0x33000000:0x66000000));
  lines.setStyle(Paint.Style.STROKE);lines.setStrokeCap(Paint.Cap.ROUND);
 }
 String motif(){return motif;}
 private int silhouette(float mix,int alpha){int base=light?NativeTheme.blend(bottom,accentDark,.16f+mix):NativeTheme.blend(Color.BLACK,accent,.10f+mix);return (alpha<<24)|(base&0xffffff);}

 @Override protected void onBoundsChange(Rect b){super.onBoundsChange(b);build(b.width(),b.height());}
 private void build(int w,int h){
  farPath.reset();nearPath.reset();dotPath.reset();linePath.reset();if(w<=0||h<=0)return;
  int skyTop=NativeTheme.blend(top,accent,light?.10f:.24f);
  sky.setShader(new LinearGradient(0,0,0,h,new int[]{skyTop,top,bottom},new float[]{0,.45f,1},Shader.TileMode.CLAMP));
  glowX=w*.78f;glowY=h*.16f;glowR=Math.max(w,h)*.55f;
  glow.setShader(new RadialGradient(glowX,glowY,glowR,new int[]{accent&0xffffff|(light?0x30000000:0x55000000),accent&0xffffff},null,Shader.TileMode.CLAMP));
  lava.setShader(new RadialGradient(w*.62f,h*.6f,w*.35f,new int[]{0x66f97316,0x00f97316},null,Shader.TileMode.CLAMP));
  // Na aurora as linhas viram faixas largas e translúcidas; nos outros temas são traços finos.
  boolean aurora="aurora".equals(motif);lines.setStrokeWidth(aurora?12*density:Math.max(1,density));lines.setColor(accent&0xffffff|(aurora?0x2e000000:light?0x40000000:0x55000000));
  Random r=new Random(motif.hashCode());float u=Math.min(w,h)/100f;
  switch(motif){
   case "waves":for(int band=0;band<3;band++)wave(band==2?nearPath:farPath,w,h*(.80f+band*.06f),u*(2.4f-band*.5f),w/(2.2f+band),band*1.3f,h);break;
   case "crystals":ridge(farPath,w,h,.86f,u*4,r,8);for(int i=0;i<7;i++){float x=w*(.04f+i*.15f+r.nextFloat()*.05f),s=u*(5+r.nextFloat()*9);crystal(nearPath,x,h,s,s*(2.2f+r.nextFloat()*1.6f));}break;
   case "gems":ridge(nearPath,w,h,.9f,u*3,r,6);for(int i=0;i<5;i++)diamond(dotPath,w*(.1f+i*.2f+(r.nextFloat()-.5f)*.08f),h*(.05f+r.nextFloat()*.16f),u*(1.4f+r.nextFloat()*1.2f));break;
   case "dunes":dune(farPath,w,h,.78f,u*6,w*.7f,0);dune(nearPath,w,h,.86f,u*5,w*.55f,w*.3f);break;
   case "aurora":for(int band=0;band<3;band++)wave(linePath,w,h*(.12f+band*.07f),u*3,w/(1.6f+band*.4f),band,-1);ridge(farPath,w,h,.84f,u*7,r,7);ridge(nearPath,w,h,.92f,u*3,r,11);stars(dotPath,w,h*.24f,u,r,12);break;
   case "stars":stars(dotPath,w,h*.28f,u,r,22);ridge(nearPath,w,h,.9f,u*4,r,9);break;
   case "peaks":ridge(farPath,w,h,.72f,u*16,r,5);ridge(nearPath,w,h,.84f,u*10,r,8);break;
   case "grid":grid(linePath,w,h);ridge(farPath,w,h,.66f,u*6,r,10);break;
   case "pines":ridge(farPath,w,h,.80f,u*5,r,6);for(int i=0;i<16;i++){float x=w*(i/15f)+(r.nextFloat()-.5f)*u*4,s=u*(3+r.nextFloat()*4);pine(nearPath,x,h*(.9f+r.nextFloat()*.03f),s);}nearPath.addRect(0,h*.93f,w,h,Path.Direction.CW);break;
   case "volcano":volcano(farPath,w,h,u);ridge(nearPath,w,h,.9f,u*3,r,10);break;
   case "clouds":for(int i=0;i<3;i++)cloud(dotPath,w*(.15f+i*.35f+(r.nextFloat()-.5f)*.1f),h*(.06f+r.nextFloat()*.12f),u*(4+r.nextFloat()*4));dune(nearPath,w,h,.88f,u*4,w*.8f,w*.2f);break;
   case "petals":for(int i=0;i<8;i++){float x=w*r.nextFloat(),y=h*(.04f+r.nextFloat()*.2f),s=u*(1.2f+r.nextFloat()*1.2f);dotPath.addOval(new RectF(x-s,y-s*.55f,x+s,y+s*.55f),Path.Direction.CW);}dune(nearPath,w,h,.9f,u*3,w*.6f,0);break;
   default:cave(w,h,u,r);
  }
 }
 private void cave(int w,int h,float u,Random r){
  // Estalactites no alto, estalagmites e chão embaixo.
  farPath.moveTo(0,0);float x=0;while(x<w){float width=u*(3+r.nextFloat()*7),len=u*(4+r.nextFloat()*14);farPath.lineTo(x,0);farPath.lineTo(x+width/2,len);x+=width;farPath.lineTo(x,0);}farPath.close();
  for(int i=0;i<9;i++){float cx=w*r.nextFloat(),base=u*(3+r.nextFloat()*5),len=u*(6+r.nextFloat()*14);nearPath.moveTo(cx-base,h);nearPath.lineTo(cx,h-len);nearPath.lineTo(cx+base,h);nearPath.close();}
  ridge(nearPath,w,h,.93f,u*2,r,12);
 }
 private static void ridge(Path p,int w,int h,float base,float amp,Random r,int steps){p.moveTo(0,h);p.lineTo(0,h*base);for(int i=1;i<=steps;i++){float x=w*i/(float)steps,y=h*base-amp*(.3f+r.nextFloat());p.lineTo(x-w/(2f*steps),y);p.lineTo(x,h*base-amp*r.nextFloat()*.4f);}p.lineTo(w,h);p.close();}
 private static void wave(Path p,int w,float y,float amp,float length,float phase,int h){Path line=h>0?p:new Path();line.moveTo(0,y);for(int x=0;x<=w;x+=Math.max(4,w/80))line.lineTo(x,y+(float)Math.sin(x/length*Math.PI*2+phase)*amp);if(h>0){line.lineTo(w,h);line.lineTo(0,h);line.close();}else p.addPath(line);}
 private static void dune(Path p,int w,int h,float base,float amp,float length,float shift){p.moveTo(0,h);p.lineTo(0,h*base);for(float x=0;x<w;x+=length/2){p.quadTo(x+length/4-shift%length,h*base-amp*2,x+length/2,h*base);}p.lineTo(w,h);p.close();}
 private static void crystal(Path p,float x,float bottom,float width,float height){p.moveTo(x-width/2,bottom);p.lineTo(x-width/2,bottom-height*.7f);p.lineTo(x,bottom-height);p.lineTo(x+width/2,bottom-height*.7f);p.lineTo(x+width/2,bottom);p.close();}
 private static void diamond(Path p,float x,float y,float s){p.moveTo(x,y-s*1.4f);p.lineTo(x+s,y);p.lineTo(x,y+s*1.4f);p.lineTo(x-s,y);p.close();}
 private static void stars(Path p,int w,float h,float u,Random r,int count){for(int i=0;i<count;i++){float s=u*(.25f+r.nextFloat()*.3f);p.addCircle(w*r.nextFloat(),h*(.04f+r.nextFloat()*.96f),s,Path.Direction.CW);}}
 private static void pine(Path p,float x,float bottom,float s){for(int tier=0;tier<3;tier++){float y=bottom-tier*s*.9f,half=s*(1-tier*.22f);p.moveTo(x-half,y);p.lineTo(x,y-s*1.3f);p.lineTo(x+half,y);p.close();}}
 private static void volcano(Path p,int w,int h,float u){float cx=w*.62f,peak=h*.6f;p.moveTo(0,h);p.lineTo(0,h*.86f);p.lineTo(cx-u*6,peak);p.lineTo(cx+u*6,peak);p.lineTo(w,h*.84f);p.lineTo(w,h);p.close();}
 private static void cloud(Path p,float x,float y,float s){p.addCircle(x,y,s,Path.Direction.CW);p.addCircle(x+s*1.1f,y+s*.25f,s*.8f,Path.Direction.CW);p.addCircle(x-s*1.1f,y+s*.3f,s*.7f,Path.Direction.CW);p.addRect(x-s*1.8f,y+s*.3f,x+s*1.9f,y+s*.95f,Path.Direction.CW);}
 private static void grid(Path p,int w,int h){float horizon=h*.7f;for(int i=-8;i<=8;i++){p.moveTo(w/2f+i*w*.04f,horizon);p.lineTo(w/2f+i*w*.22f,h);}for(int i=1;i<=7;i++){float y=horizon+(h-horizon)*(i*i)/49f;p.moveTo(0,y);p.lineTo(w,y);}}

 @Override public void draw(Canvas canvas){
  Rect b=getBounds();if(b.isEmpty())return;canvas.save();canvas.translate(b.left,b.top);
  canvas.drawRect(0,0,b.width(),b.height(),sky);canvas.drawCircle(glowX,glowY,glowR,glow);
  if("volcano".equals(motif))canvas.drawCircle(b.width()*.62f,b.height()*.6f,b.width()*.35f,lava);
  canvas.drawPath(linePath,lines);canvas.drawPath(dotPath,dots);canvas.drawPath(farPath,far);canvas.drawPath(nearPath,near);canvas.restore();
 }
 @Override public void setAlpha(int alpha){}
 @Override public void setColorFilter(ColorFilter filter){}
 @Override public int getOpacity(){return PixelFormat.OPAQUE;}
}
