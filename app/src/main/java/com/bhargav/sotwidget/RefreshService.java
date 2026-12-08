package com.bhargav.sotwidget;

import android.app.*;
import android.content.*;
import android.content.pm.ServiceInfo;
import android.os.*;

/** Explicitly enabled, visible fallback for launchers that miss accessibility events. */
public class RefreshService extends Service {
 static final String PREFS="auto_refresh", ENABLED="enabled";
 static final String STOP="com.bhargav.sotwidget.STOP_REFRESH";
 static final String CHANNEL="sot_refresh";
 static final int NOTIFICATION=3401;
 static volatile boolean running=false;
 private final Handler handler=new Handler(Looper.getMainLooper());
 private boolean registered=false,started=false;
 static boolean enabled(Context c){return c.getSharedPreferences(PREFS,0).getBoolean(ENABLED,false);}
 static void setEnabled(Context c,boolean enabled){c.getSharedPreferences(PREFS,0).edit().putBoolean(ENABLED,enabled).apply();}
 static void start(Context c){c.startForegroundService(new Intent(c,RefreshService.class));}
 static void stop(Context c){setEnabled(c,false);c.stopService(new Intent(c,RefreshService.class));}
 private boolean unlocked(){
  PowerManager power=getSystemService(PowerManager.class);KeyguardManager lock=getSystemService(KeyguardManager.class);
  return power!=null&&power.isInteractive()&&lock!=null&&!lock.isKeyguardLocked();
 }
 private final Runnable tick=new Runnable(){public void run(){
  if(!started||!enabled(RefreshService.this)){stopSelf();return;}
  if(!unlocked())return;
  long last=getSharedPreferences("refresh_status",0).getLong("last_success",0);
  long elapsed=System.currentTimeMillis()-last;
  // A successful recent home event already refreshed the same widgets.
  if(elapsed<0||elapsed>=55000)Widget.refresh(RefreshService.this,"Automatic minute");
  handler.postDelayed(this,60000);
 }};
 private final BroadcastReceiver screen=new BroadcastReceiver(){public void onReceive(Context c,Intent i){
  if(Intent.ACTION_SCREEN_OFF.equals(i.getAction()))handler.removeCallbacks(tick);
  else if(Intent.ACTION_USER_PRESENT.equals(i.getAction())||Intent.ACTION_SCREEN_ON.equals(i.getAction())){
   handler.removeCallbacks(tick);handler.postDelayed(()->{if(started&&enabled(RefreshService.this)&&unlocked()){Widget.refresh(RefreshService.this,"Screen wake / unlock");handler.removeCallbacks(tick);handler.postDelayed(tick,60000);}},350);
  }
 }};
 @Override public void onCreate(){
  super.onCreate();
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
   if(unlocked()){Widget.refresh(this,"Automatic service start");handler.postDelayed(tick,60000);}
   return START_STICKY;
  }catch(RuntimeException ex){
   getSharedPreferences("refresh_status",0).edit().putString("last_error","Service: "+ex.getClass().getSimpleName()+": "+ex.getMessage()).apply();
   setEnabled(this,false);stopSelf();return START_NOT_STICKY;
  }
 }
 @Override public IBinder onBind(Intent i){return null;}
 @Override public void onDestroy(){
  running=false;started=false;handler.removeCallbacksAndMessages(null);
  if(registered){unregisterReceiver(screen);registered=false;}super.onDestroy();
 }
}
