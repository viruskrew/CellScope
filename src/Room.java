package app.cookietools.cellscope;
import android.graphics.*;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.util.*;

final class Room {
 final Field f;final Scope a;
 JSONArray points=new JSONArray(),lines=new JSONArray(),previous;
 String name="",key="";
 boolean draw;
 Bitmap plan;
 String file="";
 String filename(JSONObject o){
  String v=o.optString("plan");
  return v.matches("plan-[a-f0-9-]{36}[.]png")?v:"";
 }
 void importPlan(Bitmap image)throws Exception{
  String next="plan-"+UUID.randomUUID()+".png";
  try(java.io.OutputStream out=a.openFileOutput(next,0)){
   if(!image.compress(Bitmap.CompressFormat.PNG,100,out))throw new java.io.IOException();
  }catch(Exception ex){a.deleteFile(next);throw ex;}
  String old=file;file=next;plan=image;save();surface.invalidate();
  if(!old.isEmpty())a.deleteFile(old);
 }
 Surface surface;
 TextView status;
 Room(Field owner){f=owner;a=owner.a;}
 void open(){
  if(!f.single())return;
  LinearLayout b=a.sheet("Room map","Draw walls or use a grid • hold still for measurements");
  EditText n=a.input("New room name","",36);b.addView(n,-1,a.dp(44));a.gap(b,6);
  b.addView(a.btn("Create map",()->{
   name=n.getText().toString().trim();
   if(name.isEmpty()||f.records().contains("map:"+name)){n.setError("Enter a unique name");return;}
   a.closeSheet(b);show();
  }),-1,a.dp(44));a.gap(b,10);
  for(String id:new TreeSet<>(f.records().getAll().keySet()))if(id.startsWith("map:")){
   LinearLayout r=a.block(b,id.substring(4),"Local map");
   r.addView(a.btn("Open",()->{
    try{JSONObject o=new JSONObject(f.records().getString(id,""));
     file=filename(o);plan=file.isEmpty()?null:BitmapFactory.decodeFile(a.getFileStreamPath(file).getPath());
     points=o.getJSONArray("points");lines=o.getJSONArray("walls");key=o.optString("setup");name=id.substring(4);a.closeSheet(b);show();
    }catch(Exception ex){a.toast("Invalid map");}
   }),a.dp(60),a.dp(44));
   r.addView(a.btn("×",()->a.confirm("Delete this map?",()->{try{String path=filename(new JSONObject(f.records().getString(id,"")));if(!path.isEmpty())a.deleteFile(path);}catch(Exception ignored){}
    f.records().edit().remove(id).apply();a.closeSheet(b);open();})),a.dp(40),a.dp(44));
  }
  a.showSheet(b,"Done",()->{});
 }
 void save(){
  try{f.records().edit().putString("map:"+name,new JSONObject().put("points",points).put("walls",lines).put("plan",file).put("setup",key).toString()).apply();}
  catch(Exception ex){a.toast("Map could not be saved");}
 }
 void show(){
  LinearLayout b=f.screen(name);status=a.text("",13,a.ink);b.addView(status,-1,a.dp(50));
  surface=new Surface();b.addView(surface,new LinearLayout.LayoutParams(-1,0,1));
  f.liveText(status,()->(draw?"Draw a wall • drag between endpoints":"Tap a point • mean of last 2 s")+"\n"+points.length()+" points   /   "+(previous==null?"Cool → warm   ·   relative level":"Rings show comparison map"));
  LinearLayout controls=a.row();b.addView(controls);
  Button start=a.btn("",()->{if(a.running)a.stop();else a.start();});f.liveText(start,()->a.running?"Stop":"Start");a.put(controls,start,1,44);
  a.put(controls,a.btn("Import plan",()->{a.pendingPlan=this;a.chooseFile(55,"image/*",null);}),1,44);
  a.put(controls,a.btn("Grid only",()->{if(plan!=null)a.confirm("Remove the floor plan?",()->{a.deleteFile(file);file="";plan=null;save();surface.invalidate();});}),1,44);
  f.row(b,new String[]{"Wall / point","Undo","Compare"},()->draw=!draw,()->{
   JSONArray arr=draw?lines:points;if(arr.length()>0)arr.remove(arr.length()-1);if(points.length()==0)key="";save();surface.invalidate();
  },()->{
   if(previous!=null){previous=null;surface.invalidate();return;}
   LinearLayout list=a.sheet("Compare maps","Same radio settings • align room outlines yourself");
   for(String id:f.records().getAll().keySet())if(id.startsWith("map:")&&!id.equals("map:"+name))try{
    JSONObject o=new JSONObject(f.records().getString(id,""));
    if(!key.isEmpty()&&key.equals(o.optString("setup")))list.addView(a.btn(id.substring(4),()->{previous=o.optJSONArray("points");a.closeSheet(list);surface.invalidate();}),-1,a.dp(44));
   }catch(Exception ignored){}
   a.showSheet(list,"Done",()->{});
  });
  f.row(b,new String[]{"Save PNG","Save PDF","Done"},()->export(false),()->export(true),()->{save();f.modal.dismiss();});
 }
 void export(boolean pdf){
  if(surface.getWidth()==0||surface.getHeight()==0)return;
  Bitmap image=Bitmap.createBitmap(surface.getWidth(),surface.getHeight()+a.dp(64),Bitmap.Config.ARGB_8888);
  Canvas c=new Canvas(image);c.drawColor(a.bg);c.drawText(name+"   /   "+points.length()+" points",12,a.dp(22),f.pen(a.ink,a.dp(14)));
  c.drawText(key+"   •   dBFS",12,a.dp(45),f.pen(a.mint(),a.dp(12)));c.translate(0,a.dp(64));surface.draw(c);a.shot=image;
  a.chooseFile(pdf?54:44,pdf?"application/pdf":"image/png",pdf?"CellScope-map.pdf":"CellScope-map.png");
 }
 final class Surface extends View {
  float startX,startY;
  Surface(){super(a);}
  public boolean onTouchEvent(MotionEvent e){
   float x=Math.min(1,Math.max(0,e.getX()/getWidth())),y=Math.min(1,Math.max(0,e.getY()/getHeight()));
   if(e.getAction()==0){startX=x;startY=y;}
   if(e.getAction()!=1)return true;
   try{
    if(draw){
     if(lines.length()>=200){a.toast("Wall limit reached");return true;}
     lines.put(new JSONArray(new float[]{startX,startY,x,y}));
    }else{
     if(points.length()>=150){a.toast("Point limit reached");return true;}
     if(!f.ready()||a.autoGain){a.toast("Start Live using fixed gain");return true;}
     if(!key.isEmpty()&&!key.equals(f.setup())){a.toast("Use the same center, span, gain and FFT");return true;}
     double total=0;int count=0;long oldest=f.live.latest;
     for(Survey.Sample sample:f.live.history)if(f.live.latest-sample.time<=2000){
      if(sample.clipped){a.toast("Clipping • reduce gain");return true;}
      oldest=Math.min(oldest,sample.time);total+=Math.pow(10,sample.db/10);count++;
     }
     if(f.live.latest-oldest<1600||count<6){a.toast("Hold still for two seconds");return true;}
     key=f.setup();points.put(new JSONArray(new double[]{x,y,Spectrum.toDb(total/count)}));
    }save();invalidate();
   }catch(Exception ex){a.toast("Invalid measurement");}return true;
  }
  protected void onDraw(Canvas c){
   int w=getWidth(),h=getHeight();c.drawColor(a.panel);
   if(plan!=null){Paint layer=new Paint(Paint.FILTER_BITMAP_FLAG);layer.setAlpha(132);c.drawBitmap(plan,null,new Rect(0,0,w,h),layer);}
   Paint p=f.pen(a.line,a.dp(12));p.setTextAlign(Paint.Align.CENTER);
   for(int i=1;i<12;i++){c.drawLine(i*w/12f,0,i*w/12f,h,p);c.drawLine(0,i*h/12f,w,i*h/12f,p);}
   p.setStrokeWidth(a.dp(3));p.setColor(a.dim);
   for(int i=0;i<lines.length();i++){JSONArray l=lines.optJSONArray(i);c.drawLine((float)l.optDouble(0)*w,(float)l.optDouble(1)*h,(float)l.optDouble(2)*w,(float)l.optDouble(3)*h,p);}
   for(JSONArray set:new JSONArray[]{points,previous})if(set!=null)for(int i=0;i<set.length();i++){
    JSONArray v=set.optJSONArray(i);float x=(float)v.optDouble(0)*w,y=(float)v.optDouble(1)*h;
    double db=v.optDouble(2);
    p.setColor(Skin.mix(Skin.second[a.theme],a.gold,a.plot.fraction(db)));p.setStyle(set==points?Paint.Style.FILL:Paint.Style.STROKE);
    c.drawCircle(x,y,a.dp(set==points?18:23),p);p.setStyle(Paint.Style.FILL);
    p.setColor(set==points?a.bg:a.ink);c.drawText(""+Math.round(db),x,y+a.dp(set==points?4:37),p);
   }
  }
 }
}
