package app.cookietools.cellscope;

import android.content.*;
import android.database.*;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;
import java.io.*;

/** One read-only, app-private APK. Access requires a temporary URI grant. */
public final class UpdateFile extends ContentProvider {
    static final String MIME = "application/vnd.android.package-archive";
    static Uri uri(Context c) {
        return Uri.parse("content://" + c.getPackageName() + ".update/CellScope.apk");
    }
    static File file(Context c) { return new File(c.getCacheDir(), "update.apk"); }
    private File resolve(Uri u) {
        if (!uri(getContext()).equals(u)) throw new SecurityException("Unknown URI");
        return file(getContext());
    }
    public boolean onCreate() { return true; }
    public String getType(Uri u) { resolve(u); return MIME; }
    public ParcelFileDescriptor openFile(Uri u, String mode) throws FileNotFoundException {
        if (!"r".equals(mode)) throw new SecurityException("Read only");
        return ParcelFileDescriptor.open(resolve(u), ParcelFileDescriptor.MODE_READ_ONLY);
    }
    public Cursor query(Uri u, String[] fields, String selection, String[] args, String order) {
        File f = resolve(u);
        if (fields == null) fields = new String[]{OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE};
        MatrixCursor result = new MatrixCursor(fields);
        MatrixCursor.RowBuilder row = result.newRow();
        for (String key : fields) {
            if (OpenableColumns.DISPLAY_NAME.equals(key)) row.add("CellScope.apk");
            else if (OpenableColumns.SIZE.equals(key)) row.add(f.length());
            else row.add(null);
        }
        return result;
    }
    public Uri insert(Uri u, ContentValues v) { throw new UnsupportedOperationException(); }
    public int delete(Uri u, String s, String[] a) { throw new UnsupportedOperationException(); }
    public int update(Uri u, ContentValues v, String s, String[] a) { throw new UnsupportedOperationException(); }
}
