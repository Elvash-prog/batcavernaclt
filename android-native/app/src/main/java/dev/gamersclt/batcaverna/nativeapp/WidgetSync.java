package dev.gamersclt.batcaverna.nativeapp;
import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.ComponentName;
import android.content.Context;
import android.os.Build;

/**
 * Atualiza os widgets em segundo plano, sem abrir o app: a cada ~15 minutos com internet
 * (o menor intervalo que o Android permite), e o agendamento sobrevive a reinícios do aparelho.
 * Sem widgets na tela, o trabalho é cancelado para não gastar bateria.
 */
public final class WidgetSync extends JobService {
 static final int JOB_ID=4107;
 static final long PERIOD=15*60*1000L;

 static boolean anyWidget(Context c){return RhythmWidget.ids(c).length>0||ChallengeWidget.ids(c).length>0||SocialWidgets.ids(c,NowPlayingWidget.class).length>0||SocialWidgets.ids(c,ClubWidget.class).length>0||SocialWidgets.ids(c,FriendsWidget.class).length>0;}

 /** Agenda (uma vez) a atualização periódica; chamado quando um widget é criado ou atualizado e ao abrir o app. */
 static void schedule(Context c){
  Context app=c.getApplicationContext();JobScheduler js=(JobScheduler)app.getSystemService(Context.JOB_SCHEDULER_SERVICE);if(js==null)return;
  if(!anyWidget(app)){js.cancel(JOB_ID);return;}
  if(pending(js))return;
  JobInfo.Builder b=new JobInfo.Builder(JOB_ID,new ComponentName(app,WidgetSync.class)).setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).setPersisted(true);
  if(Build.VERSION.SDK_INT>=24)b.setPeriodic(PERIOD,5*60*1000L);else b.setPeriodic(PERIOD);
  try{js.schedule(b.build());}catch(RuntimeException ignored){}
 }
 /** Remove o agendamento quando o último widget sai da tela. */
 static void cancelIfUnused(Context c){Context app=c.getApplicationContext();if(anyWidget(app))return;JobScheduler js=(JobScheduler)app.getSystemService(Context.JOB_SCHEDULER_SERVICE);if(js!=null)js.cancel(JOB_ID);}
 private static boolean pending(JobScheduler js){
  if(Build.VERSION.SDK_INT>=24)return js.getPendingJob(JOB_ID)!=null;
  for(JobInfo j:js.getAllPendingJobs())if(j.getId()==JOB_ID)return true;return false;
 }

 @Override public boolean onStartJob(JobParameters params){
  Context app=getApplicationContext();
  if(!anyWidget(app)){cancelIfUnused(app);return false;}
  if(SessionPreferences.get(app).getString("user_id","").isEmpty()){SocialWidgets.drawAll(app);RhythmWidget.redraw(app);return false;}
  final int[] left={3};Runnable done=()->{if(--left[0]==0)jobFinished(params,false);};
  SocialWidgets.fetch(app,done);RhythmWidget.fetch(app,done);ChallengeWidget.fetch(app,done);
  return true;
 }
 @Override public boolean onStopJob(JobParameters params){return true;}
}
