package app.cookietools.cellscope;
class HuntBurstTest {
 static void check(boolean value){if(!value)throw new AssertionError();}
 public static void main(String[] args){
  HuntBursts scan=new HuntBursts(3,6);
  for(int i=0;i<3;i++)for(int k=0;k<3;k++)scan.hits[i].sample(1,k,-47,false,6);
  HuntBursts.Hit a=scan.hits[0],b=scan.hits[1];
  check(b.sample(1,50,-29,false,6));check(scan.compare(1,0)<0);
  check(!b.sample(1,51,-25,false,6));check(b.rise==22&&b.count==1);
  check(!a.sample(1,60,-2,true,6)&&a.count==0);
  for(int t=70;t<90;t++){a.sample(0,t,-20,false,6);b.sample(0,t,-21,false,6);}
  check(a.count==0&&b.rise==22&&scan.compare(1,0)<0);
  check(a.sample(0,91, -9,false,6)&&scan.compare(1,0)<0);
  check(scan.hits[2].sample(1,92,-14,false,6)&&scan.compare(2,1)<0);
  System.out.println("PASS Hunt bursts and AUTO hold");
 }
}