package app.cookietools.cellscope;
import java.util.*;

final class HuntPlan {
    final int[] centers, spans;
    final String[] names;
    interface Entry {
        boolean enabled();
        int center();
        int span();
        default String title(){return "Band";}
    }
    HuntPlan(List<? extends Entry> entries) {
        int n=0;
        for(Entry e:entries)if(e.enabled())n++;
        names=new String[n]; centers=new int[n]; spans=new int[n];
        int i=0;
        for(Entry e:entries){
            if(!e.enabled())continue;
            names[i]=e.title();centers[i]=e.center();
            spans[i++]=e.span();
        }
    }
    int next(int index){
        if(centers.length==0)throw new IllegalStateException("No bands selected");
        return (index+1)%centers.length;
    }
    long lifetime(){return Math.max(8000L,centers.length*400L);}
}
