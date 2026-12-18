package dev.gamersclt.batcaverna.nativeapp;
import android.graphics.*;
import android.graphics.drawable.Drawable;
/** Ícones de traço desenhados no código para menus e atalhos (no lugar de emojis). Grade de 24×24. */
final class LineIcon extends Drawable {
 static final String USER="user",BRUSH="brush",BELL="bell",LOCK="lock",PULSE="pulse",DOWNLOAD="download",INFO="info",LINK="link",PALETTE="palette",LOGOUT="logout",MAIL="mail",SLIDERS="sliders",GAMEPAD="gamepad",LANDSCAPE="landscape",CHAT="chat",SHARE="share",PHONE="phone",KEY="key",GRID="grid",BLOCK="block",ERASE="erase",CHART="chart",SEND="send",CALENDAR="calendar",JOYSTICK="joystick",IMAGE="image",EYE="eye",EYE_OFF="eye_off",CUP="cup",LIST="list",TROPHY="trophy",STAR="star",CLOCK="clock",FILM="film",FLAG="flag";
 private static final String[][] EMOJI={{"👤",USER},{"🙂",USER},{"🖌",BRUSH},{"🔔",BELL},{"🔒",LOCK},{"🩺",PULSE},{"⬇️",DOWNLOAD},{"ℹ️",INFO},{"🔗",LINK},{"🎨",PALETTE},{"↪",LOGOUT},{"✉️",MAIL},{"🎛",SLIDERS},{"🎮",GAMEPAD},{"🕹",JOYSTICK},{"👾",JOYSTICK},{"🟦",GAMEPAD},{"🏞",LANDSCAPE},{"🌌",LANDSCAPE},{"🖼",IMAGE},{"💬",CHAT},{"📤",SHARE},{"📱",PHONE},{"🔑",KEY},{"🗂",GRID},{"🗂️",LIST},{"🚫",BLOCK},{"🧹",ERASE},{"📊",CHART},{"💌",SEND},{"📅",CALENDAR},{"👁",EYE},{"🙈",EYE_OFF},{"☕",CUP}};
 /** Ícone de traço para um emoji conhecido, ou null. */
 static String forEmoji(String emoji){if(emoji==null)return null;for(String[] e:EMOJI)if(e[0].equals(emoji))return e[1];return null;}
 private final String kind;private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
 LineIcon(String kind,int color){this.kind=kind;paint.setColor(color);paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(1.8f);paint.setStrokeCap(Paint.Cap.ROUND);paint.setStrokeJoin(Paint.Join.ROUND);}
 @Override public void draw(Canvas c){Rect b=getBounds();if(b.isEmpty())return;c.save();c.translate(b.left,b.top);c.scale(b.width()/24f,b.height()/24f);Path p=new Path();Paint f=paint;
  switch(kind){
   case USER:c.drawCircle(12,8,4,f);p.moveTo(4,21);p.cubicTo(4,16,8,14,12,14);p.cubicTo(16,14,20,16,20,21);c.drawPath(p,f);break;
   case BRUSH:p.moveTo(20,4);p.lineTo(11,13);c.drawPath(p,f);p.reset();p.moveTo(11,13);p.cubicTo(8,12,5,14,6,18);p.cubicTo(5,20,3,20,3,20);p.cubicTo(8,21,12,19,11,13);c.drawPath(p,f);break;
   case BELL:p.moveTo(6,17);p.lineTo(6,11);p.cubicTo(6,7,8.5f,5,12,5);p.cubicTo(15.5f,5,18,7,18,11);p.lineTo(18,17);p.close();c.drawPath(p,f);c.drawLine(4,17,20,17,f);c.drawLine(10,20,14,20,f);break;
   case LOCK:c.drawRoundRect(5,11,19,21,2,2,f);p.moveTo(8,11);p.lineTo(8,8);p.cubicTo(8,4,16,4,16,8);p.lineTo(16,11);c.drawPath(p,f);break;
   case PULSE:p.moveTo(3,12);p.lineTo(7,12);p.lineTo(9,7);p.lineTo(13,17);p.lineTo(15,12);p.lineTo(21,12);c.drawPath(p,f);break;
   case DOWNLOAD:c.drawLine(12,4,12,15,f);p.moveTo(7,10);p.lineTo(12,15);p.lineTo(17,10);c.drawPath(p,f);c.drawLine(5,20,19,20,f);break;
   case INFO:c.drawCircle(12,12,9,f);c.drawLine(12,11,12,16,f);c.drawPoint(12,8,f);break;
   case LINK:c.drawRoundRect(3,9,12,15,3,3,f);c.drawRoundRect(12,9,21,15,3,3,f);break;
   case PALETTE:p.moveTo(12,3);p.cubicTo(6,3,3,7,3,12);p.cubicTo(3,17,7,21,12,21);p.cubicTo(14,21,14,19,13,18);p.cubicTo(12,16,13,15,15,15);p.lineTo(17,15);p.cubicTo(20,15,21,13,21,11);p.cubicTo(21,6,17,3,12,3);c.drawPath(p,f);c.drawPoint(8,11,f);c.drawPoint(11,7,f);c.drawPoint(16,8,f);break;
   case LOGOUT:p.moveTo(14,4);p.lineTo(5,4);p.lineTo(5,20);p.lineTo(14,20);c.drawPath(p,f);c.drawLine(10,12,21,12,f);p.reset();p.moveTo(17,8);p.lineTo(21,12);p.lineTo(17,16);c.drawPath(p,f);break;
   case MAIL:c.drawRoundRect(3,5,21,19,2,2,f);p.moveTo(3,7);p.lineTo(12,13);p.lineTo(21,7);c.drawPath(p,f);break;
   case SLIDERS:c.drawLine(4,7,20,7,f);c.drawLine(4,17,20,17,f);c.drawCircle(9,7,2,f);c.drawCircle(15,17,2,f);break;
   case GAMEPAD:c.drawRoundRect(2,7,22,18,5,5,f);c.drawLine(7,10,7,15,f);c.drawLine(4.5f,12.5f,9.5f,12.5f,f);c.drawPoint(16,11,f);c.drawPoint(18,14,f);break;
   case JOYSTICK:c.drawRoundRect(4,15,20,21,2,2,f);c.drawLine(12,15,12,8,f);c.drawCircle(12,6,3,f);break;
   case LANDSCAPE:c.drawRoundRect(3,4,21,20,2,2,f);p.moveTo(3,17);p.lineTo(9,11);p.lineTo(13,15);p.lineTo(16,12);p.lineTo(21,17);c.drawPath(p,f);c.drawCircle(16,8,1.5f,f);break;
   case IMAGE:c.drawRoundRect(3,4,21,20,2,2,f);c.drawCircle(9,9,2,f);p.moveTo(21,15);p.lineTo(16,10);p.lineTo(5,20);c.drawPath(p,f);break;
   case CHAT:c.drawRoundRect(3,4,21,17,4,4,f);p.moveTo(7,17);p.lineTo(7,21);p.lineTo(12,17);c.drawPath(p,f);break;
   case SHARE:c.drawLine(12,15,12,3,f);p.moveTo(7,8);p.lineTo(12,3);p.lineTo(17,8);c.drawPath(p,f);p.reset();p.moveTo(5,12);p.lineTo(5,20);p.lineTo(19,20);p.lineTo(19,12);c.drawPath(p,f);break;
   case PHONE:c.drawRoundRect(7,2,17,22,2,2,f);c.drawLine(11,18,13,18,f);break;
   case KEY:c.drawCircle(8,12,4,f);c.drawLine(12,12,21,12,f);c.drawLine(18,12,18,15,f);c.drawLine(21,12,21,15,f);break;
   case GRID:c.drawRoundRect(4,4,10,10,1,1,f);c.drawRoundRect(14,4,20,10,1,1,f);c.drawRoundRect(4,14,10,20,1,1,f);c.drawRoundRect(14,14,20,20,1,1,f);break;
   case LIST:c.drawLine(9,6,20,6,f);c.drawLine(9,12,20,12,f);c.drawLine(9,18,20,18,f);c.drawPoint(5,6,f);c.drawPoint(5,12,f);c.drawPoint(5,18,f);break;
   case BLOCK:c.drawCircle(12,12,9,f);c.drawLine(6,6,18,18,f);break;
   case ERASE:p.moveTo(4,20);p.lineTo(20,20);c.drawPath(p,f);p.reset();p.moveTo(8,18);p.lineTo(3,13);p.lineTo(13,3);p.lineTo(20,10);p.lineTo(12,18);p.close();c.drawPath(p,f);break;
   case CHART:c.drawLine(4,20,20,20,f);c.drawLine(7,20,7,13,f);c.drawLine(12,20,12,6,f);c.drawLine(17,20,17,10,f);break;
   case SEND:p.moveTo(21,3);p.lineTo(3,10);p.lineTo(10,13);p.lineTo(13,21);p.close();c.drawPath(p,f);c.drawLine(10,13,21,3,f);break;
   case CALENDAR:c.drawRoundRect(3,5,21,21,2,2,f);c.drawLine(3,10,21,10,f);c.drawLine(8,3,8,7,f);c.drawLine(16,3,16,7,f);break;
   case EYE:p.moveTo(2,12);p.cubicTo(5,6,19,6,22,12);p.cubicTo(19,18,5,18,2,12);c.drawPath(p,f);c.drawCircle(12,12,3,f);break;
   case EYE_OFF:p.moveTo(2,12);p.cubicTo(5,6,19,6,22,12);p.cubicTo(19,18,5,18,2,12);c.drawPath(p,f);c.drawLine(4,4,20,20,f);break;
   case CUP:p.moveTo(4,9);p.lineTo(16,9);p.lineTo(16,16);p.cubicTo(16,19,14,20,12,20);p.lineTo(8,20);p.cubicTo(6,20,4,19,4,16);p.close();c.drawPath(p,f);p.reset();p.moveTo(16,11);p.cubicTo(20,11,20,16,16,16);c.drawPath(p,f);c.drawLine(8,3,8,6,f);c.drawLine(12,3,12,6,f);break;
   case TROPHY:p.moveTo(7,4);p.lineTo(17,4);p.lineTo(17,9);p.cubicTo(17,12,15,14,12,14);p.cubicTo(9,14,7,12,7,9);p.close();c.drawPath(p,f);p.reset();p.moveTo(7,6);p.cubicTo(3,6,3,11,7.5f,11);c.drawPath(p,f);p.reset();p.moveTo(17,6);p.cubicTo(21,6,21,11,16.5f,11);c.drawPath(p,f);c.drawLine(12,14,12,18,f);c.drawLine(8,20,16,20,f);c.drawLine(9,18,15,18,f);break;
   case STAR:p.moveTo(12,3);p.lineTo(14.6f,8.6f);p.lineTo(20.6f,9.2f);p.lineTo(16,13.2f);p.lineTo(17.3f,19.2f);p.lineTo(12,16.1f);p.lineTo(6.7f,19.2f);p.lineTo(8,13.2f);p.lineTo(3.4f,9.2f);p.lineTo(9.4f,8.6f);p.close();c.drawPath(p,f);break;
   case CLOCK:c.drawCircle(12,12,9,f);p.moveTo(12,7);p.lineTo(12,12);p.lineTo(15.5f,14);c.drawPath(p,f);break;
   case FILM:c.drawRoundRect(4,5,20,19,2,2,f);c.drawLine(8,5,8,19,f);c.drawLine(16,5,16,19,f);c.drawLine(4,12,20,12,f);break;
   case FLAG:c.drawLine(6,21,6,4,f);p.moveTo(6,5);p.lineTo(18,5);p.lineTo(15,9);p.lineTo(18,13);p.lineTo(6,13);c.drawPath(p,f);break;
   default:c.drawCircle(12,12,3,f);
  }
  c.restore();}
 @Override public void setAlpha(int alpha){paint.setAlpha(alpha);}
 @Override public void setColorFilter(ColorFilter filter){paint.setColorFilter(filter);}
 @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
}
