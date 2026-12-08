package com.bhargav.sotwidget;
import android.content.*;
import android.graphics.*;
import org.json.*;
import java.io.*;
import java.util.*;

final class Design {
 static final String[] TYPES={"Screen time","Unlocks","24h timeline","Daily percentage","Top apps","Hourly bars","Longest session","Average session","First unlock","Last updated","Text","Line","Rectangle","Circle"};
 static class Layer {
  String type="Screen time", text="", font="sans-serif-light"; float x=5,y=5,w=90,h=20,size=8,rotation=0; int color=0xffeeeeee,opacity=100; boolean visible=true,label=true,timestamps=true,nowMarker=true; int markerWidth=24; String align="Left";
  JSONObject json(){JSONObject o=new JSONObject();try{o.put("type",type).put("text",text).put("font",font).put("x",x).put("y",y).put("w",w).put("h",h).put("size",size).put("rotation",rotation).put("color",color).put("opacity",opacity).put("visible",visible).put("label",label).put("timestamps",timestamps).put("nowMarker",nowMarker).put("markerWidth",markerWidth).put("align",align);}catch(Exception ignored){}return o;}
  static Layer parse(JSONObject o){Layer l=new Layer();l.type=o.optString("type",l.type);l.text=o.optString("text");l.font=o.optString("font",l.font);l.x=clamp(o.optDouble("x",5),0,100);l.y=clamp(o.optDouble("y",5),0,100);l.w=clamp(o.optDouble("w",90),1,100);l.h=clamp(o.optDouble("h",20),1,100);l.size=clamp(o.optDouble("size",8),1,40);l.rotation=clamp(o.optDouble("rotation",0),-180,180);l.color=o.optInt("color",l.color);l.opacity=(int)clamp(o.optInt("opacity",100),0,100);l.visible=o.optBoolean("visible",true);l.label=o.optBoolean("label",true);l.timestamps=o.optBoolean("timestamps",true);l.nowMarker=o.optBoolean("nowMarker",true);l.markerWidth=(int)clamp(o.optInt("markerWidth",24),10,65);l.align=o.optString("align","Left");return l;}
 }
 static float clamp(double x,float min,float max){return (float)Math.max(min,Math.min(max,x));}
 ArrayList<Layer> layers=new ArrayList<>();int background=0xff101b25, opacity=0;int appCount=3;int aspect=100;int corner=6; String presetName="Dashboard"; boolean fitContent=false;
 static final String[] PRESETS={"Vertical Rail","Dashboard","Minimal Stats","Compact Stack","Glass Dashboard","Focus"};
 static final String[] DESCRIPTIONS={"Rotated screen time and unlocks beside a slim 24h timeline.","All your daily activity, refined.","Two large numbers and a quiet progress line.","Small footprint, large typography.","A soft rounded translucent surface.","Screen time, unlocks and your most-used app."};
 static Design preset(boolean compact){return preset(compact?"Compact Stack":"Dashboard");}
 static Design preset(String name){
  Design d=new Design();d.presetName=name;
  switch(name){
   case "Vertical Rail": {
    try{return parse("{\"layers\":[{\"type\":\"Screen time\",\"text\":\"\",\"font\":\"sans-serif-light\",\"x\":36.2841682434082,\"y\":65.771484375,\"w\":28,\"h\":17,\"size\":15,\"rotation\":-90,\"color\":-854537,\"opacity\":100,\"visible\":true,\"label\":false,\"timestamps\":true,\"align\":\"Left\"},{\"type\":\"Unlocks\",\"text\":\"\",\"font\":\"sans-serif-light\",\"x\":39.045562744140625,\"y\":18.83240509033203,\"w\":8,\"h\":6,\"size\":8.5,\"rotation\":-90,\"color\":-854537,\"opacity\":50,\"visible\":true,\"label\":false,\"timestamps\":true,\"align\":\"Right\"},{\"type\":\"24h timeline\",\"text\":\"\",\"font\":\"sans-serif\",\"x\":0,\"y\":46.93666076660156,\"w\":86,\"h\":10,\"size\":5.5,\"rotation\":-90,\"color\":-854537,\"opacity\":100,\"visible\":true,\"label\":false,\"timestamps\":false,\"align\":\"Left\"}],\"background\":-15721691,\"opacity\":0,\"appCount\":3,\"aspect\":78,\"corner\":6,\"presetName\":\"Vertical Rail\",\"fitContent\":true}");}catch(JSONException impossible){throw new IllegalStateException(impossible);}
   }
   case "Minimal Stats":
    d.aspect=160;d.add("Screen time",5,6,56,56,24);d.add("Unlocks",67,6,28,56,24);d.add("Daily percentage",5,70,90,25,6);break;
   case "Compact Stack":
    d.aspect=150;d.appCount=1;d.add("Screen time",5,4,90,48,26);d.add("Unlocks",5,54,44,40,15);d.add("Daily percentage",53,65,42,27,5.8f);break;
   case "Focus":
    d.aspect=125;d.appCount=1;d.add("Screen time",5,5,90,38,21);d.add("Unlocks",5,46,40,24,13);d.add("Daily percentage",50,49,45,22,5);d.add("Top apps",5,74,90,24,6);break;
   case "Glass Dashboard":d.opacity=62;d.corner=7;d.background=0xff13232e;
   default:
    d.aspect=100;d.add("Screen time",6,5,55,26,16);d.add("Unlocks",69,5,25,26,16);
    d.add("Daily percentage",6,33,88,12,4.7f);d.add("24h timeline",6,48,88,15,4.2f);d.add("Top apps",6,68,88,29,4.8f);break;
  }
  for(Layer l:d.layers){l.color=0xfff2f5f7;l.font=l.type.equals("Screen time")||l.type.equals("Unlocks")?"sans-serif-light":"sans-serif";if(l.type.equals("Unlocks")&&!name.equals("Compact Stack")&&!name.equals("Focus"))l.align="Right";}
  return d;
 }
 static Usage.Snapshot sample(){Usage.Snapshot s=new Usage.Snapshot();s.permitted=true;s.hasScreenEvents=true;s.start=0;s.end=86400000;s.now=15*3600000;s.screen=3*3600000+5*60000;s.unlocks=54;s.sessions=8;s.longest=42*60000;s.firstUnlock=7*3600000;
  long[][] times={{0,7},{19,45},{85,124},{430,448},{510,529},{710,752},{850,884}};for(long[] t:times)s.intervals.add(new long[]{t[0]*60000,t[1]*60000});s.apps.put("Instagram",43*60000L);s.apps.put("Chrome",33*60000L);s.apps.put("ChatGPT",22*60000L);return s;}
 Layer add(String t,float x,float y,float w,float h,float size){Layer l=new Layer();l.type=t;l.x=x;l.y=y;l.w=w;l.h=h;l.size=size;layers.add(l);return l;}
 JSONObject json(){JSONObject o=new JSONObject();try{JSONArray a=new JSONArray();for(Layer l:layers)a.put(l.json());o.put("layers",a).put("background",background).put("opacity",opacity).put("appCount",appCount).put("aspect",aspect).put("corner",corner).put("presetName",presetName).put("fitContent",fitContent);}catch(Exception ignored){}return o;}
 static Design parse(String raw)throws JSONException{JSONObject o=new JSONObject(raw);Design d=new Design();d.background=o.optInt("background",d.background);d.opacity=(int)clamp(o.optInt("opacity",0),0,100);d.appCount=(int)clamp(o.optInt("appCount",3),1,8);d.aspect=(int)clamp(o.optInt("aspect",100),30,200);d.corner=(int)clamp(o.optInt("corner",6),0,25);d.presetName=o.optString("presetName","Custom");d.fitContent=o.optBoolean("fitContent",false);JSONArray a=o.getJSONArray("layers");if(a.length()>40)throw new JSONException("Maximum 40 layers");for(int i=0;i<a.length();i++)d.layers.add(Layer.parse(a.getJSONObject(i)));return d;}
 static Design load(Context c,int id){
  android.content.SharedPreferences prefs=c.getSharedPreferences("designs",0);
  String raw=prefs.getString("widget_"+id,null);
  boolean rail=Widget.isVertical(c,id);
  if(raw==null&&id!=0){raw=prefs.getString("widget_0",null);if(rail){try{Design custom=parse(raw);if("Vertical Rail".equals(custom.presetName))return custom;}catch(Exception ignored){}return preset("Vertical Rail");}}
  try{return parse(raw);}catch(Exception e){return preset(rail?"Vertical Rail":"Dashboard");}
 }
 void save(Context c,int id){c.getSharedPreferences("designs",0).edit().putString("widget_"+id,json().toString()).apply();}
 static int alpha(int col,int opacity){return (col&0xffffff)|((int)(Color.alpha(col)*opacity/100f)<<24);}
 static Typeface face(Context c,String f){try{if(f.startsWith("file:"))return Typeface.createFromFile(new File(c.getFilesDir(),new File(f.substring(5)).getName()));}catch(Exception ignored){}return Typeface.create(f.startsWith("file:")?"sans-serif":f,Typeface.NORMAL);}
 // Stable geometric bounds, not the current text's ink bounds. Digits and app names
 // can change without shifting the widget between refreshes.
 RectF contentBounds(float w,float h){
  if(opacity>0)return new RectF(0,0,w,h);
  RectF all=null;
  for(Layer l:layers){
   if(!l.visible||l.opacity==0||Color.alpha(l.color)==0)continue;
   RectF b=new RectF(w*l.x/100,h*l.y/100,w*(l.x+l.w)/100,h*(l.y+l.h)/100);
   Matrix m=new Matrix();m.setRotate(l.rotation,b.centerX(),b.centerY());m.mapRect(b);
   if(all==null)all=new RectF(b);else all.union(b);
  }
  if(all==null||all.width()<1||all.height()<1)return new RectF(0,0,w,h);
  float pad=Math.min(w,h)*.025f;all.inset(-pad,-pad);return all;
 }
 float logicalWidth(){return 1000f*aspect/100f;}
 float logicalHeight(){return 1000f;}
 Bitmap render(Context ctx,Usage.Snapshot s,int width,int height){
  Bitmap b=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(b);
  if(!fitContent){draw(ctx,c,s,width,height);return b;}
  float lw=logicalWidth(),lh=logicalHeight();RectF bounds=contentBounds(lw,lh);
  float scale=Math.min(width/bounds.width(),height/bounds.height());
  c.translate((width-bounds.width()*scale)/2,(height-bounds.height()*scale)/2);
  c.scale(scale,scale);c.translate(-bounds.left,-bounds.top);draw(ctx,c,s,lw,lh);return b;
 }
 void draw(Context ctx,Canvas c,Usage.Snapshot s,float W,float H){
  float base=Math.min(W,H);Paint p=new Paint(3);p.setColor(alpha(background,opacity));float cornerRadius=base*corner/100f;c.drawRoundRect(0,0,W,H,cornerRadius,cornerRadius,p);
  for(Layer l:layers){if(!l.visible)continue;float x=W*l.x/100,y=H*l.y/100,w=W*l.w/100,h=H*l.h/100;int col=alpha(l.color,l.opacity);
   c.save();c.rotate(l.rotation,x+w/2,y+h/2);c.clipRect(x,y,x+w,y+h);p.setColor(col);p.setTypeface(face(ctx,l.font));p.setStrokeWidth(Math.max(1,base*l.size/500));float fs=base*l.size/100;
   String value="";
   switch(l.type){
    case "Screen time":value=s.hasScreenEvents?duration(s.screen):"—";break;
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
     float frac=Math.max(0,Math.min(1,s.screen/(float)Math.max(1,s.end-s.start)));float top=y;
     if(l.label){p.setColor(alpha(col,70));drawText(c,p,"Daily usage",x,y,w*.65f,fs,"Left");p.setColor(col);drawText(c,p,s.permitted?String.format(Locale.US,"%.1f%%",frac*100):"—",x+w*.65f,y,w*.35f,fs,"Right");top+=fs*1.65f;}
     bar(c,p,col,x,top,w,Math.max(1,Math.min(h-(top-y),base*.009f)),frac);c.restore();continue;}
    case "24h timeline":case "Hourly bars":{
     float top=y;if(l.label){p.setColor(alpha(col,70));drawText(c,p,l.type.equals("24h timeline")?"Activity today":l.type,x,y,w,fs,l.align);top+=fs*1.5f;}
     float bottom=y+h-(l.timestamps?fs*1.25f:0);float bh=Math.max(2,Math.min(bottom-top,l.type.equals("24h timeline")?base*.027f:bottom-top));
     float overhang=0;
     if(l.type.equals("24h timeline")&&l.nowMarker){
      // Reserve equal room on both sides of the track inside the layer clip.
      float available=Math.max(0,bottom-top);
      bh=Math.min(bh,available/1.9f);
      overhang=bh*.45f;
      top+=overhang;
     }
     if(l.type.equals("24h timeline")){
      p.setColor(alpha(col,15));c.drawRoundRect(x,top,x+w,top+bh,bh/2,bh/2,p);p.setColor(col);
      for(long[] r:s.intervals){float a=(r[0]-s.start)/(float)(s.end-s.start),z=(r[1]-s.start)/(float)(s.end-s.start);float left=x+w*a,right=x+w*z;c.drawRoundRect(left,top,Math.min(x+w,Math.max(left+1,right)),top+bh,Math.min(bh/2,1.5f),Math.min(bh/2,1.5f),p);}
      // Current-time cursor: a contrasting crossbar, independent of the usage intervals.
      // The same local geometry rotates with the timeline layer.
      if(l.nowMarker){
       float fraction=clamp((s.now-s.start)/(double)Math.max(1,s.end-s.start),0,1);
       float marker=Math.min(w,Math.max(1.5f,bh*l.markerWidth/100f));
       float at=clamp(x+w*fraction,x+marker/2,x+w-marker/2);
       // A solid blue cursor centered on the track; rotation preserves symmetry.
       p.setColor(alpha(0xff4da3ff,l.opacity));
       c.drawRect(at-marker/2,top-overhang,at+marker/2,top+bh+overhang,p);
      }
     }else{for(int i=0;i<24;i++){long a=s.start+(s.end-s.start)*i/24,z=s.start+(s.end-s.start)*(i+1)/24,total=0;for(long[] r:s.intervals)total+=Math.max(0,Math.min(z,r[1])-Math.max(a,r[0]));float xx=x+i*w/24,bw=w/24*.72f;p.setColor(alpha(col,15));c.drawRect(xx,top,xx+bw,top+bh,p);p.setColor(col);c.drawRect(xx,top+bh*(1-total/(float)(z-a)),xx+bw,top+bh,p);}}
     if(l.timestamps){p.setColor(alpha(col,60));for(int i=0;i<=4;i++){String t=String.format(Locale.US,"%02d",i*6);p.setTextSize(fs*.8f);float xx=x+w*i/4;float tw=p.measureText(t);c.drawText(t,Math.min(x+w-tw,Math.max(x,xx-tw/2)),top+bh+overhang+fs*1.1f,p);}}c.restore();continue;}
    case "Top apps":{
     float top=y;if(l.label){p.setColor(alpha(col,70));drawText(c,p,appCount==1?"Most used app":"Most used apps",x,top,w,fs,l.align);top+=fs*1.6f;}List<Map.Entry<String,Long>> a=s.ranked();int n=Math.min(appCount,a.size());
     if(n==0){p.setColor(alpha(col,75));drawText(c,p,s.permitted?"No app data yet":"Grant usage access",x,top,w,fs,l.align);}
     else{float row=Math.max(1,(y+h-top)/n);for(int i=0;i<n;i++){Map.Entry<String,Long> e=a.get(i);p.setColor(col);String dur=duration(e.getValue());float f=Math.min(fs,row*.52f);float dot=base*.009f;c.drawCircle(x+dot,top+f*.62f,dot,p);drawText(c,p,Usage.label(ctx,e.getKey()),x+dot*3.5f,top,w*.65f-dot*3.5f,f,"Left");p.setColor(alpha(col,80));drawText(c,p,dur,x+w*.68f,top,w*.32f,f,"Right");bar(c,p,col,x+dot*3.5f,top+row*.74f,w-dot*3.5f,Math.max(1,Math.min(row*.065f,base*.0045f)),e.getValue()/(float)a.get(0).getValue());top+=row;}}
     c.restore();continue;}
   }
   if(!s.permitted&&!l.type.equals("Text")&&!l.type.equals("Last updated"))value="—";
   float top=y;if(l.label&&!l.type.equals("Text")){p.setColor(alpha(col,70));p.setTypeface(Typeface.create("sans-serif",Typeface.NORMAL));drawText(c,p,l.type,x,top,w,Math.min(fs*.32f,h*.24f),l.align);top+=Math.min(fs*.48f,h*.31f);p.setColor(col);p.setTypeface(face(ctx,l.font));}
   drawText(c,p,value,x,top,w,Math.min(fs,(y+h-top)*.9f),l.align);c.restore();
  }
 }
 static String duration(long ms){long m=Math.max(0,ms/60000);return m<60?m+"m":m/60+"h "+String.format(Locale.US,"%02d",m%60)+"m";}
 static void drawText(Canvas c,Paint p,String t,float x,float y,float w,float size,String align){p.setTextSize(Math.max(1,size));p.setTextAlign(Paint.Align.LEFT);if(p.measureText(t)>w)p.setTextSize(Math.max(1,p.getTextSize()*w/p.measureText(t)));float tw=p.measureText(t);float at=align.equals("Right")?x+w-tw:align.equals("Center")?x+(w-tw)/2:x;c.drawText(t,at,y-p.ascent(),p);}
 static void bar(Canvas c,Paint p,int col,float x,float y,float w,float h,float frac){p.setColor(alpha(col,15));c.drawRoundRect(x,y,x+w,y+h,h/2,h/2,p);p.setColor(col);c.drawRoundRect(x,y,x+w*Math.max(0,Math.min(1,frac)),y+h,h/2,h/2,p);}
}
