package app.cookietools.cellscope;
import java.util.*;
final class Dashboard {
 static final String[] labels={"RF level","Trend","Spectrum","Waterfall","Top bands"};
 final int[] order={0,1,2,3,4},size={2,2,2,2,2};
 final int[] percent={100,100,100,100,100};
 Dashboard(boolean full){if(full){size[2]=0;size[3]=0;size[4]=0;}}
 static Dashboard parse(String s){
  String[] parts=s.split(":",-1);
  if(parts.length!=1&&parts.length!=6)throw new IllegalArgumentException();
  s=parts[0];
  if(!s.matches("[0-4]{10}"))throw new IllegalArgumentException();
  Dashboard d=new Dashboard(false);boolean[] used=new boolean[5];int total=0;
  for(int i=0;i<5;i++){
   int k=s.charAt(i)-48;
   if(used[k])throw new IllegalArgumentException();
   used[k]=true;
   d.percent[i]=parts.length==6?Integer.parseInt(parts[i+1]):new int[]{100,76,100,132,165}[s.charAt(i+5)-48];
   if(d.percent[i]<70||d.percent[i]>220)throw new IllegalArgumentException();
   d.order[i]=k;total+=d.size[i]=s.charAt(i+5)-48;
  }
  if(total==0)throw new IllegalArgumentException();
  return d;
 }
 boolean visible(int id,boolean saver,boolean hunting){
  return visible(id,saver,hunting,false);
 }
 boolean visible(int id,boolean saver,boolean hunting,boolean rfOnly){
  if(saver&&rfOnly&&id!=4)return id==0;
  if(id==3&&saver)return false;
  if(id==4&&hunting)return true;
  // Keep Live readable if only Waterfall or rankings were configured.
  if(id==0&&size[0]+size[1]+size[2]==0&&(saver||size[3]==0))return true;
  return size[id]>0;
 }
 boolean waterfallActive(boolean saver,boolean hunting){
  return !hunting&&!saver&&size[3]>0;
 }
 int position(int id){for(int i=0;i<5;i++)if(order[i]==id)return i;throw new IllegalArgumentException();}
 void move(int id,int target){
  int from=position(id);
  if(target<0||target>=5)return;
  if(target>from)System.arraycopy(order,from+1,order,from,target-from);
  if(target<from)System.arraycopy(order,target,order,target+1,from-target);
  order[target]=id;
 }
 boolean resize(int id,int n){
  if(n<0||n>4)return false;
  if(n==0){int rest=0;for(int i=0;i<5;i++)if(i!=id)rest+=size[i];if(rest==0)return false;}
  if(n>0)percent[id]=new int[]{100,76,100,132,165}[n];size[id]=n;return true;
 }
 public String toString(){StringBuilder s=new StringBuilder();for(int i:order)s.append(i);for(int i:size)s.append(i);for(int n:percent)if(n!=100){for(int v:percent)s.append(":").append(v);break;}return s.toString();}
}

