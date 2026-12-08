package com.bhargav.sotwidget;
import android.content.*;
import android.graphics.*;
import org.json.*;
import java.io.*;
import java.util.*;

final class Design {
 static final String[] TYPES={"Screen time","Unlocks","24h timeline","Daily percentage","Top apps","Hourly bars","Longest session","Average session","First unlock","Last updated","Text","Line","Rectangle","Circle"};
 static class Layer {
  String type="Screen time", text="", font="sans-serif-light"; float x=5,y=5,w=90,h=20,size=8,rotation=0; int color=0xffeeeeee,opacity=100; boolean visible=true,label=true; String align="Left";
  JSONObject json(){JSONObject o=new JSONObject();try{o.put("type",type).put("text",text).put("font",font).put("x",x).put("y",y).put("w",w).put("h",h).put("size",size).put("rotation",rotation).put("color",color).put("opacity",opacity).put("visible",visible).put("label",label).put("align",align);}catch(Exception ignored){}return o;}
  static Layer parse(JSONObject o){Layer l=new Layer();l.type=o.optString("type",l.type);l.text=o.optString("text");l.font=o.optString("font",l.font);l.x=clamp(o.optDouble("x",5),0,100);l.y=clamp(o.optDouble("y",5),0,100);l.w=clamp(o.optDouble("w",90),1,100);l.h=clamp(o.optDouble("h",20),1,100);l.size=clamp(o.optDouble("size",8),1,40);l.rotation=clamp(o.optDouble("rotation",0),-180,180);l.color=o.optInt("color",l.color);l.opacity=(int)clamp(o.optInt("opacity",100),0,100);l.visible=o.optBoolean("visible",true);l.label=o.optBoolean("label",true);l.align=o.optString("align","Left");return l;}
 }
 static float clamp(double x,float min,float max){return (float)Math.max(min,Math.min(max,x));}
 ArrayList<Layer> layers=new ArrayList<>();int background=0xff000000, opacity=0;int appCount=3;int aspect=100;
 static Design preset(boolean compact){Design d=new Design();if(compact){d.add("Screen time",4,3,92,44,22);d.add("Unlocks",4,51,92,40,14);}else{d.add("Screen time",4,3,55,22,10);d.add("Unlocks",64,3,32,22,10);d.add("Daily percentage",4,27,92,10,4);d.add("24h timeline",4,40,92,13,4);d.add("Top apps",4,56,92,42,5);}return d;}
 Layer add(String t,float x,float y,float w,float h,float size){Layer l=new Layer();l.type=t;l.x=x;l.y=y;l.w=w;l.h=h;l.size=size;layers.add(l);return l;}
 JSONObject json(){JSONObject o=new JSONObject();try{JSONArray a=new JSONArray();for(Layer l:layers)a.put(l.json());o.put("layers",a).put("background",background).put("opacity",opacity).put("appCount",appCount).put("aspect",aspect);}catch(Exception ignored){}return o;}
 static Design parse(String raw)throws JSONException{JSONObject o=new JSONObject(raw);Design d=new Design();d.background=o.optInt("background",d.background);d.opacity=(int)clamp(o.optInt("opacity",0),0,100);d.appCount=(int)clamp(o.optInt("appCount",3),1,8);d.aspect=(int)clamp(o.optInt("aspect",100),30,200);JSONArray a=o.getJSONArray("layers");if(a.length()>40)throw new JSONException("Maximum 40 layers");for(int i=0;i<a.length();i++)d.layers.add(Layer.parse(a.getJSONObject(i)));return d;}
 static Design load(Context c,int id){String raw=c.getSharedPreferences("designs",0).getString("widget_"+id,null);if(raw==null&&id!=0)raw=c.getSharedPreferences("designs",0).getString("widget_0",null);try{return parse(raw);}catch(Exception e){return preset(false);}}
 void save(Context c,int id){c.getSharedPreferences("designs",0).edit().putString("widget_"+id,json().toString()).apply();}
 static int alpha(int col,int opacity){return (col&0xffffff)|((int)(Color.alpha(col)*opacity/100f)<<24);}
 static Typeface face(Context c,String f){try{if(f.startsWith("file:"))return Typeface.createFromFile(new File(c.getFilesDir(),new File(f.substring(5)).getName()));}catch(Exception ignored){}return Typeface.create(f.startsWith("file:")?"sans-serif":f,Typeface.NORMAL);}
 Bitmap render(Context ctx,Usage.Snapshot s,int width,int height){Bitmap b=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(b);draw(ctx,c,s,width,height);return b;}
 void draw(Context ctx,Canvas c,Usage.Snapshot s,float W,float H){
  c.drawColor(alpha(background,opacity));float base=Math.min(W,H);Paint p=new Paint(3);
  for(Layer l:layers){if(!l.visible)continue;float x=W*l.x/100,y=H*l.y/100,w=W*l.w/100,h=H*l.h/100;int col=alpha(l.color,l.opacity);
   c.save();c.rotate(l.rotation,x+w/2,y+h/2);c.clipRect(x,y,x+w,y+h);p.setColor(col);p.setTypeface(face(ctx,l.font));p.setStrokeWidth(Math.max(1,base*l.size/500));float fs=base*l.size/100;
   String value="";
   switch(l.type){
    case "Screen time":value=s.hasScreenEvents?s.duration(s.screen):"—";break;
    case "Unlocks":value=""+s.unlocks;break;
    case "Longest session":value=s.duration(s.longest);break;
    case "Average session":value=s.duration(s.sessions==0?0:s.screen/s.sessions);break;
    case "First unlock":value=s.firstUnlock==0?"—":android.text.format.DateFormat.getTimeFormat(ctx).format(new Date(s.firstUnlock));break;
    case "Last updated":value=android.text.format.DateFormat.getTimeFormat(ctx).format(new Date(s.now));break;
    case "Text":value=l.text;break;
    case "Line":c.drawLine(x,y+h/2,x+w,y+h/2,p);c.restore();continue;
    case "Rectangle":c.drawRect(x,y,x+w,y+h,p);c.restore();continue;
    case "Circle":c.drawOval(x,y,x+w,y+h,p);c.restore();continue;
    case "Daily percentage":{
     float frac=Math.min(1,s.screen/(float)(s.end-s.start));float top=y;
     if(l.label){drawText(c,p,"Daily usage  ·  "+String.format(Locale.US,"%.1f%%",frac*100),x,y,w,fs,l.align);top+=fs*1.3f;}
     bar(c,p,col,x,top,w,Math.max(2,Math.min(h-(top-y),base*.012f)),frac);c.restore();continue;}
    case "24h timeline":case "Hourly bars":{
     float top=y;if(l.label){drawText(c,p,l.type,x,y,w,fs,l.align);top+=fs*1.3f;}
     float bottom=y+h-fs*1.25f;float bh=Math.max(2,bottom-top);
     if(l.type.equals("24h timeline")){
      p.setColor(alpha(col,18));c.drawRect(x,top,x+w,top+bh,p);p.setColor(col);
      for(long[] r:s.intervals){float a=(r[0]-s.start)/(float)(s.end-s.start),z=(r[1]-s.start)/(float)(s.end-s.start);c.drawRect(x+w*a,top,x+w*z,top+bh,p);}
      float now=(s.now-s.start)/(float)(s.end-s.start);p.setColor(alpha(col,65));c.drawLine(x+w*now,top,x+w*now,top+bh,p);
     }else{for(int i=0;i<24;i++){long a=s.start+(s.end-s.start)*i/24,z=s.start+(s.end-s.start)*(i+1)/24,total=0;for(long[] r:s.intervals)total+=Math.max(0,Math.min(z,r[1])-Math.max(a,r[0]));float xx=x+i*w/24,bw=w/24*.72f;p.setColor(alpha(col,15));c.drawRect(xx,top,xx+bw,top+bh,p);p.setColor(col);c.drawRect(xx,top+bh*(1-total/(float)(z-a)),xx+bw,top+bh,p);}}
     p.setColor(col);for(int i=0;i<=4;i++){String t=String.format(Locale.US,"%02d",i*6);p.setTextSize(fs*.8f);float xx=x+w*i/4;float tw=p.measureText(t);c.drawText(t,Math.min(x+w-tw,Math.max(x,xx-tw/2)),y+h-fs*.13f,p);}c.restore();continue;}
    case "Top apps":{
     float top=y;if(l.label){drawText(c,p,"Most used apps",x,y,w,fs,l.align);top+=fs*1.4f;}List<Map.Entry<String,Long>> a=s.ranked();int n=Math.min(appCount,a.size());
     if(n==0){drawText(c,p,s.permitted?"No app data yet":"Grant usage access",x,top,w,fs,l.align);}
     else{float row=Math.min(fs*2.1f,Math.max(1,(y+h-top)/n));for(int i=0;i<n;i++){Map.Entry<String,Long> e=a.get(i);p.setColor(col);String dur=s.duration(e.getValue());float f=Math.min(fs,row*.6f);drawText(c,p,Usage.label(ctx,e.getKey()),x,top,w*.65f,f,"Left");drawText(c,p,dur,x+w*.65f,top,w*.35f,f,"Right");bar(c,p,col,x,top+row*.75f,w,Math.max(1,row*.1f),e.getValue()/(float)a.get(0).getValue());top+=row;}}
     c.restore();continue;}
   }
   if(!s.permitted&&!l.type.equals("Text")&&!l.type.equals("Last updated"))value="—";
   float top=y;if(l.label&&!l.type.equals("Text")){drawText(c,p,l.type,x,top,w,Math.min(fs*.42f,h*.28f),l.align);top+=Math.min(fs*.55f,h*.35f);}
   drawText(c,p,value,x,top,w,Math.min(fs,(y+h-top)*.9f),l.align);c.restore();
  }
 }
 static void drawText(Canvas c,Paint p,String t,float x,float y,float w,float size,String align){p.setTextSize(Math.max(1,size));p.setTextAlign(Paint.Align.LEFT);if(p.measureText(t)>w)p.setTextSize(Math.max(1,p.getTextSize()*w/p.measureText(t)));float tw=p.measureText(t);float at=align.equals("Right")?x+w-tw:align.equals("Center")?x+(w-tw)/2:x;c.drawText(t,at,y-p.ascent(),p);}
 static void bar(Canvas c,Paint p,int col,float x,float y,float w,float h,float frac){p.setColor(alpha(col,20));c.drawRoundRect(x,y,x+w,y+h,h/2,h/2,p);p.setColor(col);c.drawRoundRect(x,y,x+w*Math.max(0,Math.min(1,frac)),y+h,h/2,h/2,p);}
}
