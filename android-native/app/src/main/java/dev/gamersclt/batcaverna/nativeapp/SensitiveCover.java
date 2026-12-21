package dev.gamersclt.batcaverna.nativeapp;

import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.widget.*;
import org.json.*;

/** Explicit sexual art is always hidden on Android (Google Play sexual-content policy); the title itself stays visible. */
final class SensitiveCover {
 private static String owner(Context c){return SessionPreferences.get(c).getString("user_id","");}
 static boolean allowed(Context c){return false;}
 static boolean marked(JSONObject item){return item!=null&&(item.optBoolean("capa_adulta")||item.optBoolean("adult")||item.optBoolean("nsfw"));}
 /** Removes explicit artwork choices (used only for cover pickers; titles are never filtered). */
 static JSONArray filterRows(Context c,JSONArray rows){JSONArray result=new JSONArray();for(int i=0;rows!=null&&i<rows.length();i++){JSONObject row=rows.optJSONObject(i);if(row!=null&&(!marked(row)||allowed(c)))result.put(row);}return result;}
 /** Short settings note that replaces the old reveal switch. */
 static TextView note(Context c){TextView t=new TextView(c);t.setText("Capas com conteúdo sexual explícito ficam sempre ocultas no celular. O jogo continua aparecendo normalmente.");t.setTextSize(13);t.setTextColor(NativeTheme.textColor(c,0xffddd2ec));int p=NativeSheet.dp(c,4);t.setPadding(0,p,0,p);return t;}
 private static final class Binding {final boolean explicit;final String name,owner;final Runnable display;Binding(Context c,JSONObject item,Runnable display){explicit=marked(item);name=item.optString("nome",item.optString("name","capa"));owner=owner(c);this.display=display;}}
 static void load(ImageView image,JSONObject item,Runnable display){
  Binding binding=new Binding(image.getContext(),item,display);image.setTag(R.id.explicit_cover_binding,binding);render(image,binding);
 }
 private static void render(ImageView image,Binding b){
  image.setTag(new Object());image.setOnClickListener(null);image.setOnLongClickListener(null);image.setClickable(false);image.setLongClickable(false);image.setForeground(null);
  if(b.owner.equals(owner(image.getContext()))&&(!b.explicit||allowed(image.getContext()))){image.setContentDescription("Capa de "+b.name);b.display.run();return;}
  image.setImageDrawable(new Warning());image.setContentDescription("Conteúdo sexual explícito oculto · "+b.name);
 }
 private static final class Warning extends Drawable {
  private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
  @Override public void draw(Canvas canvas){Rect b=getBounds();paint.setColor(0xff211a2c);canvas.drawRect(b,paint);paint.setColor(0xffc6bad6);paint.setTextAlign(Paint.Align.CENTER);float size=Math.max(12,Math.min(28,b.width()/5f));paint.setTextSize(size);paint.setTypeface(Typeface.DEFAULT_BOLD);canvas.drawText("+18",b.exactCenterX(),b.exactCenterY(),paint);paint.setTypeface(Typeface.DEFAULT);paint.setTextSize(size*.6f);canvas.drawText("Explícito",b.exactCenterX(),b.exactCenterY()+size,paint);}
  @Override public void setAlpha(int alpha){paint.setAlpha(alpha);}
  @Override public void setColorFilter(ColorFilter filter){paint.setColorFilter(filter);}
  @Override public int getOpacity(){return PixelFormat.OPAQUE;}
 }
}
