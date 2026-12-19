package app.cookietools.cellscope;
import java.util.*;

/** UI-thread session record. Compare rises against the same band and gain only. */
final class HuntBursts {
 static final class Hit {
  double rise,peak;
  long time;
  int count,clips,gain;
  final Bursts.Band[] background=new Bursts.Band[5];
  boolean sample(int preset,long now,double db,boolean clip,int trigger){
   if(clip){clips++;return false;}
   int slot=preset+1;
   Bursts.Band band=background[slot];
   if(band==null)band=background[slot]=new Bursts.Band(0);
   int before=band.total;
   band.observe(now,db,false,trigger,3);
   boolean fresh=band.total>before;
   if(fresh)count++;
   Bursts.Event e=band.active;
   if(e!=null&&e.peak-e.floor>rise){
    rise=e.peak-e.floor;peak=e.peak;time=e.at;gain=preset;
   }
   return fresh;
  }
 }
 final Hit[] hits;
 final int trigger;
 HuntBursts(int count,int limit){
  hits=new Hit[count];trigger=limit;
  for(int i=0;i<count;i++)hits[i]=new Hit();
 }
 int compare(int a,int b){
  int c=Double.compare(hits[b].rise,hits[a].rise);
  if(c==0)c=Integer.compare(hits[b].count,hits[a].count);
  return c==0?Integer.compare(a,b):c;
 }
}
