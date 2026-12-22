package dev.richomeless.ytv32.core;

import com.android.apksig.ApkSigner;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.KeyStore;
import java.security.PrivateKey;
import java.security.Signature;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.util.Collections;
import java.util.Date;

/**
 * Signs the converted APK (v1 + v2) with a key generated on this device
 * and kept in the app's private storage, so later conversions install
 * over earlier ones. The self-signed X.509 certificate is built with a
 * small hand-written DER encoder, avoiding a BouncyCastle dependency
 * (and its clash with Android's built-in BC provider).
 */
final class Signer {
    private Signer() {}

    private static final String ALIAS = "ytv32";
    private static final char[] PASS = "ytv32converter".toCharArray();

    static void sign(File aligned, File out, File keystoreFile) throws Exception {
        KeyStore ks = loadOrCreate(keystoreFile);
        PrivateKey key = (PrivateKey) ks.getKey(ALIAS, PASS);
        X509Certificate cert = (X509Certificate) ks.getCertificate(ALIAS);
        ApkSigner.SignerConfig config = new ApkSigner.SignerConfig.Builder(
                ALIAS, key, Collections.singletonList(cert)).build();
        new ApkSigner.Builder(Collections.singletonList(config))
                .setInputApk(aligned)
                .setOutputApk(out)
                .setMinSdkVersion(23)
                .setV1SigningEnabled(true)
                .setV2SigningEnabled(true)
                .setV3SigningEnabled(false)
                .setV4SigningEnabled(false)
                .setAlignmentPreserved(true)
                .setLibraryPageAlignmentBytes(4096)
                .build()
                .sign();
    }

    private static KeyStore loadOrCreate(File file) throws Exception {
        KeyStore ks = KeyStore.getInstance("PKCS12");
        if (file.exists() && file.length() > 0) {
            try (InputStream is = new FileInputStream(file)) {
                ks.load(is, PASS);
            }
            if (ks.containsAlias(ALIAS)) {
                return ks;
            }
        }
        KeyPairGenerator gen = KeyPairGenerator.getInstance("RSA");
        gen.initialize(2048);
        KeyPair pair = gen.generateKeyPair();
        X509Certificate cert = selfSigned(pair);
        ks.load(null, PASS);
        ks.setKeyEntry(ALIAS, pair.getPrivate(), PASS,
                new java.security.cert.Certificate[]{cert});
        File parent = file.getParentFile();
        if (parent != null) {
            parent.mkdirs();
        }
        try (OutputStream os = new FileOutputStream(file)) {
            ks.store(os, PASS);
        }
        return ks;
    }

    // ---- minimal X.509 self-signed certificate (DER) ----

    private static X509Certificate selfSigned(KeyPair pair) throws Exception {
        byte[] algId = seq(oid(new int[]{1, 2, 840, 113549, 1, 1, 11}), nul());
        byte[] name = seq(set(seq(oid(new int[]{2, 5, 4, 3}),
                utf8("YTV32 Converter"))));
        long now = System.currentTimeMillis();
        byte[] validity = seq(
                utcTime(new Date(now - 86400000L)),
                utcTime(new Date(now + 30L * 365 * 86400000L)));
        byte[] tbs = seq(
                explicit(0, integer(BigInteger.valueOf(2))), // v3
                integer(BigInteger.valueOf(now)),
                algId,
                name, // issuer
                validity,
                name, // subject
                pair.getPublic().getEncoded()); // SubjectPublicKeyInfo
        Signature sig = Signature.getInstance("SHA256withRSA");
        sig.initSign(pair.getPrivate());
        sig.update(tbs);
        byte[] cert = seq(tbs, algId, bitString(sig.sign()));
        CertificateFactory cf = CertificateFactory.getInstance("X.509");
        return (X509Certificate) cf.generateCertificate(new ByteArrayInputStream(cert));
    }

    private static byte[] tlv(int tag, byte[] content) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write(tag);
        int len = content.length;
        if (len < 128) {
            out.write(len);
        } else {
            int bytes = 0;
            for (int t = len; t > 0; t >>= 8) {
                bytes++;
            }
            out.write(0x80 | bytes);
            for (int i = bytes - 1; i >= 0; i--) {
                out.write((len >> (8 * i)) & 0xff);
            }
        }
        out.write(content);
        return out.toByteArray();
    }

    private static byte[] concat(byte[]... parts) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        for (byte[] p : parts) {
            out.write(p);
        }
        return out.toByteArray();
    }

    private static byte[] seq(byte[]... parts) throws IOException {
        return tlv(0x30, concat(parts));
    }

    private static byte[] set(byte[]... parts) throws IOException {
        return tlv(0x31, concat(parts));
    }

    private static byte[] explicit(int n, byte[] content) throws IOException {
        return tlv(0xa0 + n, content);
    }

    private static byte[] integer(BigInteger v) throws IOException {
        return tlv(0x02, v.toByteArray());
    }

    private static byte[] nul() throws IOException {
        return tlv(0x05, new byte[0]);
    }

    private static byte[] utf8(String s) throws IOException {
        return tlv(0x0c, s.getBytes(StandardCharsets.UTF_8));
    }

    private static byte[] bitString(byte[] data) throws IOException {
        return tlv(0x03, concat(new byte[]{0}, data));
    }

    private static byte[] oid(int[] arcs) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write(arcs[0] * 40 + arcs[1]);
        for (int i = 2; i < arcs.length; i++) {
            int v = arcs[i];
            int[] stack = new int[5];
            int sp = 0;
            stack[sp++] = v & 0x7f;
            v >>= 7;
            while (v > 0) {
                stack[sp++] = 0x80 | (v & 0x7f);
                v >>= 7;
            }
            while (sp > 0) {
                out.write(stack[--sp]);
            }
        }
        return tlv(0x06, out.toByteArray());
    }

    private static byte[] utcTime(Date d) throws IOException {
        java.text.SimpleDateFormat f =
                new java.text.SimpleDateFormat("yyMMddHHmmss'Z'", java.util.Locale.US);
        f.setTimeZone(java.util.TimeZone.getTimeZone("UTC"));
        return tlv(0x17, f.format(d).getBytes(StandardCharsets.US_ASCII));
    }
}
