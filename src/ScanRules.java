package app.cookietools.cellscope;

import java.util.*;

final class ScanRules {
    static final int LIVE=0, SMART=1, FIXED=2;
    final int[] rank;
    final double[] previous;
    final Set<Integer> above=new HashSet<>();
    boolean ready;

    ScanRules(int count){
        rank=new int[count];previous=new double[count];
        for(int i=0;i<count;i++)rank[i]=i;
    }
    // Compare the same pair across two complete sweeps. Never rank mixed partial sweeps.
    void complete(double[] levels){
        for(int i=1;i<rank.length;i++){
            int k=rank[i],j=i;
            while(j>0){
                int before=rank[j-1];
                if(ready){
                    if(levels[k]-levels[before]<3||previous[k]-previous[before]<3)break;
                }else if(levels[k]<=levels[before])break;
                rank[j--]=before;
            }
            rank[j]=k;
        }
        System.arraycopy(levels,0,previous,0,levels.length);ready=true;
    }
    boolean crossing(int center,double value,int threshold){
        if(value<=threshold-3)above.remove(center);
        return value>=threshold&&above.add(center);
    }
    static boolean enabled(boolean selected,int center,boolean favoritesOnly,Set<String> stars){
        return selected&&(!favoritesOnly||stars.contains(Integer.toString(center)));
    }
    static String csvField(String field){
        String plain=field.replace('\r',' ').replace('\n',' ');
        if(plain.trim().matches("^[=+@-].*")||plain.startsWith("\t"))plain="'"+plain;
        return "\""+plain.replace("\"","\"\"")+"\"";
    }
}
