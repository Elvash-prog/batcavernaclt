package dev.gamersclt.batcaverna.nativeapp;

import android.app.job.JobInfo;
import android.app.job.JobScheduler;
import android.content.ComponentName;
import android.content.Context;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk={23,35},manifest=Config.NONE)
public class WidgetSyncTest {
 @Test public void withoutWidgetsNothingRunsInTheBackground(){
  Context c=RuntimeEnvironment.getApplication();JobScheduler js=(JobScheduler)c.getSystemService(Context.JOB_SCHEDULER_SERVICE);
  js.schedule(new JobInfo.Builder(WidgetSync.JOB_ID,new ComponentName(c,WidgetSync.class)).setPeriodic(WidgetSync.PERIOD).build());
  assertFalse(WidgetSync.anyWidget(c));
  WidgetSync.schedule(c);
  for(JobInfo j:js.getAllPendingJobs())assertNotEquals(WidgetSync.JOB_ID,j.getId());
  assertEquals(30*60*1000L,WidgetSync.PERIOD);
 }
 @Test public void openAppPollsSlowlyWhileRealtimeIsConnected(){
  assertEquals(600000,NativeAlerts.interval(true));assertEquals(20000,NativeAlerts.interval(false));
  assertEquals(600000,HomeView.noticeDelay(true,false,false));assertEquals(120000,HomeView.noticeDelay(true,true,false));assertEquals(120000,HomeView.noticeDelay(true,false,true));assertEquals(20000,HomeView.noticeDelay(false,true,true));
 }
}
