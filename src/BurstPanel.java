package app.cookietools.cellscope;
import android.app.Dialog;
import android.graphics.*;
import android.os.SystemClock;
import android.view.*;
import android.widget.*;
import java.util.*;

final class BurstPanel {
 final Field field;
 final Scope a;
 final Bursts data;
 final TextView[] cards=new TextView[2];
 TextView status,log;
 LinearLayout root;
 Dialog dialog;
 final java.text.SimpleDateFormat clock=new java.text.SimpleDateFormat("HH:mm:ss",Locale.US);
 final long wall=System.currentTimeMillis()-SystemClock.elapsedRealtime();
 BurstPanel(Field f){field=f;a=f.a;data=a.bursts;}
 void show(){
  Dialog previous=field.modal;
  root=field.screen("Burst Finder");dialog=field.modal;
  dialog.setOnDismissListener(v->{if(field.modal==dialog)field.modal=previous!=null&&previous.isShowing()?previous:null;});
  ScrollView scroll=new ScrollView(a);LinearLayout content=a.column();scroll.addView(content);
  root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
  status=a.text("",13,a.mint());content.addView(status,-1,a.dp(42));
  if(data!=null){
   for(int j=0;j<Math.min(2,data.centers.length);j++){
    int slot=j,color=j==0?a.mint():Skin.second[a.theme];
    LinearLayout card=a.column();card.setBackground(a.shape(a.panel,a.line));
    card.setPadding(a.dp(10),a.dp(8),a.dp(10),a.dp(6));content.addView(card);
    cards[j]=a.words("",14,a.ink);card.addView(cards[j]);
    View timeline=new View(a){
     final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
     protected void onDraw(Canvas c){
      long now=SystemClock.elapsedRealtime();
      int w=getWidth(),h=getHeight();
      p.setColor(a.line);p.setStrokeWidth(a.dp(1));c.drawLine(0,h-2,w,h-2,p);
      for(int x=1;x<6;x++)c.drawLine(x*w/6f,0,x*w/6f,h,p);
      synchronized(data){
       if(data.slots==null)return;
       p.setColor(color);p.setStrokeWidth(a.dp(3));
       for(Bursts.Event e:data.bands[data.slots[slot]].events){
        float x=w*(1-(now-e.at)/30000f);if(x<0)break;
        c.drawLine(x,h,x,h*(1-(float)Math.min(1,(e.peak-e.floor)/40)),p);
       }
      }
     }
    };
    card.addView(timeline,-1,a.dp(40));a.gap(content,7);
   }
  }
  a.header(content,"TRIGGER ABOVE LOCAL LEVEL","");
  LinearLayout buttons=a.row();content.addView(buttons);
  Button[] limits=new Button[4];
  Runnable paint=()->{for(int i=0;i<4;i++){
   boolean on=a.studio.get("burstLimit",3)==i;
   limits[i].setBackground(a.shape(on?a.mint():a.panel,a.line));limits[i].setTextColor(on?a.bg:a.ink);
  }};
  for(int i=0;i<4;i++){
   int index=new int[]{1,0,2,3}[i];
   limits[index]=a.btn("+"+Bursts.LIMIT[index]+" dB",()->{
    if(a.studio.get("burstLimit",3)==index)return;
    a.studio.set("burstLimit",index);paint.run();
    if(data!=null)synchronized(data){data.threshold=index;data.clear(SystemClock.elapsedRealtime());}
   });
   a.put(buttons,limits[index],1,42);
  }
  paint.run();a.gap(content,5);
  content.addView(a.words("Changing the trigger clears this burst list.",12,a.dim));
  Switch smart=a.option(content,"Smart HOP","Dual HOP only  ·  up to 3 visits in 4",a.studio.get("equalHop",1)==0);
  smart.setOnCheckedChangeListener((v,on)->{
   ((Runnable)v.getTag()).run();
   a.studio.set("equalHop",on?0:1);
   if(data!=null)synchronized(data){data.smart=on;data.priority(SystemClock.elapsedRealtime());}
  });
  a.header(content,"RECENT BURSTS","");log=a.words("",13,a.ink);log.setLineSpacing(a.dp(4),1);content.addView(log);
  if(data!=null)field.row(root,new String[]{"Clear bursts","Back"},()->a.confirm("Clear bursts and relearn levels?",()->data.clear(SystemClock.elapsedRealtime())),dialog::dismiss);
  else field.row(root,new String[]{"Back"},dialog::dismiss);
  root.post(new Runnable(){public void run(){
   if(!dialog.isShowing())return;
   if(a.bursts!=data){dialog.dismiss();return;}
   refresh();root.postDelayed(this,500);
  }});
 }
 void refresh(){
  if(data==null){status.setText("Start Live or Dual to detect bursts");log.setText("Learn the background, then watch for short rises.");return;}
  long now=SystemClock.elapsedRealtime();
  ArrayList<String> lines=new ArrayList<>();
  synchronized(data){
   if(data.slots==null){status.setText("Waiting for the first sweep");return;}
   String mode=data.hop?(data.smart?"Smart HOP":"Equal HOP")+(data.preferred<0?"  1:1":"  "+a.mhz(data.centers[data.preferred])+" MHz ×"+data.weight):data.slots.length==1?"Live":"Parallel";
   status.setText((!a.running?"Stopped  ·  ":a.frozen?"Frozen  ·  ":"")+mode+"\nLast 30 s   /   height = rise in dB"+(data.auto?"   ·   AUTO ref.":""));
   for(int j=0;j<data.slots.length;j++){
    int id=data.slots[j];Bursts.Band b=data.bands[id];
    cards[j].setTextColor(j==0?a.mint():Skin.second[a.theme]);
    cards[j].setText(a.mhz(b.khz)+" MHz    "+b.total+" bursts    "+b.recent(now)+" / 30 s\n"+
     (b.n<5?"Learning "+b.n+"/5":"Base "+field.fmt(b.base))+"    Peak "+(b.total==0?"—":field.fmt(b.high))+" dBFS    Clip "+b.clips);
    cards[j].setGravity(Gravity.CENTER_VERTICAL);
    ((ViewGroup)cards[j].getParent()).getChildAt(1).invalidate();
   }
   if(status.getTag()!=null&&status.getTag().equals(snapshot()))return;
   status.setTag(snapshot());
   ArrayList<Bursts.Event> list=new ArrayList<>();
   for(int id:data.slots)list.addAll(data.bands[id].events);
   list.sort((x,y)->Long.compare(y.at,x.at));
   for(Bursts.Event e:list){
    int id=data.slots[0];
    if(data.slots.length==2&&!data.bands[id].events.contains(e))id=data.slots[1];
    lines.add(clock.format(new Date(wall+e.at))+"    "+a.mhz(data.centers[id])+" MHz    "+field.fmt(e.peak)+" dBFS   "+field.signed(e.peak-e.floor));
   }
  }
  log.setText(lines.isEmpty()?"No bursts yet. Keep the antenna still while learning.":String.join("\n",lines));
 }
 String snapshot(){
  StringBuilder key=new StringBuilder();
  for(int i:data.slots){
   Bursts.Event e=data.bands[i].events.peek();
   key.append(i).append('/');if(e!=null)key.append(e.at).append('/').append(e.peak);
  }
  return key.toString();
 }
}
