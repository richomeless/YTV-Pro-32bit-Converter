package dev.richomeless.ytv32.core;

import java.io.BufferedOutputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.CRC32;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Pure-Java zipalign: rewrites a zip so the data of every STORED entry
 * starts at an aligned offset (.so files on 4096, everything else on 4),
 * which Android requires for extractNativeLibs=false installs.
 */
final class ZipAlign {
    private ZipAlign() {}

    static void align(File in, File out) throws IOException {
        List<byte[]> central = new ArrayList<>();
        try (ZipFile zip = new ZipFile(in);
             OutputStream os = new BufferedOutputStream(new FileOutputStream(out))) {
            long offset = 0;
            java.util.Enumeration<? extends ZipEntry> en = zip.entries();
            while (en.hasMoreElements()) {
                ZipEntry e = en.nextElement();
                byte[] name = e.getName().getBytes(StandardCharsets.UTF_8);
                byte[] data;
                try (InputStream is = zip.getInputStream(e)) {
                    data = readAll(is);
                }
                int method = e.getMethod();
                // Native libraries must be STORED (extractNativeLibs=false
                // loads them straight from the APK), as must resources.arsc.
                if (e.getName().endsWith(".so")
                        || e.getName().equals("resources.arsc")) {
                    method = ZipEntry.STORED;
                }
                byte[] stored;
                if (method == ZipEntry.DEFLATED) {
                    stored = deflate(data);
                } else {
                    method = ZipEntry.STORED;
                    stored = data;
                }
                CRC32 crc = new CRC32();
                crc.update(data);

                int alignment = 1;
                if (method == ZipEntry.STORED) {
                    alignment = e.getName().endsWith(".so") ? 4096 : 4;
                }
                int headerSize = 30 + name.length;
                int pad = 0;
                if (alignment > 1) {
                    long dataStart = offset + headerSize + 4; // + extra field header
                    pad = (int) ((alignment - (dataStart % alignment)) % alignment);
                }
                int extraLen = alignment > 1 ? 4 + pad : 0;

                ByteArrayOutputStream local = new ByteArrayOutputStream();
                writeInt(local, 0x04034b50);
                writeShort(local, 20);
                writeShort(local, 0x0800); // UTF-8 names
                writeShort(local, method);
                writeShort(local, 0); // time
                writeShort(local, 0x21); // date 1980-01-01
                writeInt(local, (int) crc.getValue());
                writeInt(local, stored.length);
                writeInt(local, data.length);
                writeShort(local, name.length);
                writeShort(local, extraLen);
                local.write(name);
                if (extraLen > 0) {
                    writeShort(local, 0xd935); // zipalign padding extra field id
                    writeShort(local, pad);
                    local.write(new byte[pad]);
                }
                os.write(local.toByteArray());
                os.write(stored);

                ByteArrayOutputStream cen = new ByteArrayOutputStream();
                writeInt(cen, 0x02014b50);
                writeShort(cen, 20);
                writeShort(cen, 20);
                writeShort(cen, 0x0800);
                writeShort(cen, method);
                writeShort(cen, 0);
                writeShort(cen, 0x21);
                writeInt(cen, (int) crc.getValue());
                writeInt(cen, stored.length);
                writeInt(cen, data.length);
                writeShort(cen, name.length);
                writeShort(cen, 0); // extra
                writeShort(cen, 0); // comment
                writeShort(cen, 0); // disk
                writeShort(cen, 0); // internal attrs
                writeInt(cen, 0); // external attrs
                writeInt(cen, (int) offset);
                cen.write(name);
                central.add(cen.toByteArray());

                offset += local.size() + stored.length;
            }
            long centralStart = offset;
            for (byte[] c : central) {
                os.write(c);
                offset += c.length;
            }
            ByteArrayOutputStream end = new ByteArrayOutputStream();
            writeInt(end, 0x06054b50);
            writeShort(end, 0);
            writeShort(end, 0);
            writeShort(end, central.size());
            writeShort(end, central.size());
            writeInt(end, (int) (offset - centralStart));
            writeInt(end, (int) centralStart);
            writeShort(end, 0);
            os.write(end.toByteArray());
        }
    }

    private static byte[] deflate(byte[] data) {
        java.util.zip.Deflater d =
                new java.util.zip.Deflater(java.util.zip.Deflater.DEFAULT_COMPRESSION, true);
        d.setInput(data);
        d.finish();
        ByteArrayOutputStream out = new ByteArrayOutputStream(data.length);
        byte[] buf = new byte[8192];
        while (!d.finished()) {
            int n = d.deflate(buf);
            out.write(buf, 0, n);
        }
        d.end();
        return out.toByteArray();
    }

    static byte[] readAll(InputStream is) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[65536];
        int n;
        while ((n = is.read(buf)) > 0) {
            out.write(buf, 0, n);
        }
        return out.toByteArray();
    }

    private static void writeShort(OutputStream os, int v) throws IOException {
        os.write(v & 0xff);
        os.write((v >> 8) & 0xff);
    }

    private static void writeInt(OutputStream os, int v) throws IOException {
        os.write(v & 0xff);
        os.write((v >> 8) & 0xff);
        os.write((v >> 16) & 0xff);
        os.write((v >> 24) & 0xff);
    }
}
