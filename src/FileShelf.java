package app.cookietools.cellscope;

import android.content.*;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.provider.*;
import android.widget.*;
import java.util.*;

final class FileShelf {
    static final int PICK=48;
    static final int GRANTS=Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION;
    static final String PATH="Pictures/CellScope/";
    final Scope a;
    final ContentResolver resolver;
    final LinkedHashSet<Item> selected=new LinkedHashSet<>();
    final ArrayList<Item> files=new ArrayList<>();
    static final class Item {
        final String name;
        final Uri uri;
        final boolean photo;
        final long date;
        Item(Uri u,String n,boolean png,long stamp){uri=u;name=n;photo=png;date=stamp;}
    }
    FileShelf(Scope a){this.a=a;resolver=a.getContentResolver();}
    static SharedPreferences index(Scope a){return a.getSharedPreferences("file_index",0);}
    static void remember(Scope a,Intent result){
        Uri u=result.getData();
        try{
            a.getContentResolver().takePersistableUriPermission(u,result.getFlags()&GRANTS);
            index(a).edit().putLong(u.toString(),System.currentTimeMillis()).apply();
        }catch(Exception e){a.toast("Saved. Use Find export to select this file later.");}
    }
    Item document(Uri uri,long stamp){
        try(Cursor c=resolver.query(uri,new String[]{OpenableColumns.DISPLAY_NAME},null,null,null)){
            if(c!=null&&c.moveToFirst()){
                String name=c.getString(0);
                if(name!=null)return new Item(uri,name,false,stamp);
            }
        }catch(Exception ignored){}
        return null;
    }
    void picked(Uri uri){
        Item item=document(uri,System.currentTimeMillis());
        if(item==null||!item.name.toLowerCase(Locale.ROOT).matches(".*\\.(csv|json|txt|png)")){
            a.toast("Choose a CSV, JSON, TXT or PNG file");return;
        }
        a.confirm("Delete the selected file?\n"+item.name+"\nProvider: "+uri.getAuthority()+"\nThis can also remove a synced copy. Library stays.",()->{
            selected.add(item);remove();
        });
    }
    void scan(){
        if(Build.VERSION.SDK_INT>=29){
            Uri images=MediaStore.Images.Media.EXTERNAL_CONTENT_URI;
            try(Cursor c=resolver.query(images,new String[]{"_id","_display_name","date_added"},
                "relative_path=? AND is_pending=0",new String[]{PATH},"date_added DESC")){
                while(c!=null&&c.moveToNext()){
                    String name=c.getString(1);
                    if(name!=null&&name.matches("CellScope-[0-9]+\\.png"))
                        files.add(new Item(ContentUris.withAppendedId(images,c.getLong(0)),name,true,c.getLong(2)*1000));
                }
            }catch(Exception e){a.runOnUiThread(()->a.toast("Use Find export for older pictures"));}
        }
        for(Map.Entry<String,?> e:index(a).getAll().entrySet()){
            Item item=document(Uri.parse(e.getKey()),(Long)e.getValue());
            if(item!=null)files.add(item);
        }
        files.sort((x,y)->Long.compare(y.date,x.date));
    }
    void open(){
        new Thread(()->{
            scan();
            a.runOnUiThread(()->{if(!a.isFinishing()&&!a.isDestroyed()&&a.visible)show();});
        },"CellScope-files").start();
    }
    void remove(){
        new Thread(()->{
            int removed=0;
            for(Item f:selected){
                try{
                    if(!f.photo){
                        Item current=document(f.uri,f.date);
                        if(current==null||!current.name.equals(f.name))continue;
                    }
                    boolean ok=f.photo?resolver.delete(f.uri,"_display_name=? AND relative_path=?",new String[]{f.name,PATH})==1:
                        DocumentsContract.deleteDocument(resolver,f.uri);
                    if(!ok)continue;
                    removed++;
                    index(a).edit().remove(f.uri.toString()).apply();
                    if(!f.photo)try{resolver.releasePersistableUriPermission(f.uri,GRANTS);}catch(Exception ignored){}
                }catch(Exception ignored){}
            }
            int n=removed;
            a.runOnUiThread(()->{
                if(a.isFinishing()||a.isDestroyed())return;
                a.event("External files removed · "+n);
                a.toast("Deleted "+n+" / "+selected.size()+(n<selected.size()?" · Check file permissions":""));
                if(a.visible)new FileShelf(a).open();
            });
        },"CellScope-delete").start();
    }
    void show(){
        LinearLayout box=a.sheet("Pictures & exports","External files  ·  Library stays intact");
        box.addView(a.words("Select saved pictures or recent exports. For older or renamed files use Find export.",13,a.dim));
        a.gap(box,9);
        Button find=a.btn("Find export",()->{a.closeSheet(box);a.chooseFile(PICK,"*/*",null);});
        box.addView(find,-1,a.dp(40));a.gap(box,12);
        ArrayList<CheckBox> marks=new ArrayList<>();
        if(files.isEmpty())box.addView(a.words("No accessible files yet.",14,a.dim));
        for(boolean photo:new boolean[]{true,false}){
            int count=0;for(Item item:files)if(item.photo==photo)count++;
            if(count==0)continue;
            a.header(box,photo?"PICTURES / CELLSCOPE":"EXPORTS",count+(count==1?" file":" files"));
            for(Item f:files)if(f.photo==photo){
                LinearLayout item=a.block(box,f.name,a.captureDate(f.date));
                CheckBox mark=new CheckBox(a);
                mark.setButtonTintList(android.content.res.ColorStateList.valueOf(a.mint()));
                item.addView(mark,a.dp(36),a.dp(42));marks.add(mark);
                mark.setOnCheckedChangeListener((v,on)->{if(on)selected.add(f);else selected.remove(f);});
            }
        }
        Button delete=a.showSheet(box,"Delete",()->{});
        delete.setBackground(a.shape(a.panel,0xffff938b));delete.setTextColor(0xffff938b);
        Runnable update=()->{
            delete.setEnabled(!selected.isEmpty());delete.setAlpha(selected.isEmpty()?.45f:1f);
            delete.setText("Delete ("+selected.size()+")");
        };
        for(CheckBox mark:marks)mark.setOnClickListener(v->update.run());
        for(CheckBox mark:marks)((LinearLayout)mark.getParent()).setOnClickListener(v->mark.performClick());
        update.run();
        delete.setOnClickListener(v->{
            if(selected.isEmpty())return;
            StringBuilder msg=new StringBuilder("Delete "+selected.size()+(selected.size()==1?" selected file":" selected files")+"?\n");
            int n=0;
            for(Item item:selected){if(n++==5){msg.append("… +").append(selected.size()-5).append(" more\n");break;}msg.append(item.name).append("\n");}
            msg.append("Synced copies may also be removed. Library stays.");
            a.confirm(msg.toString(),()->{a.closeSheet(box);remove();});
        });
    }
}
