package app.cookietools.cellscope;
class BurstTest {
 static void check(boolean ok,String s){if(!ok)throw new AssertionError(s);System.out.println("PASS "+s);}
 public static void main(String[] args){
  check(Bursts.direction(-2)==-1&&Bursts.direction(2)==1&&Bursts.direction(1.9)==0,"walk direction");
  Bursts b=new Bursts(new int[]{1720000,1972500},true,false,0,true);
  for(int i=1;i<=8;i++)for(int j=0;j<2;j++)b.add(j,i*100,i*100,-47,false,-1);
  b.add(0,900,900,-3,true,-1);
  check(b.total()==0&&b.bands[0].clips==1,"reject clipping");
  b.add(0,1000,1000,-39,false,-1);b.add(0,1100,1100,-32,false,-1);
  check(b.total()==1&&b.bands[0].high==-32,"group duplicates");
  check(b.hold(0,1100)&&!b.hold(0,1200)&&!b.hold(1,1250),"2:1");
  b.add(0,1300,1300,-47,false,-1);b.add(0,1400,1400,-47,false,-1);
  b.add(0,1500,1500,-25,false,-1);
  check(b.hold(0,1500)&&b.hold(0,1600)&&!b.hold(0,1700)&&!b.hold(1,1800),"3:1 bounded");
  b.smart=false;check(!b.hold(0,1900),"manual equal");
  b.smart=true;check(!b.hold(0,32000)&&b.weight==1,"expire");
  b.add(1,33000,33000,-28,false,-1);check(b.hold(1,33000),"follow B");
  b.add(0,34000,34000,-20,false,0);check(b.total()==0,"gain boundary");
  b.clear(36000);b.add(0,35000,36000,-31,false,0);check(b.bands[0].n==0,"reset race");
  MultiCycle cycle=new MultiCycle(2,2,false,false);
  Bursts pair=new Bursts(new int[]{1720000,1972500},true,false,1,true);
  int[] counts=new int[2];int last=-1,run=0;
  for(int t=1;t<=120;t++){
   int slot=cycle.index();counts[slot]++;
   run=last==slot?run+1:1;last=slot;
   if(run>3)throw new AssertionError("starvation");
   double level=slot==0&&counts[slot]%8==0?-25:-47;
   pair.add(slot,t*150,t*150,level,false,-1);
   if(!pair.hold(slot,t*150))cycle.next(level,t*150);
  }
  check(counts[0]>counts[1]*2&&counts[1]>=30,"real Dual cycle, "+java.util.Arrays.toString(counts));
  Bursts live=new Bursts(new int[]{1},false,false,0,true);
  for(int i=1;i<500;i++)live.add(0,i,i,i<10?-60:i%3==0?-40:-60,false,-1);
  check(live.total()>100&&live.bands[0].events.size()==100&&!live.hold(0,500),"bounded Live list");
 }
}