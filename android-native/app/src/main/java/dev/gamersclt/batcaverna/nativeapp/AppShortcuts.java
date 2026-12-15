package dev.gamersclt.batcaverna.nativeapp;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ShortcutInfo;
import android.content.pm.ShortcutManager;
import android.graphics.drawable.Icon;
import android.os.Build;
import java.util.ArrayList;
import java.util.List;
/** Atalhos ao segurar o ícone do app: registrar jogo, jogo atual, feed dos amigos e desafios.
 *  São dinâmicos (não XML) porque o pacote muda entre as versões de teste e a oficial. */
final class AppShortcuts {
 private AppShortcuts(){}
 static final String[][] ITEMS={
  {"add","Registrar jogo","Registrar um jogo","shortcut_add"},
  {"playing","Jogando agora","Abrir o jogo atual","shortcut_play"},
  {"feed","Feed dos amigos","Ver o feed dos amigos","shortcut_feed"},
  {"challenges","Desafios","Ver seus desafios","shortcut_duel"}};
 static Intent intent(Context c,String route){return new Intent(c,MainActivity.class).setAction(Intent.ACTION_VIEW).setFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP).putExtra("widget_route",route);}
 private static int icon(String name){switch(name){case "shortcut_add":return R.drawable.shortcut_add;case "shortcut_play":return R.drawable.shortcut_play;case "shortcut_feed":return R.drawable.shortcut_feed;default:return R.drawable.shortcut_duel;}}
 /** Publica os atalhos (só a partir do Android 7.1). Com sessão encerrada, remove-os. */
 static void publish(Context c,boolean signedIn){
  if(Build.VERSION.SDK_INT<25)return;
  try{ShortcutManager m=c.getSystemService(ShortcutManager.class);if(m==null)return;
   if(!signedIn){m.removeAllDynamicShortcuts();return;}
   List<ShortcutInfo> list=new ArrayList<>();int rank=0;
   for(String[] x:ITEMS)list.add(new ShortcutInfo.Builder(c,"bc_"+x[0]).setShortLabel(x[1]).setLongLabel(x[2]).setIcon(Icon.createWithResource(c,icon(x[3]))).setIntent(intent(c,x[0])).setRank(rank++).build());
   m.setDynamicShortcuts(list);
  }catch(RuntimeException ignored){}
 }
 static void used(Context c,String route){if(Build.VERSION.SDK_INT<25||route==null)return;try{ShortcutManager m=c.getSystemService(ShortcutManager.class);if(m!=null)m.reportShortcutUsed("bc_"+route);}catch(RuntimeException ignored){}}
}
