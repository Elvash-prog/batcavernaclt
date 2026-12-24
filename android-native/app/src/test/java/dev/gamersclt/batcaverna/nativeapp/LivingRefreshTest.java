package dev.gamersclt.batcaverna.nativeapp;
import android.app.*;
import android.content.Context;
import android.view.*;
import android.widget.*;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowDialog;
import static org.junit.Assert.*;
/** 2.3.0: temas vivos, login novo, primeira abertura, layout dos cards e apoio pelo Ko-fi. */
@RunWith(RobolectricTestRunner.class) @Config(sdk={23,35},manifest=Config.NONE)
public class LivingRefreshTest {
 @Before public void clean(){Context c=RuntimeEnvironment.getApplication();SessionPreferences.get(c).edit().clear().apply();}

 @Test public void everyThemeHasALandscapeThatCanBeTurnedOff(){
  Context c=RuntimeEnvironment.getApplication();
  for(int i=0;i<NativeTheme.KEYS.length;i++){NativeTheme.select(c,i);ThemeScene scene=(ThemeScene)NativeTheme.background(c);assertNotNull(NativeTheme.KEYS[i],scene.motif());
   scene.setBounds(0,0,720,1520);android.graphics.Bitmap bitmap=android.graphics.Bitmap.createBitmap(72,152,android.graphics.Bitmap.Config.ARGB_8888);android.graphics.Canvas canvas=new android.graphics.Canvas(bitmap);canvas.scale(.1f,.1f);scene.draw(canvas);}
  assertEquals("cave",ThemeScene.motif("batcaverna"));assertEquals("waves",ThemeScene.motif("oceano"));assertEquals("pines",ThemeScene.motif("floresta"));assertEquals("cave",ThemeScene.motif("desconhecido"));
  SessionPreferences.get(c).edit().putBoolean(ThemeScene.PREF,false).apply();assertFalse(NativeTheme.background(c) instanceof ThemeScene);
 }

 @Test public void cardLayoutPresetsColumnsAndPartsArePersisted(){
  Context c=RuntimeEnvironment.getApplication();
  assertEquals(0,CardLayout.columnsChoice(c));assertEquals(3,CardLayout.columns(c,3));for(String part:CardLayout.PARTS)assertTrue(CardLayout.shows(c,part));
  CardLayout.applyPreset(c,2);assertEquals(4,CardLayout.columns(c,2));assertFalse(CardLayout.shows(c,CardLayout.SHOW_TITLE));assertTrue(CardLayout.shows(c,CardLayout.SHOW_STATUS));assertEquals(2,CardLayout.currentPreset(c));
  SessionPreferences.get(c).edit().putBoolean(CardLayout.SHOW_TITLE,true).apply();assertEquals(-1,CardLayout.currentPreset(c));
  CardLayout.reset(c);assertEquals(0,CardLayout.columnsChoice(c));assertTrue(CardLayout.shows(c,CardLayout.SHOW_TITLE));
  SessionPreferences.get(c).edit().putInt(CardLayout.COLUMNS,9).apply();assertEquals(0,CardLayout.columnsChoice(c));
  assertTrue(CardLayout.isLayoutKey(CardLayout.COLUMNS));assertFalse(CardLayout.isLayoutKey("compact"));
 }

 @Test public void cardLayoutSheetUpdatesThePreviewLive(){
  Activity a=Robolectric.buildActivity(Activity.class).setup().get();CardLayout.show(a);Dialog dialog=ShadowDialog.getLatestDialog();View root=dialog.getWindow().getDecorView();
  root.findViewWithTag("card-layout-columns-2").performClick();assertEquals(2,CardLayout.columnsChoice(a));
  ViewGroup preview=root.findViewWithTag("card-layout-preview");assertEquals(2,((ViewGroup)preview.getChildAt(0)).getChildCount());
  root.findViewWithTag("card-layout-preset-0").performClick();assertEquals(0,CardLayout.currentPreset(a));
  root.findViewWithTag("card-layout-format-0-landscape").performClick();assertFalse(SessionPreferences.get(a).getBoolean(MobileCoverPolicy.preferenceKey(false),true));
  ((Switch)root.findViewWithTag("card-layout-show-"+CardLayout.SHOW_META)).setChecked(false);org.robolectric.shadows.ShadowLooper.idleMainLooper();assertFalse(CardLayout.shows(a,CardLayout.SHOW_META));
  root.findViewWithTag("card-layout-reset").performClick();assertEquals(0,CardLayout.columnsChoice(a));assertTrue(CardLayout.shows(a,CardLayout.SHOW_META));
  dialog.dismiss();a.finish();
 }

 @Test public void settingsOfferKofiAndCardLayoutInsteadOfTheUnusedCompactSwitch(){
  Activity a=Robolectric.buildActivity(Activity.class).setup().get();SettingsMenu menu=new SettingsMenu(a,tab->{});
  View kofi=menu.findViewWithTag("settings-kofi");assertNotNull(kofi);assertEquals(1,menu.indexOfChild(kofi));
  assertTrue(kofi.performClick());android.content.Intent opened=Shadows.shadowOf(a).getNextStartedActivity();assertNotNull(opened);assertEquals(android.content.Intent.ACTION_VIEW,opened.getAction());assertEquals("https://ko-fi.com/elvash",opened.getDataString());
  assertNull(menu.findViewWithTag("settings-quick-compact"));assertNotNull(menu.findViewWithTag("settings-quick-cards"));
  EditText search=menu.findViewWithTag("settings-menu-search");search.setText("colunas");assertEquals(View.GONE,kofi.getVisibility());assertEquals(View.VISIBLE,menu.findViewWithTag("settings-category-1").getVisibility());search.setText("");assertEquals(View.VISIBLE,kofi.getVisibility());
  a.finish();
 }

 @Test public void loginOpensRegistrationAndReturnsToSignIn(){
  Activity a=Robolectric.buildActivity(Activity.class).setup().get();LoginView login=new LoginView(a);a.setContentView(login);
  assertTrue(login.findViewWithTag("login-hero") instanceof LoginHero);assertNull(findDescription(login,"NOME DO PERFIL"));assertNotNull(findDescription(login,"SENHA"));
  login.findViewWithTag("login-create").performClick();assertNotNull(findDescription(login,"NOME DO PERFIL"));assertNotNull(findDescription(login,"CONFIRMAR SENHA"));
  assertTrue(login.back());assertNotNull(login.findViewWithTag("login-create"));assertFalse(login.back());
  View eye=findDescription(login,"Mostrar senha");assertTrue(eye.performClick());assertNull(((EditText)findDescription(login,"SENHA")).getTransformationMethod());assertNotNull(findDescription(login,"Ocultar senha"));
  a.finish();
 }

 @Test public void confirmationCodeIsAStepOfTheLoginScreen(){
  Activity a=Robolectric.buildActivity(Activity.class).setup().get();LoginView login=new LoginView(a);a.setContentView(login);
  login.showCode("pessoa@example.com","pessoa","senha-de-teste",true,true);
  assertEquals("pessoa@example.com",((TextView)login.findViewWithTag("login-code-email")).getText().toString());
  EditText code=login.findViewWithTag("login-code");assertNotNull(code);assertFalse("espera um minuto para reenviar",login.findViewWithTag("login-code-resend").isEnabled());
  code.setText("123");code.onEditorAction(android.view.inputmethod.EditorInfo.IME_ACTION_DONE);assertEquals("Digite o código completo.",((TextView)login.findViewWithTag("login-feedback")).getText().toString());
  assertTrue(login.back());assertEquals("pessoa",((EditText)findDescription(login,"USUÁRIO")).getText().toString());assertNull(login.findViewWithTag("login-code"));
  login.showCode("pessoa@example.com","pessoa","senha-de-teste",true,false);assertTrue(login.findViewWithTag("login-code-resend").isEnabled());
  a.finish();
 }

 @Test public void firstRunShowsOnceAndCanBeSkipped(){
  Activity a=Robolectric.buildActivity(Activity.class).setup().get();android.provider.Settings.Global.putFloat(a.getContentResolver(),android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,0f);a.setContentView(new FrameLayout(a));
  assertTrue(FirstRunView.needed(a));FirstRunView.showIfNeeded(a);View overlay=a.getWindow().getDecorView().findViewWithTag("first-run");assertNotNull(overlay);
  FirstRunView.showIfNeeded(a);assertEquals(overlay,a.getWindow().getDecorView().findViewWithTag("first-run"));
  overlay.findViewWithTag("first-run-skip").performClick();org.robolectric.shadows.ShadowLooper.idleMainLooper(1,java.util.concurrent.TimeUnit.SECONDS);
  assertFalse(FirstRunView.needed(a));assertNull(a.getWindow().getDecorView().findViewWithTag("first-run"));
  FirstRunView.showIfNeeded(a);assertNull(a.getWindow().getDecorView().findViewWithTag("first-run"));
  FirstRunView.reset(a);assertTrue(FirstRunView.needed(a));
  a.finish();
 }
 @Test public void recommendationsShowAsCardsWithTabsCategoriesAndActions()throws Exception{
  Activity a=Robolectric.buildActivity(Activity.class).setup().get();
  org.json.JSONArray rows=new org.json.JSONArray()
   .put(new org.json.JSONObject().put("id","r1").put("received",true).put("estado","pendente").put("sender_name","Ana").put("mensagem","Joga esse").put("titulo",new org.json.JSONObject().put("nome","Hollow Night").put("categoria","jogos")))
   .put(new org.json.JSONObject().put("id","r2").put("received",true).put("estado","interesse").put("sender_name","Bia").put("titulo",new org.json.JSONObject().put("nome","Já respondida").put("categoria","jogos")))
   .put(new org.json.JSONObject().put("id","r3").put("received",false).put("estado","dispensada").put("recipient_name","Caio").put("titulo",new org.json.JSONObject().put("nome","Filme bom").put("categoria","filmes").put("tipo","🎬 Filme")));
  int[] state={-1,-1};String[] acted={""};
  RecommendationList list=new RecommendationList(a,rows,0,0,new RecommendationList.Actions(){public void recommend(){acted[0]="new";}public void accept(org.json.JSONObject r){acted[0]="accept:"+r.optString("id");}public void keep(org.json.JSONObject r){acted[0]="keep:"+r.optString("id");}public void dismiss(org.json.JSONObject r){acted[0]="dismiss:"+r.optString("id");}public void filter(int tab,int category){state[0]=tab;state[1]=category;}});
  assertNotNull(list.findViewWithTag("recommendation-card-r1"));assertNull(list.findViewWithTag("recommendation-card-r2"));assertNull(list.findViewWithTag("recommendation-card-r3"));
  list.findViewWithTag("recommendation-accept").performClick();assertEquals("accept:r1",acted[0]);
  list.findViewWithTag("recommendation-dismiss").performClick();assertEquals("dismiss:r1",acted[0]);
  list.findViewWithTag("recommendation-tab-1").performClick();assertEquals(1,state[0]);View sent=list.findViewWithTag("recommendation-card-r3");assertNotNull(sent);assertNull(sent.findViewWithTag("recommendation-accept"));
  list.findViewWithTag("recommendation-category-1").performClick();assertEquals(1,state[1]);assertNull(list.findViewWithTag("recommendation-card-r3"));assertNotNull(list.findViewWithTag("recommendation-empty"));
  list.findViewWithTag("recommendation-new").performClick();assertEquals("new",acted[0]);
  assertEquals("Filme",RecommendationList.kind(rows.getJSONObject(2).getJSONObject("titulo")));assertEquals("Seu amigo dispensou",RecommendationList.status("dispensada"));
  a.finish();
 }
 private View findDescription(View view,String text){if(text.contentEquals(view.getContentDescription()==null?"":view.getContentDescription()))return view;if(view instanceof ViewGroup)for(int i=0;i<((ViewGroup)view).getChildCount();i++){View found=findDescription(((ViewGroup)view).getChildAt(i),text);if(found!=null)return found;}return null;}
}
