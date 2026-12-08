package com.bhargav.sotwidget;
import android.accessibilityservice.AccessibilityService;
import android.app.KeyguardManager;
import android.app.usage.UsageEvents;
import android.app.usage.UsageStatsManager;
import android.content.*;
import android.content.pm.*;
import android.os.*;
import android.view.accessibility.AccessibilityEvent;
import java.util.*;
import java.util.concurrent.*;

public class HomeMonitor extends AccessibilityService {
 static volatile boolean connected=false;
 private final Handler handler=new Handler(Looper.getMainLooper());
 private final ExecutorService checker=Executors.newSingleThreadExecutor();
 private final Set<String> launchers=new HashSet<>();
 private boolean registered=false,home=false,closed=false;
 private long lastRequest=0;
 private int generation=0;
 private final Runnable render=()->{
  if(!closed&&home&&active()){
   long now=SystemClock.elapsedRealtime();
   if(lastRequest==0||now-lastRequest>=1000){
    lastRequest=now;Widget.refresh(this,"Home entry");
   }
  }
 };
 private final Runnable probe=()->checkLastForeground();
 private final BroadcastReceiver screen=new BroadcastReceiver(){public void onReceive(Context c,Intent i){
  if(Intent.ACTION_SCREEN_OFF.equals(i.getAction()))leave();
  else if(Intent.ACTION_USER_PRESENT.equals(i.getAction())){
   leave();scheduleProbe(500);
  }else if(Intent.ACTION_SCREEN_ON.equals(i.getAction()))scheduleProbe(450);
 }};
 boolean active(){
  PowerManager p=getSystemService(PowerManager.class);KeyguardManager k=getSystemService(KeyguardManager.class);
  return p!=null&&p.isInteractive()&&k!=null&&!k.isKeyguardLocked();
 }
 void resolveHomes(){
  launchers.clear();String preferred=Usage.home(this);
  if(preferred!=null&&!preferred.isEmpty())launchers.add(preferred);
  Intent homeIntent=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME);
  for(ResolveInfo i:getPackageManager().queryIntentActivities(homeIntent,0))if(i.activityInfo!=null)launchers.add(i.activityInfo.packageName);
 }
 @Override protected void onServiceConnected(){
  connected=true;closed=false;resolveHomes();
  if(!registered){
   IntentFilter f=new IntentFilter();f.addAction(Intent.ACTION_SCREEN_OFF);f.addAction(Intent.ACTION_SCREEN_ON);f.addAction(Intent.ACTION_USER_PRESENT);
   if(Build.VERSION.SDK_INT>=33)registerReceiver(screen,f,Context.RECEIVER_NOT_EXPORTED);else registerReceiver(screen,f);registered=true;
  }
  // One initial check, not a recurring timer.
  scheduleProbe(300);
 }
 boolean transientPackage(String pkg){return pkg==null||pkg.isEmpty()||pkg.equals("android")||pkg.equals("com.android.systemui");}
 @Override public void onAccessibilityEvent(AccessibilityEvent e){
  if(closed||e==null||e.getEventType()!=AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED||!active())return;
  CharSequence name=e.getPackageName();String pkg=name==null?"":name.toString();
  if(launchers.isEmpty())resolveHomes();
  if(transientPackage(pkg)){scheduleProbe(450);return;}
  handler.removeCallbacks(probe);generation++;
  if(launchers.contains(pkg))enter();
  else leave();
 }
 void enter(){
  if(home)return;
  home=true;
  // Allow the latest activity and screen-on records to settle before fetching.
  handler.removeCallbacks(render);handler.postDelayed(render,350);
 }
 void leave(){home=false;generation++;handler.removeCallbacks(render);handler.removeCallbacks(probe);}
 void scheduleProbe(long delay){handler.removeCallbacks(probe);handler.postDelayed(probe,delay);}
 void checkLastForeground(){
  if(closed||!active()||!Usage.allowed(this))return;
  final int token=++generation;final long now=System.currentTimeMillis();
  checker.execute(()->{
   String latest=null;
   try{
    UsageStatsManager m=getSystemService(UsageStatsManager.class);
    UsageEvents events=m.queryEvents(now-86400000L,now);UsageEvents.Event event=new UsageEvents.Event();
    while(events!=null&&events.hasNextEvent()){
     events.getNextEvent(event);
     if(event.getEventType()==UsageEvents.Event.ACTIVITY_RESUMED&&!transientPackage(event.getPackageName()))latest=event.getPackageName();
    }
   }catch(RuntimeException ignored){}
   final String pkg=latest;
   handler.post(()->{if(closed||token!=generation||!active()||pkg==null)return;if(launchers.contains(pkg))enter();else leave();});
  });
 }
 @Override public void onInterrupt(){leave();}
 @Override public boolean onUnbind(Intent intent){connected=false;leave();return super.onUnbind(intent);}
 @Override public void onDestroy(){connected=false;closed=true;leave();handler.removeCallbacksAndMessages(null);if(registered){unregisterReceiver(screen);registered=false;}checker.shutdownNow();super.onDestroy();}
}
