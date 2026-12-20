package dev.gamersclt.batcaverna.nativeapp;
import android.appwidget.AppWidgetManager;
import android.content.Context;
import android.graphics.Bitmap;
import android.view.View;
import android.widget.RemoteViews;
import org.json.JSONObject;

/** Widget "Clube do mês": votação com líder e prazo, ou o jogo escolhido e o progresso do grupo, sobre a capa. */
public final class ClubWidget extends SocialWidgets.Base {
 static void draw(Context c){
  int[] ids=SocialWidgets.ids(c,ClubWidget.class);if(ids.length==0)return;AppWidgetManager manager=AppWidgetManager.getInstance(c);
  JSONObject s=SocialWidgets.cached(c);SocialWidgets.Line l;
  if(s==null){l=new SocialWidgets.Line();l.label="CLUBE DO MÊS";l.title="Caverna dos CLTs";l.detail=SocialWidgets.signedOut(c);}else l=SocialWidgets.club(s,java.util.Calendar.getInstance());
  Bitmap cover=s==null?null:SocialWidgets.cover(c,"club");
  for(int id:ids)manager.updateAppWidget(id,view(c,id,l,cover));
 }
 /** Monta o widget (também usado pelas capturas de tela do CI). */
 static RemoteViews view(Context c,int id,SocialWidgets.Line l,Bitmap cover){
   RemoteViews v=new RemoteViews(c.getPackageName(),R.layout.widget_club);
   SocialWidgets.text(v,R.id.widget_label,l.label);SocialWidgets.text(v,R.id.widget_title,l.title);SocialWidgets.text(v,R.id.widget_detail,l.detail);SocialWidgets.text(v,R.id.widget_extra,l.extra);
   if(l.percent>=0){v.setViewVisibility(R.id.widget_meter,View.VISIBLE);v.setProgressBar(R.id.widget_meter,100,Math.max(4,l.percent),false);}else v.setViewVisibility(R.id.widget_meter,View.GONE);
   SocialWidgets.paintCover(c,v,id,cover,R.id.widget_title,R.id.widget_detail,R.id.widget_extra,R.id.widget_meter);
   SocialWidgets.bind(c,v,R.id.widget_root,"club",22);return v;
   }
}
