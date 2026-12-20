package dev.gamersclt.batcaverna.nativeapp;
import android.content.Context;
import android.widget.*;
/** Conversas privadas com amigos. As conversas em grupo saíram do app: o Clube do mês é o espaço do grupo. */
final class ChatHubView extends LinearLayout {
 private final FriendsDataView conversations;private boolean active;private final TextView liveState;
 ChatHubView(Context c){super(c);setOrientation(VERTICAL);liveState=NativeSheet.text(c,"◌ Atualização automática",10,0xffe5b675);liveState.setPadding(dp(18),dp(4),dp(18),dp(3));addView(liveState);FrameLayout stage=new FrameLayout(c);addView(stage,new LayoutParams(-1,0,1));conversations=new FriendsDataView(c,true);stage.addView(conversations);}
 void openNotification(boolean isGroup,String id){if(isGroup||id==null||id.isEmpty())return;conversations.openNotification(id);}
 void realtimeConnection(boolean ready){liveState.setText(ready?"● Ao vivo":"◌ Atualização automática");liveState.setTextColor(NativeTheme.textColor(liveState.getContext(),ready?0xff7ce2b0:0xffe5b675));conversations.realtimeConnection(ready);}
 void realtimeEvent(String table,String type,String id){conversations.realtimeEvent(table,type,id);}
 void unread(org.json.JSONObject counts){conversations.unread(counts.optJSONObject("private"));}
 void setForeground(boolean value){active=value;conversations.setForeground(value);}
 boolean back(){return conversations.back();}
 private int dp(int n){return NativeSheet.dp(getContext(),n);}
}
