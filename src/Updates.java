package app.cookietools.cellscope;

import android.app.Dialog;
import android.content.*;
import android.content.pm.*;
import android.net.Uri;
import android.provider.Settings;
import android.widget.*;
import java.io.*;
import java.net.*;
import java.security.MessageDigest;
import java.util.*;
import java.util.concurrent.Executors;
import org.json.*;

/** Foreground only. GitHub serves metadata, Android owns installation. */
final class Updates {
    static final String REPO = "github.com/viruskrew/CellScope";
    static final String API = "https://api.github.com/repos/viruskrew/CellScope/releases/latest";
    static final String[] MODES = {"Manual", "Check only", "Auto update"};
    static final int LIMIT = 32 * 1024 * 1024;
    static final java.util.concurrent.ExecutorService IO = Executors.newSingleThreadExecutor();
    final Scope a;
    final PackageInfo installed;
    LinearLayout box;
    TextView status, hint, lastCheck;
    ProgressBar progress;
    LinearLayout notes;
    Button action;
    Button[] modes = new Button[3];
    Release latest;
    boolean busy, ready, waiting, automatic;
    String message = "Check GitHub for a stable release.";

    Updates(Scope a) {
        this.a = a;
        try {
            installed = a.getPackageManager().getPackageInfo(a.getPackageName(), PackageManager.GET_SIGNING_CERTIFICATES);
        } catch (PackageManager.NameNotFoundException e) { throw new IllegalStateException(e); }
    }
    int mode() { return Math.max(0, Math.min(2, a.pref().getInt("updateMode", 0))); }
    String version() { return installed.versionName; }
    boolean foreground() { return a.visible && !a.isFinishing() && !a.isDestroyed(); }
    boolean showing() { return box != null && ((Dialog)box.getTag()).isShowing(); }

    void open(boolean settings) {
        if (showing()) return;
        box = a.sheet("Software update", "CellScope   /   GitHub Releases");
        a.block(box, "Current version   ·   " + version(), "Build " + installed.getLongVersionCode() + "    •    Stable channel");
        LinearLayout row = a.row();
        for (int i = 0; i < modes.length; i++) {
            final int selected = i;
            modes[i] = a.btn(MODES[i], () -> {
                a.pref().edit().putInt("updateMode", selected).apply();
                if (!busy) automatic = false;
                paint();
            });
            modes[i].setAllCaps(false);
            a.put(row, modes[i], 1, 45);
        }
        box.addView(row);
        a.gap(box, 9);
        hint = a.words("", 13, a.dim);
        hint.setMinLines(3);
        box.addView(hint);
        a.gap(box, 14);
        status = a.words("", 15, a.mint());
        status.setMinLines(2);
        box.addView(status);
        notes = a.column();
        a.gap(box, 12);
        action = a.btn("", () -> {
            automatic = false;
            if (ready && UpdateFile.file(a).exists()) install();
            else if (newer()) download();
            else check(false);
        });
        action.setAllCaps(false);
        action.setTextSize(16);
        box.addView(action, -1, a.dp(48));
        progress = new ProgressBar(a,null,android.R.attr.progressBarStyleHorizontal);
        android.content.res.ColorStateList tint = android.content.res.ColorStateList.valueOf(a.mint());
        progress.setProgressTintList(tint);
        progress.setIndeterminateTintList(tint);
        box.addView(progress,-1,a.dp(8));
        lastCheck = a.words("",12,a.dim);
        box.addView(lastCheck);
        box.addView(notes);
        a.gap(box, 8);
        box.addView(a.words("Downloads use data. Android may ask you to allow this source and confirm installation. Keep CellScope installed to retain captures and settings.", 12, a.dim));
        paint();
        a.showSheet(box, "Done", () -> { if (settings) a.settings(); else a.info(); });
        Dialog dialog = (Dialog)box.getTag();
        dialog.getWindow().setLayout(Math.min(a.dp(480),a.getResources().getDisplayMetrics().widthPixels-a.dp(26)),
            Math.min(a.dp(620),(int)(a.getResources().getDisplayMetrics().heightPixels*.86)));
    }

    void paint() {
        if (box == null) return;
        for (int i = 0; i < modes.length; i++) {
            modes[i].setTextColor(i == mode() ? a.bg : a.ink);
            modes[i].setBackground(a.shape(i == mode() ? a.mint() : a.panel, a.line));
        }
        hint.setText(new String[]{"Only contact GitHub when you tap Check for updates.",
            "Check on app launch at most once a day. You choose when to download.",
            "On launch, check daily, download over Wi-Fi or mobile data and open the Android installer when idle."}[mode()]);
        status.setText(message);
        long time = a.pref().getLong("lastUpdateCheck", 0);
        lastCheck.setText(time == 0 ? "No checks on record" : "Last checked   ·   " +
            java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.MEDIUM,java.text.DateFormat.SHORT).format(new Date(time)));
        progress.setVisibility(busy ? android.view.View.VISIBLE : android.view.View.INVISIBLE);
        progress.setIndeterminate(latest == null);
        notes.removeAllViews();
        if (latest != null) {
            a.gap(notes, 10);
            LinearLayout card = a.block(notes, "What’s new   ·   " + latest.name,
                "Full release notes    /    " + (latest.size+1023)/1024 + " KB");
            card.addView(a.text("›", 26, a.mint()), a.dp(28), a.dp(40));
            card.setOnClickListener(v -> showNotes());
        }
        action.setEnabled(!busy);
        action.setText(busy ? (latest == null ? "Checking GitHub…" : "Downloading…") : ready ? "Install update" : newer() ? "Download update" : "Check for updates");
        action.setTextColor(a.bg);
        action.setBackground(a.shape(busy ? a.dim : a.mint(), a.line));
    }

    void showNotes() {
        if (latest == null) return;
        LinearLayout sheet = a.sheet("What’s new", "CellScope   /   " + latest.name + "    •    Stable");
        int item = 0;
        for (String raw : latest.notes.split("\\r?\\n")) {
            String line = raw.trim().replace("**","").replace("`","")
                .replaceAll("\\[([^\\]]+)\\]\\(https://[^)]+\\)", "$1");
            if (line.isEmpty()) continue;
            if (line.startsWith("#")) {
                a.gap(sheet, 6);
                TextView section = a.words(line.replaceFirst("^#+\\s*",""), 16, a.mint());
                section.setTypeface(Skin.font(a.theme));
                sheet.addView(section);
                a.gap(sheet, 8);
            } else if (line.startsWith("- ") || line.startsWith("* ")) {
                LinearLayout tile = a.row();
                tile.setBackground(a.shape(a.panel, a.line));
                tile.setPadding(a.dp(6),a.dp(11),a.dp(12),a.dp(11));
                tile.addView(a.text(String.format(Locale.US,"%02d",++item),15,a.mint()),a.dp(38),-2);
                tile.addView(a.words(line.substring(2),14,a.ink),new LinearLayout.LayoutParams(0,-2,1));
                sheet.addView(tile);
                a.gap(sheet, 6);
            } else {
                TextView paragraph = a.words(line,14,a.ink);
                paragraph.setTextIsSelectable(true);
                sheet.addView(paragraph);
                a.gap(sheet, 10);
            }
        }
        Button link = a.btn("View release on GitHub ↗", () -> {
            try {
                a.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://" + REPO + "/releases/tag/v" + latest.name)));
            } catch (ActivityNotFoundException e) { a.toast("No browser available"); }
        });
        sheet.addView(link,-1,a.dp(44));
        a.showSheet(sheet,"Done",()->{});
    }

    void start() {
        File old = UpdateFile.file(a);
        if (old.exists()) old.delete();
        long elapsed = System.currentTimeMillis() - a.pref().getLong("updateTime",0);
        if (mode() != 0 && (elapsed < 0 || elapsed >= 86400000L)) check(true);
    }
    void resume() {
        if (waiting) {
            waiting = false;
            if (a.getPackageManager().canRequestPackageInstalls()) install();
            else { message = "Permission declined. Tap Install update to try again."; paint(); }
        }
    }
    boolean newer() { return latest != null && compare(latest.name, version()) > 0; }
    static int compare(String x, String y) {
        String[] left = x.split("\\."), right = y.split("\\.");
        for (int i = 0; i < 3; i++) {
            int cmp = Integer.compare(i < left.length ? Integer.parseInt(left[i]) : 0,
                                      i < right.length ? Integer.parseInt(right[i]) : 0);
            if (cmp != 0) return cmp;
        }
        return 0;
    }

    void check(boolean auto) {
        if (busy) return;
        automatic = auto;
        busy = true;
        ready = false;
        latest = null;
        message = "Looking for the latest stable release";
        paint();
        IO.execute(() -> {
            try {
                ByteArrayOutputStream data = new ByteArrayOutputStream();
                fetch(API, data, 512 * 1024, null);
                Release r = new Release(new JSONObject(data.toString("UTF-8")));
                a.runOnUiThread(() -> {
                    if (a.isDestroyed()) return;
                    busy = false;
                    latest = r;
                    SharedPreferences.Editor edit = a.pref().edit();
                    long now = System.currentTimeMillis();
                    edit.putLong("lastUpdateCheck",now);
                    if (mode() != 0) edit.putLong("updateTime",now);
                    edit.apply();
                    message = newer() ? "Latest version   ·   " + r.name :
                        compare(r.name, version()) == 0 ? "You're up to date   ·   " + r.name : "Latest release   ·   " + r.name + "   /   Older build";
                    paint();
                    if (automatic && newer() && foreground() && mode() != 0) {
                        if (mode() == 2 && !a.running && !a.pending) download();
                        else a.toast(message + " · Settings → Software update");
                    }
                });
            } catch (Exception e) { fail(e); }
        });
    }
    void fail(Exception e) {
        a.runOnUiThread(() -> {
            busy = ready = waiting = false;
            message = e instanceof SecurityException ? "Verification failed. Installation blocked." :
                e instanceof FileNotFoundException ? "Release unavailable. Check again later." :
                "Could not complete update. Check your connection and try again.";
            latest = null;
            paint();
            if (foreground() && !showing() && !automatic) a.toast(message);
        });
    }

    void download() {
        if (busy || !newer()) return;
        if (a.running || a.pending) { message = "Stop reception before updating."; paint(); return; }
        final Release r = latest;
        busy = true;
        ready = false;
        if (automatic && !showing()) open(true);
        if (progress != null) progress.setProgress(0);
        message = "Downloading " + r.name + "…";
        paint();
        IO.execute(() -> {
            File temp = new File(a.getCacheDir(), "update.part");
            try {
                try (OutputStream out = new BufferedOutputStream(new FileOutputStream(temp))) {
                    fetch(r.url, out, r.size, percent -> a.runOnUiThread(() -> {
                        if (progress != null && busy) progress.setProgress(percent);
                    }));
                }
                File apk = UpdateFile.file(a);
                if (!temp.renameTo(apk)) throw new IOException();
                a.runOnUiThread(() -> {message = "Checking package and signature…"; paint();});
                verify(apk,r);
                a.runOnUiThread(() -> {
                    if (a.isDestroyed()) return;
                    busy = false;
                    ready = true;
                    message = "Verified   ·   SHA-256 and app signature";
                    paint();
                    if (foreground() && showing() && (!automatic || mode() == 2)) install();
                });
            } catch (Exception e) { UpdateFile.file(a).delete(); fail(e); }
            finally { temp.delete(); }
        });
    }

    void verify(File apk, Release r) throws Exception {
        if (apk.length() != r.size) throw new SecurityException();
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        try (InputStream in = new FileInputStream(apk)) {
            byte[] buffer = new byte[32768];
            for (int n; (n=in.read(buffer)) != -1;) md.update(buffer,0,n);
        }
        StringBuilder value = new StringBuilder("sha256:");
        for (byte b : md.digest()) value.append(String.format(Locale.ROOT,"%02x",b & 255));
        if (!value.toString().equals(r.digest)) throw new SecurityException();
        PackageInfo next = a.getPackageManager().getPackageArchiveInfo(apk.getPath(),PackageManager.GET_SIGNING_CERTIFICATES);
        if (next == null || !a.getPackageName().equals(next.packageName) || !r.name.equals(next.versionName)
            || next.getLongVersionCode() <= installed.getLongVersionCode() || next.signingInfo == null
            || !Arrays.equals(next.signingInfo.getApkContentsSigners(),installed.signingInfo.getApkContentsSigners()))
            throw new SecurityException();
    }

    void install() {
        if (!foreground() || !ready || !UpdateFile.file(a).exists()) return;
        if (a.running || a.pending) { message = "Stop reception before installing."; paint(); return; }
        try {
            if (!a.getPackageManager().canRequestPackageInstalls()) {
                if (!showing()) open(true);
                waiting = true;
                a.startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,Uri.parse("package:"+a.getPackageName())));
                return;
            }
            Intent intent = new Intent(Intent.ACTION_VIEW).setDataAndType(UpdateFile.uri(a),UpdateFile.MIME);
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            a.startActivity(intent);
        } catch (RuntimeException ex) {
            waiting = false;
            message = "Installer unavailable. Check Android installation permissions.";
            paint();
            a.toast(message);
        }
    }

    static final class Release {
        final String name, url, digest, notes;
        final int size;
        Release(JSONObject data) throws Exception {
            String tag = data.getString("tag_name");
            if (!tag.matches("v[0-9]{1,6}\\.[0-9]{1,6}(\\.[0-9]{1,6})?") ||
                data.getBoolean("draft") || data.getBoolean("prerelease")) throw new SecurityException();
            name = tag.substring(1);
            String filename = "CellScope-" + name + ".apk";
            url = "https://" + REPO + "/releases/download/" + tag + "/" + filename;
            JSONArray assets = data.getJSONArray("assets");
            JSONObject match = null;
            for (int i = 0; i < assets.length(); i++) {
                JSONObject asset = assets.getJSONObject(i);
                if (filename.equals(asset.getString("name"))) match = asset;
            }
            if (match == null) throw new FileNotFoundException();
            digest = match.getString("digest");
            long bytes = match.getLong("size");
            if (!url.equals(match.getString("browser_download_url")) || bytes <= 0 || bytes > LIMIT ||
                !digest.matches("sha256:[a-f0-9]{64}")) throw new SecurityException();
            size = (int)bytes;
            String body = data.optString("body","").trim();
            notes = body.isEmpty() ? "No release notes." : body;
        }
    }

    static void fetch(String source, OutputStream out, int max, java.util.function.IntConsumer notify) throws IOException {
        URL url = new URL(source);
        for (int i=0; i<5; i++) {
            if (!"https".equals(url.getProtocol()) || !Arrays.asList("api.github.com","github.com",
                "release-assets.githubusercontent.com","objects.githubusercontent.com").contains(url.getHost()))
                throw new SecurityException();
            HttpURLConnection c = (HttpURLConnection)url.openConnection();
            try {
                c.setInstanceFollowRedirects(false);
                c.setConnectTimeout(15000);
                c.setReadTimeout(20000);
                c.setUseCaches(false);
                c.setRequestProperty("User-Agent","CellScope-Android");
                int code = c.getResponseCode();
                if (code >= 300 && code < 400) {
                    url = new URL(url,c.getHeaderField("Location"));
                    continue;
                }
                if (code == 404) throw new FileNotFoundException();
                if (code != 200) throw new IOException();
                try (InputStream in = c.getInputStream()) {
                    byte[] buffer = new byte[32768];
                    int total = 0, last = -1;
                    for (int n; (n=in.read(buffer)) != -1;) {
                        if ((total+=n) > max) throw new SecurityException();
                        out.write(buffer,0,n);
                        int percent = (int)(100L*total/max);
                        if (notify != null && percent != last) {
                            notify.accept(percent);
                            last = percent;
                        }
                    }
                }
                return;
            } finally { c.disconnect(); }
        }
        throw new IOException();
    }
}
