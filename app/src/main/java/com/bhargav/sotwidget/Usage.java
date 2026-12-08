package com.bhargav.sotwidget;

import android.app.AppOpsManager;
import android.app.usage.*;
import android.content.*;
import android.content.pm.*;
import android.os.*;
import java.util.*;

final class Usage {
 static final class Snapshot {
  boolean permitted, hasScreenEvents;
  long start, now, end, screen, longest, firstUnlock;
  int unlocks, sessions;
  final ArrayList<long[]> intervals = new ArrayList<>();
  final Map<String,Long> apps = new HashMap<>();
  String duration(long ms) { long m=Math.max(0,ms/60000); return m/60+"h "+String.format(Locale.US,"%02d",m%60)+"m"; }
  List<Map.Entry<String,Long>> ranked() {
   List<Map.Entry<String,Long>> list=new ArrayList<>(apps.entrySet()); list.sort((a,b)->Long.compare(b.getValue(),a.getValue())); return list;
  }
 }
 static boolean allowed(Context c) {
  AppOpsManager a=c.getSystemService(AppOpsManager.class);
  return a!=null && a.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, android.os.Process.myUid(),c.getPackageName())==AppOpsManager.MODE_ALLOWED;
 }
 static String label(Context c,String pkg) {
  try { PackageManager p=c.getPackageManager(); return p.getApplicationLabel(p.getApplicationInfo(pkg,0)).toString(); } catch(Exception e){return pkg;}
 }
 static String home(Context c){
  Intent i=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME);
  ResolveInfo r=c.getPackageManager().resolveActivity(i,PackageManager.MATCH_DEFAULT_ONLY);
  return r==null||r.activityInfo==null?"":r.activityInfo.packageName;
 }
 static Snapshot read(Context c) {
  Snapshot s=new Snapshot(); s.now=System.currentTimeMillis();
  Calendar cal=Calendar.getInstance(); cal.setTimeInMillis(s.now); cal.set(Calendar.HOUR_OF_DAY,0);cal.set(Calendar.MINUTE,0);cal.set(Calendar.SECOND,0);cal.set(Calendar.MILLISECOND,0);
  s.start=cal.getTimeInMillis();cal.add(Calendar.DAY_OF_MONTH,1);s.end=cal.getTimeInMillis();
  s.permitted=allowed(c);if(!s.permitted)return s;
  try {
   UsageStatsManager u=c.getSystemService(UsageStatsManager.class);
   UsageEvents events=u.queryEvents(s.start-48L*3600000,s.now);
   if(events==null)return s;
   UsageEvents.Event e=new UsageEvents.Event();
   boolean on=false, locked=true; long began=-1,last=s.start-48L*3600000; String foreground=null;
   String home=home(c);
   while(events.hasNextEvent()){
    events.getNextEvent(e); long t=Math.max(last,Math.min(s.now,e.getTimeStamp())); int type=e.getEventType(); String pkg=e.getPackageName();
    if(on&&!locked&&foreground!=null&&!foreground.equals(home)&&!foreground.equals("com.android.systemui")) addApp(s,foreground,last,t);
    if(type==UsageEvents.Event.SCREEN_INTERACTIVE){s.hasScreenEvents=true;if(!on){on=true;began=t;}}
    else if(type==UsageEvents.Event.SCREEN_NON_INTERACTIVE){s.hasScreenEvents=true;if(on) close(s,began,t);on=false;began=-1;}
    else if(type==UsageEvents.Event.KEYGUARD_SHOWN){locked=true;}
    else if(type==UsageEvents.Event.KEYGUARD_HIDDEN){locked=false;if(t>=s.start){s.unlocks++;if(s.firstUnlock==0)s.firstUnlock=t;}}
    else if(type==UsageEvents.Event.ACTIVITY_RESUMED){foreground=pkg;}
    else if((type==UsageEvents.Event.ACTIVITY_PAUSED||type==UsageEvents.Event.ACTIVITY_STOPPED)&&Objects.equals(pkg,foreground)){foreground=null;}
    else if(type==UsageEvents.Event.DEVICE_SHUTDOWN||type==UsageEvents.Event.DEVICE_STARTUP){if(on)close(s,began,t);on=false;began=-1;locked=true;foreground=null;}
    last=t;
   }
   if(on){close(s,began,s.now);if(!locked&&foreground!=null&&!foreground.equals(home)&&!foreground.equals("com.android.systemui"))addApp(s,foreground,last,s.now);}
  }catch(Exception e){s.permitted=false;}
  return s;
 }
 static void addApp(Snapshot s,String pkg,long a,long b){long d=b-Math.max(a,s.start);if(d>0)s.apps.put(pkg,s.apps.getOrDefault(pkg,0L)+d);}
 static void close(Snapshot s,long a,long b){a=Math.max(a,s.start);b=Math.min(b,s.now);if(b<=a)return;long d=b-a;s.screen+=d;s.sessions++;s.longest=Math.max(s.longest,d);s.intervals.add(new long[]{a,b});}
}
