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
 static final long CHECK_MS=5000, REFRESH_MS=60000;
 final Handler handler=new Handler(Looper.getMainLooper());
 final ExecutorService checker=Executors.newSingleThreadExecutor();
 final Set<String> launchers=new HashSet<>();
 boolean home,registered,pending,awake,needsSeed=true;
 long lastSignal=0,lastUsageEvent=0,lastRefresh=0; int generation=0;
 String foreground="";
 final Runnable tick=new Runnable(){public void run(){
  if(!awake||!active()){sleep();return;}
  checkForeground();
  if(home&&SystemClock.elapsedRealtime()-lastRefresh>=REFRESH_MS)refreshNow();
  handler.postDelayed(this,CHECK_MS);
 }};
 final BroadcastReceiver screen=new BroadcastReceiver(){public void onReceive(Context c,Intent i){
  if(Intent.ACTION_SCREEN_OFF.equals(i.getAction()))sleep();
  else if(Intent.ACTION_USER_PRESENT.equals(i.getAction()))wake(true);
  else if(Intent.ACTION_SCREEN_ON.equals(i.getAction()))handler.postDelayed(()->{if(active())wake(true);},300);
 }};
 boolean active(){
  PowerManager power=getSystemService(PowerManager.class);KeyguardManager lock=getSystemService(KeyguardManager.class);
  return power!=null&&power.isInteractive()&&lock!=null&&!lock.isKeyguardLocked();
 }
 void resolveHomes(){
  launchers.clear();String preferred=Usage.home(this);if(preferred!=null&&!preferred.isEmpty())launchers.add(preferred);
  Intent intent=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME);
  for(ResolveInfo info:getPackageManager().queryIntentActivities(intent,0))if(info.activityInfo!=null)launchers.add(info.activityInfo.packageName);
 }
 @Override protected void onServiceConnected(){
  connected=true;resolveHomes();
  if(!registered){IntentFilter f=new IntentFilter();f.addAction(Intent.ACTION_SCREEN_OFF);f.addAction(Intent.ACTION_SCREEN_ON);f.addAction(Intent.ACTION_USER_PRESENT);
   if(Build.VERSION.SDK_INT>=33)registerReceiver(screen,f,Context.RECEIVER_NOT_EXPORTED);else registerReceiver(screen,f);registered=true;}
  if(active())wake(true);
 }
 void wake(boolean force){
  if(!active())return;
  if(!awake){awake=true;needsSeed=true;generation++;}
  if(force&&home)refreshNow();
  handler.removeCallbacks(tick);handler.post(tick);
 }
 boolean transientPackage(String pkg){return pkg==null||pkg.isEmpty()||pkg.equals("com.android.systemui")||pkg.equals("android");}
 @Override public void onAccessibilityEvent(AccessibilityEvent event){
  if(event==null||event.getEventType()!=AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED||event.getPackageName()==null||!active())return;
  String pkg=event.getPackageName().toString();if(transientPackage(pkg))return;
  if(launchers.isEmpty())resolveHomes();
  if(!awake)wake(false);
  lastSignal=System.currentTimeMillis();setForeground(pkg);
 }
 void setForeground(String pkg){
  if(transientPackage(pkg))return;
  foreground=pkg;boolean next=launchers.contains(pkg);
  if(next&&!home){home=true;refreshNow();}
  else if(!next)home=false;
 }
 void refreshNow(){if(!active())return;lastRefresh=SystemClock.elapsedRealtime();Widget.refresh(this,"Home detected");}
 void checkForeground(){
  if(pending||!Usage.allowed(this))return;
  final int token=generation;final boolean seed=needsSeed;
  needsSeed=false;pending=true;
  final long now=System.currentTimeMillis();
  final long start=now-(seed?86400000L:20000L);
  checker.execute(()->{
   String pkg=null;long newest=0;
   try{UsageStatsManager m=getSystemService(UsageStatsManager.class);UsageEvents events=m.queryEvents(start,now);
    UsageEvents.Event event=new UsageEvents.Event();
    while(events!=null&&events.hasNextEvent()){events.getNextEvent(event);if(event.getEventType()==UsageEvents.Event.ACTIVITY_RESUMED&&!transientPackage(event.getPackageName())){
     pkg=event.getPackageName();newest=event.getTimeStamp();
    }}
   }catch(Exception ignored){}
   final String result=pkg;final long stamp=newest;
   handler.post(()->{
    pending=false;if(token!=generation||!awake||!active())return;
    if(result!=null&&stamp>lastUsageEvent){
     lastUsageEvent=stamp;
     if(stamp>=lastSignal-1000L)setForeground(result);
    }else if(seed&&!foreground.isEmpty()&&lastSignal==0)setForeground(foreground);
   });
  });
 }
 void sleep(){awake=false;home=false;generation++;needsSeed=true;lastSignal=0;lastUsageEvent=0;handler.removeCallbacks(tick);}
 @Override public void onInterrupt(){sleep();}
 @Override public void onDestroy(){connected=false;sleep();handler.removeCallbacksAndMessages(null);if(registered){unregisterReceiver(screen);registered=false;}checker.shutdownNow();super.onDestroy();}
}
