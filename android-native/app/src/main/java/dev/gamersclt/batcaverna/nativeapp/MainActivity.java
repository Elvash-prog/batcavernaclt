package dev.gamersclt.batcaverna.nativeapp;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.view.Window;
import android.content.SharedPreferences;
import android.os.Build;
import android.view.View;

public final class MainActivity extends Activity {
    public interface ImageCallback {void accept(android.net.Uri uri);}
    private int notificationRequest;private HomeView home;private NativeAlerts alerts;private LoginView login;
 /** Alertas vêm ligados por padrão; no Android 13+ o sistema ainda precisa da permissão de notificação. */
 public boolean notificationsAllowed(){return notificationsAllowed(this);}
 static boolean notificationsAllowed(android.content.Context c){return Build.VERSION.SDK_INT<33||c.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)==android.content.pm.PackageManager.PERMISSION_GRANTED;}
 public void askNotificationPermission(boolean fromSettings){if(notificationsAllowed())return;SharedPreferences p=SessionPreferences.get(this);boolean asked=p.getBoolean("notification_permission_asked",false);
  if(!asked||shouldShowRequestPermissionRationale(android.Manifest.permission.POST_NOTIFICATIONS)){p.edit().putBoolean("notification_permission_asked",true).apply();requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS},91);}
  else if(fromSettings){try{startActivity(new android.content.Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(android.provider.Settings.EXTRA_APP_PACKAGE,getPackageName()));}catch(RuntimeException ignored){}}}
 public void toggleNotifications(){SharedPreferences p=SessionPreferences.get(this);boolean enable=!p.getBoolean("native_alerts",true);p.edit().putBoolean("native_alerts",enable).putLong("alerts_cursor",System.currentTimeMillis()).apply();if(enable&&Build.VERSION.SDK_INT>=33&&checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=android.content.pm.PackageManager.PERMISSION_GRANTED)requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS},91);if(enable)PushSetup.register(this);else PushSetup.revoke(this);I18n.toast(this,enable?"Alertas ativados. O push depende do cadastro do dispositivo e do envio no servidor.":"Alertas desativados",android.widget.Toast.LENGTH_LONG).show();}
 @Override protected void onNewIntent(android.content.Intent intent){super.onNewIntent(intent);setIntent(intent);handleNotificationIntent();}

 private void handleNotificationIntent(){if(home==null)return;android.content.Intent intent=getIntent();String id=intent.getStringExtra("notification_id"),owner=intent.getStringExtra("notification_user");if(id!=null){String current=SessionPreferences.get(this).getString("user_id","");intent.removeExtra("notification_id");intent.removeExtra("notification_user");intent.removeExtra("notifications");if(owner!=null&&!owner.equals(current)){I18n.toast(this,"Este aviso pertence a outra conta.",android.widget.Toast.LENGTH_LONG).show();return;}openNotification(id);}else if(intent.getBooleanExtra("notifications",false)){intent.removeExtra("notifications");destination(8);}else if(intent.getStringExtra("widget_route")!=null){String route=intent.getStringExtra("widget_route");intent.removeExtra("widget_route");AppShortcuts.used(this,route);if("add".equals(route)){destination(1);new AddGameDialog(this,()->{});}else if("playing".equals(route))openPlaying();else if("club".equals(route))FriendClubs.showAll(this,"");else if("feed".equals(route))destination(13);else if("games".equals(route))destination(1);else if("challenges".equals(route))FriendChallenges.showAll(this);}}
 public void openNotification(String id){if(home==null)return;final HomeView target=home;final int ticket=++notificationRequest;final String owner=SessionPreferences.get(this).getString("user_id","");new AccountRepository(this).notification(id,(rows,error)->{if(ticket!=notificationRequest||home!=target||!owner.equals(SessionPreferences.get(this).getString("user_id",""))||isFinishing())return;if(error!=null){destination(8);I18n.toast(this,error,android.widget.Toast.LENGTH_LONG).show();return;}org.json.JSONObject row=rows.optJSONObject(0);if(row==null)return;target.openNotification(row);new AccountRepository(this).notificationRead(id,(r,e)->{if(home==target&&e==null)refreshChatCounts();});});}
    public void refreshChatCounts(){if(home!=null)home.refreshChatCounts();}
    public void refreshPresence(){if(home!=null)home.refreshPresence();}
    /** Abre os detalhes do jogo atual (do resumo social em cache); sem jogo, vai para a biblioteca. */
 private void openPlaying(){org.json.JSONObject s=SocialWidgets.cached(this),g=s==null?null:s.optJSONObject("now_playing");if(g==null||g.optString("nome","").isEmpty()){destination(1);I18n.toast(this,"Nenhum jogo em andamento agora.",android.widget.Toast.LENGTH_SHORT).show();return;}
  destination(1);new AccountRepository(this).details(g,(rows,error)->{if(isFinishing())return;if(error!=null||rows==null||rows.optJSONObject(0)==null){I18n.toast(this,error==null?"Não foi possível abrir o jogo.":error,android.widget.Toast.LENGTH_LONG).show();return;}TitleDetailsDialog.show(this,rows.optJSONObject(0),false,(u,d)->{});});}
 public void destination(int page){if(home!=null)home.navigate(page);}
    private String imageField;
    private ImageCallback stickerPicked,mediaPicked;
 public void chooseFeedMedia(ImageCallback callback){mediaPicked=callback;android.content.Intent pick=new android.content.Intent(android.content.Intent.ACTION_OPEN_DOCUMENT).setType("*/*").addCategory(android.content.Intent.CATEGORY_OPENABLE).putExtra(android.content.Intent.EXTRA_MIME_TYPES,new String[]{"image/jpeg","image/png","image/webp","video/mp4","video/webm"});startActivityForResult(pick,83);}

    public void chooseStickerImage(ImageCallback callback){stickerPicked=callback;android.content.Intent pick=new android.content.Intent(android.content.Intent.ACTION_OPEN_DOCUMENT);pick.setType("image/*");pick.addCategory(android.content.Intent.CATEGORY_OPENABLE);pick.putExtra(android.content.Intent.EXTRA_MIME_TYPES,new String[]{"image/jpeg","image/png","image/webp"});startActivityForResult(pick,82);}
    public void chooseImage(String field){imageField=field;android.content.Intent pick=new android.content.Intent(android.content.Intent.ACTION_OPEN_DOCUMENT);pick.setType("image/*");pick.addCategory(android.content.Intent.CATEGORY_OPENABLE);pick.putExtra(android.content.Intent.EXTRA_MIME_TYPES,new String[]{"image/jpeg","image/png","image/webp"});startActivityForResult(pick,81);}
    private ImageCallback imageDestination;
    public void chooseImageDestination(ImageCallback callback){imageDestination=callback;android.content.Intent create=new android.content.Intent(android.content.Intent.ACTION_CREATE_DOCUMENT);create.addCategory(android.content.Intent.CATEGORY_OPENABLE);create.setType("image/png");create.putExtra(android.content.Intent.EXTRA_TITLE,"Caverna-dos-CLTs-imagem.png");startActivityForResult(create,84);}
    private ImageCallback backupFile,backupDestination;
    /** Backup da coleção: escolher o arquivo para restaurar e onde salvar a exportação. */
    public void chooseBackupFile(ImageCallback callback){backupFile=callback;android.content.Intent pick=new android.content.Intent(android.content.Intent.ACTION_OPEN_DOCUMENT);pick.setType("*/*");pick.addCategory(android.content.Intent.CATEGORY_OPENABLE);pick.putExtra(android.content.Intent.EXTRA_MIME_TYPES,new String[]{"application/json","text/csv","text/comma-separated-values","text/plain","application/octet-stream"});startActivityForResult(pick,85);}
    public void chooseBackupDestination(String mime,String name,ImageCallback callback){backupDestination=callback;android.content.Intent create=new android.content.Intent(android.content.Intent.ACTION_CREATE_DOCUMENT);create.addCategory(android.content.Intent.CATEGORY_OPENABLE);create.setType(mime);create.putExtra(android.content.Intent.EXTRA_TITLE,name);startActivityForResult(create,86);}
    @Override protected void onActivityResult(int request,int result,android.content.Intent data){super.onActivityResult(request,result,data);if(request==85||request==86){ImageCallback callback=request==85?backupFile:backupDestination;if(request==85)backupFile=null;else backupDestination=null;if(result==RESULT_OK&&data!=null&&data.getData()!=null&&callback!=null)callback.accept(data.getData());return;}if(request==84){ImageCallback callback=imageDestination;imageDestination=null;if(result==RESULT_OK&&data!=null&&data.getData()!=null&&callback!=null)callback.accept(data.getData());return;}if(request==83){ImageCallback callback=mediaPicked;mediaPicked=null;if(result==RESULT_OK&&data!=null&&data.getData()!=null&&callback!=null)callback.accept(data.getData());return;}if(request==82){ImageCallback callback=stickerPicked;stickerPicked=null;if(result==RESULT_OK&&data!=null&&data.getData()!=null&&callback!=null)callback.accept(data.getData());return;}if(request!=81||result!=RESULT_OK||data==null||data.getData()==null||imageField==null)return;String field=imageField;imageField=null;ProfileImageUploadDialog.show(this,data.getData(),field);}

    private boolean foreground=false;
    private final android.os.Handler updateHandler=new android.os.Handler(android.os.Looper.getMainLooper());
    private final Runnable updateTick=new Runnable(){public void run(){if(!foreground)return;AppUpdater.automatic(MainActivity.this);updateHandler.postDelayed(this,60000);}};
    @Override public void onCreate(Bundle state) {
        NativeTheme.adoptRedesign(this);
        setTheme(NativeTheme.light(this)?R.style.AppThemeLight:R.style.AppTheme);
        super.onCreate(state);
        NativeDiagnostics.install(getApplicationContext());NativeDiagnostics.log(this,"INFO","APP_START","Inicialização nativa "+BuildConfig.VERSION_NAME);
        AppContextHolder.context=getApplicationContext();alerts=new NativeAlerts(this);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        applyWindowTheme();
        if(Build.VERSION.SDK_INT>=30&&Build.VERSION.SDK_INT<35) getWindow().setDecorFitsSystemWindows(true);

        SharedPreferences prefs=SessionPreferences.get(this);
        if(!prefs.getBoolean("remember_session",true)&&!SupabaseAuthClient.sessionInProcess)prefs.edit().remove("access_token").remove("refresh_token").remove("user_id").remove("user_email").remove("expires_at").putBoolean("authenticated",false).apply();
        if(prefs.getLong("expires_at",0)<=System.currentTimeMillis()&&prefs.getString("refresh_token","").isEmpty())prefs.edit().remove("access_token").putBoolean("authenticated",false).apply();
        if(prefs.getBoolean("demo_session",false)||prefs.getBoolean("authenticated",false)) openProfile(); else showLogin();
        handleNotificationIntent();
    }

    private void display(View view){
        setContentView(view);FontPreferences.install(view);I18n.watch(getWindow());AppUpdater.attach(this);
        view.setOnApplyWindowInsetsListener((v,insets)->{
            if(Build.VERSION.SDK_INT>=30){android.graphics.Insets i=insets.getInsets(android.view.WindowInsets.Type.systemBars()|android.view.WindowInsets.Type.displayCutout()|android.view.WindowInsets.Type.ime());v.setPadding(i.left,i.top,i.right,i.bottom);}
            else v.setPadding(insets.getSystemWindowInsetLeft(),insets.getSystemWindowInsetTop(),insets.getSystemWindowInsetRight(),insets.getSystemWindowInsetBottom());
            return insets;
        });
        view.requestApplyInsets();
    }
    public void openProfile(){if(home==null&&SessionPreferences.get(this).getBoolean("native_alerts",true))askNotificationPermission(false);login=null;AppShortcuts.publish(this,true);home=new HomeView(this);applyWindowTheme();home.setForeground(foreground);display(home);FirstRunView.showIfNeeded(this);RulesGate.check(this);handleNotificationIntent();}
    void alertsLive(boolean ready){if(alerts!=null)alerts.realtime(ready);}
    void alertsChanged(){if(alerts!=null)alerts.changed();}
    private void applyWindowTheme(){// A entrada é sempre escura, qualquer que seja o tema da conta.
        boolean entry=home==null,light=!entry&&NativeTheme.light(this);
        // Android 15+ desenha de ponta a ponta: as barras ficam transparentes sobre o fundo do tema e o conteúdo recebe os recuos.
        if(Build.VERSION.SDK_INT<35){getWindow().setStatusBarColor(entry?LoginHero.TOP:NativeTheme.backgroundStart(this));getWindow().setNavigationBarColor(entry?LoginHero.BASE:NativeTheme.backgroundEnd(this));}
        if(Build.VERSION.SDK_INT>=30){getWindow().getDecorView();android.view.WindowInsetsController c=getWindow().getInsetsController();if(c!=null){int mask=android.view.WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS|android.view.WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;c.setSystemBarsAppearance(light?mask:0,mask);}return;}
        int flags=light?View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR:0;if(Build.VERSION.SDK_INT>=26&&light)flags|=View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;getWindow().getDecorView().setSystemUiVisibility(flags);}
    public void applyTheme(){setTheme(NativeTheme.light(this)?R.style.AppThemeLight:R.style.AppTheme);applyWindowTheme();if(home!=null)openProfile();else showLogin();}
    @Override protected void onResume(){super.onResume();foreground=true;AppUpdater.automatic(this);UpdateWatch.schedule(this);AppUpdater.attach(this);updateHandler.removeCallbacks(updateTick);updateHandler.postDelayed(updateTick,60000);PushSetup.register(this);if(alerts!=null)alerts.foreground(true);if(home!=null)home.setForeground(true);}
    @Override protected void onPause(){foreground=false;updateHandler.removeCallbacks(updateTick);if(alerts!=null)alerts.foreground(false);if(home!=null)home.setForeground(false);super.onPause();}
    public void showLogin(){home=null;applyWindowTheme();login=new LoginView(this);display(login);}
    private boolean signingOut;
    public void logout(){
        if(signingOut)return;
        signingOut=true;
        new SupabaseAuthClient().signOut(getApplicationContext(),(ok,message)->{
            signingOut=false;
            if(!ok){I18n.toast(this,message,android.widget.Toast.LENGTH_LONG).show();return;}
            notificationRequest++;getIntent().removeExtra("notification_id");getIntent().removeExtra("notification_user");getIntent().removeExtra("notifications");AppShortcuts.publish(this,false);PushSetup.revoke(this);AccountImageLoader.clear();LibraryCache.clear(this);RhythmWidget.clear(this);SocialWidgets.clear(this);showLogin();
        });
    }

    @Override public void onBackPressed(){
        if(home!=null&&home.back())return;
        if(login!=null&&login.back())return;
        super.onBackPressed();
    }
}
