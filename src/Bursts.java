package app.cookietools.cellscope;
import java.util.*;

/** One receiver session. Only completed measurement windows enter this detector. */
final class Bursts {
 static int direction(double delta){return delta>=2?1:delta<=-2?-1:0;}
 static final int[] LIMIT={6,4,9,12};
 static final class Event {
  final long at;
  final double floor;
  double peak;
  Event(long t,double db,double base){at=t;peak=db;floor=base;}
 }
 static final class Band {
  final int khz;
  final double[] levels=new double[25],scratch=new double[25];
  final ArrayDeque<Event> events=new ArrayDeque<>();
  final ArrayDeque<Long> visits=new ArrayDeque<>();
  int n,write,total,clips,quiet;
  double base,high=-Double.MAX_VALUE;
  Event active;
  Band(int k){khz=k;}
  void observe(long now,double db,boolean clip,int threshold){observe(now,db,clip,threshold,5);}
  void observe(long now,double db,boolean clip,int threshold,int warm){
   if(clip){clips++;return;}
   if(!Double.isFinite(db))return;
   visits.addLast(now);
   while(visits.getFirst()<now-30000)visits.removeFirst();
   if(n>=warm){
    if(active!=null&&now-active.at>=3500){active=null;if(db>=base+threshold*.5)n=write=0;}
    if(active!=null){
     if(db>=base+threshold*.5){
      quiet=0;active.peak=Math.max(active.peak,db);high=Math.max(high,db);return;
     }
     if(++quiet>=2)active=null;
    }else if(n>=warm&&db>=base+threshold){
     active=new Event(now,db,base);events.addFirst(active);quiet=0;
     if(events.size()>100)events.removeLast();
     total++;high=Math.max(high,db);return;
    }
   }
   levels[write++%levels.length]=db;n=Math.min(n+1,levels.length);
   System.arraycopy(levels,0,scratch,0,n);Arrays.sort(scratch,0,n);base=scratch[n/2];
  }
  int recent(long now){
   int k=0;for(Event e:events){if(now-e.at>30000)break;k++;}return k;
  }
  double score(long now){
   int samples=0;for(long t:visits)if(now-t<=30000)samples++;
   return recent(now)/(double)(samples+10);
  }
 }
 final int[] centers;
 final boolean hop;
 final boolean auto;
 final Band[] bands;
 int[] slots;
 int threshold,preferred=-1,weight=1,gain=-2;
 boolean smart;
 long since;
 Bursts(int[] centers,boolean hop,boolean auto,int level,boolean smart){
  this.centers=centers.clone();this.hop=hop;this.auto=auto;this.smart=smart;threshold=level;
  bands=new Band[centers.length];
  if(centers.length<=2)slots=centers.length==2?new int[]{0,1}:new int[]{0};
  clear(0);
 }
 synchronized void clear(long t){
  since=t;repeats=0;preferred=-1;weight=1;
  for(int i=0;i<bands.length;i++)bands[i]=new Band(centers[i]);
 }
 synchronized void select(int[] selected){
  if(!Arrays.equals(slots,selected)){slots=selected;preferred=-1;weight=1;}
 }
 synchronized void add(int i,long stamp,long now,double db,boolean clip,int preset){
  if(stamp<since)return;
  if(gain!=preset){clear(stamp);gain=preset;}
  bands[i].observe(now,db,clip,LIMIT[threshold]);
 }
 synchronized int total(){int sum=0;if(slots!=null)for(int i:slots)sum+=bands[i].total;return sum;}
 private int repeats;
 synchronized boolean hold(int current,long now){
  if(priority(now)==current&&repeats+1<weight){repeats++;return true;}
  repeats=0;return false;
 }
 synchronized int priority(long now){
  preferred=-1;weight=1;
  if(!smart||!hop||slots==null)return -1;
  Band a=bands[slots[0]],b=bands[slots[1]];
  if(a.n<5||b.n<5)return -1;
  double x=a.score(now),y=b.score(now);
  if(Math.max(x,y)<=1.4*Math.min(x,y))return -1;
  preferred=slots[x>y?0:1];weight=bands[preferred].recent(now)>=2?3:2;
  return preferred;
 }
}
