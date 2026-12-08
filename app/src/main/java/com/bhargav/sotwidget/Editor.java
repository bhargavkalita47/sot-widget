package com.bhargav.sotwidget;

import android.app.*;
import android.appwidget.*;
import android.content.*;
import android.graphics.*;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.*;

public class Editor extends Activity {
 int id=0,selected=0; boolean configuring=false,building=false; Design design; Usage.Snapshot snapshot=new Usage.Snapshot();
 LinearLayout root,controls; Preview preview; Spinner layers; TextView status; final android.os.Handler handler=new android.os.Handler(Looper.getMainLooper());
 final Runnable pulse=new Runnable(){public void run(){loadStats();handler.postDelayed(this,60000);}};
 @Override public void onCreate(Bundle state){super.onCreate(state);int requested=getIntent().getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,AppWidgetManager.INVALID_APPWIDGET_ID);configuring=requested!=AppWidgetManager.INVALID_APPWIDGET_ID;id=configuring?requested:0;if(configuring)setResult(RESULT_CANCELED);design=Design.load(this,id);snapshot.now=System.currentTimeMillis();snapshot.start=snapshot.now-1;snapshot.end=snapshot.now+86400000;show();}
 @Override public void onResume(){super.onResume();handler.removeCallbacks(pulse);handler.post(pulse);}
 @Override public void onPause(){handler.removeCallbacks(pulse);super.onPause();}
 void loadStats(){Widget.worker.execute(()->{Usage.Snapshot s=Usage.read(this);runOnUiThread(()->{if(isFinishing()||isDestroyed())return;snapshot=s;if(preview!=null)preview.invalidate();if(status!=null)status.setText(s.permitted?(s.hasScreenEvents?"Live device data · "+s.duration(s.screen)+" today":"Usage access granted · waiting for screen events"):"Usage access required");});});}
 int dp(float x){return Math.round(x*getResources().getDisplayMetrics().density);}
 LinearLayout vertical(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);return l;}
 TextView text(String s,int size){TextView v=new TextView(this);v.setText(s);v.setTextSize(size);v.setTextColor(0xffeeeeee);v.setPadding(0,dp(5),0,dp(5));return v;}
 void heading(LinearLayout parent,String s){TextView t=text(s,18);t.setTextColor(0xffa9c7d8);parent.addView(t);}
 void button(LinearLayout parent,String title,Runnable action){Button b=new Button(this);b.setText(title);b.setAllCaps(false);b.setOnClickListener(v->action.run());parent.addView(b,new LinearLayout.LayoutParams(-1,-2));}
 void row(LinearLayout parent,String[] labels,Runnable[] actions){LinearLayout l=new LinearLayout(this);l.setOrientation(0);for(int i=0;i<labels.length;i++){final int j=i;Button b=new Button(this);b.setText(labels[i]);b.setAllCaps(false);b.setOnClickListener(v->actions[j].run());l.addView(b,new LinearLayout.LayoutParams(0,-2,1));}parent.addView(l);}
 interface Change {void set(int v);}
 void slider(LinearLayout parent,String name,int min,int max,int value,Change change){TextView t=text(name+"  "+value,13);parent.addView(t);SeekBar s=new SeekBar(this);s.setMax(max-min);s.setProgress(Math.max(0,Math.min(max-min,value-min)));parent.addView(s);s.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onStartTrackingTouch(SeekBar b){}public void onStopTrackingTouch(SeekBar b){}public void onProgressChanged(SeekBar b,int p,boolean from){if(from){t.setText(name+"  "+(p+min));change.set(p+min);preview.invalidate();}}});}
 interface TextChange {void set(String v);}
 void field(LinearLayout parent,String title,String value,TextChange callback){parent.addView(text(title,13));EditText e=new EditText(this);e.setSingleLine();e.setText(value);e.setTextSize(15);parent.addView(e);e.addTextChangedListener(new android.text.TextWatcher(){public void beforeTextChanged(CharSequence s,int st,int count,int after){}public void onTextChanged(CharSequence s,int st,int before,int count){callback.set(s.toString());preview.invalidate();}public void afterTextChanged(android.text.Editable e){}});}
 void choice(LinearLayout parent,String[] values,int index,TextChange c){Spinner s=new Spinner(this);ArrayAdapter<String> a=new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,values);s.setAdapter(a);s.setSelection(Math.max(0,Math.min(index,values.length-1)));parent.addView(s);s.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){public void onNothingSelected(AdapterView<?> p){}public void onItemSelected(AdapterView<?> p,View v,int pos,long id){c.set(values[pos]);}});}
 void toggle(LinearLayout parent,String title,boolean value,java.util.function.Consumer<Boolean> c){Switch s=new Switch(this);s.setText(title);s.setChecked(value);parent.addView(s);s.setOnCheckedChangeListener((b,v)->{c.accept(v);preview.invalidate();});}
 String hex(int c){return String.format(Locale.US,"#%08X",c);}
 void show(){
  ScrollView scroll=new ScrollView(this);root=vertical();root.setBackgroundColor(0xff101419);root.setPadding(dp(16),dp(12),dp(16),dp(24));scroll.addView(root);setContentView(scroll);
  scroll.setOnApplyWindowInsetsListener((v,insets)->{if(Build.VERSION.SDK_INT>=30){android.graphics.Insets bars=insets.getInsets(WindowInsets.Type.systemBars());v.setPadding(bars.left,bars.top,bars.right,bars.bottom);}else{v.setPadding(insets.getSystemWindowInsetLeft(),insets.getSystemWindowInsetTop(),insets.getSystemWindowInsetRight(),insets.getSystemWindowInsetBottom());}return insets;});scroll.requestApplyInsets();
  root.addView(text("SOT / Studio",30));root.addView(text("Design your own home-screen dashboard.",14));
  status=text("Reading usage…",13);root.addView(status);
  row(root,new String[]{"Usage access","Home refresh"},new Runnable[]{()->startActivity(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)),()->new AlertDialog.Builder(this).setTitle("Optional home refresh").setMessage("Enable SOT Widget under Accessibility to detect when your launcher becomes visible. Only foreground package names are inspected; no text, window content, or network access. Refreshes immediately on home and every minute while there. Without it, use tap or periodic refresh.").setPositiveButton("Open settings",(d,w)->startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))).setNegativeButton("Cancel",null).show()});
  if(!configuring){int[] ids=Widget.ids(this);String[] opts=new String[ids.length+1];opts[0]="Default design for new widgets";int selectedIndex=0;for(int i=0;i<ids.length;i++){opts[i+1]="Widget "+ids[i];if(ids[i]==id)selectedIndex=i+1;}choice(root,opts,selectedIndex,v->{int n=v.startsWith("Widget ")?Integer.parseInt(v.substring(7)):0;if(n!=id){id=n;design=Design.load(this,id);selected=0;show();loadStats();}});}
  heading(root,"Preview · drag selected layer");
  preview=new Preview();root.addView(preview,new LinearLayout.LayoutParams(-1,dp(300)));
  slider(root,"Preview aspect (width / height × 100)",30,200,design.aspect,v->{design.aspect=v;});
  row(root,new String[]{"Save / apply","Pin widget"},new Runnable[]{this::save,()->{save();AppWidgetManager m=AppWidgetManager.getInstance(this);if(m.isRequestPinAppWidgetSupported())m.requestPinAppWidget(new ComponentName(this,Widget.class),null,null);else toast("Long press your home screen → Widgets → SOT Widget");}});
  row(root,new String[]{"Dashboard preset","Compact preset"},new Runnable[]{()->preset(false),()->preset(true)});
  row(root,new String[]{"Export JSON","Import JSON"},new Runnable[]{this::exportJson,this::importJson});
  heading(root,"Canvas");
  field(root,"Background colour (#AARRGGBB)",hex(design.background),v->{try{design.background=Color.parseColor(v);}catch(Exception ignored){}});
  slider(root,"Background opacity",0,100,design.opacity,v->design.opacity=v);
  slider(root,"Top apps count",1,8,design.appCount,v->design.appCount=v);
  heading(root,"Layers");
  LinearLayout layerHeader=vertical();root.addView(layerHeader);layers=new Spinner(this);layerHeader.addView(layers);
  row(layerHeader,new String[]{"Add","Duplicate","Delete"},new Runnable[]{this::addLayer,this::duplicate,this::delete});
  row(layerHeader,new String[]{"Move down","Move up"},new Runnable[]{()->move(-1),()->move(1)});
  controls=vertical();root.addView(controls);rebuildLayers();
  button(root,"Save / apply design",this::save);
 }
 void preset(boolean compact){design=Design.preset(compact);selected=0;show();loadStats();}
 void rebuildLayers(){building=true;ArrayList<String> names=new ArrayList<>();for(int i=0;i<design.layers.size();i++)names.add((i+1)+" · "+design.layers.get(i).type);if(names.isEmpty())names.add("No layers");selected=Math.max(0,Math.min(selected,design.layers.size()-1));ArrayAdapter<String> a=new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,names);layers.setAdapter(a);layers.setSelection(selected);layers.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){public void onNothingSelected(AdapterView<?> p){}public void onItemSelected(AdapterView<?> p,View v,int pos,long id){if(!building&&selected!=pos){selected=pos;properties();preview.invalidate();}}});building=false;properties();preview.invalidate();}
 void addLayer(){new AlertDialog.Builder(this).setTitle("Add layer").setItems(Design.TYPES,(d,i)->{design.add(Design.TYPES[i],5,5,90,22,8);selected=design.layers.size()-1;rebuildLayers();}).show();}
 void duplicate(){if(design.layers.isEmpty())return;Design.Layer l=Design.Layer.parse(design.layers.get(selected).json());l.x=Math.min(95,l.x+3);l.y=Math.min(95,l.y+3);design.layers.add(l);selected=design.layers.size()-1;rebuildLayers();}
 void delete(){if(!design.layers.isEmpty()){design.layers.remove(selected);rebuildLayers();}}
 void move(int n){int next=selected+n;if(next>=0&&next<design.layers.size()){Collections.swap(design.layers,selected,next);selected=next;rebuildLayers();}}
 void properties(){controls.removeAllViews();if(design.layers.isEmpty())return;Design.Layer l=design.layers.get(selected);heading(controls,l.type+" properties");
  toggle(controls,"Visible",l.visible,v->l.visible=v);toggle(controls,"Show label",l.label,v->l.label=v);
  if(l.type.equals("Text"))field(controls,"Text",l.text,v->l.text=v);
  slider(controls,"X",0,100,Math.round(l.x),v->l.x=v);slider(controls,"Y",0,100,Math.round(l.y),v->l.y=v);
  slider(controls,"Width",1,100,Math.round(l.w),v->l.w=v);slider(controls,"Height",1,100,Math.round(l.h),v->l.h=v);
  slider(controls,"Font / stroke size",1,40,Math.round(l.size),v->l.size=v);slider(controls,"Rotation",-180,180,Math.round(l.rotation),v->l.rotation=v);
  slider(controls,"Opacity",0,100,l.opacity,v->l.opacity=v);
  field(controls,"Colour (#RRGGBB or #AARRGGBB)",hex(l.color),v->{try{l.color=Color.parseColor(v);}catch(Exception ignored){}});
  String[] aligns={"Left","Center","Right"};choice(controls,aligns,Arrays.asList(aligns).indexOf(l.align),v->{l.align=v;preview.invalidate();});
  String[] fonts={"sans-serif-light","sans-serif","sans-serif-medium","sans-serif-black","sans-serif-condensed","serif","monospace",l.font.startsWith("file:")?l.font:"sans-serif-thin"};
  choice(controls,fonts,Arrays.asList(fonts).indexOf(l.font),v->{l.font=v;preview.invalidate();});
  button(controls,"Import TTF / OTF font",()->{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,101);});
 }
 void save(){design.save(this,id);Widget.refresh(this);toast("Design saved");if(configuring){Intent result=new Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id);setResult(RESULT_OK,result);finish();}}
 void toast(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
 void exportJson(){String json=design.json().toString();EditText e=new EditText(this);e.setText(json);e.setSelectAllOnFocus(true);new AlertDialog.Builder(this).setTitle("Export design JSON").setView(e).setPositiveButton("Copy",(d,w)->{android.content.ClipboardManager cm=getSystemService(android.content.ClipboardManager.class);cm.setPrimaryClip(ClipData.newPlainText("SOT design",json));toast("Copied");}).setNegativeButton("Close",null).show();}
 void importJson(){EditText e=new EditText(this);e.setHint("Paste exported JSON");new AlertDialog.Builder(this).setTitle("Import design").setView(e).setPositiveButton("Import",(d,w)->{try{design=Design.parse(e.getText().toString());selected=0;show();loadStats();}catch(Exception x){toast("Invalid design JSON");}}).setNegativeButton("Cancel",null).show();}
 @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);if(request!=101||result!=RESULT_OK||data==null||data.getData()==null||design.layers.isEmpty())return;File f=new File(getFilesDir(),"font_"+System.currentTimeMillis());try(InputStream in=getContentResolver().openInputStream(data.getData());OutputStream out=new FileOutputStream(f)){if(in==null)throw new IOException();byte[] b=new byte[8192];int n,total=0;while((n=in.read(b))>0){total+=n;if(total>20*1024*1024)throw new IOException("File too large");out.write(b,0,n);}out.flush();Typeface.createFromFile(f);design.layers.get(selected).font="file:"+f.getName();properties();preview.invalidate();}catch(Exception e){f.delete();toast("Cannot load this font");}}
 class Preview extends View {
  Paint p=new Paint(3);float ox,oy,w,h,downX,downY,startX,startY;boolean dragging;
  Preview(){super(Editor.this);setLayerType(View.LAYER_TYPE_SOFTWARE,null);}
  @Override protected void onDraw(Canvas c){super.onDraw(c);float aspect=design.aspect/100f;w=Math.min(getWidth(),getHeight()*aspect);h=w/aspect;ox=(getWidth()-w)/2;oy=(getHeight()-h)/2;c.save();c.translate(ox,oy);c.clipRect(0,0,w,h);p.setColor(0xff14212a);c.drawRect(0,0,w,h,p);p.setColor(0xff1a2932);for(int y=0;y<h;y+=dp(16))for(int x=0;x<w;x+=dp(16))if(((x/dp(16)+y/dp(16))&1)==0)c.drawRect(x,y,x+dp(16),y+dp(16),p);design.draw(Editor.this,c,snapshot,w,h);
   if(!design.layers.isEmpty()){Design.Layer l=design.layers.get(selected);float x=w*l.x/100,y=h*l.y/100,ww=w*l.w/100,hh=h*l.h/100;c.save();c.rotate(l.rotation,x+ww/2,y+hh/2);p.setColor(0xff75baff);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(dp(1));c.drawRect(x,y,x+ww,y+hh,p);p.setStyle(Paint.Style.FILL);c.restore();}c.restore();}
  @Override public boolean onTouchEvent(android.view.MotionEvent e){if(design.layers.isEmpty())return false;Design.Layer l=design.layers.get(selected);switch(e.getActionMasked()){case MotionEvent.ACTION_DOWN:if(e.getX()<ox||e.getX()>ox+w||e.getY()<oy||e.getY()>oy+h)return false;getParent().requestDisallowInterceptTouchEvent(true);dragging=true;downX=e.getX();downY=e.getY();startX=l.x;startY=l.y;return true;case MotionEvent.ACTION_MOVE:if(dragging){l.x=Design.clamp(startX+(e.getX()-downX)*100/w,0,100);l.y=Design.clamp(startY+(e.getY()-downY)*100/h,0,100);invalidate();}return true;case MotionEvent.ACTION_UP:case MotionEvent.ACTION_CANCEL:dragging=false;getParent().requestDisallowInterceptTouchEvent(false);properties();performClick();return true;}return true;}
  @Override public boolean performClick(){super.performClick();return true;}
 }
}
