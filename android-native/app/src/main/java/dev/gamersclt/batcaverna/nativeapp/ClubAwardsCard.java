package dev.gamersclt.batcaverna.nativeapp;

import android.content.Context;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import org.json.*;

/** Prêmios do Clube do mês no perfil: totais por tipo e os mais recentes. */
final class ClubAwardsCard {
 private ClubAwardsCard(){}
 interface Alive{boolean ok();}
 static final String[] KINDS={"top","first","platinum"};

 /** Busca e desenha os prêmios em {@code box}. {@code userId} nulo = a própria conta. */
 static void attach(Context c,LinearLayout box,String userId,Alive alive){
  box.removeAllViews();box.setVisibility(View.GONE);boolean mine=userId==null;
  new AccountRepository(c).clubAwards(userId,(rows,error)->{if(!alive.ok()||error!=null||rows==null)return;JSONObject data=rows.optJSONObject(0);if(data==null)return;render(c,box,data,mine);});
 }
 static int total(JSONObject data,String kind){JSONObject t=data==null?null:data.optJSONObject("totals");return t==null?0:Math.max(0,t.optInt(kind,0));}
 static void render(Context c,LinearLayout box,JSONObject data,boolean mine){
  box.removeAllViews();int sum=0;for(String k:KINDS)sum+=total(data,k);
  if(sum==0&&!mine){box.setVisibility(View.GONE);return;}
  box.setVisibility(View.VISIBLE);box.setBackground(ConceptUi.card(c,22));
  box.addView(AchievementHunt.eyebrow(c,"PRÊMIOS DO CLUBE DO MÊS"));
  if(sum==0){TextView t=ConceptUi.muted(c,"Zere os jogos do seu clube para ganhar prêmios.",13);t.setPadding(0,NativeSheet.dp(c,8),0,0);box.addView(t);return;}
  LinearLayout row=new LinearLayout(c);row.setOrientation(LinearLayout.HORIZONTAL);row.setPadding(0,NativeSheet.dp(c,10),0,NativeSheet.dp(c,6));
  for(int i=0;i<KINDS.length;i++){String k=KINDS[i];int n=total(data,k);LinearLayout cell=new LinearLayout(c);cell.setOrientation(LinearLayout.VERTICAL);cell.setGravity(Gravity.CENTER_HORIZONTAL);int p=NativeSheet.dp(c,8);cell.setPadding(p,p,p,p);cell.setBackground(AppStyle.shape(cell,n>0?NativeTheme.soft(c):NativeTheme.panelDark(c),14));cell.setAlpha(n>0?1f:.65f);
   TextView icon=NativeSheet.text(c,FriendClubs.awardIcon(k),20,NativeTheme.text(c));icon.setGravity(Gravity.CENTER);cell.addView(icon);
   TextView value=NativeSheet.text(c,String.valueOf(n),18,NativeTheme.text(c));value.setTypeface(null,Typeface.BOLD);value.setGravity(Gravity.CENTER);cell.addView(value);
   TextView label=NativeSheet.text(c,FriendClubs.awardLabel(k),11,NativeTheme.muted(c));label.setGravity(Gravity.CENTER);cell.addView(label);
   LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);if(i>0)lp.setMargins(NativeSheet.dp(c,8),0,0,0);row.addView(cell,lp);}
  box.addView(row);
  JSONArray items=data.optJSONArray("items");if(items!=null)for(int i=0;i<Math.min(5,items.length());i++){JSONObject a=items.optJSONObject(i);if(a==null)continue;String kind=a.optString("kind");JSONObject t=a.optJSONObject("titulo");int n=a.optInt("total",0);
   String what="top".equals(kind)?FriendClubs.plural(n,"jogo zerado","jogos zerados"):t==null?"":t.optString("nome");
   TextView line=NativeSheet.text(c,FriendClubs.awardIcon(kind)+"  "+FriendClubs.awardLabel(kind)+" · "+what+" · "+a.optString("club","Clube")+" · "+FriendClubs.monthLabel(a.optString("month")),12,NativeTheme.text(c));line.setPadding(0,NativeSheet.dp(c,6),0,0);box.addView(line);}
 }
}
