package com.bhargav.sotwidget;

import android.app.*;
import android.content.*;
import android.content.pm.ServiceInfo;
import android.os.*;
import android.app.usage.UsageEvents;
import android.app.usage.UsageStatsManager;
import android.content.pm.ResolveInfo;
import java.util.*;
import java.util.concurrent.*;

/** Explicitly enabled, visible fallback for launchers that miss accessibility events. */
public class RefreshService extends Service {
 static final String PREFS="auto_refresh", ENABLED="enabled";
 static final String STOP="com.bhargav.sotwidget.STOP_REFRESH";
 static final String CHANNEL="sot_refresh";
 static final int NOTIFICATION=3401;
 static volatile boolean running=false;
 private final Handler handler=new Handler(Looper.getMainLooper());
 private boolean registered=false,started=false,checking=false,seed=true,wasHome=false;
 private int generation=0;
 private long lastEvent=0,lastRequest=0;
 private final Set<String> launchers=new HashSet<>();
 private final ExecutorService checker=Executors.newSingleThreadExecutor();
 static boolean enabled(Context c){return c.getSharedPreferences(PREFS,0).getBoolean(ENABLED,false);}
 static void setEnabled(Context c,boolean enabled){c.getSharedPreferences(PREFS,0).edit().putBoolean(ENABLED,enabled).apply();}
 static void start(Context c){c.startForegroundService(new Intent(c,RefreshService.class));}
 static void stop(Context c){setEnabled(c,false);c.stopService(new Intent(c,RefreshService.class));}
 private boolean unlocked(){
  PowerManager power=getSystemService(PowerManager.class);KeyguardManager lock=getSystemService(KeyguardManager.class);
  return power!=null&&power.isInteractive()&&lock!=null&&!lock.isKeyguardLocked();
 }
 private void requestRefresh(String source){
  long now=SystemClock.elapsedRealtime();
  if(lastRequest!=0&&now-lastRequest<1500)return;
  lastRequest=now;Widget.refresh(this,source);
 }
 private void checkForeground(){
  if(checking||!Usage.allowed(this))return;
  checking=true;final int token=generation;final long now=System.currentTimeMillis();
  final long from=now-(seed?86400000L:20000L);seed=false;
  checker.execute(()->{
   String latest=null;long stamp=0;
   try{
    UsageStatsManager m=getSystemService(UsageStatsManager.class);UsageEvents events=m.queryEvents(from,now);UsageEvents.Event event=new UsageEvents.Event();
    while(events!=null&&events.hasNextEvent()){events.getNextEvent(event);String pkg=event.getPackageName();if(event.getEventType()==UsageEvents.Event.ACTIVITY_RESUMED&&pkg!=null&&!pkg.equals("android")&&!pkg.equals("com.android.systemui")){latest=pkg;stamp=event.getTimeStamp();}}
   }catch(RuntimeException ignored){}
   final String pkg=latest;final long time=stamp;
   handler.post(()->{
    checking=false;if(token!=generation||!started||!unlocked()||pkg==null||time<=lastEvent)return;
    lastEvent=time;boolean atHome=launchers.contains(pkg);
    if(atHome&&!wasHome){
     long since=System.currentTimeMillis()-getSharedPreferences("refresh_status",0).getLong("last_success",0);
     if(since<0||since>2000)requestRefresh("Launcher detected by service");
    }
    wasHome=atHome;
   });
  });
 }
 private void pauseChecks(){handler.removeCallbacks(tick);generation++;seed=true;wasHome=false;lastEvent=0;}
 private final Runnable tick=new Runnable(){public void run(){
  if(!started||!enabled(RefreshService.this)){stopSelf();return;}
  if(!unlocked()){pauseChecks();return;}
  checkForeground();
  long last=getSharedPreferences("refresh_status",0).getLong("last_success",0);
  long elapsed=System.currentTimeMillis()-last;
  if(elapsed<0||elapsed>=60000){
   long sinceRequest=SystemClock.elapsedRealtime()-lastRequest;
   if(lastRequest==0||sinceRequest>=5000)requestRefresh("Automatic minute");
  }
  handler.postDelayed(this,5000);
 }};
 private final BroadcastReceiver screen=new BroadcastReceiver(){public void onReceive(Context c,Intent i){
  if(Intent.ACTION_SCREEN_OFF.equals(i.getAction()))pauseChecks();
  else if(Intent.ACTION_USER_PRESENT.equals(i.getAction())||Intent.ACTION_SCREEN_ON.equals(i.getAction())){
   pauseChecks();handler.postDelayed(()->{if(started&&enabled(RefreshService.this)&&unlocked()){requestRefresh("Screen wake / unlock");handler.removeCallbacks(tick);handler.post(tick);}},350);
  }
 }};
 @Override public void onCreate(){
  super.onCreate();
  String home=Usage.home(this);if(home!=null&&!home.isEmpty())launchers.add(home);
  Intent launcher=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME);
  for(ResolveInfo info:getPackageManager().queryIntentActivities(launcher,0))if(info.activityInfo!=null)launchers.add(info.activityInfo.packageName);
  IntentFilter f=new IntentFilter();f.addAction(Intent.ACTION_SCREEN_OFF);f.addAction(Intent.ACTION_SCREEN_ON);f.addAction(Intent.ACTION_USER_PRESENT);
  if(Build.VERSION.SDK_INT>=33)registerReceiver(screen,f,Context.RECEIVER_NOT_EXPORTED);else registerReceiver(screen,f);
  registered=true;
 }
 private Notification notification(){
  NotificationManager nm=getSystemService(NotificationManager.class);
  NotificationChannel channel=new NotificationChannel(CHANNEL,"Automatic widget refresh",NotificationManager.IMPORTANCE_LOW);
  channel.setDescription("Keeps SOT Widget updated while the phone is unlocked.");nm.createNotificationChannel(channel);
  PendingIntent open=PendingIntent.getActivity(this,3402,new Intent(this,Editor.class),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
  PendingIntent stop=PendingIntent.getService(this,3403,new Intent(this,RefreshService.class).setAction(STOP),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
  return new Notification.Builder(this,CHANNEL).setSmallIcon(android.R.drawable.ic_menu_recent_history)
   .setContentTitle("SOT Widget · automatic refresh").setContentText("Updates every minute while your phone is unlocked.")
   .setContentIntent(open).addAction(new Notification.Action.Builder(null,"Stop",stop).build()).setOngoing(true).setOnlyAlertOnce(true).build();
 }
 @Override public int onStartCommand(Intent intent,int flags,int id){
  if(intent!=null&&STOP.equals(intent.getAction())){setEnabled(this,false);stopForeground(STOP_FOREGROUND_REMOVE);stopSelf();return START_NOT_STICKY;}
  if(!enabled(this)){stopSelf();return START_NOT_STICKY;}
  try{
   Notification n=notification();
   if(Build.VERSION.SDK_INT>=34)startForeground(NOTIFICATION,n,ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
   else startForeground(NOTIFICATION,n);
   running=true;started=true;
   handler.removeCallbacks(tick);
   if(unlocked()){requestRefresh("Automatic service start");handler.post(tick);}
   return START_STICKY;
  }catch(RuntimeException ex){
   getSharedPreferences("refresh_status",0).edit().putString("last_error","Service: "+ex.getClass().getSimpleName()+": "+ex.getMessage()).apply();
   setEnabled(this,false);stopSelf();return START_NOT_STICKY;
  }
 }
 @Override public IBinder onBind(Intent i){return null;}
 @Override public void onDestroy(){
  running=false;started=false;generation++;handler.removeCallbacksAndMessages(null);checker.shutdownNow();
  if(registered){unregisterReceiver(screen);registered=false;}super.onDestroy();
 }
}
