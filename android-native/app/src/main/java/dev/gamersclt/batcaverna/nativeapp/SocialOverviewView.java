package dev.gamersclt.batcaverna.nativeapp;
import android.content.Context;
import android.graphics.Typeface;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;
/** Social › Resumo (repaginada 3.0): quem está online, o clube do mês e a atividade recente dos amigos. */
final class SocialOverviewView extends ScrollView {
 /** Amigo online pronto para a faixa "Online agora". */
 static final class Online {String id="",name="",activity="";JSONObject profile;}
 private static final int[] AVATAR_COLORS={0xff1e3a8a,0xff831843,0xff7c2d12,0xff14532d,0xff4c1d95,0xff0f766e};

 /** Amigos com presença visível agora, na ordem da lista; ignora quem está invisível ou sem sessão. */
 static List<Online> online(JSONArray friends,JSONObject peers,long now){
  List<Online> out=new ArrayList<>();if(friends==null||peers==null)return out;
  for(int i=0;i<friends.length();i++){JSONObject f=friends.optJSONObject(i);if(f==null||f.optBoolean("unavailable")||"invisivel".equals(f.optString("status_personalizado")))continue;
   JSONObject peer=peers.optJSONObject(f.optString("id"));JSONObject meta=peer==null?null:PeerActivity.current(peer.optJSONArray("metas"),now);
   if(meta==null||"invisivel".equals(meta.optString("status")))continue;
   Online o=new Online();o.id=f.optString("id");o.name=f.optString("nome","Amigo");o.activity=PeerActivity.label(meta);o.profile=f;out.add(o);}
  return out;
 }
 static String initial(String name){String n=name==null?"":name.trim();return n.isEmpty()?"?":n.substring(0,n.offsetByCodePoints(0,1)).toUpperCase(java.util.Locale.ROOT);}
 static int avatarColor(String id){return AVATAR_COLORS[Math.abs((id==null?0:id.hashCode())%AVATAR_COLORS.length)];}

 private final LinearLayout root,onlineStrip;private final TextView onlineTitle,onlineEmpty;private final LinearLayout clubHost,activityHost;
 private final NativePresence presence;private final Runnable openFeed,openFriends;private JSONArray friends;private JSONObject peers=new JSONObject();private boolean listening;
 private final NativePresence.Listener listener=(value,connected)->{peers=value==null?new JSONObject():value;paintOnline();};

 SocialOverviewView(Context c,NativePresence presence,Runnable openFeed,Runnable openFriends){
  super(c);this.presence=presence;this.openFeed=openFeed;this.openFriends=openFriends;setFillViewport(true);
  root=new LinearLayout(c);root.setOrientation(LinearLayout.VERTICAL);int p=dp(16);root.setPadding(p,dp(4),p,dp(24));addView(root,new LayoutParams(-1,-2));
  onlineTitle=AchievementHunt.eyebrow(c,"ONLINE AGORA");root.addView(onlineTitle);
  HorizontalScrollView scroll=new HorizontalScrollView(c);scroll.setHorizontalScrollBarEnabled(false);onlineStrip=new LinearLayout(c);onlineStrip.setPadding(0,dp(8),0,dp(8));scroll.addView(onlineStrip);root.addView(scroll);
  onlineEmpty=NativeSheet.text(c,"Carregando amigos…",13,NativeTheme.muted(c));onlineStrip.addView(onlineEmpty);
  clubHost=new LinearLayout(c);clubHost.setOrientation(LinearLayout.VERTICAL);root.addView(clubHost);
  TextView heading=NativeSheet.text(c,"Atividade",18,NativeTheme.text(c));heading.setTypeface(null,Typeface.BOLD);heading.setPadding(0,dp(14),0,dp(4));root.addView(heading);
  activityHost=new LinearLayout(c);activityHost.setOrientation(LinearLayout.VERTICAL);root.addView(activityHost);
  activityHost.addView(NativeSheet.text(c,"Carregando atividade…",13,NativeTheme.muted(c)));
  JSONObject cached=SocialWidgets.cached(c);if(cached!=null)paintSocial(cached);
  AccountRepository repo=new AccountRepository(c);
  repo.friends(0,(rows,error)->{if(getParent()==null)return;friends=error==null?rows:new JSONArray();paintOnline();});
  repo.widgetSocial((rows,error)->{if(getParent()==null)return;JSONObject s=rows==null?null:rows.optJSONObject(0);if(error==null&&s!=null)paintSocial(s);else if(cached==null)paintSocial(new JSONObject());});
 }
 void setForeground(boolean active){if(presence==null)return;if(active&&!listening){listening=true;presence.listen(listener);}else if(!active&&listening){listening=false;presence.remove(listener);}}
 @Override protected void onDetachedFromWindow(){setForeground(false);super.onDetachedFromWindow();}

 private void paintOnline(){
  Context c=getContext();if(friends==null)return;List<Online> list=online(friends,peers,System.currentTimeMillis());
  onlineTitle.setText("ONLINE AGORA · "+list.size());onlineStrip.removeAllViews();
  if(list.isEmpty()){TextView t=NativeSheet.text(c,friends.length()==0?"Adicione amigos para ver quem está jogando.":"Nenhum amigo online agora.",13,NativeTheme.muted(c));if(friends.length()==0){t.setOnClickListener(v->openFriends.run());t.setTextColor(NativeTheme.accent(c));}onlineStrip.addView(t);return;}
  for(Online o:list){LinearLayout cell=new LinearLayout(c);cell.setOrientation(LinearLayout.VERTICAL);cell.setGravity(Gravity.CENTER_HORIZONTAL);cell.setPadding(0,0,dp(12),0);
   TextView avatar=new TextView(c);avatar.setText(initial(o.name));avatar.setGravity(Gravity.CENTER);avatar.setTextSize(20);avatar.setTypeface(null,Typeface.BOLD);avatar.setTextColor(0xfff4f6fb);
   android.graphics.drawable.GradientDrawable bg=new android.graphics.drawable.GradientDrawable();bg.setShape(android.graphics.drawable.GradientDrawable.OVAL);bg.setColor(avatarColor(o.id));bg.setStroke(dp(3),0xff4ade80);avatar.setBackground(bg);
   cell.addView(avatar,new LinearLayout.LayoutParams(dp(56),dp(56)));
   TextView name=NativeSheet.text(c,o.name,12,NativeTheme.text(c));name.setSingleLine(true);name.setEllipsize(TextUtils.TruncateAt.END);name.setGravity(Gravity.CENTER);name.setPadding(0,dp(4),0,0);cell.addView(name,new LinearLayout.LayoutParams(dp(68),-2));
   TextView act=NativeSheet.text(c,o.activity,10,NativeTheme.muted(c));act.setSingleLine(true);act.setEllipsize(TextUtils.TruncateAt.END);act.setGravity(Gravity.CENTER);cell.addView(act,new LinearLayout.LayoutParams(dp(68),-2));
   cell.setContentDescription(o.name+", "+o.activity);final JSONObject profile=o.profile;cell.setOnClickListener(v->new FriendProfileSheet(getContext(),profile));onlineStrip.addView(cell);}
 }
 private void paintSocial(JSONObject s){
  Context c=getContext();clubHost.removeAllViews();activityHost.removeAllViews();
  SocialWidgets.Line club=SocialWidgets.club(s,java.util.Calendar.getInstance());LinearLayout card=AchievementHunt.panel(c);
  int accent=NativeTheme.accent(c);card.setBackground(AppStyle.surface(card,NativeTheme.blend(NativeTheme.panelDark(c),accent,.22f),20));
  card.addView(AchievementHunt.eyebrow(c,club.label));TextView title=NativeSheet.text(c,club.title,18,NativeTheme.text(c));title.setTypeface(null,Typeface.BOLD);title.setPadding(0,dp(4),0,dp(2));card.addView(title);
  String detail=club.detail+(club.extra.isEmpty()?"":" · "+club.extra);card.addView(NativeSheet.text(c,detail,13,NativeTheme.muted(c)));
  if(club.percent>=0){ProgressBar bar=new ProgressBar(c,null,android.R.attr.progressBarStyleHorizontal);bar.setMax(100);bar.setProgress(club.percent);LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(-1,dp(6));bp.setMargins(0,dp(10),0,0);card.addView(bar,bp);}
  card.setContentDescription(club.label+". "+club.title+". "+detail);card.setOnClickListener(v->FriendClubs.showAll(getContext(),""));clubHost.addView(card);
  List<SocialWidgets.Friend> tiles=SocialWidgets.friendTiles(s,6);
  if(tiles.isEmpty()){TextView t=NativeSheet.text(c,"Nenhuma atividade recente dos amigos.",13,NativeTheme.muted(c));activityHost.addView(t);}
  for(SocialWidgets.Friend f:tiles){LinearLayout row=new LinearLayout(c);row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(dp(12),dp(10),dp(12),dp(10));row.setBackground(AppStyle.surface(row,NativeTheme.panelDark(c),16));
   TextView avatar=new TextView(c);avatar.setText(initial(f.who));avatar.setGravity(Gravity.CENTER);avatar.setTextColor(0xfff4f6fb);avatar.setTypeface(null,Typeface.BOLD);
   android.graphics.drawable.GradientDrawable bg=new android.graphics.drawable.GradientDrawable();bg.setShape(android.graphics.drawable.GradientDrawable.OVAL);bg.setColor(avatarColor(f.who));avatar.setBackground(bg);row.addView(avatar,new LinearLayout.LayoutParams(dp(36),dp(36)));
   LinearLayout text=new LinearLayout(c);text.setOrientation(LinearLayout.VERTICAL);text.setPadding(dp(12),0,0,0);
   TextView line=NativeSheet.text(c,f.who+" "+f.verb+" "+f.game,14,NativeTheme.text(c));line.setMaxLines(2);line.setEllipsize(TextUtils.TruncateAt.END);text.addView(line);
   row.addView(text,new LinearLayout.LayoutParams(0,-2,1));TextView icon=NativeSheet.text(c,f.icon,18,NativeTheme.text(c));row.addView(icon);
   row.setContentDescription(f.who+" "+f.verb+" "+f.game);row.setOnClickListener(v->openFeed.run());
   LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,dp(4),0,dp(4));activityHost.addView(row,lp);}
  if(!tiles.isEmpty()){Button all=new Button(c);all.setText("Ver feed completo");all.setAllCaps(false);AppStyle.button(all,false);all.setOnClickListener(v->openFeed.run());LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(48));lp.setMargins(0,dp(8),0,0);activityHost.addView(all,lp);}
 }
 private int dp(int v){return NativeSheet.dp(getContext(),v);}
}
