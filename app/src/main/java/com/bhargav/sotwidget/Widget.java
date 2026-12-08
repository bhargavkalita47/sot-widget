package com.bhargav.sotwidget;
import android.app.*;
import android.appwidget.*;
import android.content.*;
import android.os.*;
import android.widget.RemoteViews;
import android.graphics.Bitmap;
import java.util.concurrent.*;

public class Widget extends AppWidgetProvider {
 static final String REFRESH="com.bhargav.sotwidget.REFRESH";
 static final ExecutorService worker=Executors.newSingleThreadExecutor();
 static int[] ids(Context c){return AppWidgetManager.getInstance(c).getAppWidgetIds(new ComponentName(c,Widget.class));}
 static void refresh(Context c){Context app=c.getApplicationContext();if(ids(app).length>0)worker.execute(()->update(app,ids(app)));}
 static void update(Context c,int[] ids){if(ids.length==0)return;Usage.Snapshot s=Usage.read(c);AppWidgetManager mgr=AppWidgetManager.getInstance(c);for(int id:ids){try{Bundle o=mgr.getAppWidgetOptions(id);int wd=o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH,250),hd=o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT,220);float density=c.getResources().getDisplayMetrics().density;float scale=Math.min(density,Math.min(720f/Math.max(wd,1),720f/Math.max(hd,1)));int w=Math.max(64,(int)(wd*scale)),h=Math.max(64,(int)(hd*scale));Bitmap b=Design.load(c,id).render(c,s,w,h);
 RemoteViews v=new RemoteViews(c.getPackageName(),R.layout.widget);v.setImageViewBitmap(R.id.widget_image,b);
 v.setContentDescription(R.id.widget_image,"Screen time "+s.duration(s.screen)+", "+s.unlocks+" unlocks. Tap to refresh.");
 Intent tap=new Intent(c,Widget.class).setAction(REFRESH).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id);
 v.setOnClickPendingIntent(R.id.widget_image,PendingIntent.getBroadcast(c,id,tap,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE));mgr.updateAppWidget(id,v);b.recycle();
 }catch(Exception ignored){}}}
 @Override public void onUpdate(Context c,AppWidgetManager m,int[] ids){async(c,ids);}
 @Override public void onAppWidgetOptionsChanged(Context c,AppWidgetManager m,int id,Bundle o){async(c,new int[]{id});}
 @Override public void onReceive(Context c,Intent i){if(REFRESH.equals(i.getAction())){int id=i.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,-1);async(c,id<0?ids(c):new int[]{id});}else super.onReceive(c,i);}
 void async(Context c,int[] ids){PendingResult result=goAsync();Context app=c.getApplicationContext();worker.execute(()->{try{update(app,ids);}finally{result.finish();}});}
 @Override public void onDeleted(Context c,int[] ids){for(int id:ids)c.getSharedPreferences("designs",0).edit().remove("widget_"+id).apply();}
}
