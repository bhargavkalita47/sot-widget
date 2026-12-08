package com.bhargav.sotwidget;
import android.app.*;
import android.appwidget.*;
import android.content.*;
import android.os.*;
import android.widget.RemoteViews;
import android.graphics.Bitmap;
import android.content.res.Configuration;
import android.util.SizeF;
import java.util.*;
import java.util.concurrent.*;

public class Widget extends AppWidgetProvider {
 static final String REFRESH="com.bhargav.sotwidget.REFRESH";
 static final ExecutorService worker=Executors.newSingleThreadExecutor();
 static final String PINNED="com.bhargav.sotwidget.PINNED";
 static ComponentName provider(Context c,boolean rail){return new ComponentName(c,rail?VerticalWidget.class:Widget.class);}
 static synchronized void remember(Context c,int id,boolean rail){
  if(id<=0)return;
  android.content.SharedPreferences p=c.getSharedPreferences("widget_registry",0);
  Set<String> known=new HashSet<>(p.getStringSet("ids",Collections.emptySet()));
  known.add(Integer.toString(id));p.edit().putStringSet("ids",known).putBoolean("rail_"+id,rail).apply();
 }
 static synchronized void forget(Context c,int id){
  android.content.SharedPreferences p=c.getSharedPreferences("widget_registry",0);
  Set<String> known=new HashSet<>(p.getStringSet("ids",Collections.emptySet()));
  known.remove(Integer.toString(id));p.edit().putStringSet("ids",known).remove("rail_"+id).apply();
 }
 static boolean isVertical(Context c,int id){
  if(id<=0)return false;
  AppWidgetProviderInfo info=AppWidgetManager.getInstance(c).getAppWidgetInfo(id);
  if(info!=null)return provider(c,true).equals(info.provider);
  return c.getSharedPreferences("widget_registry",0).getBoolean("rail_"+id,false);
 }
 static synchronized int[] ids(Context c){
  AppWidgetManager mgr=AppWidgetManager.getInstance(c);TreeSet<Integer> active=new TreeSet<>();
  for(boolean rail:new boolean[]{false,true}){
   for(int id:mgr.getAppWidgetIds(provider(c,rail))){active.add(id);remember(c,id,rail);}
  }
  // Some launcher callbacks arrive before the provider ID query is refreshed.
  Set<String> known=c.getSharedPreferences("widget_registry",0).getStringSet("ids",Collections.emptySet());
  for(String value:known){try{int id=Integer.parseInt(value);AppWidgetProviderInfo info=mgr.getAppWidgetInfo(id);
    if(info!=null&&(provider(c,false).equals(info.provider)||provider(c,true).equals(info.provider)))active.add(id);else if(info==null&&mgr.getAppWidgetOptions(id).containsKey(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH))active.add(id);
   }catch(RuntimeException ignored){}}
  int[] result=new int[active.size()];int n=0;for(int id:active)result[n++]=id;return result;
 }
 static void refresh(Context c){refresh(c,"Launcher / editor");}
 static void refresh(Context c,String source){
  Context app=c.getApplicationContext();worker.execute(()->{int[] active=ids(app);recordAttempt(app,source,active.length);if(active.length>0)update(app,active,source);});
 }
 static void refreshOne(Context c,int id){Context app=c.getApplicationContext();if(id>0)worker.execute(()->update(app,new int[]{id},"Save / apply"));}
 static void recordAttempt(Context c,String source,int count){c.getSharedPreferences("refresh_status",0).edit().putLong("last_attempt",System.currentTimeMillis()).putString("attempt_source",source).putInt("widget_count",count).apply();}
 static void update(Context c,int[] ids,String source){
  if(ids.length==0)return;Usage.Snapshot s=Usage.read(c);AppWidgetManager mgr=AppWidgetManager.getInstance(c);
  for(int id:ids){ArrayList<Bitmap> bitmaps=new ArrayList<>();try{
   Bundle o=mgr.getAppWidgetOptions(id);Design design=Design.load(c,id);RemoteViews views=null;
   if(Build.VERSION.SDK_INT>=31){
    ArrayList<SizeF> sizes=o.getParcelableArrayList(AppWidgetManager.OPTION_APPWIDGET_SIZES);
    if(sizes!=null&&!sizes.isEmpty()&&sizes.size()<=4){
     Map<SizeF,RemoteViews> variants=new LinkedHashMap<>();
     for(SizeF size:sizes){if(size.getWidth()>0&&size.getHeight()>0)variants.put(size,makeView(c,id,design,s,size.getWidth(),size.getHeight(),sizes.size()>1?420:720,bitmaps));}
     if(!variants.isEmpty())views=new RemoteViews(variants);
    }
   }
   if(views==null){
    boolean landscape=c.getResources().getConfiguration().orientation==Configuration.ORIENTATION_LANDSCAPE;
    int wd=o.getInt(landscape?AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH:AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH,250);
    int hd=o.getInt(landscape?AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT:AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT,220);
    views=makeView(c,id,design,s,wd,hd,720,bitmaps);
   }
   mgr.updateAppWidget(id,views);
   c.getSharedPreferences("refresh_status",0).edit().putLong("last_success",System.currentTimeMillis()).putString("success_source",source).remove("last_error").apply();
   if("Home entry".equals(source))c.getSharedPreferences("refresh_status",0).edit().putLong("last_home_success",System.currentTimeMillis()).apply();
  }catch(Exception failure){android.util.Log.w("SOTWidget","Render failed for widget "+id,failure);c.getSharedPreferences("refresh_status",0).edit().putString("last_error",failure.getClass().getSimpleName()+": "+String.valueOf(failure.getMessage())).apply();}finally{for(Bitmap b:bitmaps)b.recycle();}}
 }
 static RemoteViews makeView(Context c,int id,Design d,Usage.Snapshot s,float wd,float hd,int limit,List<Bitmap> bitmaps){
  float density=c.getResources().getDisplayMetrics().density;float scale=Math.min(density,Math.min(limit/Math.max(wd,1),limit/Math.max(hd,1)));
  int width=Math.max(1,Math.round(wd*scale)),height=Math.max(1,Math.round(hd*scale));
  Bitmap b=d.render(c,s,width,height);bitmaps.add(b);
  RemoteViews v=new RemoteViews(c.getPackageName(),R.layout.widget);v.setImageViewBitmap(R.id.widget_image,b);
  v.setContentDescription(R.id.widget_image,"Screen time "+s.duration(s.screen)+", "+s.unlocks+" unlocks. Tap to refresh.");
  Intent tap=new Intent(c,Widget.class).setAction(REFRESH).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id);
  v.setOnClickPendingIntent(R.id.widget_image,PendingIntent.getBroadcast(c,id,tap,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE));return v;
 }
 @Override public void onUpdate(Context c,AppWidgetManager m,int[] ids){for(int id:ids)remember(c,id,this instanceof VerticalWidget);async(c,ids);}
 @Override public void onAppWidgetOptionsChanged(Context c,AppWidgetManager m,int id,Bundle o){remember(c,id,this instanceof VerticalWidget);async(c,new int[]{id});}
 @Override public void onReceive(Context c,Intent i){
  if(PINNED.equals(i.getAction())){
   int id=i.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,-1);
   if(id>0){remember(c,id,isVertical(c,id));async(c,new int[]{id});}
  }else if(REFRESH.equals(i.getAction())){int id=i.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,-1);if(id>0)remember(c,id,isVertical(c,id));async(c,id<0?ids(c):new int[]{id},"Tap");}else super.onReceive(c,i);
 }
 void async(Context c,int[] ids){async(c,ids,"Android widget event");}
 void async(Context c,int[] ids,String source){PendingResult result=goAsync();Context app=c.getApplicationContext();worker.execute(()->{try{recordAttempt(app,source,ids.length);update(app,ids,source);}finally{result.finish();}});}
 @Override public void onDeleted(Context c,int[] ids){for(int id:ids){forget(c,id);c.getSharedPreferences("designs",0).edit().remove("widget_"+id).apply();}}
}
