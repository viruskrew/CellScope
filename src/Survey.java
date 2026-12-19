package app.cookietools.cellscope;
import java.util.*;

/** One Live session. Values are in the same gain reference as the main meter. */
final class Survey {
 static final int B=Spectrum.SIZE;
 static int center(int a,int sa,int b,int sb){
  int lo=Math.min(a-sa/2,b-sb/2), hi=Math.max(a+sa/2,b+sb/2);
  int mid=(lo+hi)/2;
  return a!=b && hi-lo<=12000 && mid>=1000 && mid<=6000000 ? mid : -1;
 }
 static final class Sample {
  final float[] y;
  final double db;
  final long time;
  final boolean clipped;
  final int gain;
  int lna,vga,amp;
  Sample(Spectrum.Frame f,long t,int g){time=t;db=f.db;clipped=f.clip;y=f.bins;gain=g;}
 }
 final ArrayDeque<Sample> history=new ArrayDeque<>();
 final float[] average=new float[B],peaks=new float[B],trail=new float[B],sorted=new float[B];
 final Trace walk=new Trace();
 final ArrayList<String> stops=new ArrayList<>();
 double best,start,noise,level;
 long bestAt,latest;
 int peak,target=-1,anchor=-1,radius=2;
 boolean found,clipped;
 int quality;
 static int max(float[] values,int first,int last){
  int top=first;for(int i=first+1;i<=last;i++)if(values[i]>values[top])top=i;return top;
 }
 Survey(){reset();}
 void reset(){
  history.clear();target=anchor=-1;latest=0;
  clearWalk();clearPeaks();
 }
 boolean hasPeak;
 void clearPeaks(){Arrays.fill(peaks,-150);Arrays.fill(trail,-150);hasPeak=false;}
 void clearWalk(){stops.clear();restartLevel();}
 void restartLevel(){
  walk.clear();best=-Double.MAX_VALUE;bestAt=0;found=false;quality=0;
 }
 void lock(int bin){anchor=target=bin;clearWalk();}
 void add(Spectrum.Frame f,long t,int g,int seconds){
  boolean first=history.isEmpty()||history.getLast().gain!=g;latest=t;
  if(first){restartLevel();clearPeaks();}
  hasPeak=true;
  history.addLast(new Sample(f,t,g));
  while(history.size()>6001 || t-history.getFirst().time>seconds*1000L)history.removeFirst();
  float[] y=f.bins;System.arraycopy(y,0,sorted,0,B);Arrays.sort(sorted);
  noise=sorted[B/2];peak=max(y,0,B-1);clipped=f.clip;
  for(int i=0;i<B;i++){
   average[i]=first?y[i]:average[i]*.86f+.14f*y[i];
   peaks[i]=Math.max(peaks[i],y[i]);trail[i]=Math.max(trail[i]-1.5f,y[i]);
  }
  int k=peak;
  if(anchor>=0)k=max(y,Math.max(0,anchor-radius),Math.min(B-1,anchor+radius));
  double contrast=y[k]-noise;
  found=!clipped && (anchor<0||contrast>=6);
  if(!found){quality=0;walk.clear();return;}
  if(anchor>=0)target=k;
  walk.add(t,anchor<0?f.db:y[k]);level=walk.smooth;
  quality=!walk.ready?0:contrast<6||walk.spread>12?1:contrast>=12&&walk.spread<=5?3:2;
  if(bestAt==0)start=level;
  if(level>best){best=level;bestAt=t;}
 }
 String quality(){return new String[]{"Sampling","Low","Medium","High"}[quality];}
 static final class Baseline {
  final double[] mean=new double[B],variance=new double[B];
  int count;
  void add(float[] bins){
   count++;
   for(int i=0;i<B;i++){double d=bins[i]-mean[i];mean[i]+=d/count;variance[i]+=d*(bins[i]-mean[i]);}
  }
  double limit(int i){return Math.max(6,3*Math.sqrt(Math.max(0,variance[i]/Math.max(1,count-1))));}
  int change(float[] current){
   int k=-1;double strongest=0;
   for(int i=0;i<B;i++){
    double excess=current[i]-mean[i]-limit(i);
    if(excess>strongest){strongest=excess;k=i;}
   }return k;
  }
 }
}
