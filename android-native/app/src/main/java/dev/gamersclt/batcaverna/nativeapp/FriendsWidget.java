package dev.gamersclt.batcaverna.nativeapp;
import android.appwidget.AppWidgetManager;
import android.content.Context;
import android.widget.RemoteViews;
import java.util.List;
import org.json.JSONObject;

/** Widget "Amigos": o que os amigos estão jogando, zerando e platinando. */
public final class FriendsWidget extends SocialWidgets.Base {
 private static final int[] LINES={R.id.widget_line1,R.id.widget_line2,R.id.widget_line3};
 static void draw(Context c){
  int[] ids=SocialWidgets.ids(c,FriendsWidget.class);if(ids.length==0)return;
  RemoteViews v=new RemoteViews(c.getPackageName(),R.layout.widget_friends);JSONObject s=SocialWidgets.cached(c);
  List<String> rows=s==null?java.util.Collections.emptyList():SocialWidgets.friends(s,LINES.length);
  for(int i=0;i<LINES.length;i++)SocialWidgets.text(v,LINES[i],i<rows.size()?rows.get(i):"");
  SocialWidgets.text(v,R.id.widget_empty,s==null?SocialWidgets.signedOut(c):rows.isEmpty()?"Quando seus amigos jogarem, zerarem ou platinarem algo, aparece aqui.":"");
  WidgetTheme.apply(c,v,new int[]{R.id.widget_label},new int[]{R.id.widget_line1},new int[]{R.id.widget_line2,R.id.widget_line3},new int[]{R.id.widget_empty},new int[0],0);SocialWidgets.bind(c,v,R.id.widget_root,"feed",23);AppWidgetManager.getInstance(c).updateAppWidget(ids,v);
 }
}
