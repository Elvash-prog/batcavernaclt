package dev.gamersclt.batcaverna.nativeapp;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.app.Instrumentation;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.Test;
import static org.junit.Assert.*;
import android.view.View;
import android.widget.*;
import java.io.File;
import java.io.FileOutputStream;

/** Captures production components without authenticating or mutating account data. */
public final class MobileAppearanceTest {
 private Instrumentation getInstrumentation(){return InstrumentationRegistry.getInstrumentation();}
 @Test public void testLoginAndSharedControls() throws Exception {
  Intent intent=new Intent(getInstrumentation().getTargetContext(),MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
  Activity activity=getInstrumentation().startActivitySync(intent);
  try {
   getInstrumentation().waitForIdleSync();
   if(android.os.Build.VERSION.SDK_INT>=26){android.graphics.drawable.Drawable icon=activity.getDrawable(R.mipmap.ic_launcher);assertTrue(icon instanceof android.graphics.drawable.AdaptiveIconDrawable);android.graphics.drawable.Drawable background=((android.graphics.drawable.AdaptiveIconDrawable)icon).getBackground();assertTrue(background instanceof android.graphics.drawable.ColorDrawable);assertEquals(0,android.graphics.Color.alpha(((android.graphics.drawable.ColorDrawable)background).getColor()));}
   if(android.os.Build.VERSION.SDK_INT>=31){android.content.res.TypedArray splash=activity.obtainStyledAttributes(new int[]{android.R.attr.windowSplashScreenIconBackgroundColor,android.R.attr.windowSplashScreenAnimatedIcon});assertEquals(0,android.graphics.Color.alpha(splash.getColor(0,android.graphics.Color.WHITE)));assertNotNull(splash.getDrawable(1));splash.recycle();}
   android.graphics.Bitmap logo=android.graphics.BitmapFactory.decodeResource(activity.getResources(),R.drawable.app_icon);assertNotNull(logo);assertNotEquals(android.graphics.Color.WHITE,logo.getPixel(0,0));assertNotEquals(android.graphics.Color.WHITE,logo.getPixel(logo.getWidth()-1,logo.getHeight()-1));android.graphics.Bitmap displayedLogo=android.graphics.BitmapFactory.decodeResource(activity.getResources(),R.drawable.app_logo);assertNotNull(displayedLogo);assertTrue(logo.sameAs(displayedLogo));displayedLogo.recycle();logo.recycle();
   capture(activity,"login-android");
   final Button[] primary=new Button[1];
   getInstrumentation().runOnMainSync(()->{
    LinearLayout body=new LinearLayout(activity);body.setOrientation(LinearLayout.VERTICAL);body.setPadding(24,48,24,24);body.setBackgroundColor(NativeTheme.backgroundEnd(activity));
    TextView title=new TextView(activity);title.setText("Adicionar título");title.setTextColor(0xfff4f2ff);title.setTextSize(26);body.addView(title);
    EditText name=NativeSheet.input(activity,"Nome do título",160);name.setText("Black");body.addView(name);
    EditText hours=NativeSheet.input(activity,"Horas jogadas",20);hours.setText("2,5");body.addView(hours);
    Button save=new Button(activity);save.setText("Salvar alterações");AppStyle.button(save,true);body.addView(save);
    Button cancel=new Button(activity);cancel.setText("Cancelar");AppStyle.button(cancel,false);body.addView(cancel);
    activity.setContentView(body);primary[0]=save;
   });
   getInstrumentation().waitForIdleSync();
   assertTrue(primary[0].getHeight()>=Math.round(48*activity.getResources().getDisplayMetrics().density));
   final String previousFontAccount=SessionPreferences.get(activity).getString("user_id","");
   getInstrumentation().runOnMainSync(()->{
    SessionPreferences.get(activity).edit().putString("user_id","visual-font-preview").commit();
    LinearLayout body=(LinearLayout)((android.view.ViewGroup)activity.findViewById(android.R.id.content)).getChildAt(0);
    FontPreferences.controls(activity,body);FontPreferences.install(body);
    ((Spinner)body.findViewWithTag("interface-font")).setSelection(2);
   });
   getInstrumentation().waitForIdleSync();
   assertEquals(2,FontPreferences.index(activity));
   assertEquals(android.graphics.Typeface.create("serif",android.graphics.Typeface.NORMAL),primary[0].getTypeface());
   capture(activity,"controles-android");
   getInstrumentation().runOnMainSync(()->{FontPreferences.select(activity,0);if(previousFontAccount.isEmpty())SessionPreferences.get(activity).edit().remove("user_id").commit();else SessionPreferences.get(activity).edit().putString("user_id",previousFontAccount).commit();});
   final HomeView[] home=new HomeView[1];
   getInstrumentation().runOnMainSync(()->{home[0]=new HomeView(activity);activity.setContentView(home[0]);home[0].navigate(12);});
   getInstrumentation().waitForIdleSync();
   View retro=findDescription(home[0],"Retrô, selecionado"),libraryTab=findDescription(home[0],"Biblioteca, selecionado"),games=findDescription(home[0],"Jogos");
   assertNotNull(retro);assertNotNull(libraryTab);assertNotNull(games);assertTrue(retro.isSelected());assertTrue(libraryTab.isSelected());assertFalse(games.isSelected());
   for(String name:new String[]{"Início","Biblioteca, selecionado","Conquistas","Social","Perfil"}){View tab=findDescription(home[0],name);assertNotNull(name,tab);assertTrue(tab.getWidth()>=NativeSheet.dp(activity,48));}
   capture(activity,"navegacao-retro-android");
   getInstrumentation().runOnMainSync(()->{assertTrue(home[0].back());assertTrue(findDescription(home[0],"Início").isSelected());});
   getInstrumentation().runOnMainSync(()->{
    LinearLayout studio=new LinearLayout(activity);studio.setOrientation(LinearLayout.VERTICAL);studio.setPadding(32,24,32,24);studio.setBackgroundColor(NativeTheme.backgroundEnd(activity));studio.addView(NativeSheet.text(activity,"Seu perfil, seu enquadramento",23,0xfff4effb));
    android.graphics.Bitmap artwork=android.graphics.Bitmap.createBitmap(800,600,android.graphics.Bitmap.Config.ARGB_8888);android.graphics.Canvas canvas=new android.graphics.Canvas(artwork);android.graphics.Paint paint=new android.graphics.Paint();paint.setShader(new android.graphics.LinearGradient(0,0,800,600,new int[]{0xff34205e,0xff9e5f99,0xfff1c79a},null,android.graphics.Shader.TileMode.CLAMP));canvas.drawRect(0,0,800,600,paint);paint.setShader(null);paint.setColor(0x70ffffff);canvas.drawCircle(550,180,100,paint);paint.setColor(0xff201c38);canvas.drawRect(0,420,800,600,paint);
    studio.addView(NativeSheet.text(activity,"Capa",15,0xfff4effb));ProfileCoverView cover=new ProfileCoverView(activity,"");cover.setImageBitmap(artwork);cover.setBackground(AppStyle.shape(cover,0xff111722,14));cover.setClipToOutline(true);studio.addView(cover,new LinearLayout.LayoutParams(-1,NativeSheet.dp(activity,160)));ProfileImageControls.add(activity,studio,cover);cover.position(50,50,130);
    studio.addView(NativeSheet.text(activity,"Foto de perfil",15,0xfff4effb));ProfileCoverView avatar=new ProfileCoverView(activity,"");avatar.setImageBitmap(artwork);avatar.setBackground(AppStyle.shape(avatar,0xff111722,76));avatar.setClipToOutline(true);LinearLayout.LayoutParams ap=new LinearLayout.LayoutParams(NativeSheet.dp(activity,152),NativeSheet.dp(activity,152));ap.gravity=android.view.Gravity.CENTER_HORIZONTAL;studio.addView(avatar,ap);ProfileImageControls.add(activity,studio,avatar);avatar.position(65,35,150);Button save=new Button(activity);save.setText("Salvar imagem");AppStyle.button(save,true);studio.addView(save);activity.setContentView(studio);
   });
   getInstrumentation().waitForIdleSync();capture(activity,"perfil-enquadramento-android");
   final AccountDataView[] collection=new AccountDataView[1];
   getInstrumentation().runOnMainSync(()->{try{
    collection[0]=new AccountDataView(activity,false,0);activity.setContentView(collection[0]);org.json.JSONArray rows=new org.json.JSONArray("[{\"id\":\"1\",\"nome\":\"Pokémon Écarlate\",\"categoria\":\"jogos\",\"status\":\"📌 Backlog\",\"generos\":[\"RPG\",\"Ação\"],\"plataforma\":\"Switch • PC\",\"nota\":\"💎 Lenda (GOTY)\",\"horas\":12.5},{\"id\":\"2\",\"nome\":\"Celeste\",\"categoria\":\"jogos\",\"status\":\"📌 Backlog\",\"generos\":\"Plataforma • Ação\",\"plataforma\":\"PC\",\"nota\":\"⭐⭐⭐⭐½ Excelente\",\"horas\":20.5}]");
    java.lang.reflect.Field data=AccountDataView.class.getDeclaredField("all");data.setAccessible(true);data.set(collection[0],rows);java.lang.reflect.Field error=AccountDataView.class.getDeclaredField("loadError");error.setAccessible(true);error.set(collection[0],"");java.lang.reflect.Field steam=AccountDataView.class.getDeclaredField("currentSteam");steam.setAccessible(true);((View)steam.get(collection[0])).setVisibility(View.GONE);
    for(String method:new String[]{"rebuildFilters","render"}){java.lang.reflect.Method m=AccountDataView.class.getDeclaredMethod(method);m.setAccessible(true);m.invoke(collection[0]);}
    Button filters=findButton(collection[0],"Filtrar ▾");assertNotNull(filters);filters.performClick();
   }catch(Exception e){throw new AssertionError(e);}});
   getInstrumentation().waitForIdleSync();
   final AccountDataView[] mediaPreview=new AccountDataView[1];
   getInstrumentation().runOnMainSync(()->{mediaPreview[0]=new AccountDataView(activity,false,1);activity.setContentView(mediaPreview[0]);});
   // Finish the unauthenticated initial read before installing the synthetic data.
   final boolean[] previewLoading={true};long previewDeadline=android.os.SystemClock.uptimeMillis()+5000;
   while(previewLoading[0]&&android.os.SystemClock.uptimeMillis()<previewDeadline){
    getInstrumentation().waitForIdleSync();getInstrumentation().runOnMainSync(()->{try{java.lang.reflect.Field f=AccountDataView.class.getDeclaredField("loading");f.setAccessible(true);previewLoading[0]=f.getBoolean(mediaPreview[0]);}catch(Exception e){throw new AssertionError(e);}});
    if(previewLoading[0])Thread.sleep(20);
   }
   assertFalse("Initial preview read did not settle",previewLoading[0]);
   getInstrumentation().runOnMainSync(()->{try{
    AccountDataView stories=mediaPreview[0];
    org.json.JSONArray rows=new org.json.JSONArray("[{\"id\":\"preview-movie\",\"nome\":\"Uma aventura no cinema\",\"categoria\":\"filmes\",\"tipo\":\"filme\",\"status\":\"✅ Concluído\"},{\"id\":\"preview-series\",\"nome\":\"Histórias em capítulos\",\"categoria\":\"filmes\",\"tipo\":\"serie\",\"status\":\"▶️ Assistindo\"},{\"id\":\"preview-anime-one\",\"nome\":\"Uma jornada pelos céus\",\"categoria\":\"filmes\",\"tipo\":\"anime\",\"status\":\"▶️ Assistindo\"},{\"id\":\"preview-anime-two\",\"nome\":\"A próxima aventura\",\"categoria\":\"filmes\",\"tipo\":\"anime\",\"status\":\"⏳ Para Assistir\"}]");
    for(String name:new String[]{"all","loaded","loading","loadError"}){java.lang.reflect.Field f=AccountDataView.class.getDeclaredField(name);f.setAccessible(true);f.set(stories,name.equals("all")?rows:name.equals("loaded")?Boolean.TRUE:name.equals("loading")?Boolean.FALSE:"");}
    java.lang.reflect.Field feedback=AccountDataView.class.getDeclaredField("feedback");feedback.setAccessible(true);((LinearLayout)feedback.get(stories)).removeAllViews();
    for(String method:new String[]{"rebuildFilters","renderOverview","render"}){java.lang.reflect.Method m=AccountDataView.class.getDeclaredMethod(method);m.setAccessible(true);m.invoke(stories);}
    stories.findViewWithTag("library-type-tabs:4").performClick();stories.findViewWithTag("library-status-tabs:progress").performClick();
    assertTrue(stories.findViewWithTag("library-type-tabs:4").isSelected());assertTrue(stories.findViewWithTag("library-status-tabs:progress").isSelected());
    assertNotNull(stories.findViewWithTag("preview-anime-one"));assertNull(stories.findViewWithTag("preview-anime-two"));assertNull(stories.findViewWithTag("preview-movie"));
   }catch(Exception e){throw new AssertionError(e);}});
   getInstrumentation().waitForIdleSync();capture(activity,"biblioteca-filtros-android");
   final NativeSheet[] details=new NativeSheet[1];
   getInstrumentation().runOnMainSync(()->{try{
    org.json.JSONObject item=new org.json.JSONObject().put("id","1").put("updated_at","2026-11-09T12:00:00Z").put("nome","Phantom Blade Zero").put("ano",2026).put("categoria","jogos").put("status","📌 Backlog").put("plataforma","PC").put("horas",.9).put("conquistas",1.52);
    details[0]=TitleDetailsDialog.show(activity,item,false,(updated,deleted)->{throw new AssertionError("A prévia não deve salvar dados");});
   }catch(Exception e){throw new AssertionError(e);}});
   getInstrumentation().waitForIdleSync();
   View detailRoot=details[0].dialog.getWindow().getDecorView();
   TextView detailHours=detailRoot.findViewWithTag("title-value-horas");assertEquals("54 min",detailHours.getText().toString());
   View hourCard=detailRoot.findViewWithTag("title-edit-horas"),ratingCard=detailRoot.findViewWithTag("title-edit-nota");assertEquals(hourCard.getHeight(),ratingCard.getHeight());
   assertEquals(((View)detailRoot.findViewWithTag("title-action-horas")).getBottom(),((View)detailRoot.findViewWithTag("title-action-nota")).getBottom());
   assertNotNull(findButton(detailRoot,"Editar informações"));
   capture(detailRoot,"detalhes-jogo-android");
   getInstrumentation().runOnMainSync(()->details[0].dialog.dismiss());
   getInstrumentation().runOnMainSync(()->{try{
    FriendsDataView chat=new FriendsDataView(activity,true);chat.setBackgroundColor(NativeTheme.backgroundEnd(activity));activity.setContentView(chat);org.json.JSONArray messages=new org.json.JSONArray();for(int i=79;i>=0;i--)messages.put(new org.json.JSONObject().put("id","preview-"+i).put("remetente_id","friend-preview").put("texto",i==0?"Novidades para a próxima partida?":"Mensagem de exemplo "+i).put("created_at",String.format(java.util.Locale.ROOT,"2026-11-05T10:%02d:%02dZ",i/60,i%60)).put("lida",false));
    for(String name:new String[]{"activeId","activeName","records","opening"}){java.lang.reflect.Field field=FriendsDataView.class.getDeclaredField(name);field.setAccessible(true);field.set(chat,name.equals("activeId")?"friend-preview":name.equals("activeName")?"Luna":name.equals("records")?messages:true);}
    java.lang.reflect.Field heading=FriendsDataView.class.getDeclaredField("heading");heading.setAccessible(true);((TextView)heading.get(chat)).setText("Luna");java.lang.reflect.Method render=FriendsDataView.class.getDeclaredMethod("render");render.setAccessible(true);render.invoke(chat);java.lang.reflect.Field composer=FriendsDataView.class.getDeclaredField("composer");composer.setAccessible(true);((View)composer.get(chat)).setVisibility(View.VISIBLE);java.lang.reflect.Field draft=FriendsDataView.class.getDeclaredField("draft");draft.setAccessible(true);((EditText)draft.get(chat)).setText("Vamos jogar mais tarde?");java.lang.reflect.Field delivery=FriendsDataView.class.getDeclaredField("delivery");delivery.setAccessible(true);((ChatDeliveryStatus)delivery.get(chat)).failed();
   }catch(Exception e){throw new AssertionError(e);}});
   getInstrumentation().waitForIdleSync();capture(activity,"chat-envio-android");
   final ChatImageDraft[] imageDraft=new ChatImageDraft[1];
   getInstrumentation().runOnMainSync(()->{try{FriendsDataView chat=(FriendsDataView)((android.view.ViewGroup)activity.findViewById(android.R.id.content)).getChildAt(0);java.lang.reflect.Field field=FriendsDataView.class.getDeclaredField("imageDraft");field.setAccessible(true);imageDraft[0]=(ChatImageDraft)field.get(chat);android.graphics.Bitmap bitmap=android.graphics.Bitmap.createBitmap(640,360,android.graphics.Bitmap.Config.ARGB_8888);android.graphics.Canvas canvas=new android.graphics.Canvas(bitmap);android.graphics.Paint paint=new android.graphics.Paint();paint.setShader(new android.graphics.LinearGradient(0,0,640,360,new int[]{0xff174b70,0xff8e62ce,0xffedb986},null,android.graphics.Shader.TileMode.CLAMP));canvas.drawRect(0,0,640,360,paint);File file=new File(activity.getCacheDir(),"chat-preview.png");try(FileOutputStream out=new FileOutputStream(file)){bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG,100,out);}bitmap.recycle();imageDraft[0].select(android.net.Uri.fromFile(file));}catch(Exception e){throw new AssertionError(e);}});
   for(int i=0;i<30&&!imageDraft[0].ready();i++){Thread.sleep(100);getInstrumentation().waitForIdleSync();}assertTrue(imageDraft[0].ready());getInstrumentation().waitForIdleSync();capture(activity,"chat-imagem-android");
   getInstrumentation().runOnMainSync(()->{try{FriendsDataView friends=new FriendsDataView(activity,false,new NativePresence(activity));friends.setBackgroundColor(NativeTheme.backgroundEnd(activity));activity.setContentView(friends);org.json.JSONArray rows=new org.json.JSONArray("[{\"id\":\"friend-a\",\"nome\":\"Luna\",\"slug\":\"luna\"},{\"id\":\"friend-b\",\"nome\":\"Rafael\",\"slug\":\"rafael\"},{\"id\":\"friend-c\",\"nome\":\"Marina\",\"slug\":\"marina\"}]");org.json.JSONObject peers=new org.json.JSONObject();long now=System.currentTimeMillis();peers.put("friend-a",new org.json.JSONObject().put("metas",new org.json.JSONArray().put(new org.json.JSONObject().put("status","online").put("jogo","Hades").put("jogo_fonte","steam").put("online_at",now)).put(new org.json.JSONObject().put("status","online").put("jogo","Minecraft").put("jogo_fonte","pc").put("online_at",now))));peers.put("friend-b",new org.json.JSONObject().put("metas",new org.json.JSONArray().put(new org.json.JSONObject().put("status","ausente").put("jogo","Celeste").put("jogo_fonte","pc").put("online_at",now))));for(String name:new String[]{"records","friendPeers","friendsConnected"}){java.lang.reflect.Field field=FriendsDataView.class.getDeclaredField(name);field.setAccessible(true);field.set(friends,name.equals("records")?rows:name.equals("friendPeers")?peers:true);}java.lang.reflect.Method render=FriendsDataView.class.getDeclaredMethod("render");render.setAccessible(true);render.invoke(friends);assertTrue(((TextView)friends.findViewWithTag("friend-activity:friend-a")).getText().toString().contains("Minecraft"));assertTrue(((TextView)friends.findViewWithTag("friend-activity:friend-b")).getText().toString().contains("Ausente"));}catch(Exception e){throw new AssertionError(e);}});
   getInstrumentation().waitForIdleSync();capture(activity,"amigos-presenca-android");
   getInstrumentation().runOnMainSync(()->{try{
    org.json.JSONArray rows=new org.json.JSONArray();String[] names={"Hollow Knight","Frieren","Interestelar","The Last of Us"},types={"","Anime","Filme","Série"};for(int i=0;i<names.length;i++)rows.put(new org.json.JSONObject().put("id","resume-"+i).put("nome",names[i]).put("tipo",types[i]).put("categoria",i==0?"jogos":"filmes").put("status",i==0?"🎮 Em Progresso":"📺 Assistindo").put("horas",12.5).put("updated_at","2026-11-05T10:00:00Z"));
    ScrollView scroll=new ScrollView(activity);HomeResumeView view=new HomeResumeView(activity,rows,new HomeResumeView.Actions(){public void details(org.json.JSONObject item,Button button){}public void progress(org.json.JSONObject item,AccountRepository.Callback cb){try{cb.done(new org.json.JSONArray().put(new org.json.JSONObject().put("temporada",1).put("episodio",6)),null);}catch(Exception e){throw new AssertionError(e);}}public void episodes(org.json.JSONObject item,Runnable saved){saved.run();}public void status(org.json.JSONObject item,String status,AccountRepository.Callback cb){cb.done(new org.json.JSONArray(),"Falha simulada");}public void explore(String kind){}});view.setPadding(24,24,24,24);scroll.setBackgroundColor(NativeTheme.backgroundEnd(activity));scroll.addView(view);activity.setContentView(scroll);
   }catch(Exception e){throw new AssertionError(e);}});
   getInstrumentation().waitForIdleSync();capture(activity,"inicio-continuar-android");
   final TextView[] longCatalogTitle=new TextView[1];
   getInstrumentation().runOnMainSync(()->{try{ScrollView scroll=new ScrollView(activity);LinearLayout panel=new LinearLayout(activity);panel.setOrientation(LinearLayout.VERTICAL);panel.setPadding(24,24,24,24);panel.addView(NativeSheet.text(activity,"Escolha a edição",24,0xffeee8fa));panel.addView(NativeSheet.text(activity,"Confira ano, plataformas e sua biblioteca antes de adicionar.",14,0xffb4a6c7));String[] names={"Control","Control Ultimate Edition","Duna"},years={"2019","2020","2021"},states={"owned","new","variant"};for(int i=0;i<names.length;i++){org.json.JSONObject row=new org.json.JSONObject().put("name",names[i]).put("released",years[i]+"-01-01").put("platforms",new org.json.JSONArray().put(new org.json.JSONObject().put("platform",new org.json.JSONObject().put("name",i==1?"PlayStation 5":"PC (Microsoft Windows)"))));LinearLayout card=CatalogCard.result(activity,row,false,0,CatalogSelection.label(states[i]));panel.addView(card);assertFalse(((TextView)((LinearLayout)card.getChildAt(1)).getChildAt(0)).getText().toString().isEmpty());}org.json.JSONObject longItem=new org.json.JSONObject().put("name","Uma aventura com nome muito longo Ultimate Definitive Edition com todos os capítulos da coleção completa e pacote de expansão especial").put("released","2025-01-01");LinearLayout longCard=CatalogCard.result(activity,longItem,false,0,"Selecionar para adicionar");longCatalogTitle[0]=(TextView)((LinearLayout)longCard.getChildAt(1)).getChildAt(0);longCatalogTitle[0].setTextSize(22);panel.addView(longCard);scroll.setBackgroundColor(NativeTheme.backgroundEnd(activity));scroll.addView(panel);activity.setContentView(scroll);}catch(Exception e){throw new AssertionError(e);}});
   getInstrumentation().waitForIdleSync();getInstrumentation().runOnMainSync(()->{assertTrue(longCatalogTitle[0].getLineCount()>3);assertEquals(0,longCatalogTitle[0].getLayout().getEllipsisCount(longCatalogTitle[0].getLineCount()-1));});capture(activity,"catalogo-edicoes-android");
   final StatisticsView[] statistics=new StatisticsView[1];
   getInstrumentation().runOnMainSync(()->{try{org.json.JSONArray months=new org.json.JSONArray();for(int i=1;i<=12;i++)months.put(new org.json.JSONObject().put("mes",String.format(java.util.Locale.ROOT,"2026-%02d",i)).put("jogos",i==10?1:0).put("midias",i==11?1:0));org.json.JSONObject data=new org.json.JSONObject().put("total",6).put("concluidos",3).put("horas",30.5).put("sem_data",1).put("jogos",4).put("filmes",1).put("series",0).put("animes",1).put("months",months);statistics[0]=new StatisticsView(activity,data,()->{},()->{});statistics[0].setPadding(24,24,24,24);ScrollView scroll=new ScrollView(activity);scroll.setBackgroundColor(NativeTheme.backgroundEnd(activity));scroll.addView(statistics[0]);activity.setContentView(scroll);statistics[0].findViewWithTag("statistics-month-2026-11").performClick();assertTrue(((TextView)statistics[0].findViewWithTag("statistics-month-detail")).getText().toString().contains("novembro de 2026"));}catch(Exception e){throw new AssertionError(e);}});
   getInstrumentation().waitForIdleSync();capture(statistics[0],"estatisticas-android");
   final SettingsMenu[] settingsMenu=new SettingsMenu[1];final int[] chosenSetting={-1};
   getInstrumentation().runOnMainSync(()->{settingsMenu[0]=new SettingsMenu(activity,tab->chosenSetting[0]=tab);settingsMenu[0].setPadding(24,24,24,24);ScrollView scroll=new ScrollView(activity);scroll.setBackgroundColor(NativeTheme.backgroundEnd(activity));scroll.addView(settingsMenu[0]);activity.setContentView(scroll);EditText query=settingsMenu[0].findViewWithTag("settings-menu-search");query.setText("SENHA");assertEquals(View.VISIBLE,settingsMenu[0].findViewWithTag("settings-category-0").getVisibility());assertEquals(View.GONE,settingsMenu[0].findViewWithTag("settings-category-1").getVisibility());settingsMenu[0].findViewWithTag("settings-category-0").performClick();assertEquals(0,chosenSetting[0]);query.setText("");});
   getInstrumentation().waitForIdleSync();capture(settingsMenu[0],"configuracoes-android");
   org.json.JSONObject feedEvent=new org.json.JSONObject().put("id","42").put("user_id","friend").put("created_at","2026-11-09T12:00:00Z").put("meta",new org.json.JSONObject().put("acao","recommend")).put("title",new org.json.JSONObject().put("nome","Prince of Persia: The Lost Crown").put("plataforma","PC").put("ano",2024)).put("author",new org.json.JSONObject().put("nome","Amigo da BatCaverna")).put("like_count",3);
   final GameFeedView[] feedPreview={null};
   getInstrumentation().runOnMainSync(()->{feedPreview[0]=new GameFeedView(activity,(action,data,cb)->{if(action.equals("list"))cb.done(new org.json.JSONArray().put(feedEvent),null);else try{cb.done(new org.json.JSONArray().put(new org.json.JSONObject().put("liked",true).put("like_count",4).put("my_reaction","🔥").put("reactions",new org.json.JSONObject().put("❤️",3).put("🔥",1))),null);}catch(org.json.JSONException e){throw new AssertionError(e);}});activity.setContentView(feedPreview[0]);});
   getInstrumentation().waitForIdleSync();assertNotNull(findDescribed(feedPreview[0],"Reagir com ❤️, 3"));View fire=findDescribed(feedPreview[0],"Reagir com 🔥");assertNotNull(fire);getInstrumentation().runOnMainSync(fire::performClick);getInstrumentation().waitForIdleSync();View fireOn=findDescribed(feedPreview[0],"Reagir com 🔥, 1, ativado");assertNotNull(fireOn);assertEquals("🔥 1",((TextView)fireOn).getText().toString());capture(activity,"feed-amigos-android");

   final ListsView[] listsView=new ListsView[1];
   getInstrumentation().runOnMainSync(()->{try{org.json.JSONArray rows=new org.json.JSONArray("[{\"id\":\"list-a\",\"nome\":\"Fim de semana\",\"mine\":true,\"count\":4},{\"id\":\"list-b\",\"nome\":\"Histórias para compartilhar\",\"owner_name\":\"Luna\",\"compartilhada\":true,\"count\":2}]");listsView[0]=new ListsView(activity,rows,"",0,new ListsView.Actions(){public void open(org.json.JSONObject row){}public void create(){}public void filter(String q,int s){}});listsView[0].setPadding(24,24,24,24);ScrollView scroll=new ScrollView(activity);scroll.setBackgroundColor(NativeTheme.backgroundEnd(activity));scroll.addView(listsView[0]);activity.setContentView(scroll);EditText query=listsView[0].findViewWithTag("lists-search");query.setText("LUNA");assertNull(listsView[0].findViewWithTag("list-card-list-a"));assertNotNull(listsView[0].findViewWithTag("list-card-list-b"));query.setText("");}catch(Exception e){throw new AssertionError(e);}});
   getInstrumentation().waitForIdleSync();capture(listsView[0],"listas-android");
   final CatalogAddDialog[] catalogDraft=new CatalogAddDialog[1];
   getInstrumentation().runOnMainSync(()->{try{org.json.JSONArray selected=new org.json.JSONArray("[{\"nome\":\"Control Ultimate Edition\",\"ano\":\"2020\"},{\"nome\":\"Hollow Knight\",\"ano\":\"2017\"}]");catalogDraft[0]=new CatalogAddDialog(activity,false,0,selected,()->{},false);assertTrue(catalogDraft[0].sheet.footer.findViewWithTag("catalog-save").isEnabled());assertTrue(((TextView)catalogDraft[0].sheet.footer.findViewWithTag("catalog-selection-count")).getText().toString().contains("2 selecionado"));}catch(Exception e){throw new AssertionError(e);}});
   getInstrumentation().waitForIdleSync();capture(catalogDraft[0].sheet.dialog.getWindow().getDecorView(),"adicionar-titulos-android");
   getInstrumentation().runOnMainSync(()->catalogDraft[0].sheet.dialog.dismiss());
   final int previousTheme=NativeTheme.index(activity);final ItemEditorDialog[] editorPreview=new ItemEditorDialog[1];
   getInstrumentation().runOnMainSync(()->{try{NativeTheme.select(activity,java.util.Arrays.asList(NativeTheme.KEYS).indexOf("claro"));activity.setTheme(R.style.AppThemeLight);org.json.JSONObject item=new org.json.JSONObject().put("id","1").put("nome","Lords of the Fallen").put("status","🎮 Em Progresso").put("horas",2.441666666).put("conquistas",10.39);editorPreview[0]=new ItemEditorDialog(activity,item,false,(r,d)->{},()->{});assertEquals("2.44",((EditText)editorPreview[0].sheet.body.findViewWithTag("editor-field-horas")).getText().toString());assertNotNull(editorPreview[0].sheet.body.findViewWithTag("editor-catalog-search"));}catch(Exception e){throw new AssertionError(e);}});
   getInstrumentation().waitForIdleSync();capture(editorPreview[0].sheet.dialog.getWindow().getDecorView(),"editor-claro-android");
   final CatalogRefreshDialog[] refreshPreview=new CatalogRefreshDialog[1];
   getInstrumentation().runOnMainSync(()->{try{editorPreview[0].sheet.dialog.dismiss();refreshPreview[0]=new CatalogRefreshDialog(activity,new org.json.JSONObject().put("nome","Hades"),false,(data,replace,cover)->{},()->{},new CatalogRefreshDialog.Source(){public void search(String q,boolean m,int t,AccountRepository.Callback cb){try{cb.done(new org.json.JSONArray().put(new org.json.JSONObject().put("name","Hades").put("released","2020-09-17")),null);}catch(Exception e){throw new AssertionError(e);}}public void details(org.json.JSONObject row,boolean m,int t,AccountRepository.Callback cb){try{cb.done(new org.json.JSONArray().put(new org.json.JSONObject(row.toString()).put("ano","2020").put("generos",new org.json.JSONArray().put("Ação").put("Roguelike")).put("tempo_est",22)),null);}catch(Exception e){throw new AssertionError(e);}}});}catch(Exception e){throw new AssertionError(e);}});
   getInstrumentation().waitForIdleSync();getInstrumentation().runOnMainSync(()->refreshPreview[0].sheet.body.findViewWithTag("refresh-search").performClick());getInstrumentation().waitForIdleSync();
   getInstrumentation().runOnMainSync(()->refreshPreview[0].sheet.body.findViewWithTag("refresh-result-0").performClick());getInstrumentation().waitForIdleSync();
   capture(refreshPreview[0].reviewSheet.dialog.getWindow().getDecorView(),"catalogo-revisao-claro-android");
   getInstrumentation().runOnMainSync(()->{refreshPreview[0].reviewSheet.dialog.dismiss();refreshPreview[0].sheet.dialog.dismiss();NativeTheme.select(activity,previousTheme);});
   // Widgets da tela inicial sobre um papel de parede, com capas sintéticas (sem rede).
   final ScrollView[] widgetWall=new ScrollView[1];
   getInstrumentation().runOnMainSync(()->{try{
    float d=activity.getResources().getDisplayMetrics().density;int w=Math.round(340*d);
    LinearLayout wall=new LinearLayout(activity);wall.setOrientation(LinearLayout.VERTICAL);wall.setPadding(Math.round(10*d),Math.round(16*d),Math.round(10*d),Math.round(16*d));
    wall.setBackground(new android.graphics.drawable.GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.TL_BR,new int[]{0xff8e8ee6,0xff5b4fc4,0xff3a1f6e}));
    org.json.JSONObject social=new org.json.JSONObject("{\"now_playing\":{\"nome\":\"Split Fiction\",\"status\":\"🎮 Em Progresso\",\"horas\":5.93,\"last_played\":\"2026-12-15T12:00:00Z\"},\"club\":{\"nome\":\"CoDeN\",\"month\":\"2026-12\",\"open\":false,\"winner\":{\"nome\":\"Resident Evil 4\"},\"progress\":[{\"has\":true,\"status\":\"Zerado\"},{\"has\":true,\"status\":\"Jogando\"}]},\"friends\":[{\"author\":\"Léo\",\"title\":\"Grand Theft Auto VI\",\"status\":\"🎮 Em Progresso\",\"meta\":{\"acao\":\"started\"}},{\"author\":\"Bia\",\"title\":\"The Evil Within\",\"status\":\"✅ Zerado\",\"meta\":{\"acao\":\"finished\"}},{\"author\":\"Rafa\",\"title\":\"Celeste\",\"status\":\"🏆 100% (Platina)\",\"meta\":{\"acao\":\"atualizou\"}}]}");
    java.util.Calendar today=java.util.Calendar.getInstance();
    android.widget.RemoteViews[] views={
     NowPlayingWidget.view(activity,0,SocialWidgets.nowPlaying(social,System.currentTimeMillis()),fakeCover(0xffd94f8a,0xff2a6fd1)),
     ClubWidget.view(activity,0,SocialWidgets.club(social,today),fakeCover(0xff3b2a1e,0xffb3261e)),
     FriendsWidget.view(activity,0,social,SocialWidgets.friendTiles(social,FriendsWidget.TILES),item->fakeCover(0xff2f8f6b,0xff1b2a5e)),
     RhythmWidget.view(activity,0,new org.json.JSONObject("{\"year\":2026,\"finished\":25,\"goal\":15,\"week_hours\":1.3,\"queue\":[\"Ghostwire: Tokyo\",\"Hi-Fi RUSH\"]}"),"preview"),
     ChallengeWidget.view(activity,0,ChallengeWidget.lines(new org.json.JSONArray("[{\"status\":\"active\",\"role\":\"creator\",\"kind\":\"finish\",\"target\":4,\"me\":1,\"friend\":2,\"label\":\"zerar 4 jogos em 14 dias\",\"friend_profile\":{\"nome\":\"Ana\"},\"ends_at\":\"2099-01-01T00:00:00Z\"}]"),System.currentTimeMillis()))};
    int[] heights={130,130,170,170,170};
    for(int i=0;i<views.length;i++){View v=views[i].apply(activity,wall);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(w,Math.round(heights[i]*d));lp.bottomMargin=Math.round(14*d);wall.addView(v,lp);}
    widgetWall[0]=new ScrollView(activity);widgetWall[0].addView(wall);activity.setContentView(widgetWall[0]);
   }catch(Exception e){throw new AssertionError(e);}});
   getInstrumentation().waitForIdleSync();capture(((android.view.ViewGroup)widgetWall[0]).getChildAt(0),"widgets-android");
   // Perfil do amigo: topo com o jogo atual, números e últimos zerados.
   final LinearLayout[] friendPanel=new LinearLayout[1];
   getInstrumentation().runOnMainSync(()->{try{
    org.json.JSONObject profile=new org.json.JSONObject().put("nome","Luna").put("slug","luna").put("status_personalizado","online").put("bio","Caçadora de platinas e fã de metroidvania.");
    org.json.JSONArray library=new org.json.JSONArray("[{\"nome\":\"Hollow Knight: Silksong\",\"categoria\":\"jogos\",\"status\":\"🎮 Em Progresso\",\"horas\":12,\"updated_at\":\"2026-12-14T00:00:00Z\"},{\"nome\":\"Celeste\",\"categoria\":\"jogos\",\"status\":\"🏆 100% (Platina)\",\"data\":\"2026-11-20\",\"horas\":20},{\"nome\":\"Hades\",\"categoria\":\"jogos\",\"status\":\"✅ Zerado\",\"data\":\"2026-10-02\",\"horas\":31},{\"nome\":\"Duna\",\"categoria\":\"filmes\",\"status\":\"✅ Assistido\"}]");
    friendPanel[0]=new LinearLayout(activity);friendPanel[0].setOrientation(LinearLayout.VERTICAL);friendPanel[0].setPadding(32,32,32,32);
    FriendProfileHero.render(activity,friendPanel[0],profile,library,"preview-friend");
    ScrollView scroll=new ScrollView(activity);scroll.setBackgroundColor(NativeTheme.backgroundEnd(activity));scroll.addView(friendPanel[0]);activity.setContentView(scroll);
    assertNotNull(findDescribed(friendPanel[0],"Celeste, platinou"));
   }catch(Exception e){throw new AssertionError(e);}});
   getInstrumentation().waitForIdleSync();capture(friendPanel[0],"perfil-amigo-android");
   MobileArtworkLoader.previewOffline=true;
   final org.json.JSONArray conceptGames=new org.json.JSONArray("[{\"id\":\"c1\",\"nome\":\"Hollow Knight: Silksong\",\"categoria\":\"jogos\",\"status\":\"🎮 Jogando\",\"horas\":12,\"conquistas\":71,\"plataforma\":\"💻 PC\"},{\"id\":\"c2\",\"nome\":\"Celeste\",\"categoria\":\"jogos\",\"status\":\"🎮 Em Progresso\",\"conquistas\":75.6},{\"id\":\"c3\",\"nome\":\"Hades II\",\"categoria\":\"jogos\",\"status\":\"🎮 Em Progresso\",\"conquistas\":45},{\"id\":\"c4\",\"nome\":\"Elden Ring\",\"categoria\":\"jogos\",\"status\":\"✅ Zerado\",\"conquistas\":100},{\"id\":\"c5\",\"nome\":\"Dave the Diver\",\"categoria\":\"jogos\",\"status\":\"🎮 Em Progresso\",\"horas\":4,\"conquistas\":88},{\"id\":\"c6\",\"nome\":\"Balatro\",\"categoria\":\"jogos\",\"status\":\"🎮 Em Progresso\",\"conquistas\":22}]");
   final LinearLayout[] conceptHome=new LinearLayout[1];
   getInstrumentation().runOnMainSync(()->{conceptHome[0]=new LinearLayout(activity);conceptHome[0].setOrientation(LinearLayout.VERTICAL);conceptHome[0].setPadding(36,24,36,36);ScrollView scroll=new ScrollView(activity);scroll.setBackgroundColor(NativeTheme.backgroundEnd(activity));scroll.addView(conceptHome[0]);activity.setContentView(scroll);});
   getInstrumentation().waitForIdleSync();android.util.Log.i("BatVisual","conceito: base");
   getInstrumentation().runOnMainSync(()->{try{conceptHome[0].addView(new DashboardBanner(activity,new org.json.JSONObject().put("nome","Gamer Clássico"),()->{}));}catch(Exception e){throw new AssertionError(e);}});
   getInstrumentation().waitForIdleSync();android.util.Log.i("BatVisual","conceito: cabeçalho");
   final org.json.JSONObject conceptHero=HomeHero.pick(conceptGames);
   getInstrumentation().runOnMainSync(()->conceptHome[0].addView(HomeHero.create(activity,conceptHero,()->{},()->{})));
   getInstrumentation().waitForIdleSync();android.util.Log.i("BatVisual","conceito: destaque");
   getInstrumentation().runOnMainSync(()->conceptHome[0].addView(HomeContinue.strip(activity,HomeContinue.games(conceptGames,conceptHero,8),g->{},()->{})));
   getInstrumentation().waitForIdleSync();android.util.Log.i("BatVisual","conceito: capas");
   getInstrumentation().runOnMainSync(()->{PlayRhythm.Progress goal=new PlayRhythm.Progress();goal.year=2027;goal.done=14;goal.finishGoal=40;goal.finishPct=35;conceptHome[0].addView(HomeContinue.goal(activity,goal));});
   getInstrumentation().waitForIdleSync();android.util.Log.i("BatVisual","conceito: meta");
   getInstrumentation().waitForIdleSync();capture(activity,"inicio-conceito-android");
   getInstrumentation().runOnMainSync(()->{AchievementsView view=new AchievementsView(activity,conceptGames);view.setBackgroundColor(NativeTheme.backgroundEnd(activity));activity.setContentView(view);});
   getInstrumentation().waitForIdleSync();capture(activity,"conquistas-android");
   getInstrumentation().runOnMainSync(()->{try{org.json.JSONObject me=new org.json.JSONObject().put("nome","Gamer Clássico").put("slug","gamerclassico").put("status_personalizado","online").put("bio","Caçador de platinas e fã de metroidvania.").put("jogos_destaque",new org.json.JSONArray().put("Hollow Knight: Silksong").put("Celeste").put("Elden Ring")).put("conquistas_destaque",new org.json.JSONArray().put("0"));NativeProfileView view=new NativeProfileView(activity,me,conceptGames);view.setBackground(NativeTheme.background(activity));activity.setContentView(view);}catch(Exception e){throw new AssertionError(e);}});
   getInstrumentation().waitForIdleSync();capture(activity,"perfil-android");
   getInstrumentation().runOnMainSync(()->{SessionPreferences.get(activity).edit().putBoolean("authenticated",false).apply();HomeView nav=new HomeView(activity);activity.setContentView(nav);nav.navigate(14);});
   getInstrumentation().waitForIdleSync();capture(activity,"abas-android");












  } finally { getInstrumentation().runOnMainSync(activity::finish); }
 }
 /** Capa falsa em degradê, para as capturas não dependerem da rede. */
 private static Bitmap fakeCover(int top,int bottom){Bitmap b=Bitmap.createBitmap(300,400,Bitmap.Config.ARGB_8888);android.graphics.Canvas x=new android.graphics.Canvas(b);android.graphics.Paint p=new android.graphics.Paint();p.setShader(new android.graphics.LinearGradient(0,0,300,400,top,bottom,android.graphics.Shader.TileMode.CLAMP));x.drawRect(0,0,300,400,p);p.setShader(null);p.setColor(0x55ffffff);x.drawCircle(220,110,70,p);return b;}
 private View findDescribed(View view,String label){if(label.contentEquals(String.valueOf(view.getContentDescription())))return view;if(view instanceof android.view.ViewGroup){android.view.ViewGroup group=(android.view.ViewGroup)view;for(int i=0;i<group.getChildCount();i++){View found=findDescribed(group.getChildAt(i),label);if(found!=null)return found;}}return null;}
 Button findButton(View view,String label){if(view instanceof Button&&label.contentEquals(((Button)view).getText()))return (Button)view;if(view instanceof android.view.ViewGroup){android.view.ViewGroup group=(android.view.ViewGroup)view;for(int i=0;i<group.getChildCount();i++){Button found=findButton(group.getChildAt(i),label);if(found!=null)return found;}}return null;}
 private View findDescription(View view,String description){
  CharSequence label=view.getContentDescription();
  if(description.contentEquals(label==null?"":label)||view.isSelected()&&(description+", selecionado").contentEquals(label==null?"":label))return view;
  if(view instanceof android.view.ViewGroup){android.view.ViewGroup group=(android.view.ViewGroup)view;for(int i=0;i<group.getChildCount();i++){View found=findDescription(group.getChildAt(i),description);if(found!=null)return found;}}
  return null;
 }
 private void capture(Activity activity,String name) throws Exception {capture(activity.findViewById(android.R.id.content),name);}
 private void capture(View content,String name) throws Exception {
  android.util.Log.i("BatVisual","capturando "+name+" "+content.getWidth()+"x"+content.getHeight());
  // Capture the app view itself; emulator launcher/system dialogs are separate windows.
  final Bitmap[] pixels=new Bitmap[1];
  getInstrumentation().runOnMainSync(()->{
   pixels[0]=Bitmap.createBitmap(content.getWidth(),content.getHeight(),Bitmap.Config.ARGB_8888);
   content.draw(new android.graphics.Canvas(pixels[0]));
  });
  Bitmap image=pixels[0];assertNotNull(image);
  File directory=new File(getInstrumentation().getTargetContext().getFilesDir(),"mobile-previews");assertTrue(directory.isDirectory()||directory.mkdirs());
  try(FileOutputStream out=new FileOutputStream(new File(directory,name+".png"))){assertTrue(image.compress(Bitmap.CompressFormat.PNG,100,out));}finally{image.recycle();}
 }
}
