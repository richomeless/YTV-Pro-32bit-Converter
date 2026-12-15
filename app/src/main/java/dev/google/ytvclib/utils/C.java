package dev.google.ytvclib.utils;

public class C {
    static { System.loadLibrary("pk-lib"); }
    public static native String enc(String a, String b);
    public static native String dec(String a, String b);
    public static native String wma(String a, String b, String c, String d);
}
