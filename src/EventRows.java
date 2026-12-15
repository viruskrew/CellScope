package app.cookietools.cellscope;

final class EventRows {
    static final int MAX=100;
    static String append(String rows,String stamp,String message){
        return limit(stamp+"  "+message.replace('\n',' ').replace('\r',' ')+"\n"+rows,MAX);
    }
    static String limit(String rows,int count){
        int pos=-1;
        for(int i=0;i<count;i++){
            pos=rows.indexOf('\n',pos+1);
            if(pos<0)return rows;
        }
        return rows.substring(0,pos+1);
    }
}
