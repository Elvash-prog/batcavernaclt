package dev.gamersclt.batcaverna.nativeapp;
import android.appwidget.AppWidgetManager;
import android.content.Context;
import android.graphics.Bitmap;
import android.view.View;
import android.widget.RemoteViews;
import org.json.JSONObject;

/** Widget "Clube do mês": votação com líder e prazo, ou o jogo escolhido e o progresso do grupo. */
public final class ClubWidget extends SocialWidgets.Base {
 static void draw(Context c){
  int[] ids=SocialWidgets.ids(c,ClubWidget.class);if(ids.length==0)return;
  RemoteViews v=new RemoteViews(c.getPackageName(),R.layout.widget_club);JSONObject s=SocialWidgets.cached(c);
  SocialWidgets.Line l;if(s==null){l=new SocialWidgets.Line();l.label="CLUBE DO MÊS";l.title="BatCaverna";l.detail=SocialWidgets.signedOut(c);}else l=SocialWidgets.club(s,java.util.Calendar.getInstance());
  SocialWidgets.text(v,R.id.widget_label,l.label);SocialWidgets.text(v,R.id.widget_title,l.title);SocialWidgets.text(v,R.id.widget_detail,l.detail);SocialWidgets.text(v,R.id.widget_extra,l.extra);
  if(l.percent>=0){v.setViewVisibility(R.id.widget_meter,View.VISIBLE);v.setProgressBar(R.id.widget_meter,100,l.percent,false);}else v.setViewVisibility(R.id.widget_meter,View.GONE);
  Bitmap b=s==null?null:SocialWidgets.cover(c,"club");if(b!=null)v.setImageViewBitmap(R.id.widget_cover,b);else v.setImageViewResource(R.id.widget_cover,R.mipmap.ic_launcher);
  WidgetTheme.apply(c,v,new int[]{R.id.widget_label},new int[]{R.id.widget_title},new int[]{R.id.widget_detail},new int[0],new int[]{R.id.widget_extra},R.id.widget_meter);SocialWidgets.bind(c,v,R.id.widget_root,"club",22);AppWidgetManager.getInstance(c).updateAppWidget(ids,v);
 }
}
