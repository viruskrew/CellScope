package app.cookietools.cellscope;
import java.util.*;

// The receiver thread owns this scheduler. A completed sweep publishes an immutable slot map.
final class MultiCycle {
    final int count;
    final boolean auto,strongest;
    final double[] power;
    int[] slots;
    int pos;
    long nextSweep;
    boolean scanning;
    MultiCycle(int size,int count,boolean strongest,boolean auto){
        if(count!=2||size<count||(!strongest&&size!=count))throw new IllegalArgumentException();
        this.count=count;this.strongest=strongest;this.auto=strongest&&auto&&size>count;
        power=new double[size];scanning=strongest;
        if(!strongest){slots=new int[count];for(int i=0;i<count;i++)slots[i]=i;}
    }
    int index(){return scanning?pos:slots[pos];}
    int next(double level,long now){
        power[index()]=level;
        if(scanning){
            if(++pos==power.length){
                Integer[] order=new Integer[power.length];
                for(int i=0;i<order.length;i++)order[i]=i;
                Arrays.sort(order,(a,b)->Double.compare(power[b],power[a]));
                int[] picked=new int[count];
                for(int i=0;i<count;i++)picked[i]=order[i];
                // Keep the same channel under a finger while it remains a winner.
                if(slots!=null)for(int i=0;i<count;i++)for(int j=0;j<count;j++)
                    if(slots[i]==picked[j]){int tmp=picked[i];picked[i]=picked[j];picked[j]=tmp;break;}
                if(!Arrays.equals(picked,slots))slots=picked;
                scanning=false;pos=0;nextSweep=now+30000;
            }
        }else if(++pos==count){
            pos=0;if(auto&&now>=nextSweep)scanning=true;
        }
        return index();
    }
    static boolean valid(int[] centers,int count){
        if(centers.length!=count||count!=2)return false;
        Set<Integer> set=new HashSet<>();
        for(int k:centers)if(k<1000||k>6000000||!set.add(k))return false;
        return true;
    }
}
