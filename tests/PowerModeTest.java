package app.cookietools.cellscope;
public class PowerModeTest {
 static void verify(boolean ok){if(!ok)throw new AssertionError();}
 public static void main(String[] args){
  int[] speeds={100,70,200,200,-1,40,20};
  for(int i=0;i<speeds.length;i++){
   verify(PowerMode.interval(i)==speeds[i]);
   for(boolean only:new boolean[]{true,false}){
    int active=PowerMode.selected(true,only,i);
    verify(active==(only?3:2)&&PowerMode.interval(active)==200);
    verify(PowerMode.selected(false,only,i)==(i==2||i==3?0:i));
   }
  }
  Dashboard layout=new Dashboard(false);
  for(int n=0;n<5;n++){
   layout.resize(3,n);
   Dashboard loaded=Dashboard.parse(layout.toString());
   verify(loaded.waterfallActive(false,false)==(n!=0));
   verify(!loaded.waterfallActive(true,false)&&!loaded.waterfallActive(false,true));
   verify(!loaded.visible(3,true,false,true)&&!loaded.visible(1,true,false,true));
   verify(loaded.visible(3,false,false,true)==(n!=0));
  }
  System.out.println("PASS saver, cadence and restored dashboard");
 }
}
