package dev.gamersclt.batcaverna.nativeapp;
import android.annotation.TargetApi;
import android.app.PendingIntent;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.Icon;
import android.os.Build;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;
import org.json.JSONObject;
/** Bloco das configurações rápidas: mostra o jogo atual e abre os detalhes dele com um toque. */
@TargetApi(24)
public final class GameTileService extends TileService {
 private static final long STALE=15*60*1000L;
 /** Texto do bloco: {título, subtítulo, ativo ("1") ou não ("0")}. */
 static String[] text(JSONObject social){
  JSONObject g=social==null?null:social.optJSONObject("now_playing");String name=g==null?"":g.optString("nome","").trim();
  if(name.isEmpty()||"null".equals(name))return new String[]{"Jogo atual","Nada em andamento","0"};
  return new String[]{name,"Jogando agora","1"};
 }
 /** Pede ao sistema para redesenhar o bloco (quando os dados sociais mudam). */
 static void update(Context c){if(Build.VERSION.SDK_INT<24)return;try{TileService.requestListeningState(c,new ComponentName(c,GameTileService.class));}catch(RuntimeException ignored){}}
 @Override public void onStartListening(){
  super.onStartListening();draw();
  Context app=getApplicationContext();boolean signed=!SessionPreferences.get(app).getString("user_id","").isEmpty();
  if(signed&&System.currentTimeMillis()-SocialWidgets.cachedAt(app)>STALE)SocialWidgets.fetch(app,null);
 }
 private void draw(){
  Tile t=getQsTile();if(t==null)return;boolean signed=!SessionPreferences.get(this).getString("user_id","").isEmpty();
  String[] x=signed?text(SocialWidgets.cached(this)):new String[]{"Caverna dos CLTs","Entre para ver seu jogo","0"};
  t.setLabel(x[0]);if(Build.VERSION.SDK_INT>=29)t.setSubtitle(x[1]);else t.setContentDescription(x[0]+", "+x[1]);
  t.setIcon(Icon.createWithResource(this,R.drawable.shortcut_play));t.setState("1".equals(x[2])?Tile.STATE_ACTIVE:Tile.STATE_INACTIVE);t.updateTile();
 }
 @Override public void onClick(){
  super.onClick();Intent open=AppShortcuts.intent(this,"playing");
  if(Build.VERSION.SDK_INT>=34)startActivityAndCollapse(PendingIntent.getActivity(this,31,open,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE));
  else startActivityAndCollapseLegacy(open);
 }
 @SuppressWarnings("deprecation") @android.annotation.SuppressLint("StartActivityAndCollapseDeprecated") private void startActivityAndCollapseLegacy(Intent open){startActivityAndCollapse(open);}
}
