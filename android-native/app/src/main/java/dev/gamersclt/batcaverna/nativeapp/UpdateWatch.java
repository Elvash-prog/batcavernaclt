package dev.gamersclt.batcaverna.nativeapp;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import java.util.concurrent.TimeUnit;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Avisa, com o app fechado, quando sai uma versão nova do APK. Confere as releases do GitHub
 * a cada ~12 horas e notifica uma única vez por versão. Na versão da Play Store não roda:
 * lá a própria loja cuida das atualizações.
 */
public final class UpdateWatch extends JobService {
 static final int JOB_ID=4211;
 private static final long PERIOD=12*60*60*1000L;
 private static final String API="https://api.github.com/repos/Elvash-prog/batcavernaclt/releases?per_page=20";

 static void schedule(Context c){
  if(BuildConfig.PLAY_STORE)return;
  Context app=c.getApplicationContext();JobScheduler js=(JobScheduler)app.getSystemService(Context.JOB_SCHEDULER_SERVICE);if(js==null)return;
  if(Build.VERSION.SDK_INT>=24&&js.getPendingJob(JOB_ID)!=null)return;
  JobInfo.Builder b=new JobInfo.Builder(JOB_ID,new ComponentName(app,UpdateWatch.class)).setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).setPersisted(true);
  if(Build.VERSION.SDK_INT>=24)b.setPeriodic(PERIOD,60*60*1000L);else b.setPeriodic(PERIOD);
  try{js.schedule(b.build());}catch(RuntimeException ignored){}
 }

 static long version(String name){try{String[] parts=name.split("\\.");if(parts.length!=3)return -1;long n=0;for(String part:parts){int v=Integer.parseInt(part);if(v<0||v>1000000)return -1;n=(n<<20)+v;}return n;}catch(RuntimeException e){return -1;}}

 /** Maior versão android-vX.Y.Z publicada (sem rascunhos nem pré-lançamentos), ou null. */
 static String latest(JSONArray releases){JSONObject r=latestRelease(releases);return r==null?null:r.optString("tag_name").substring(9);}
 static JSONObject latestRelease(JSONArray releases){
  JSONObject best=null;long bestValue=-1;
  for(int i=0;i<releases.length();i++){JSONObject r=releases.optJSONObject(i);if(r==null||r.optBoolean("draft")||r.optBoolean("prerelease"))continue;String tag=r.optString("tag_name");if(!tag.startsWith("android-v"))continue;long v=UpdatePolicy.rank(r);if(v>bestValue){bestValue=v;best=r;}}
  return best;
 }

 @Override public boolean onStartJob(JobParameters params){
  if(BuildConfig.PLAY_STORE)return false;
  Context app=getApplicationContext();
  new Thread(()->{try{check(app);}catch(Exception ignored){}finally{jobFinished(params,false);}},"update-watch").start();
  return true;
 }
 @Override public boolean onStopJob(JobParameters params){return true;}

 private static void check(Context c)throws Exception{
  OkHttpClient http=new OkHttpClient.Builder().connectTimeout(20,TimeUnit.SECONDS).readTimeout(30,TimeUnit.SECONDS).build();
  String latest;
  try(Response r=http.newCall(new Request.Builder().url(API).header("Accept","application/vnd.github+json").build()).execute()){
   if(!r.isSuccessful()||r.body()==null)return;JSONObject release=latestRelease(new JSONArray(r.body().string()));
   if(release==null||UpdatePolicy.rank(release)<=UpdatePolicy.installed(BuildConfig.VERSION_NAME,BuildConfig.VERSION_CODE))return;
   latest=release.optString("tag_name").substring(9);
  }
  SharedPreferences prefs=SessionPreferences.get(c);
  if(latest.equals(prefs.getString("update_notified",""))) return;
  if(notify(c,latest))prefs.edit().putString("update_notified",latest).apply();
 }

 private static boolean notify(Context c,String version){
  if(Build.VERSION.SDK_INT>=33&&c.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=android.content.pm.PackageManager.PERMISSION_GRANTED)return false;
  NotificationManager manager=(NotificationManager)c.getSystemService(Context.NOTIFICATION_SERVICE);if(manager==null)return false;
  if(Build.VERSION.SDK_INT>=26)manager.createNotificationChannel(new NotificationChannel("updates","Atualizações do app",NotificationManager.IMPORTANCE_LOW));
  Intent open=new Intent(c,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP);
  PendingIntent action=PendingIntent.getActivity(c,JOB_ID,open,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
  String text="A versão "+version+" já está disponível. Toque para abrir o app e atualizar.";
  Notification.Builder b=Build.VERSION.SDK_INT>=26?new Notification.Builder(c,"updates"):new Notification.Builder(c);
  b.setSmallIcon(R.drawable.ic_notification).setContentTitle(I18n.t(c,"Nova versão da Caverna dos CLTs")).setContentText(I18n.t(c,text)).setStyle(new Notification.BigTextStyle().bigText(I18n.t(c,text))).setContentIntent(action).setAutoCancel(true);
  manager.notify(JOB_ID,b.build());return true;
 }
}
