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
 static int[] ids(Context c){return AppWidgetManager.getInstance(c).getAppWidgetIds(new ComponentName(c,Widget.class));}
 static void refresh(Context c){Context app=c.getApplicationContext();if(ids(app).length>0)worker.execute(()->update(app,ids(app)));}
 static void update(Context c,int[] ids){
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
  }catch(Exception failure){android.util.Log.w("SOTWidget","Render failed for widget "+id,failure);}finally{for(Bitmap b:bitmaps)b.recycle();}}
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
 @Override public void onUpdate(Context c,AppWidgetManager m,int[] ids){async(c,ids);}
 @Override public void onAppWidgetOptionsChanged(Context c,AppWidgetManager m,int id,Bundle o){async(c,new int[]{id});}
 @Override public void onReceive(Context c,Intent i){if(REFRESH.equals(i.getAction())){int id=i.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,-1);async(c,id<0?ids(c):new int[]{id});}else super.onReceive(c,i);}
 void async(Context c,int[] ids){PendingResult result=goAsync();Context app=c.getApplicationContext();worker.execute(()->{try{update(app,ids);}finally{result.finish();}});}
 @Override public void onDeleted(Context c,int[] ids){for(int id:ids)c.getSharedPreferences("designs",0).edit().remove("widget_"+id).apply();}
}
