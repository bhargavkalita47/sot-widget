package com.bhargav.sotwidget;
import android.accessibilityservice.AccessibilityService;
import android.app.KeyguardManager;
import android.content.*;
import android.os.*;
import android.view.accessibility.AccessibilityEvent;

public class HomeMonitor extends AccessibilityService {
 final Handler handler=new Handler(Looper.getMainLooper());boolean home=false;String launcher="";boolean registered;
 final Runnable tick=new Runnable(){public void run(){if(home&&active()){Widget.refresh(HomeMonitor.this);handler.postDelayed(this,60000);}else stop();}};
 boolean active(){return getSystemService(PowerManager.class).isInteractive()&&!getSystemService(KeyguardManager.class).isKeyguardLocked();}
 final BroadcastReceiver screen=new BroadcastReceiver(){public void onReceive(Context c,Intent i){if(Intent.ACTION_SCREEN_OFF.equals(i.getAction()))stop();else if(Intent.ACTION_USER_PRESENT.equals(i.getAction()))Widget.refresh(c);}};
 @Override protected void onServiceConnected(){launcher=Usage.home(this);IntentFilter f=new IntentFilter();f.addAction(Intent.ACTION_SCREEN_OFF);f.addAction(Intent.ACTION_USER_PRESENT);if(Build.VERSION.SDK_INT>=33)registerReceiver(screen,f,Context.RECEIVER_NOT_EXPORTED);else registerReceiver(screen,f);registered=true;}
 @Override public void onAccessibilityEvent(AccessibilityEvent e){if(e.getEventType()!=AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED||e.getPackageName()==null)return;String pkg=e.getPackageName().toString();if(launcher.isEmpty())launcher=Usage.home(this);boolean next=pkg.equals(launcher)&&active();if(next&&!home){home=true;handler.removeCallbacks(tick);handler.post(tick);}else if(!next)stop();}
 void stop(){home=false;handler.removeCallbacks(tick);}
 @Override public void onInterrupt(){stop();}
 @Override public void onDestroy(){stop();if(registered)unregisterReceiver(screen);super.onDestroy();}
}
