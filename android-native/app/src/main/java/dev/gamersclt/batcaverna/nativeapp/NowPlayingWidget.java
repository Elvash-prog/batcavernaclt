package dev.gamersclt.batcaverna.nativeapp;
import android.appwidget.AppWidgetManager;
import android.content.Context;
import android.graphics.Bitmap;
import android.widget.RemoteViews;
import org.json.JSONObject;

/** Widget "Jogando agora": capa desfocada ao fundo, capa nítida, horas e quando foi a última sessão. */
public final class NowPlayingWidget extends SocialWidgets.Base {
 static void draw(Context c){
  int[] ids=SocialWidgets.ids(c,NowPlayingWidget.class);if(ids.length==0)return;AppWidgetManager manager=AppWidgetManager.getInstance(c);
  JSONObject s=SocialWidgets.cached(c);SocialWidgets.Line l;
  if(s==null){l=new SocialWidgets.Line();l.label="JOGANDO AGORA";l.title="Caverna dos CLTs";l.detail=SocialWidgets.signedOut(c);}else l=SocialWidgets.nowPlaying(s,System.currentTimeMillis());
  Bitmap cover=s==null?null:SocialWidgets.cover(c,"now");
  for(int id:ids)manager.updateAppWidget(id,view(c,id,l,cover));
 }
 /** Monta o widget (também usado pelas capturas de tela do CI). */
 static RemoteViews view(Context c,int id,SocialWidgets.Line l,Bitmap cover){
   RemoteViews v=new RemoteViews(c.getPackageName(),R.layout.widget_now_playing);
   SocialWidgets.text(v,R.id.widget_label,l.label);SocialWidgets.text(v,R.id.widget_title,l.title);SocialWidgets.text(v,R.id.widget_detail,l.detail);SocialWidgets.text(v,R.id.widget_extra,l.extra);
   SocialWidgets.paintCover(c,v,id,cover,R.id.widget_title,R.id.widget_detail,R.id.widget_extra,0);
   SocialWidgets.bind(c,v,R.id.widget_root,"games",21);return v;
   }
}
