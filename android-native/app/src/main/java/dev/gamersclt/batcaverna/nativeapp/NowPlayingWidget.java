package dev.gamersclt.batcaverna.nativeapp;
import android.appwidget.AppWidgetManager;
import android.content.Context;
import android.graphics.Bitmap;
import android.widget.RemoteViews;
import org.json.JSONObject;

/** Widget "Jogando agora": capa, horas e quando foi a última sessão. */
public final class NowPlayingWidget extends SocialWidgets.Base {
 static void draw(Context c){
  int[] ids=SocialWidgets.ids(c,NowPlayingWidget.class);if(ids.length==0)return;
  RemoteViews v=new RemoteViews(c.getPackageName(),R.layout.widget_now_playing);JSONObject s=SocialWidgets.cached(c);
  if(s==null){SocialWidgets.text(v,R.id.widget_label,"JOGANDO AGORA");SocialWidgets.text(v,R.id.widget_title,"BatCaverna");SocialWidgets.text(v,R.id.widget_detail,SocialWidgets.signedOut(c));SocialWidgets.text(v,R.id.widget_extra,"");}
  else{SocialWidgets.Line l=SocialWidgets.nowPlaying(s,System.currentTimeMillis());SocialWidgets.text(v,R.id.widget_label,l.label);SocialWidgets.text(v,R.id.widget_title,l.title);SocialWidgets.text(v,R.id.widget_detail,l.detail);SocialWidgets.text(v,R.id.widget_extra,l.extra);}
  Bitmap b=s==null?null:SocialWidgets.cover(c,"now");if(b!=null)v.setImageViewBitmap(R.id.widget_cover,b);else v.setImageViewResource(R.id.widget_cover,R.mipmap.ic_launcher);
  WidgetTheme.apply(c,v,new int[]{R.id.widget_label},new int[]{R.id.widget_title},new int[]{R.id.widget_detail},new int[0],new int[]{R.id.widget_extra},0);SocialWidgets.bind(c,v,R.id.widget_root,"games",21);AppWidgetManager.getInstance(c).updateAppWidget(ids,v);
 }
}
