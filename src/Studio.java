package app.cookietools.cellscope;

import android.graphics.*;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.util.*;

final class Studio {
 final Scope a;
 final JSONObject data;
 static final String[] NAV={"Start","Hunt","Dual","Mark","Reset","Zoom"};
 static final String[] PERF={"Normal","Fast","Eco","RF only","Auto","Turbo","Extreme"};
 static final String[] SOUND={"Geiger","Pitch","Radar","Voice","Silent"};
 static final String[] DUAL={"Auto","Parallel","Hopping"};
 static final int[] SECONDS={15,30,60,120};
 Studio(Scope owner){
  a=owner;JSONObject o;
  try{o=new JSONObject(a.pref().getString("studio4","{}"));}catch(Exception ex){o=new JSONObject();}
  data=o;custom();
 }
 int get(String key,int max){return Math.max(0,Math.min(max,data.optInt(key,0)));}
 void set(String key,int value){
  try{data.put(key,value);}catch(Exception ignored){}
  a.pref().edit().putString("studio4",data.toString()).apply();
 }
 JSONObject json(){return data;}
 float font(){return new float[]{1,.90f,1.12f}[get("type",2)];}
 int color(String key,int def){return data.optInt(key,def)|0xff000000;}
 void custom(){
  int base=color("base",0xff080f15),face=color("face",0xff132234);
  if(Color.luminance(base)>.16f||Color.luminance(face)>.16f){base=0xff080f15;face=0xff132234;}
  Skin.bases[10]=base;Skin.panels[10]=face;
  int accent=color("accent",0xff5fffd1),second=color("second",0xff739cff);
  Skin.accents[10]=Color.luminance(accent)>.32?accent:0xff5fffd1;
  Skin.second[10]=Color.luminance(second)>.23?second:0xff94caff;
  Skin.edges[10]=Skin.mix(face,Skin.second[10],.32f);
  Skin.curve=get("radius",26);Skin.customAvatar=get("avatar",9);
 }
 void sort(LinearLayout foot){
  String order=data.optString("order","012345");
  if(!order.matches("[0-5]{6}")||order.chars().distinct().count()!=6)return;
  View[] buttons=new View[6];
  for(int i=0;i<6;i++)if(i!=2||a.multi.opt[0])buttons[i]=foot.getChildAt(i-(!a.multi.opt[0]&&i>2?1:0));
  foot.removeAllViews();
  for(char x:order.toCharArray())if(buttons[x-48]!=null)foot.addView(buttons[x-48]);
 }
 void navigation(){
  LinearLayout box=a.sheet("Navigation","Tap an arrow to move a shortcut");
  StringBuilder order=new StringBuilder(data.optString("order","012345"));
  if(!order.toString().matches("[0-5]{6}")||order.chars().distinct().count()!=6)order=new StringBuilder("012345");
  final StringBuilder seq=order;
  TextView[] names=new TextView[6];
  Runnable paint=()->{for(int i=0;i<6;i++)names[i].setText((i+1)+"    "+NAV[seq.charAt(i)-48]);};
  for(int i=0;i<6;i++){
   int k=i;LinearLayout r=a.row();box.addView(r);a.gap(box,5);
   names[i]=a.words("",16,a.ink);a.put(r,names[i],3,44);
   for(int step:new int[]{-1,1})a.put(r,a.btn(step<0?"↑":"↓",()->{
    int j=k+step;if(j<0||j>5)return;
    char old=seq.charAt(k);seq.setCharAt(k,seq.charAt(j));seq.setCharAt(j,old);paint.run();
   }),1,44);
  }
  paint.run();a.showSheet(box,"Apply",()->{try{data.put("order",seq.toString());}catch(Exception ignored){}set("nav",1);a.layout();});
 }
 void search(LinearLayout box){
  EditText search=a.input("Search settings…","",48);box.addView(search,-1,a.dp(44));a.gap(box,9);
  int first=box.getChildCount();
  a.watch(search,()->{
   String q=search.getText().toString().toLowerCase(Locale.ROOT).trim();
   for(int i=first;i<box.getChildCount();i++){
    View v=box.getChildAt(i);v.setVisibility(q.isEmpty()||contents(v).toLowerCase(Locale.ROOT).contains(q)?View.VISIBLE:View.GONE);
   }
  });
 }
 String contents(View v){
  if(v instanceof TextView)return ((TextView)v).getText().toString();
  StringBuilder b=new StringBuilder();if(v instanceof ViewGroup){
   ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++)b.append(contents(g.getChildAt(i))).append(' ');
  }return b.toString();
 }
 void guideSearch(LinearLayout box){
  EditText q=a.input("Search all guide topics…","",48);box.addView(q,-1,a.dp(42));a.gap(box,6);
  LinearLayout hits=a.column();box.addView(hits);
  a.watch(q,()->{hits.removeAllViews();String s=q.getText().toString().trim().toLowerCase(Locale.ROOT);
   if(!s.isEmpty())for(String[][] section:Guide.pages)for(String[] page:section)
    if((page[0]+" "+page[1]).toLowerCase(Locale.ROOT).contains(s))a.block(hits,page[0],page[1]);
  });
 }
 int[] choice(LinearLayout box,String name,String[] list,int selected){
  int[] index={selected};a.header(box,name,"");LinearLayout r=a.row();box.addView(r);
  Button[] b=new Button[list.length];
  Runnable draw=()->{for(int i=0;i<b.length;i++){boolean on=index[0]==i;b[i].setBackground(a.shape(on?a.mint():a.panel,a.line));b[i].setTextColor(on?a.bg:a.ink);}};
  for(int i=0;i<list.length;i++){
   if(i==4&&list.length>5){a.gap(box,4);r=a.row();box.addView(r);}
   int id=i;b[i]=a.btn(list[i],()->{index[0]=id;draw.run();});b[i].setMaxLines(1);b[i].setAutoSizeTextTypeUniformWithConfiguration(8,12,1,2);a.put(r,b[i],1,43);}
  draw.run();a.gap(box,9);return index;
 }
 void themes(){
  LinearLayout box=a.sheet("Theme Studio","Choose a preview • Apply to all screens");
  int[] pick={a.theme};
  Preview preview=new Preview(pick);box.addView(preview,-1,a.dp(114));a.gap(box,8);
  LinearLayout[] cards=new LinearLayout[11];
  Runnable paint=()->{for(int i=0;i<11;i++){
   cards[i].setBackground(Skin.tile(i,Skin.panels[i],pick[0]==i?Skin.accents[i]:Skin.edges[i],a.dp(1)));
   ((TextView)cards[i].getChildAt(1)).setText(Skin.names[i]+(pick[0]==i?"  ✓":""));
  }preview.invalidate();};
  LinearLayout r=null;
  for(int i=0;i<11;i++){
   if(i%2==0){r=a.row();box.addView(r);a.gap(box,7);}
   int k=i;LinearLayout tile=cards[i]=a.row();tile.setPadding(a.dp(8),0,a.dp(5),0);a.put(r,tile,1,57);
   tile.addView(new Skin.Avatar(a,i),a.dp(33),a.dp(33));
   TextView name=a.text("",14,Skin.accents[i]);name.setTypeface(Skin.font(i));a.put(tile,name,1,48);
   tile.setOnClickListener(v->{pick[0]=k;paint.run();});
  }
  paint.run();
  box.addView(a.btn("Edit custom colors & avatar",()->{a.closeSheet(box);customize();}),-1,a.dp(44));
  int[] type=choice(box,"TEXT",new String[]{"Normal","Compact","Large"},get("type",2));
  int[] size=choice(box,"INSTRUMENT SIZE",new String[]{"Normal","Compact","Large"},get("size",2));
  box.addView(a.words("Use Profiles & backup to share this appearance with your dashboard and tuning.",12,a.dim));
  a.showSheet(box,"Apply",()->{
   set("type",type[0]);set("size",size[0]);a.theme=pick[0];a.pref().edit().putInt("theme",a.theme).apply();a.layout();
  });
 }
 void customize(){
  LinearLayout box=a.sheet("Custom","Dark surfaces • bright details • six hex digits");
  String[] keys={"base","face","accent","second"};
  int[] colors={Skin.bases[10],Skin.panels[10],Skin.accents[10],Skin.second[10]};
  EditText[] input=new EditText[4];
  Preview preview=new Preview(new int[]{10});preview.custom=colors;box.addView(preview,-1,a.dp(100));
  for(int i=0;i<4;i++){
   int k=i;LinearLayout r=a.row();box.addView(r);a.gap(box,6);
   a.put(r,a.words(new String[]{"Background","Surface","Accent","Secondary"}[i],14,a.ink),1,44);
   EditText e=input[i]=a.input("RRGGBB",String.format(Locale.ROOT,"%06X",colors[i]&0xffffff),6);a.put(r,e,1,44);
   a.watch(e,()->{String h=e.getText().toString();if(h.matches("[a-fA-F0-9]{6}")){colors[k]=Color.parseColor("#"+h);preview.invalidate();}});
  }
  SeekBar curve=new SeekBar(a);curve.setMax(26);curve.setProgress(Skin.curve);a.header(box,"CORNER RADIUS","0–26 dp");box.addView(curve,-1,a.dp(42));
  int[] avatar={Skin.customAvatar};a.header(box,"AVATAR","Select a symbol");
  for(int j=0;j<2;j++){LinearLayout r=a.row();box.addView(r);for(int i=j*5;i<j*5+5;i++){int k=i;
   View face=new Skin.Avatar(a,i);a.put(r,face,1,48);face.setOnClickListener(v->{avatar[0]=k;a.toast(Skin.names[k]);});}}
  Button save=a.showSheet(box,"Apply",()->{});
  save.setOnClickListener(v->{
   for(EditText e:input)if(!e.getText().toString().matches("[a-fA-F0-9]{6}")){e.setError("Use six hex digits");return;}
   if(Color.luminance(colors[0])>.16||Color.luminance(colors[1])>.16||Color.luminance(colors[2])<=.32||Color.luminance(colors[3])<=.23){
    a.toast("Choose darker surfaces or brighter accents");return;}
   for(int i=0;i<4;i++)set(keys[i],colors[i]);set("radius",curve.getProgress());set("avatar",avatar[0]);custom();
   a.theme=10;a.pref().edit().putInt("theme",10).apply();a.closeSheet(box);a.layout();
  });
 }
 final class Preview extends View {
  int[] pick,custom; Paint p=new Paint(3);
  Preview(int[] pick){super(a);this.pick=pick;}
  protected void onDraw(Canvas c){
   int i=pick[0],b=custom==null?Skin.bases[i]:custom[0],f=custom==null?Skin.panels[i]:custom[1],
     x=custom==null?Skin.accents[i]:custom[2],y=custom==null?Skin.second[i]:custom[3];
   c.scale(getWidth()/320f,getHeight()/110f);c.drawColor(b);p.setColor(f);c.drawRoundRect(4,4,316,106,Skin.radius(i),Skin.radius(i),p);
   p.setColor(x);p.setTypeface(Skin.font(i));p.setTextSize(13);c.drawText(Skin.names[i]+"   /   LIVE",18,26,p);
   p.setTextSize(23);c.drawText(a.plot.valid?a.plot.fmt(a.plot.db)+" dBFS":"RF LEVEL",18,59,p);
   for(int j=0;j<48;j++){p.setColor(j<34?x:y);c.drawRect(18+j*6,76,22+j*6,90,p);}
   p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(6);c.drawArc(237,15,293,71,140,260,false,yPaint(y));c.drawArc(237,15,293,71,140,170,false,yPaint(x));p.setStyle(Paint.Style.FILL);
   if(a.running)postInvalidateDelayed(180);
  }
  Paint yPaint(int color){p.setColor(color);return p;}
 }
}
