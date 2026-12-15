package com.probe.ytv;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.graphics.Typeface;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import dev.google.ytvclib.utils.C;
import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

public class MainActivity extends Activity {
    interface P { String run() throws Throwable; }
    static class Probe { final String name; final P p; Probe(String n, P p) { name = n; this.p = p; } }

    private TextView tv;
    private File logf;
    private final List<Probe> probes = new ArrayList<>();
    private volatile boolean running = false;

    static String q(String s) { return s == null ? "null" : "'" + s + "' (len " + s.length() + ")"; }

    private void add(String n, P p) { probes.add(new Probe(n, p)); }

    private void build() {
        final String K = "k";
        final String LIBKEY = "c!xZj+N9&G@Ev@vw";
        add("enc hello/k x2", () -> q(C.enc("hello", K)) + " | again " + q(C.enc("hello", K)));
        add("enc hello/key2", () -> q(C.enc("hello", "key2")));
        add("enc hello/libkey", () -> q(C.enc("hello", LIBKEY)));
        add("enc hello/hello", () -> q(C.enc("hello", "hello")));
        for (final int n : new int[]{1, 2, 3, 4, 5, 8, 15, 16, 17, 32}) {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < n; i++) sb.append('a');
            final String s = sb.toString();
            add("enc a*" + n + "/k", () -> q(C.enc(s, K)));
        }
        add("enc abcdefghij/k", () -> q(C.enc("abcdefghij", K)));
        add("roundtrip hello/k", () -> {
            String e = C.enc("hello", K);
            return "enc=" + q(e) + " | dec(k)=" + q(C.dec(e, K)) + " | dec(z)=" + q(C.dec(e, "z"));
        });
        add("roundtrip long/key2", () -> {
            String e = C.enc("http://example.com/live/stream.m3u8?x=1", "key2");
            return "enc=" + q(e) + " | dec=" + q(C.dec(e, "key2"));
        });
        add("dec b64(hello)/k", () -> q(C.dec("aGVsbG8=", K)));
        add("dec garbage/k", () -> q(C.dec("hello", K)));
        final String base = "http://example.com/live/stream.m3u8";
        add("wma base x2", () -> q(C.wma(base, "secret", "60", "1700000000")) + " | again " + q(C.wma(base, "secret", "60", "1700000000")));
        add("wma url2", () -> q(C.wma("http://example.com/live/stream2.m3u8", "secret", "60", "1700000000")));
        add("wma secret2", () -> q(C.wma(base, "secret2", "60", "1700000000")));
        add("wma arg3=120", () -> q(C.wma(base, "secret", "120", "1700000000")));
        add("wma arg4=1700000001", () -> q(C.wma(base, "secret", "60", "1700000001")));
        add("wma a,b,c,d", () -> q(C.wma("a", "b", "c", "d")));
        add("wma no-query path", () -> q(C.wma("/live/stream.m3u8", "secret", "60", "1700000000")));
        add("enc empty/k", () -> q(C.enc("", K)));
        add("enc hello/empty", () -> q(C.enc("hello", "")));
        add("dec empty/k", () -> q(C.dec("", K)));
        add("wma empties", () -> q(C.wma("", "", "", "")));
    }

    private synchronized void append(String line) {
        try (FileOutputStream f = new FileOutputStream(logf, true)) {
            f.write((line + "\n").getBytes(StandardCharsets.UTF_8));
            f.getFD().sync();
        } catch (Throwable ignored) { }
    }

    private String readLog() {
        try { return new String(Files.readAllBytes(logf.toPath()), StandardCharsets.UTF_8); }
        catch (Throwable t) { return ""; }
    }

    private void refresh() { runOnUiThread(() -> tv.setText(readLog())); }

    private void runAll() {
        if (running) return;
        running = true;
        new Thread(() -> {
            for (int i = 0; i < probes.size(); i++) {
                if (readLog().contains("#" + i + " START")) continue;
                Probe pr = probes.get(i);
                append("#" + i + " START " + pr.name);
                String r;
                try { r = pr.p.run(); } catch (Throwable t) { r = "EXC " + t; }
                append("#" + i + " RES " + pr.name + " => " + r);
                refresh();
            }
            append("--- DONE (a START without RES = native crash; press Run again to continue) ---");
            refresh();
            running = false;
        }).start();
    }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        logf = new File(getFilesDir(), "probe.log");
        build();
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(24, 48, 24, 24);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        Button run = new Button(this); run.setText("Run");
        Button copy = new Button(this); copy.setText("Copy");
        Button reset = new Button(this); reset.setText("Reset");
        row.addView(run); row.addView(copy); row.addView(reset);
        tv = new TextView(this);
        tv.setTypeface(Typeface.MONOSPACE);
        tv.setTextSize(11);
        tv.setTextIsSelectable(true);
        ScrollView sv = new ScrollView(this);
        sv.addView(tv);
        root.addView(row);
        root.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));
        setContentView(root);
        run.setOnClickListener(v -> runAll());
        copy.setOnClickListener(v -> {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            cm.setPrimaryClip(ClipData.newPlainText("probe", readLog()));
            Toast.makeText(this, "Copied", Toast.LENGTH_SHORT).show();
        });
        reset.setOnClickListener(v -> { logf.delete(); refresh(); });
        refresh();
    }
}
