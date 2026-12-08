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
 LinearLayout root,controls,widgetSelector; String widgetListSignature=""; Preview preview; Spinner layers; TextView status,refreshStatus; final android.os.Handler handler=new android.os.Handler(Looper.getMainLooper());
 final Runnable pulse=new Runnable(){public void run(){refreshWidgetSelector(false);loadStats();handler.postDelayed(this,60000);}};
 @Override public void onCreate(Bundle state){super.onCreate(state);int requested=getIntent().getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,AppWidgetManager.INVALID_APPWIDGET_ID);configuring=requested!=AppWidgetManager.INVALID_APPWIDGET_ID;id=configuring?requested:0;if(configuring)setResult(RESULT_CANCELED);else{int[] placed=Widget.ids(this);if(placed.length==1)id=placed[0];}design=Design.load(this,id);snapshot.now=System.currentTimeMillis();snapshot.start=snapshot.now-1;snapshot.end=snapshot.now+86400000;show();}
 @Override public void onResume(){super.onResume();refreshWidgetSelector(true);
  if(RefreshService.enabled(this)&&!RefreshService.running)try{RefreshService.start(this);}catch(RuntimeException ex){toast("Automatic refresh could not start");}
  updateRefreshStatus();handler.removeCallbacks(pulse);handler.post(pulse);
 }
 @Override public void onPause(){handler.removeCallbacks(pulse);super.onPause();}
 void loadStats(){Widget.worker.execute(()->{Usage.Snapshot s=Usage.read(this);runOnUiThread(()->{if(isFinishing()||isDestroyed())return;snapshot=s;if(preview!=null)preview.invalidate();if(status!=null)status.setText(s.permitted?(s.hasScreenEvents?"Live device data · "+s.duration(s.screen)+" today":"Usage access granted · waiting for screen events"):"Usage access required");updateRefreshStatus();});});}
 int dp(float x){return Math.round(x*getResources().getDisplayMetrics().density);}
 LinearLayout vertical(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);return l;}
 TextView text(String s,int size){TextView v=new TextView(this);v.setText(s);v.setTextSize(size);v.setTextColor(0xffeeeeee);v.setPadding(0,dp(5),0,dp(5));return v;}
 void heading(LinearLayout parent,String s){TextView t=text(s,13);t.setTextColor(0xff9eafbe);t.setLetterSpacing(.09f);t.setTypeface(Typeface.create("sans-serif-medium",0));t.setPadding(0,dp(20),0,dp(9));parent.addView(t);}
 android.graphics.drawable.GradientDrawable surface(int color,int radius){android.graphics.drawable.GradientDrawable b=new android.graphics.drawable.GradientDrawable();b.setColor(color);b.setCornerRadius(dp(radius));return b;}
 Button action(String title,Runnable run,boolean primary){Button b=new Button(this);b.setText(title);b.setAllCaps(false);b.setTextSize(13);b.setTextColor(primary?0xff10212b:0xffe6edf2);b.setTypeface(Typeface.create("sans-serif-medium",0));b.setMinHeight(dp(46));b.setMinimumHeight(dp(46));b.setBackground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(0x25ffffff),surface(primary?0xffbbdce9:0xff222b34,12),null));b.setOnClickListener(v->run.run());return b;}
 void button(LinearLayout parent,String title,Runnable run){Button b=action(title,run,title.startsWith("Save"));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,dp(46));p.setMargins(0,dp(4),0,dp(4));parent.addView(b,p);}
 void row(LinearLayout parent,String[] labels,Runnable[] actions){LinearLayout l=new LinearLayout(this);l.setOrientation(0);for(int i=0;i<labels.length;i++){final int j=i;Button b=action(labels[i],actions[j],labels[i].startsWith("Save"));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,dp(46),1);p.setMargins(i==0?0:dp(4),dp(4),i==labels.length-1?0:dp(4),dp(4));l.addView(b,p);}parent.addView(l);}
 interface Change {void set(int v);}
 void slider(LinearLayout parent,String name,int min,int max,int value,Change change){TextView t=text(name+"  "+value,13);parent.addView(t);SeekBar s=new SeekBar(this);s.setMax(max-min);s.setProgress(Math.max(0,Math.min(max-min,value-min)));parent.addView(s);s.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onStartTrackingTouch(SeekBar b){}public void onStopTrackingTouch(SeekBar b){}public void onProgressChanged(SeekBar b,int p,boolean from){if(from){t.setText(name+"  "+(p+min));change.set(p+min);preview.invalidate();}}});}
 interface TextChange {void set(String v);}
 void field(LinearLayout parent,String title,String value,TextChange callback){parent.addView(text(title,13));EditText e=new EditText(this);e.setSingleLine();e.setText(value);e.setTextSize(15);parent.addView(e);e.addTextChangedListener(new android.text.TextWatcher(){public void beforeTextChanged(CharSequence s,int st,int count,int after){}public void onTextChanged(CharSequence s,int st,int before,int count){callback.set(s.toString());preview.invalidate();}public void afterTextChanged(android.text.Editable e){}});}
 void choice(LinearLayout parent,String[] values,int index,TextChange c){Spinner s=new Spinner(this);ArrayAdapter<String> a=new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,values);s.setAdapter(a);s.setSelection(Math.max(0,Math.min(index,values.length-1)));parent.addView(s);s.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){public void onNothingSelected(AdapterView<?> p){}public void onItemSelected(AdapterView<?> p,View v,int pos,long id){c.set(values[pos]);}});}
 void toggle(LinearLayout parent,String title,boolean value,java.util.function.Consumer<Boolean> c){Switch s=new Switch(this);s.setText(title);s.setChecked(value);parent.addView(s);s.setOnCheckedChangeListener((b,v)->{c.accept(v);preview.invalidate();});}
 String hex(int c){return String.format(Locale.US,"#%08X",c);}
 void updateRefreshStatus(){
  if(refreshStatus==null)return;
  android.content.SharedPreferences p=getSharedPreferences("refresh_status",0);
  long last=p.getLong("last_success",0),attempt=p.getLong("last_attempt",0);
  java.text.DateFormat fmt=new java.text.SimpleDateFormat("HH:mm:ss",Locale.getDefault());
  String when=last==0?"No successful widget update recorded":("Last update "+fmt.format(new Date(last))+" · "+p.getString("success_source","Previous build"));
  String tried=attempt==0?"":("\nLast attempt "+fmt.format(new Date(attempt))+" · "+p.getString("attempt_source","")+" · "+p.getInt("widget_count",0)+" widgets");
  String error=p.getString("last_error","");
  refreshStatus.setText((RefreshService.running?"Automatic minute refresh active":RefreshService.enabled(this)?"Automatic service not running":"Automatic minute refresh off")+"\n"+(HomeMonitor.connected?"Home detection connected":"Home detection not connected")+"\n"+when+tried+(error.isEmpty()?"":"\n"+error));
 }
 void enableAutomaticRefresh(){
  new AlertDialog.Builder(this).setTitle("Reliable automatic refresh").setMessage("Keeps a visible Android foreground service running. Updates widgets every minute while the phone is unlocked, even if ColorOS misses home-screen events. Stops its timer when the screen is off. Home detection, if enabled, still refreshes immediately. No network access or window contents.")
   .setPositiveButton("Enable",(a,b)->{
    if(!Usage.allowed(this)){toast("Grant Usage Access first");startActivity(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS));return;}
    RefreshService.setEnabled(this,true);
    try{RefreshService.start(this);if(Build.VERSION.SDK_INT>=33&&checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=android.content.pm.PackageManager.PERMISSION_GRANTED)requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS},5401);handler.postDelayed(this::updateRefreshStatus,800);}
    catch(RuntimeException ex){RefreshService.setEnabled(this,false);toast("Could not start automatic refresh: "+ex.getClass().getSimpleName());}
   }).setNegativeButton("Cancel",null).show();
 }
 void show(){
  ScrollView scroll=new ScrollView(this);root=vertical();root.setBackgroundColor(0xff10151b);root.setPadding(dp(20),dp(18),dp(20),dp(32));scroll.setBackgroundColor(0xff10151b);scroll.setFillViewport(true);scroll.addView(root);setContentView(scroll);
  scroll.setOnApplyWindowInsetsListener((v,insets)->{if(Build.VERSION.SDK_INT>=30){android.graphics.Insets bars=insets.getInsets(WindowInsets.Type.systemBars());v.setPadding(bars.left,bars.top,bars.right,bars.bottom);}else{v.setPadding(insets.getSystemWindowInsetLeft(),insets.getSystemWindowInsetTop(),insets.getSystemWindowInsetRight(),insets.getSystemWindowInsetBottom());}return insets;});scroll.requestApplyInsets();
  TextView brand=text("SOT / Studio",34);brand.setTypeface(Typeface.create("sans-serif-light",0));root.addView(brand);TextView sub=text("YOUR TIME, YOUR DESIGN",11);sub.setLetterSpacing(.15f);sub.setTextColor(0xff9eafbe);root.addView(sub);
  status=text("Reading usage…",13);status.setTextColor(0xffb9d9c8);root.addView(status);
  refreshStatus=text("",12);refreshStatus.setTextColor(0xff9eafbe);root.addView(refreshStatus);updateRefreshStatus();
  row(root,new String[]{"Enable automatic","Stop automatic"},new Runnable[]{this::enableAutomaticRefresh,()->{RefreshService.stop(this);handler.postDelayed(this::updateRefreshStatus,500);}});
  root.addView(text("Automatic mode does not depend on home detection. Keep Home refresh enabled for immediate updates when returning home.",12));
  row(root,new String[]{"Usage access","Home refresh"},new Runnable[]{()->startActivity(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)),()->new AlertDialog.Builder(this).setTitle("Optional home refresh").setMessage("Enable SOT Widget under Accessibility to detect when your launcher becomes visible. Only foreground package names are inspected; no text, window content, or network access. Refreshes immediately on home and every minute while there. Without it, use tap or periodic refresh.").setPositiveButton("Open settings",(d,w)->startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))).setNegativeButton("Cancel",null).show()});
  if(!configuring){
   heading(root,"EDIT WIDGET");widgetSelector=vertical();root.addView(widgetSelector);widgetListSignature="";refreshWidgetSelector(true);
   button(root,"Refresh widget list",()->refreshWidgetSelector(true));
  }else{root.addView(text("Configuring widget "+id,13));}
  heading(root,"01 / PREVIEW");
  root.addView(text("Drag the selected layer to move it. Save to apply.",12));
  preview=new Preview();root.addView(preview,new LinearLayout.LayoutParams(-1,dp(300)));
  slider(root,"Canvas aspect (width / height × 100)",30,200,design.aspect,v->{design.aspect=v;});
  toggle(root,"Fit rotated layer bounds",design.fitContent,v->{design.fitContent=v;preview.invalidate();});
  root.addView(text("Fit mode removes unused outer canvas space using the rotated layer rectangles. Resize the widget on your home screen to match. A visible background keeps the full canvas.",12));
  button(root,"Preview fitted widget",this::showFittedPreview);
  if(configuring)button(root,"Save / apply",this::save);
  else row(root,new String[]{"Save / apply","Pin widget"},new Runnable[]{this::save,this::pinWidget});
  heading(root,"02 / PRESETS");
  root.addView(text("Choose a layout, then customize it. Preview data is illustrative.",12));
  presetGallery();
  row(root,new String[]{"Reset design","Revert unsaved"},new Runnable[]{this::resetDesign,this::revertDesign});
  row(root,new String[]{"Export JSON","Import JSON"},new Runnable[]{this::exportJson,this::importJson});
  heading(root,"03 / CANVAS");
  field(root,"Background colour (#AARRGGBB)",hex(design.background),v->{try{design.background=Color.parseColor(v);}catch(Exception ignored){}});
  slider(root,"Background opacity",0,100,design.opacity,v->design.opacity=v);
  slider(root,"Corner radius",0,25,design.corner,v->design.corner=v);
  slider(root,"Top apps count",1,8,design.appCount,v->design.appCount=v);
  heading(root,"04 / LAYERS");
  LinearLayout layerHeader=vertical();root.addView(layerHeader);layers=new Spinner(this);layerHeader.addView(layers);
  row(layerHeader,new String[]{"Add","Duplicate","Delete"},new Runnable[]{this::addLayer,this::duplicate,this::delete});
  row(layerHeader,new String[]{"Move down","Move up"},new Runnable[]{()->move(-1),()->move(1)});
  controls=vertical();root.addView(controls);rebuildLayers();
  button(root,"Save / apply design",this::save);
 }
 void refreshWidgetSelector(boolean force){
  if(configuring||widgetSelector==null)return;
  int[] placed=Widget.ids(this);String signature=Arrays.toString(placed)+":"+id;
  if(!force&&signature.equals(widgetListSignature))return;
  widgetListSignature=signature;widgetSelector.removeAllViews();
  ArrayList<Integer> targets=new ArrayList<>();targets.add(0);for(int existing:placed)targets.add(existing);
  if(id>0&&!targets.contains(id))targets.add(id);
  String[] opts=new String[targets.size()];opts[0]="Default design for new widgets";int selectedIndex=0;
  for(int i=1;i<targets.size();i++){int target=targets.get(i);opts[i]=(Widget.isVertical(this,target)?"Vertical Rail":"Dashboard")+" · "+target;if(target==id)selectedIndex=i;}
  final Spinner picker=new Spinner(this);ArrayAdapter<String> adapter=new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,opts);picker.setAdapter(adapter);picker.setSelection(selectedIndex);widgetSelector.addView(picker);
  picker.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){public void onNothingSelected(AdapterView<?> p){}public void onItemSelected(AdapterView<?> p,View v,int position,long rowId){
   if(picker.getParent()!=widgetSelector)return;int target=targets.get(position);if(target==id)return;id=target;design=Design.load(Editor.this,id);selected=0;show();loadStats();
  }});
  TextView hint=text(placed.length==0?"No placed widget detected. Pin a widget or add one from the launcher, then refresh this list.":placed.length+" placed widget"+(placed.length==1?"":"s")+" detected. Select one to edit it.",12);hint.setTextColor(0xff9eafbe);widgetSelector.addView(hint);
 }
 void pinWidget(){
  AppWidgetManager manager=AppWidgetManager.getInstance(this);
  if(!manager.isRequestPinAppWidgetSupported()){toast("Long press home screen → Widgets → SOT Widget or SOT Vertical Rail");return;}
  boolean rail="Vertical Rail".equals(design.presetName);
  design.save(this,0);
  Intent callback=new Intent(this,Widget.class).setAction(Widget.PINNED);
  PendingIntent result=PendingIntent.getBroadcast(this,rail?201:200,callback,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_MUTABLE);
  if(!manager.requestPinAppWidget(Widget.provider(this,rail),null,result))toast("Launcher rejected the pin request. Add the widget manually.");
 }
 void showFittedPreview(){
  LinearLayout box=vertical();box.setPadding(dp(16),dp(12),dp(16),dp(12));
  RectF bounds=design.contentBounds(design.logicalWidth(),design.logicalHeight());
  float ratio=design.fitContent?bounds.width()/bounds.height():design.aspect/100f;
  TextView note=text(String.format(Locale.US,"Content aspect %.2f : 1",ratio),14);box.addView(note);
  ImageView image=new ImageView(this);image.setScaleType(ImageView.ScaleType.FIT_CENTER);image.setBackgroundColor(0xff14212a);
  int bw=Math.max(1,Math.round(Math.min(600,600*ratio))),bh=Math.max(1,Math.round(bw/ratio));
  image.setImageBitmap(design.render(this,snapshot,bw,bh));box.addView(image,new LinearLayout.LayoutParams(-1,dp(280)));
  new AlertDialog.Builder(this).setTitle("Home-screen fit").setView(box).setPositiveButton("Close",null).show();
 }
 void usePreset(String name){design=Design.preset(name);selected=0;show();loadStats();}
 void presetGallery(){
  HorizontalScrollView strip=new HorizontalScrollView(this);strip.setHorizontalScrollBarEnabled(false);LinearLayout cards=new LinearLayout(this);cards.setOrientation(0);strip.addView(cards);
  for(int i=0;i<Design.PRESETS.length;i++){final String name=Design.PRESETS[i];LinearLayout tile=vertical();tile.setBackground(surface(name.equals(design.presetName)?0xff30434f:0xff202a33,14));tile.setPadding(dp(10),dp(10),dp(10),dp(10));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(dp(174),-2);lp.setMargins(0,0,dp(10),0);cards.addView(tile,lp);
   Design example=Design.preset(name);View mini=new View(this){Paint paint=new Paint(3);@Override protected void onDraw(Canvas c){RectF b=example.contentBounds(example.logicalWidth(),example.logicalHeight());float a=example.fitContent?b.width()/b.height():example.aspect/100f;float w=Math.min(getWidth()-dp(12),(getHeight()-dp(12))*a),h=w/a;if(w<=0||h<=0)return;c.save();c.translate((getWidth()-w)/2,(getHeight()-h)/2);paint.setColor(0xff101e28);c.drawRoundRect(-dp(4),-dp(4),w+dp(4),h+dp(4),dp(8),dp(8),paint);Bitmap image=example.render(Editor.this,Design.sample(),Math.max(1,Math.round(w)),Math.max(1,Math.round(h)));c.drawBitmap(image,null,new RectF(0,0,w,h),paint);c.restore();}};tile.addView(mini,new LinearLayout.LayoutParams(-1,dp(136)));TextView title=text(name,14);title.setTypeface(Typeface.create("sans-serif-medium",0));tile.addView(title);TextView desc=text(Design.DESCRIPTIONS[i],11);desc.setTextColor(0xffb0bdc8);desc.setMinLines(3);tile.addView(desc);tile.setOnClickListener(v->new AlertDialog.Builder(this).setTitle("Apply "+name+"?").setMessage("Replace the current draft with an editable copy of this preset. Your home screen will change only after Save / apply.").setPositiveButton("Apply preset",(a,b)->usePreset(name)).setNegativeButton("Cancel",null).show());
  }root.addView(strip);
 }
 void resetDesign(){new AlertDialog.Builder(this).setTitle("Reset current design?").setMessage("Restore the factory Dashboard preset. Only this design is affected. Tap Save / apply to update the home screen.").setPositiveButton("Reset",(a,b)->usePreset("Dashboard")).setNegativeButton("Cancel",null).show();}
 void revertDesign(){new AlertDialog.Builder(this).setTitle("Discard unsaved edits?").setMessage("Reload the last saved design.").setPositiveButton("Revert",(a,b)->{design=Design.load(this,id);selected=0;show();loadStats();}).setNegativeButton("Cancel",null).show();}
 void resetLayer(){if(design.layers.isEmpty())return;Design.Layer old=design.layers.get(selected);Design factory=Design.preset(design.presetName);Design.Layer match=null;for(Design.Layer candidate:factory.layers){if(candidate.type.equals(old.type)){match=candidate;break;}}if(match==null){match=new Design.Layer();match.type=old.type;match.x=old.x;match.y=old.y;match.w=old.w;match.h=old.h;}if(old.type.equals("Text"))match.text=old.text;design.layers.set(selected,match);rebuildLayers();}

 void rebuildLayers(){building=true;ArrayList<String> names=new ArrayList<>();for(int i=0;i<design.layers.size();i++)names.add((i+1)+" · "+design.layers.get(i).type);if(names.isEmpty())names.add("No layers");selected=Math.max(0,Math.min(selected,design.layers.size()-1));ArrayAdapter<String> a=new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,names);layers.setAdapter(a);layers.setSelection(selected);layers.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){public void onNothingSelected(AdapterView<?> p){}public void onItemSelected(AdapterView<?> p,View v,int pos,long id){if(!building&&selected!=pos){selected=pos;properties();preview.invalidate();}}});building=false;properties();preview.invalidate();}
 void addLayer(){new AlertDialog.Builder(this).setTitle("Add layer").setItems(Design.TYPES,(d,i)->{design.add(Design.TYPES[i],5,5,90,22,8);selected=design.layers.size()-1;rebuildLayers();}).show();}
 void duplicate(){if(design.layers.isEmpty())return;Design.Layer l=Design.Layer.parse(design.layers.get(selected).json());l.x=Math.min(95,l.x+3);l.y=Math.min(95,l.y+3);design.layers.add(l);selected=design.layers.size()-1;rebuildLayers();}
 void delete(){if(!design.layers.isEmpty()){design.layers.remove(selected);rebuildLayers();}}
 void move(int n){int next=selected+n;if(next>=0&&next<design.layers.size()){Collections.swap(design.layers,selected,next);selected=next;rebuildLayers();}}
 void properties(){controls.removeAllViews();if(design.layers.isEmpty())return;Design.Layer l=design.layers.get(selected);heading(controls,l.type+" properties");
  button(controls,"Reset selected layer",()->new AlertDialog.Builder(this).setTitle("Reset layer?").setMessage("Restore this layer’s default styling and layout.").setPositiveButton("Reset",(a,b)->resetLayer()).setNegativeButton("Cancel",null).show());
  toggle(controls,"Visible",l.visible,v->l.visible=v);toggle(controls,"Show label",l.label,v->l.label=v);
  if(l.type.equals("24h timeline")||l.type.equals("Hourly bars"))toggle(controls,"Show hour markers (00 / 06 / 12 / 18 / 24)",l.timestamps,v->l.timestamps=v);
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
 void save(){
  if(id>0){Widget.remember(this,id,Widget.isVertical(this,id));design.save(this,id);Widget.refreshOne(this,id);toast("Widget updated");}
  else{design.save(this,0);Widget.refresh(this);toast("Default design saved");}
  if(configuring){Intent result=new Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id);setResult(RESULT_OK,result);finish();}
 }
 void toast(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
 void exportJson(){String json=design.json().toString();EditText e=new EditText(this);e.setText(json);e.setSelectAllOnFocus(true);new AlertDialog.Builder(this).setTitle("Export design JSON").setView(e).setPositiveButton("Copy",(d,w)->{android.content.ClipboardManager cm=getSystemService(android.content.ClipboardManager.class);cm.setPrimaryClip(ClipData.newPlainText("SOT design",json));toast("Copied");}).setNegativeButton("Close",null).show();}
 void importJson(){EditText e=new EditText(this);e.setHint("Paste exported JSON");new AlertDialog.Builder(this).setTitle("Import design").setView(e).setPositiveButton("Import",(d,w)->{try{design=Design.parse(e.getText().toString());selected=0;show();loadStats();}catch(Exception x){toast("Invalid design JSON");}}).setNegativeButton("Cancel",null).show();}
 @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);if(request!=101||result!=RESULT_OK||data==null||data.getData()==null||design.layers.isEmpty())return;File f=new File(getFilesDir(),"font_"+System.currentTimeMillis());try(InputStream in=getContentResolver().openInputStream(data.getData());OutputStream out=new FileOutputStream(f)){if(in==null)throw new IOException();byte[] b=new byte[8192];int n,total=0;while((n=in.read(b))>0){total+=n;if(total>20*1024*1024)throw new IOException("File too large");out.write(b,0,n);}out.flush();Typeface.createFromFile(f);design.layers.get(selected).font="file:"+f.getName();properties();preview.invalidate();}catch(Exception e){f.delete();toast("Cannot load this font");}}
 class Preview extends View {
  Paint p=new Paint(3);float ox,oy,w,h,downX,downY,startX,startY;boolean dragging;
  Preview(){super(Editor.this);setLayerType(View.LAYER_TYPE_SOFTWARE,null);}
  @Override protected void onDraw(Canvas c){super.onDraw(c);float aspect=design.aspect/100f;w=Math.min(getWidth(),getHeight()*aspect);h=w/aspect;ox=(getWidth()-w)/2;oy=(getHeight()-h)/2;c.save();c.translate(ox,oy);c.clipRect(0,0,w,h);p.setShader(new LinearGradient(0,0,w,h,new int[]{0xff080e15,0xff142b3b,0xff214653},null,Shader.TileMode.CLAMP));c.drawRect(0,0,w,h,p);p.setShader(null);design.draw(Editor.this,c,snapshot,w,h);if(design.fitContent){RectF b=design.contentBounds(w,h);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(dp(1));p.setColor(0xffb9d9c8);p.setPathEffect(new DashPathEffect(new float[]{dp(4),dp(4)},0));c.drawRect(b,p);p.setPathEffect(null);p.setStyle(Paint.Style.FILL);}
   if(!design.layers.isEmpty()){Design.Layer l=design.layers.get(selected);float x=w*l.x/100,y=h*l.y/100,ww=w*l.w/100,hh=h*l.h/100;c.save();c.rotate(l.rotation,x+ww/2,y+hh/2);p.setColor(0xffa0c9df);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(dp(1));c.drawRect(x,y,x+ww,y+hh,p);p.setStyle(Paint.Style.FILL);c.restore();}c.restore();}
  @Override public boolean onTouchEvent(android.view.MotionEvent e){if(design.layers.isEmpty())return false;Design.Layer l=design.layers.get(selected);switch(e.getActionMasked()){case MotionEvent.ACTION_DOWN:if(e.getX()<ox||e.getX()>ox+w||e.getY()<oy||e.getY()>oy+h)return false;getParent().requestDisallowInterceptTouchEvent(true);dragging=true;downX=e.getX();downY=e.getY();startX=l.x;startY=l.y;return true;case MotionEvent.ACTION_MOVE:if(dragging){l.x=Design.clamp(startX+(e.getX()-downX)*100/w,0,100);l.y=Design.clamp(startY+(e.getY()-downY)*100/h,0,100);invalidate();}return true;case MotionEvent.ACTION_UP:case MotionEvent.ACTION_CANCEL:dragging=false;getParent().requestDisallowInterceptTouchEvent(false);properties();performClick();return true;}return true;}
  @Override public boolean performClick(){super.performClick();return true;}
 }
}
