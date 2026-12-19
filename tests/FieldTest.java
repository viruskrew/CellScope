package app.cookietools.cellscope;
import java.util.*;
public class FieldTest {
 static void require(boolean ok,String reason){if(!ok)throw new AssertionError(reason);}
 static void spectrum(int n,boolean fast){
  Spectrum.fast=fast;
  Spectrum fft=new Spectrum(n);
  fft.channels(434000,433000,435000,250);
  byte[] buf=new byte[131072];
  for(int i=0;i<buf.length/2;i++){
   double t=2*Math.PI*i/16;
   buf[2*i]=(byte)Math.round(45*Math.cos(t));
   buf[2*i+1]=(byte)Math.round(-35*Math.sin(t));
  }
  Spectrum.Frame x=new Spectrum.Frame(),y=fft.other=new Spectrum.Frame();
  fft.add(x,buf,buf.length,250);
  require(Math.abs(x.db+10.1)<.3&&Math.abs(y.db+28.17)<.5,"parallel "+n+" "+x.db+" "+y.db);
  require(x.blocks==buf.length/(n*2)&&x.blocks==y.blocks,"coverage");
  require(!x.clip&&!y.clip,"unexpected clip");
  buf[30]=127;
  fft.add(x,buf,buf.length,250);require(x.clip&&y.clip,"clip");
  System.out.println((fast?"JNI":"Java")+" "+n+" OK");
 }
 public static void main(String[] args){
  if(args.length>0)require(Spectrum.loaded,"missing JNI");
  for(int n=512;n<=4096;n*=2){spectrum(n,false);if(Spectrum.loaded)spectrum(n,true);}
  require(Survey.center(100000,2000,110000,2000)==105000,"passband edge");
  require(Survey.center(100000,2000,110001,2000)<0,"outside");
  require(Survey.center(100000,2000,433920,2000)<0,"wide");
  Survey s=new Survey();Survey.Baseline ref=new Survey.Baseline();
  Spectrum.Frame f=new Spectrum.Frame();Arrays.fill(f.bins,-90);f.db=-60;
  for(int i=0;i<601;i++)ref.add(f.bins);
  require(ref.change(f.bins)==-1,"steady");
  f.bins[85]=-51;require(ref.change(f.bins)==85,"new activity");
  s.lock(85);f.bins[110]=-30;
  for(int i=1;i<=1300;i++)s.add(f,i*100L,24,15);
  require(s.target==85&&s.history.size()==151&&s.quality==3,"lock and ring");
  f.bins[85]=-90;s.add(f,130100,24,15);require(!s.found,"reject adjacent");
  f.bins[86]=-60;s.add(f,130200,24,15);require(s.found&&s.target==86,"return");
  s.add(f,130250,44,15);require(s.bestAt==130250&&s.anchor==85&&s.history.size()>1,"gain boundary");
  f.clip=true;s.add(f,130300,24,15);require(!s.found,"clip rejected");
  s.reset();require(s.history.isEmpty()&&s.target<0,"reset");
  s.add(f,1,24,120);s.clearPeaks();
  require(!s.hasPeak&&s.peaks[86]==-150&&s.trail[86]==-150&&s.history.size()==1,"clear peak only");
  for(int i=1;i<=6100;i++)s.add(f,i*20L,24,120);
  require(s.hasPeak&&s.history.size()==6001&&s.peaks[86]==-60,"20ms history and new peak");
  Trace trace=new Trace();for(int i=0;i<=1600;i++)trace.add(i*20L,-40);
  require(trace.count==1501,"20ms trend");
  System.out.println("PASS field");
 }
}
