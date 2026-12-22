package dev.richomeless.ytv32;

import android.app.Activity;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.content.FileProvider;

import dev.google.ytvclib.utils.C;
import dev.richomeless.ytv32.core.Converter;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

/**
 * Simple one-screen converter: pick a YTV Pro package (.apks/.xapk/.apk),
 * convert it to 32-bit on this phone, then save or share the result
 * (e.g. send it to the TV). No internet, no external tools.
 */
public class MainActivity extends Activity {
    private static final int REQ_PICK = 1;
    private static final int REQ_SAVE = 2;

    private TextView logView;
    private Button pickButton;
    private Button convertButton;
    private Button saveButton;
    private Button shareButton;
    private Uri pickedUri;
    private String pickedName;
    private File outputFile;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Reference the pure-Java replacement class so it is always
        // present in this app's dex (the converter transplants it).
        if (C.a == null) {
            throw new IllegalStateException();
        }

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(20);
        root.setPadding(pad, pad, pad, pad);

        TextView title = new TextView(this);
        title.setText("YTV Pro 32-bit Converter\nمحول YTV Pro إلى 32 بت");
        title.setTextSize(22);
        title.setGravity(Gravity.CENTER);
        root.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("اختر ملف YTV Pro الـ64 بت (.apks أو .apk) وحوّله لنسخة "
                + "32 بت تشتغل على التلفزيون وأجهزة 32 بت.\n"
                + "Pick your 64-bit YTV Pro file and convert it to 32-bit "
                + "for Android TV and 32-bit devices.");
        subtitle.setGravity(Gravity.CENTER);
        subtitle.setPadding(0, dp(12), 0, dp(16));
        root.addView(subtitle);

        pickButton = button("اختيار ملف YTV / Pick YTV file");
        pickButton.setOnClickListener(v -> pickFile());
        root.addView(pickButton);

        convertButton = button("تحويل إلى 32 بت / Convert to 32-bit");
        convertButton.setEnabled(false);
        convertButton.setOnClickListener(v -> convert());
        root.addView(convertButton);

        saveButton = button("حفظ الناتج / Save result");
        saveButton.setEnabled(false);
        saveButton.setOnClickListener(v -> saveResult());
        root.addView(saveButton);

        shareButton = button("مشاركة الناتج / Share result");
        shareButton.setEnabled(false);
        shareButton.setOnClickListener(v -> shareResult());
        root.addView(shareButton);

        logView = new TextView(this);
        logView.setTextSize(13);
        logView.setPadding(0, dp(16), 0, 0);
        ScrollView scroll = new ScrollView(this);
        scroll.addView(logView);
        root.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        setContentView(root);
    }

    private Button button(String text) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(10);
        b.setLayoutParams(lp);
        return b;
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density);
    }

    private void log(String msg) {
        runOnUiThread(() -> logView.append(msg + "\n"));
    }

    private void pickFile() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        startActivityForResult(intent, REQ_PICK);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null || data.getData() == null) {
            return;
        }
        if (requestCode == REQ_PICK) {
            pickedUri = data.getData();
            pickedName = queryName(pickedUri);
            log("الملف / File: " + pickedName);
            convertButton.setEnabled(true);
        } else if (requestCode == REQ_SAVE && outputFile != null) {
            new Thread(() -> {
                try (InputStream is = new FileInputStream(outputFile);
                     OutputStream os = getContentResolver()
                             .openOutputStream(data.getData())) {
                    copy(is, os);
                    log("انحفظ / Saved");
                } catch (Exception e) {
                    log("خطأ بالحفظ / Save failed: " + e.getMessage());
                }
            }).start();
        }
    }

    private String queryName(Uri uri) {
        try (Cursor c = getContentResolver().query(uri, null, null, null, null)) {
            if (c != null && c.moveToFirst()) {
                int i = c.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (i >= 0) {
                    return c.getString(i);
                }
            }
        } catch (Exception ignored) {
        }
        return "YTV_PRO.apks";
    }

    private void convert() {
        convertButton.setEnabled(false);
        saveButton.setEnabled(false);
        shareButton.setEnabled(false);
        new Thread(() -> {
            try {
                File work = new File(getCacheDir(), "work");
                work.mkdirs();
                String base = pickedName == null ? "YTV_PRO" : pickedName;
                int dot = base.lastIndexOf('.');
                if (dot > 0) {
                    base = base.substring(0, dot);
                }
                File input = new File(work, pickedName == null ? "input.apks" : pickedName);
                try (InputStream is = getContentResolver().openInputStream(pickedUri);
                     OutputStream os = new FileOutputStream(input)) {
                    copy(is, os);
                }
                outputFile = new File(getCacheDir(), base + "_32bit.apk");
                File ownApk = new File(getApplicationInfo().sourceDir);
                File keystore = new File(getFilesDir(), "converter-signing.p12");
                Converter.convert(input, outputFile, work, ownApk, keystore, this::log);
                runOnUiThread(() -> {
                    saveButton.setEnabled(true);
                    shareButton.setEnabled(true);
                    convertButton.setEnabled(true);
                    Toast.makeText(this, "تم التحويل / Converted",
                            Toast.LENGTH_LONG).show();
                });
            } catch (Exception e) {
                log("فشل التحويل / Conversion failed: " + e);
                runOnUiThread(() -> convertButton.setEnabled(true));
            }
        }).start();
    }

    private void saveResult() {
        if (outputFile == null) {
            return;
        }
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/vnd.android.package-archive");
        intent.putExtra(Intent.EXTRA_TITLE, outputFile.getName());
        startActivityForResult(intent, REQ_SAVE);
    }

    private void shareResult() {
        if (outputFile == null) {
            return;
        }
        Uri uri = FileProvider.getUriForFile(this,
                getPackageName() + ".files", outputFile);
        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType("application/vnd.android.package-archive");
        intent.putExtra(Intent.EXTRA_STREAM, uri);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        startActivity(Intent.createChooser(intent, "YTV Pro 32-bit"));
    }

    private static void copy(InputStream is, OutputStream os) throws Exception {
        byte[] buf = new byte[65536];
        int n;
        while ((n = is.read(buf)) > 0) {
            os.write(buf, 0, n);
        }
    }
}
