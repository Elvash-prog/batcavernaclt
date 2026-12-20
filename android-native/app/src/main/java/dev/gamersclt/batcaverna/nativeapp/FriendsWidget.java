package dev.gamersclt.batcaverna.nativeapp;
import android.appwidget.AppWidgetManager;
import android.content.Context;
import android.graphics.Bitmap;
import android.view.View;
import android.widget.RemoteViews;
import java.util.List;
import org.json.JSONObject;

/** Widget "Amigos jogando": até três capas lado a lado com quem jogou, zerou ou platinou. */
public final class FriendsWidget extends SocialWidgets.Base {
 static final int TILES=3;
 private static final int[] TILE={R.id.widget_tile1,R.id.widget_tile2,R.id.widget_tile3},COVER={R.id.widget_tile1_cover,R.id.widget_tile2_cover,R.id.widget_tile3_cover},
  BADGE={R.id.widget_tile1_badge,R.id.widget_tile2_badge,R.id.widget_tile3_badge},NAME={R.id.widget_tile1_name,R.id.widget_tile2_name,R.id.widget_tile3_name},ACTION={R.id.widget_tile1_action,R.id.widget_tile2_action,R.id.widget_tile3_action};
 static void draw(Context c){
  int[] ids=SocialWidgets.ids(c,FriendsWidget.class);if(ids.length==0)return;AppWidgetManager manager=AppWidgetManager.getInstance(c);
  JSONObject s=SocialWidgets.cached(c);List<SocialWidgets.Friend> rows=s==null?java.util.Collections.emptyList():SocialWidgets.friendTiles(s,TILES);
  for(int id:ids)manager.updateAppWidget(id,view(c,id,s,rows,item->SocialWidgets.coverOf(c,item)));
 }
 interface Covers {Bitmap of(JSONObject item);}
 /** Monta o widget (também usado pelas capturas de tela do CI). */
 static RemoteViews view(Context c,int id,JSONObject s,List<SocialWidgets.Friend> rows,Covers covers){
  WidgetTheme.Colors k=WidgetTheme.colors(c);
   int[] size=WidgetArt.size(c,id,320,170);RemoteViews v=new RemoteViews(c.getPackageName(),R.layout.widget_friends);
   v.setImageViewBitmap(R.id.widget_bg_image,WidgetArt.themed(c,size[0],size[1],k));
   // Capas no tamanho do quadro: largura dividida em 3 e a altura que sobra sem cabeçalho e legenda.
   int tileW=Math.max(48,(size[0]-28-16)/TILES),tileH=Math.max(48,size[1]-28-28-10-34);
   for(int i=0;i<TILES;i++){
    if(i>=rows.size()){v.setViewVisibility(TILE[i],rows.isEmpty()?View.GONE:View.INVISIBLE);continue;}
    SocialWidgets.Friend f=rows.get(i);v.setViewVisibility(TILE[i],View.VISIBLE);
    Bitmap b=covers.of(f.item);
    v.setImageViewBitmap(COVER[i],b!=null?WidgetArt.cover(c,b,tileW,tileH,14):WidgetArt.placeholder(c,tileW,tileH,14,k.dark?0x33ffffff:0x1a000000));
    v.setTextViewText(BADGE[i],f.icon);v.setTextViewText(NAME[i],f.who);v.setTextViewText(ACTION[i],I18n.t(f.verb+" "+f.game));
    v.setContentDescription(TILE[i],f.who+" "+f.verb+" "+f.game);
    v.setTextColor(NAME[i],k.title);v.setTextColor(ACTION[i],k.muted);
   }
   v.setViewVisibility(R.id.widget_tiles,rows.isEmpty()?View.GONE:View.VISIBLE);
   SocialWidgets.text(v,R.id.widget_empty,s==null?SocialWidgets.signedOut(c):rows.isEmpty()?"Quando seus amigos jogarem, zerarem ou platinarem algo, aparece aqui.":"");
   if(!rows.isEmpty()||s!=null)v.setViewVisibility(R.id.widget_empty,rows.isEmpty()?View.VISIBLE:View.GONE);
   WidgetTheme.apply(k,v,new int[]{R.id.widget_label},new int[0],new int[0],new int[]{R.id.widget_hint,R.id.widget_empty},new int[0],0);
   SocialWidgets.bind(c,v,R.id.widget_root,"feed",23);return v;
   }
}
