package dev.gamersclt.batcaverna.nativeapp;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import java.util.*;
import org.json.*;

/** Topo do perfil do amigo no estilo dos widgets: capa do jogo atual desfocada, números e últimos zerados. */
final class FriendProfileHero {
 private FriendProfileHero(){}
 private static final java.util.concurrent.ExecutorService IO=java.util.concurrent.Executors.newSingleThreadExecutor();

 private static String stage(JSONObject x){try{return FriendClubs.stage(new JSONObject().put("has",true).put("status",x.optString("status")));}catch(JSONException e){return "";}}
 private static boolean game(JSONObject x){return x!=null&&"jogos".equals(x.optString("categoria"));}
 /** Jogo em andamento mais recente (pela última atualização). */
 static JSONObject nowPlaying(JSONArray lib){
  JSONObject best=null;
  for(int i=0;lib!=null&&i<lib.length();i++){JSONObject x=lib.optJSONObject(i);if(!game(x)||!"playing".equals(stage(x)))continue;
   if(best==null||x.optString("updated_at").compareTo(best.optString("updated_at"))>0)best=x;}
  return best;
 }
 /** Zerados e platinados, do mais recente (data de conclusão) ao mais antigo. */
 static List<JSONObject> recentDone(JSONArray lib,int max){
  List<JSONObject> out=new ArrayList<>();
  for(int i=0;lib!=null&&i<lib.length();i++){JSONObject x=lib.optJSONObject(i);if(!game(x))continue;String s=stage(x);if(s.equals("finished")||s.equals("platinum"))out.add(x);}
  Collections.sort(out,(a,b)->{String da=a.isNull("data")?"":a.optString("data"),db=b.isNull("data")?"":b.optString("data");int c=db.compareTo(da);return c!=0?c:b.optString("updated_at").compareTo(a.optString("updated_at"));});
  return out.size()>max?new ArrayList<>(out.subList(0,max)):out;
 }
 /** {jogos, zerados (inclui platinas), platinas, horas, filmes/séries}. */
 static long[] stats(JSONArray lib){
  long games=0,done=0,plat=0,media=0;double hours=0;
  for(int i=0;lib!=null&&i<lib.length();i++){JSONObject x=lib.optJSONObject(i);if(x==null)continue;if(!game(x)){media++;continue;}games++;double h=x.optDouble("horas",0);if(!Double.isNaN(h)&&h>0)hours+=h;String s=stage(x);if(s.equals("finished")||s.equals("platinum"))done++;if(s.equals("platinum"))plat++;}
  return new long[]{games,done,plat,Math.round(hours),media};
 }

 static void render(Context c,LinearLayout panel,JSONObject profile,JSONArray library,String friend){
  JSONObject now=nowPlaying(library);String banner=profile.isNull("banner_url")?"":profile.optString("banner_url","");boolean art=now!=null||!banner.isEmpty();
  WidgetTheme.Colors k=art?WidgetTheme.media(c):WidgetTheme.colors(c);
  int widthDp=Math.round(c.getResources().getDisplayMetrics().widthPixels/c.getResources().getDisplayMetrics().density)-32,heightDp=now!=null?236:208;
  // Fundo: degradê do tema; a capa desfocada (ou o banner) entra quando carregar.
  FrameLayout hero=new FrameLayout(c);ImageView bg=new ImageView(c);bg.setScaleType(ImageView.ScaleType.FIT_XY);bg.setImageBitmap(WidgetArt.themed(c,widthDp,heightDp,WidgetTheme.colors(c)));hero.addView(bg,new FrameLayout.LayoutParams(-1,-1));
  if(now==null&&!banner.isEmpty()){ImageView b=new ImageView(c);b.setScaleType(ImageView.ScaleType.CENTER_CROP);b.setClipToOutline(true);b.setBackground(round(c,0x00000000,22));hero.addView(b,new FrameLayout.LayoutParams(-1,-1));AccountImageLoader.load(b,banner);
   View scrim=new View(c);GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,new int[]{0x330b0a12,0xd90b0a12});g.setCornerRadius(NativeSheet.dp(c,22));scrim.setBackground(g);hero.addView(scrim,new FrameLayout.LayoutParams(-1,-1));}
  if(now!=null){String src=now.optString("capa"),appid=now.optString("steam_appid");Handler main=new Handler(Looper.getMainLooper());
   if(!(SensitiveCover.marked(now)&&!SensitiveCover.allowed(c)))IO.execute(()->{Bitmap cover=AccountImageLoader.widgetCover(c,src,appid);if(cover==null)return;Bitmap art2=WidgetArt.media(c,widthDp,heightDp,cover,WidgetTheme.media(c));main.post(()->bg.setImageBitmap(art2));});
   else bg.setImageBitmap(WidgetArt.media(c,widthDp,heightDp,WidgetArt.placeholder(c,40,60,0,ThemeTone.of(c,0xff1e1a2e)),WidgetTheme.media(c)));}
  LinearLayout content=new LinearLayout(c);content.setOrientation(LinearLayout.VERTICAL);content.setGravity(Gravity.BOTTOM);int pad=NativeSheet.dp(c,18);content.setPadding(pad,pad,pad,pad);hero.addView(content,new FrameLayout.LayoutParams(-1,-1));
  LinearLayout row=new LinearLayout(c);row.setGravity(Gravity.CENTER_VERTICAL);content.addView(row);
  ImageView avatar=new ImageView(c);avatar.setImageResource(R.drawable.app_logo);avatar.setScaleType(ImageView.ScaleType.CENTER_CROP);GradientDrawable ring=new GradientDrawable();ring.setShape(GradientDrawable.OVAL);ring.setColor(ThemeTone.of(c,0xff322642));ring.setStroke(NativeSheet.dp(c,2),k.accent);avatar.setBackground(ring);avatar.setClipToOutline(true);int a=NativeSheet.dp(c,72);int ap=NativeSheet.dp(c,2);avatar.setPadding(ap,ap,ap,ap);row.addView(avatar,new LinearLayout.LayoutParams(a,a));AccountImageLoader.load(avatar,profile.optString("avatar_url"));
  LinearLayout names=new LinearLayout(c);names.setOrientation(LinearLayout.VERTICAL);names.setPadding(NativeSheet.dp(c,14),0,NativeSheet.dp(c,8),0);row.addView(names,new LinearLayout.LayoutParams(0,-2,1f));
  TextView name=plain(c,profile.optString("nome"),24,k.title);name.setTypeface(null,Typeface.BOLD);name.setMaxLines(2);names.addView(name);
  if(!profile.optString("slug").isEmpty())names.addView(plain(c,"@"+profile.optString("slug"),12,k.muted));
  int status=ProfileStatus.index(profile.optString("status_personalizado"));TextView st=plain(c,ProfileStatus.LABELS[status],13,ProfileStatus.COLORS[status]);st.setPadding(0,NativeSheet.dp(c,4),0,0);names.addView(st);
  if(now!=null){ImageView cover=new ImageView(c);cover.setScaleType(ImageView.ScaleType.CENTER_CROP);cover.setBackground(round(c,0x33ffffff,12));cover.setClipToOutline(true);row.addView(cover,new LinearLayout.LayoutParams(NativeSheet.dp(c,66),NativeSheet.dp(c,92)));MobileArtworkLoader.load(cover,now,false,SessionPreferences.get(c).getBoolean(MobileCoverPolicy.preferenceKey(false),false));
   TextView pill=plain(c,"Jogando agora · "+now.optString("nome"),12,k.title);pill.setTypeface(null,Typeface.BOLD);pill.setSingleLine(true);pill.setEllipsize(android.text.TextUtils.TruncateAt.END);int px=NativeSheet.dp(c,12),py=NativeSheet.dp(c,6);pill.setPadding(px,py,px,py);pill.setBackground(round(c,0x40000000|(k.accent&0xffffff),999));
   LinearLayout.LayoutParams pl=new LinearLayout.LayoutParams(-2,-2);pl.topMargin=NativeSheet.dp(c,14);content.addView(pill,pl);}
  hero.setClipToOutline(true);hero.setBackground(round(c,ThemeTone.of(c,0xff1e1a2e),22));panel.addView(hero,new LinearLayout.LayoutParams(-1,NativeSheet.dp(c,heightDp)));
  if(!profile.isNull("bio")&&!profile.optString("bio").trim().isEmpty()){TextView bio=I18n.skip(NativeSheet.text(c,profile.optString("bio"),14,0xffc0b4d2));bio.setPadding(NativeSheet.dp(c,4),NativeSheet.dp(c,12),NativeSheet.dp(c,4),0);panel.addView(bio);}
  // Números em quadros iguais.
  long[] s=stats(library);LinearLayout tiles=new LinearLayout(c);tiles.setPadding(0,NativeSheet.dp(c,12),0,0);
  String[][] values={{String.valueOf(s[0]),"jogos"},{String.valueOf(s[1]),"zerados"},{String.valueOf(s[2]),"platinas"},{s[3]+" h","jogadas"}};
  for(int i=0;i<values.length;i++){LinearLayout t=new LinearLayout(c);t.setOrientation(LinearLayout.VERTICAL);t.setGravity(Gravity.CENTER);int tp=NativeSheet.dp(c,10);t.setPadding(tp/2,tp,tp/2,tp);t.setBackground(round(c,NativeTheme.blend(NativeTheme.panel(c),NativeTheme.accent(c),.08f),14));
   TextView v=NativeSheet.text(c,values[i][0],20,i==2?0xfff5d77a:0xfff3effa);v.setTypeface(null,Typeface.BOLD);v.setGravity(Gravity.CENTER);v.setSingleLine(true);t.addView(v);TextView l=NativeSheet.text(c,values[i][1],11,0xffb2a9c1);l.setGravity(Gravity.CENTER);t.addView(l);
   LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1f);if(i>0)lp.leftMargin=NativeSheet.dp(c,8);tiles.addView(t,lp);}
  panel.addView(tiles);
  if(s[4]>0){TextView m=NativeSheet.text(c,s[4]+(s[4]==1?" filme, série ou anime":" filmes, séries e animes"),12,0xffb2a9c1);m.setPadding(NativeSheet.dp(c,4),NativeSheet.dp(c,8),0,0);panel.addView(m);}
  // Ações lado a lado.
  LinearLayout actions=new LinearLayout(c);actions.setPadding(0,NativeSheet.dp(c,10),0,0);String nm=profile.optString("nome");
  Button challenge=action(c,"Desafiar",v->FriendChallenges.create(c,friend,nm),true);challenge.setTag("friend-challenge");AppStyle.icon(challenge,ActionIcon.TROPHY,NativeTheme.onAccent(c));actions.addView(challenge,weight(c,false));
  Button compare=action(c,"Comparar",v->PlayRhythm.compare(c,friend,nm),false);compare.setTag("friend-compare");actions.addView(compare,weight(c,true));
  panel.addView(actions);
  if(Retrospective.available(System.currentTimeMillis())){Button retro=action(c,"Ver retrospectiva do ano",v->Retrospective.showFriend(c,friend,nm),false);retro.setTag("friend-retrospective");LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(-1,-2);rp.topMargin=NativeSheet.dp(c,8);panel.addView(retro,rp);}
  // Últimos zerados e platinas.
  List<JSONObject> done=recentDone(library,10);
  if(!done.isEmpty()){TextView h=NativeSheet.text(c,"Últimos zerados e platinas",18,0xfff3effa);h.setTypeface(null,Typeface.BOLD);h.setPadding(0,NativeSheet.dp(c,18),0,NativeSheet.dp(c,8));panel.addView(h);
   HorizontalScrollView scroll=new HorizontalScrollView(c);scroll.setHorizontalScrollBarEnabled(false);LinearLayout list=new LinearLayout(c);scroll.addView(list);panel.addView(scroll);int w=NativeSheet.dp(c,96);
   for(JSONObject x:done){boolean plat="platinum".equals(stage(x));LinearLayout item=new LinearLayout(c);item.setOrientation(LinearLayout.VERTICAL);item.setContentDescription(x.optString("nome")+(plat?", platinou":", zerou"));
    ImageView img=new ImageView(c);img.setScaleType(ImageView.ScaleType.CENTER_CROP);img.setBackground(round(c,NativeTheme.blend(NativeTheme.panel(c),NativeTheme.accent(c),.25f),12));img.setClipToOutline(true);item.addView(img,new LinearLayout.LayoutParams(w,w*3/2));MobileArtworkLoader.load(img,x,false,SessionPreferences.get(c).getBoolean(MobileCoverPolicy.preferenceKey(false),false));
    TextView n=NativeSheet.text(c,x.optString("nome"),13,0xfff3effa);n.setTypeface(null,Typeface.BOLD);n.setSingleLine(true);n.setEllipsize(android.text.TextUtils.TruncateAt.END);item.addView(n,new LinearLayout.LayoutParams(w,-2));
    item.addView(NativeSheet.text(c,plat?"Platina":"Zerado",11,plat?0xfff5d77a:0xff6ee7a8));
    item.setClickable(true);item.setFocusable(true);item.setOnClickListener(v->TitleDetailsDialog.show(c,x,false,(u,d)->{}));
    LinearLayout.LayoutParams ip=new LinearLayout.LayoutParams(-2,-2);ip.rightMargin=NativeSheet.dp(c,12);list.addView(item,ip);}
  }
 }
 private static TextView plain(Context c,String value,int size,int color){TextView t=new TextView(c);t.setText(value);t.setTextSize(size);t.setTextColor(color);t.setIncludeFontPadding(false);return t;}
 private static GradientDrawable round(Context c,int color,int radiusDp){GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(NativeSheet.dp(c,radiusDp));return g;}
 private static Button action(Context c,String label,View.OnClickListener click,boolean primary){Button b=new Button(c);b.setText(label);b.setAllCaps(false);b.setSingleLine(true);AppStyle.button(b,primary);b.setOnClickListener(click);return b;}
 private static LinearLayout.LayoutParams weight(Context c,boolean gap){LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1f);if(gap)lp.leftMargin=NativeSheet.dp(c,8);return lp;}
}
