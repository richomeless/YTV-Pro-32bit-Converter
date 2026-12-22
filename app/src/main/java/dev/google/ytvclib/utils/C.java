package dev.google.ytvclib.utils;

import android.util.Base64;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * Pure-Java reimplementation of libpk-lib.so (enc/dec/wma), matching the
 * native behavior verified against the probe log. Keeps the original
 * Kotlin-object shape: singleton instance in field {@code a}.
 */
public final class C {
    public static final C a = new C();

    private static final byte[] CONST = {
        'c', '!', 'x', 'Z', 'j', '+', 'N', '9', '&', 'G', '@', 'E', 'v', '@', 'v', 'w'
    };

    private C() {
    }

    public final String enc(String s, String k) {
        return Base64.encodeToString(crpt(mutf8(s), mutf8(k)), Base64.NO_WRAP);
    }

    public final String dec(String s, String k) {
        byte[] raw;
        try {
            raw = b64DecodeNative(s);
        } catch (IllegalArgumentException e) {
            return s;
        }
        return mutf8Decode(crpt(raw, mutf8(k)));
    }

    public final String wma(String url, String secret, String validminutes, String serverTime) {
        byte[] digest;
        try {
            digest = MessageDigest.getInstance("MD5")
                    .digest(mutf8(secret + url + "WS9WMg" + serverTime + validminutes));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
        String query = "server_time=" + serverTime
                + "&hash_value=" + Base64.encodeToString(digest, Base64.NO_WRAP)
                + "&validminutes=" + validminutes;
        return "?wmsAuthSign=" + Base64.encodeToString(mutf8(query), Base64.NO_WRAP);
    }

    private static byte[] crpt(byte[] data, byte[] key) {
        int cycle = CONST.length + key.length;
        byte[] out = new byte[data.length];
        for (int i = 0; i < data.length; i++) {
            int j = i % cycle;
            byte kb = j < CONST.length ? CONST[j] : key[j - CONST.length];
            out[i] = (byte) (data[i] ^ kb);
        }
        return out;
    }

    /** Mirrors native base64_decode(s, false): groups of 4, both +/ and -_
     *  alphabets, '=' or '.' in position 2/3 ends the group, anything else
     *  invalid (including short final group) throws. */
    private static byte[] b64DecodeNative(String s) {
        int len = s.length();
        if (len == 0) {
            return new byte[0];
        }
        byte[] out = new byte[(len / 4 + 1) * 3];
        int o = 0;
        for (int i = 0; i < len; i += 4) {
            int c0 = val(charAt(s, i));
            int c1 = val(charAt(s, i + 1));
            out[o++] = (byte) ((c0 << 2) | (c1 >> 4));
            char ch2 = charAt(s, i + 2);
            if (ch2 == '=' || ch2 == '.') {
                continue;
            }
            int c2 = val(ch2);
            out[o++] = (byte) (((c1 & 0xf) << 4) | (c2 >> 2));
            char ch3 = charAt(s, i + 3);
            if (ch3 == '=' || ch3 == '.') {
                continue;
            }
            int c3 = val(ch3);
            out[o++] = (byte) (((c2 & 0x3) << 6) | c3);
        }
        byte[] trimmed = new byte[o];
        System.arraycopy(out, 0, trimmed, 0, o);
        return trimmed;
    }

    private static char charAt(String s, int i) {
        return i < s.length() ? s.charAt(i) : '\0';
    }

    private static int val(char c) {
        if (c >= 'A' && c <= 'Z') return c - 'A';
        if (c >= 'a' && c <= 'z') return c - 'a' + 26;
        if (c >= '0' && c <= '9') return c - '0' + 52;
        if (c == '+' || c == '-') return 62;
        if (c == '/' || c == '_') return 63;
        throw new IllegalArgumentException("Input is not valid base64-encoded data.");
    }

    /** Modified UTF-8, as JNI GetStringUTFChars produces. */
    private static byte[] mutf8(String s) {
        int n = s.length();
        int bytes = 0;
        for (int i = 0; i < n; i++) {
            char c = s.charAt(i);
            bytes += (c >= 0x0001 && c <= 0x007f) ? 1 : (c <= 0x07ff ? 2 : 3);
        }
        byte[] out = new byte[bytes];
        int o = 0;
        for (int i = 0; i < n; i++) {
            char c = s.charAt(i);
            if (c >= 0x0001 && c <= 0x007f) {
                out[o++] = (byte) c;
            } else if (c <= 0x07ff) {
                out[o++] = (byte) (0xc0 | (c >> 6));
                out[o++] = (byte) (0x80 | (c & 0x3f));
            } else {
                out[o++] = (byte) (0xe0 | (c >> 12));
                out[o++] = (byte) (0x80 | ((c >> 6) & 0x3f));
                out[o++] = (byte) (0x80 | (c & 0x3f));
            }
        }
        return out;
    }

    /** Modified UTF-8 decode; invalid sequences become U+FFFD. */
    private static String mutf8Decode(byte[] b) {
        StringBuilder sb = new StringBuilder(b.length);
        int i = 0;
        while (i < b.length) {
            int c = b[i] & 0xff;
            if (c < 0x80) {
                sb.append((char) c);
                i += 1;
            } else if ((c & 0xe0) == 0xc0 && i + 1 < b.length && (b[i + 1] & 0xc0) == 0x80) {
                sb.append((char) (((c & 0x1f) << 6) | (b[i + 1] & 0x3f)));
                i += 2;
            } else if ((c & 0xf0) == 0xe0 && i + 2 < b.length
                    && (b[i + 1] & 0xc0) == 0x80 && (b[i + 2] & 0xc0) == 0x80) {
                sb.append((char) (((c & 0x0f) << 12) | ((b[i + 1] & 0x3f) << 6) | (b[i + 2] & 0x3f)));
                i += 3;
            } else {
                sb.append('\ufffd');
                i += 1;
            }
        }
        return sb.toString();
    }
}
