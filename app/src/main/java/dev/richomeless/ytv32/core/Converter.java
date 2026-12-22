package dev.richomeless.ytv32.core;

import com.reandroid.apk.APKLogger;
import com.reandroid.apk.ApkBundle;
import com.reandroid.apk.ApkModule;
import com.reandroid.archive.ByteInputSource;
import com.reandroid.archive.InputSource;
import com.reandroid.arsc.chunk.xml.AndroidManifestBlock;
import com.reandroid.arsc.chunk.xml.ResXmlElement;
import com.reandroid.app.AndroidManifest;

import org.jf.dexlib2.DexFileFactory;
import org.jf.dexlib2.Opcodes;
import org.jf.dexlib2.iface.ClassDef;
import org.jf.dexlib2.iface.DexFile;
import org.jf.dexlib2.writer.io.FileDataStore;
import org.jf.dexlib2.writer.pool.DexPool;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.Iterator;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Converts a 64-bit YTV Pro package (.apks/.xapk split bundle or single
 * .apk) into a 32-bit APK for Android TV / 32-bit devices, entirely
 * on-device. Pure Java (no Android APIs) so the same code is testable
 * on a desktop JVM.
 */
public final class Converter {
    private Converter() {}

    public interface Logger {
        void log(String message);
    }

    private static final String C_CLASS = "Ldev/google/ytvclib/utils/C;";
    private static final int ID_REQUIRED = 0x0101028e; // android:required

    /**
     * @param input        user's YTV Pro .apks/.xapk/.apk
     * @param output       destination 32-bit APK
     * @param workDir      scratch directory (created if needed)
     * @param ownApk       APK/dex container that carries the pure-Java
     *                     dev.google.ytvclib.utils.C class (this app itself)
     * @param keystoreFile signing keystore, created on first use
     */
    public static void convert(File input, File output, File workDir,
                               File ownApk, File keystoreFile,
                               Logger log) throws Exception {
        workDir.mkdirs();
        File merged = new File(workDir, "merged.apk");
        if (isSplitBundle(input)) {
            log.log("دمج الحزم المقسّمة / Merging split APKs…");
            mergeSplits(input, workDir, merged, log);
        } else {
            copy(input, merged);
        }

        ApkModule module = ApkModule.loadApkFile(merged);
        try {
            // 1) Replace the native-backed class in classes.dex.
            log.log("استبدال مكتبة 64 بت بتنفيذ Java / Replacing 64-bit native code…");
            byte[] newDex = patchDex(module, ownApk);
            module.getZipEntryMap().remove("classes.dex");
            module.add(new ByteInputSource(newDex, "classes.dex"));

            // 2) Drop 64-bit libraries, add the official 32-bit one.
            List<String> removed = new ArrayList<>();
            Iterator<InputSource> it = module.getZipEntryMap().iterator();
            List<String> paths = new ArrayList<>();
            while (it.hasNext()) {
                paths.add(it.next().getAlias());
            }
            for (String p : paths) {
                if (p.startsWith("lib/arm64-v8a/") || p.startsWith("lib/x86_64/")
                        || p.startsWith("META-INF/")) {
                    module.getZipEntryMap().remove(p);
                    if (p.startsWith("lib/")) {
                        removed.add(p);
                    }
                }
            }
            log.log("حذف مكتبات 64 بت / Removed: " + removed);
            module.add(new ByteInputSource(DatastoreLib.bytes(),
                    "lib/armeabi-v7a/libdatastore_shared_counter.so"));

            // 3) Leanback (Android TV) launcher entry.
            patchManifest(module);
            log.log("إضافة أيقونة التلفزيون / Added Leanback entry");

            File unsigned = new File(workDir, "unsigned.apk");
            module.writeApk(unsigned);
        } finally {
            module.close();
        }

        File aligned = new File(workDir, "aligned.apk");
        ZipAlign.align(new File(workDir, "unsigned.apk"), aligned);
        log.log("التوقيع / Signing…");
        Signer.sign(aligned, output, keystoreFile);
        log.log("تم / Done: " + output.getName());
    }

    private static boolean isSplitBundle(File input) throws IOException {
        String name = input.getName().toLowerCase(java.util.Locale.US);
        if (name.endsWith(".apks") || name.endsWith(".xapk") || name.endsWith(".apkm")) {
            return true;
        }
        try (ZipFile zip = new ZipFile(input)) {
            boolean hasApk = false;
            boolean hasManifest = false;
            Enumeration<? extends ZipEntry> en = zip.entries();
            while (en.hasMoreElements()) {
                String n = en.nextElement().getName();
                if (n.toLowerCase(java.util.Locale.US).endsWith(".apk")) {
                    hasApk = true;
                }
                if (n.equals("AndroidManifest.xml")) {
                    hasManifest = true;
                }
            }
            return hasApk && !hasManifest;
        }
    }

    private static void mergeSplits(File input, File workDir, File merged,
                                    Logger log) throws IOException {
        File dir = new File(workDir, "splits");
        deleteRecursively(dir);
        dir.mkdirs();
        try (ZipFile zip = new ZipFile(input)) {
            Enumeration<? extends ZipEntry> en = zip.entries();
            while (en.hasMoreElements()) {
                ZipEntry e = en.nextElement();
                String n = e.getName();
                if (!n.toLowerCase(java.util.Locale.US).endsWith(".apk")) {
                    continue;
                }
                File dest = new File(dir, new File(n).getName());
                try (InputStream is = zip.getInputStream(e);
                     OutputStream os = new FileOutputStream(dest)) {
                    copy(is, os);
                }
            }
        }
        ApkBundle bundle = new ApkBundle();
        bundle.setAPKLogger(new APKLogger() {
            @Override public void logMessage(String msg) { log.log(msg); }
            @Override public void logError(String msg, Throwable tr) { log.log(msg); }
            @Override public void logVerbose(String msg) { }
        });
        try {
            bundle.loadApkDirectory(dir);
            if (bundle.countModules() == 0) {
                throw new IOException("No APK files found inside the bundle");
            }
            ApkModule mergedModule = bundle.mergeModules();
            try {
                mergedModule.writeApk(merged);
            } finally {
                mergedModule.close();
            }
        } finally {
            bundle.close();
        }
    }

    private static byte[] patchDex(ApkModule module, File ownApk) throws IOException {
        InputSource dexSource = module.getZipEntryMap().getInputSource("classes.dex");
        if (dexSource == null) {
            throw new IOException("classes.dex not found — unsupported package");
        }
        File tmpDex = File.createTempFile("classes", ".dex");
        File tmpOut = File.createTempFile("classes-new", ".dex");
        try {
            try (InputStream is = dexSource.openStream();
                 OutputStream os = new FileOutputStream(tmpDex)) {
                copy(is, os);
            }
            DexFile original = DexFileFactory.loadDexFile(tmpDex, Opcodes.getDefault());
            ClassDef replacement = findClass(ownApk, C_CLASS);
            if (replacement == null) {
                throw new IOException("Internal error: replacement class missing");
            }
            boolean found = false;
            DexPool pool = new DexPool(Opcodes.getDefault());
            for (ClassDef cls : original.getClasses()) {
                if (C_CLASS.equals(cls.getType())) {
                    pool.internClass(replacement);
                    found = true;
                } else {
                    pool.internClass(cls);
                }
            }
            if (!found) {
                throw new IOException("Unsupported YTV Pro version: "
                        + "dev.google.ytvclib.utils.C not found. "
                        + "هذه النسخة غير مدعومة بعد.");
            }
            pool.writeTo(new FileDataStore(tmpOut));
            try (InputStream is = new FileInputStream(tmpOut)) {
                return ZipAlign.readAll(is);
            }
        } finally {
            tmpDex.delete();
            tmpOut.delete();
        }
    }

    /** Finds a class definition inside an APK (any classes*.dex) or a raw dex. */
    private static ClassDef findClass(File container, String type) throws IOException {
        List<File> dexFiles = new ArrayList<>();
        List<File> temps = new ArrayList<>();
        try {
            if (container.getName().endsWith(".dex")) {
                dexFiles.add(container);
            } else {
                try (ZipFile zip = new ZipFile(container)) {
                    Enumeration<? extends ZipEntry> en = zip.entries();
                    while (en.hasMoreElements()) {
                        ZipEntry e = en.nextElement();
                        String n = e.getName();
                        if (n.matches("classes[0-9]*\\.dex")) {
                            File tmp = File.createTempFile("own", ".dex");
                            temps.add(tmp);
                            try (InputStream is = zip.getInputStream(e);
                                 OutputStream os = new FileOutputStream(tmp)) {
                                copy(is, os);
                            }
                            dexFiles.add(tmp);
                        }
                    }
                }
            }
            for (File dex : dexFiles) {
                DexFile df = DexFileFactory.loadDexFile(dex, Opcodes.getDefault());
                for (ClassDef cls : df.getClasses()) {
                    if (type.equals(cls.getType())) {
                        // Materialize into a standalone pool so the class
                        // stays valid after temp files are deleted: dexlib2
                        // ClassDefs read lazily from the file, so re-load
                        // from a kept copy.
                        File keep = File.createTempFile("c-class", ".dex");
                        keep.deleteOnExit();
                        DexPool pool = new DexPool(Opcodes.getDefault());
                        pool.internClass(cls);
                        pool.writeTo(new FileDataStore(keep));
                        DexFile kept = DexFileFactory.loadDexFile(keep, Opcodes.getDefault());
                        for (ClassDef c : kept.getClasses()) {
                            if (type.equals(c.getType())) {
                                return c;
                            }
                        }
                    }
                }
            }
            return null;
        } finally {
            for (File t : temps) {
                t.delete();
            }
        }
    }

    private static void patchManifest(ApkModule module) {
        AndroidManifestBlock manifest = module.getAndroidManifestBlock();
        ResXmlElement root = manifest.getDocumentElement();

        boolean hasLeanbackFeature = false;
        Iterator<ResXmlElement> features = root.getElements("uses-feature");
        while (features.hasNext()) {
            ResXmlElement f = features.next();
            if ("android.software.leanback".equals(
                    f.searchAttributeByName("name") != null
                            ? f.searchAttributeByName("name").getValueAsString() : null)) {
                hasLeanbackFeature = true;
            }
        }
        if (!hasLeanbackFeature) {
            ResXmlElement feature = root.newElement("uses-feature");
            feature.getOrCreateAndroidAttribute("name", AndroidManifest.ID_name)
                    .setValueAsString("android.software.leanback");
            feature.getOrCreateAndroidAttribute("required", ID_REQUIRED)
                    .setValueAsBoolean(false);
        }

        // Add LEANBACK_LAUNCHER next to every LAUNCHER category.
        List<ResXmlElement> filters = new ArrayList<>();
        Iterator<ResXmlElement> all = root.recursiveElements();
        while (all.hasNext()) {
            ResXmlElement e = all.next();
            if ("intent-filter".equals(e.getName())) {
                filters.add(e);
            }
        }
        for (ResXmlElement filter : filters) {
            boolean launcher = false;
            boolean leanback = false;
            Iterator<ResXmlElement> cats = filter.getElements("category");
            while (cats.hasNext()) {
                ResXmlElement c = cats.next();
                String v = c.searchAttributeByName("name") != null
                        ? c.searchAttributeByName("name").getValueAsString() : null;
                if ("android.intent.category.LAUNCHER".equals(v)) {
                    launcher = true;
                }
                if ("android.intent.category.LEANBACK_LAUNCHER".equals(v)) {
                    leanback = true;
                }
            }
            if (launcher && !leanback) {
                ResXmlElement cat = filter.newElement("category");
                cat.getOrCreateAndroidAttribute("name", AndroidManifest.ID_name)
                        .setValueAsString("android.intent.category.LEANBACK_LAUNCHER");
            }
        }
        module.refreshManifest();
    }

    private static void copy(File a, File b) throws IOException {
        try (InputStream is = new FileInputStream(a);
             OutputStream os = new FileOutputStream(b)) {
            copy(is, os);
        }
    }

    private static void copy(InputStream is, OutputStream os) throws IOException {
        byte[] buf = new byte[65536];
        int n;
        while ((n = is.read(buf)) > 0) {
            os.write(buf, 0, n);
        }
    }

    private static void deleteRecursively(File f) {
        if (f.isDirectory()) {
            File[] kids = f.listFiles();
            if (kids != null) {
                for (File k : kids) {
                    deleteRecursively(k);
                }
            }
        }
        f.delete();
    }
}
