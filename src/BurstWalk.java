package app.cookietools.cellscope;

import android.graphics.*;
import android.os.SystemClock;
import android.view.View;
import java.util.Locale;

/** Compare clean event peaks on one tuned span, independently of the walk meter. */
final class BurstWalk extends View {
 final Field field;
 final Scope a;
 final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
 final double[] peaks=new double[12];
 long since;
 BurstWalk(Field f){
  super(f.a);field=f;a=f.a;
  setBackground(a.shape(a.panel,a.line));
  setContentDescription("Full span bursts. Open Burst Finder");
  setOnClickListener(v->field.burstView());
 }
 void begin(){since=SystemClock.elapsedRealtime();invalidate();}
 void label(Canvas c,String s,float x,float y,int size,int color,boolean right){
  p.setColor(color);p.setTextAlign(right?Paint.Align.RIGHT:Paint.Align.LEFT);
  p.setTextSize(size);c.drawText(s,x,y,p);
 }
 protected void onDraw(Canvas c){
  float scale=getWidth()/344f;
  if(scale<=0)return;
  boolean shortView=getHeight()<a.dp(75);
  c.scale(scale,getHeight()/(shortView?55f:98f));
  int count=0;long last=0;
  Bursts data=a.bursts;
  if(data!=null&&data.centers.length==1&&data.centers[0]==a.freq){
   synchronized(data){
    for(Bursts.Event e:data.bands[0].events){
     if(count==peaks.length||e.at<since)break;
     if(count==0)last=e.at;
     peaks[count++]=e.peak;
    }
   }
  }
  label(c,"BURSTS   /   FULL SPAN",11,17,11,a.mint(),false);
  long age=Math.max(0,(SystemClock.elapsedRealtime()-last)/1000);
  label(c,(count==0?"Open log":age+" s ago")+"    ›",331,17,12,a.dim,true);
  if(count==0){
   label(c,"Waiting for a clean burst",11,42,15,a.ink,false);
  }else{
   label(c,field.fmt(peaks[0])+" "+a.units(),11,42,18,a.ink,false);
   double db=count<2?0:peaks[0]-peaks[1];
   int trend=Bursts.direction(db);
   String text=count<2?"First burst":(trend>0?"↑ Stronger":trend<0?"↓ Weaker":"Steady")+"   "+String.format(Locale.US,"%+.1f dB",db);
   label(c,text,331,42,14,trend>0?a.mint():trend<0?a.gold:a.dim,true);
  }
  if(!shortView){
   for(int i=0;i<12;i++){
    float x=309-i*27;
    p.setColor(a.line);c.drawRoundRect(x,55,x+22,88,3,3,p);
    if(i<count){
     p.setColor(i==0?a.mint():Skin.second[a.theme]);
     c.drawRoundRect(x,88-33*Math.max(.08f,Math.min(1,1+(float)peaks[i]/100)),x+22,88,3,3,p);
    }
   }
  }
  postInvalidateDelayed(240);
 }
}
