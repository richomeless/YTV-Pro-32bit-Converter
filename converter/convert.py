#!/usr/bin/env python3
"""
YTV Pro 64-bit -> 32-bit converter.

Takes a YTV Pro package you supply yourself (.apks / .xapk split bundle, or a
single .apk) and produces a 32-bit (armeabi-v7a) APK that installs on Android
TV boxes and other 32-bit devices, where the original 64-bit-only build
refuses to install.

How it works:
  1. Split bundles are merged into one APK (APKEditor).
  2. The APK is decoded (apktool).
  3. The app's only 64-bit native library (libpk-lib.so, three small
     functions: enc/dec/wma) is replaced with a pure-Java reimplementation
     (C.smali next to this script), so no native code is needed for it.
  4. All 64-bit native libraries are removed; the one remaining standard
     library (AndroidX DataStore counter) is swapped for its official
     32-bit build from Google Maven.
  5. A Leanback (Android TV) launcher entry is added so the app shows up
     on the TV home screen.
  6. The APK is rebuilt, zipaligned and signed with a key generated on
     your machine (kept next to this script, reused for later versions so
     updates install over previous conversions).

Requirements: Python 3.8+ and a JDK (java + keytool on PATH, version 17+).
Everything else (apktool, APKEditor, Android build-tools, the 32-bit
DataStore library) is downloaded automatically into converter/tools/.

Usage:
    python convert.py YTV_PRO.apks
    python convert.py YTV_PRO.apk -o YTV_PRO_32bit.apk
"""

import argparse
import os
import platform
import re
import shutil
import subprocess
import sys
import urllib.request
import zipfile
from pathlib import Path

HERE = Path(__file__).resolve().parent
TOOLS = HERE / "tools"
KEYSTORE = HERE / "converter-signing.keystore"
KEY_ALIAS = "ytv32"
KEY_PASS = "ytv32converter"

APKTOOL_URL = (
    "https://github.com/iBotPeaches/Apktool/releases/download/"
    "v2.11.1/apktool_2.11.1.jar"
)
APKEDITOR_URL = (
    "https://github.com/REAndroid/APKEditor/releases/download/"
    "V1.4.3/APKEditor-1.4.3.jar"
)
DATASTORE_AAR_URL = (
    "https://dl.google.com/dl/android/maven2/androidx/datastore/"
    "datastore-core-android/1.1.7/datastore-core-android-1.1.7.aar"
)

C_SMALI_REL = Path("smali/dev/google/ytvclib/utils/C.smali")
SIXTY_FOUR_BIT_DIRS = ("arm64-v8a", "x86_64")


def log(msg):
    print(f"[*] {msg}", flush=True)


def die(msg):
    print(f"\n[!] {msg}", file=sys.stderr)
    sys.exit(1)


def run(cmd, **kw):
    log(" ".join(str(c) for c in cmd))
    r = subprocess.run([str(c) for c in cmd], **kw)
    if r.returncode != 0:
        die(f"Command failed ({r.returncode}): {' '.join(str(c) for c in cmd)}")
    return r


def download(url, dest):
    if dest.exists() and dest.stat().st_size > 0:
        return dest
    dest.parent.mkdir(parents=True, exist_ok=True)
    log(f"Downloading {url}")
    tmp = dest.with_suffix(dest.suffix + ".part")
    urllib.request.urlretrieve(url, tmp)
    tmp.rename(dest)
    return dest


def build_tools_dir():
    """Download Android build-tools (zipalign + apksigner) for this OS."""
    system = platform.system()
    if system == "Windows":
        os_name, exe = "windows", ".exe"
    elif system == "Darwin":
        os_name, exe = "macosx", ""
    else:
        os_name, exe = "linux", ""
    bt_root = TOOLS / f"build-tools-{os_name}"
    # The zip contains a single version folder, e.g. android-15/
    for cand in sorted(bt_root.glob("android-*")):
        if (cand / f"zipalign{exe}").exists():
            return cand
    url = f"https://dl.google.com/android/repository/build-tools_r35_{os_name}.zip"
    zpath = download(url, TOOLS / f"build-tools_r35_{os_name}.zip")
    log("Extracting build-tools ...")
    with zipfile.ZipFile(zpath) as z:
        z.extractall(bt_root)
    for cand in sorted(bt_root.glob("android-*")):
        if (cand / f"zipalign{exe}").exists():
            for tool in ("zipalign", "apksigner"):
                p = cand / f"{tool}{exe}"
                if p.exists():
                    p.chmod(0o755)
            return cand
    die("Could not find zipalign in the downloaded build-tools.")


def java_bin(name):
    p = shutil.which(name)
    if p:
        return p
    home = os.environ.get("JAVA_HOME")
    if home:
        cand = Path(home) / "bin" / (name + (".exe" if platform.system() == "Windows" else ""))
        if cand.exists():
            return str(cand)
    die(f"'{name}' not found. Install a JDK (17 or newer) and put it on PATH.")


def is_split_bundle(path):
    if path.suffix.lower() in (".apks", ".xapk", ".apkm"):
        return True
    # A single .apk also is a zip; a bundle contains .apk files inside.
    try:
        with zipfile.ZipFile(path) as z:
            names = z.namelist()
        return any(n.lower().endswith(".apk") for n in names) and \
            "AndroidManifest.xml" not in names
    except zipfile.BadZipFile:
        die(f"{path} is not a valid APK / split bundle.")


def patch_manifest(manifest_path):
    text = manifest_path.read_text(encoding="utf-8")
    if "android.software.leanback" not in text:
        text = text.replace(
            "<application",
            '<uses-feature android:name="android.software.leanback" '
            'android:required="false"/>\n    <application',
            1,
        )
    if "LEANBACK_LAUNCHER" not in text:
        # Add the TV launcher category next to the normal LAUNCHER one.
        text, n = re.subn(
            r'(<category android:name="android\.intent\.category\.LAUNCHER"\s*/>)',
            r'\1\n                <category '
            r'android:name="android.intent.category.LEANBACK_LAUNCHER"/>',
            text,
            count=1,
        )
        if n == 0:
            log("Warning: no LAUNCHER category found; TV icon entry not added.")
    manifest_path.write_text(text, encoding="utf-8")


def main():
    ap = argparse.ArgumentParser(
        description="Convert a 64-bit YTV Pro package to a 32-bit APK "
                    "for Android TV / 32-bit devices.")
    ap.add_argument("input", help="YTV Pro .apks/.xapk bundle or single .apk")
    ap.add_argument("-o", "--output", help="Output APK path "
                    "(default: <input>_32bit.apk next to the input)")
    ap.add_argument("--keep-work", action="store_true",
                    help="Keep the temporary work folder for inspection")
    args = ap.parse_args()

    src = Path(args.input).resolve()
    if not src.exists():
        die(f"Input not found: {src}")
    out = Path(args.output).resolve() if args.output else \
        src.with_name(src.stem + "_32bit.apk")

    java = java_bin("java")
    keytool = java_bin("keytool")
    # apksigner is a wrapper script that calls plain `java`; make sure the
    # JDK we found is on PATH for child processes.
    java_dir = str(Path(java).resolve().parent)
    if java_dir not in os.environ.get("PATH", ""):
        os.environ["PATH"] = java_dir + os.pathsep + os.environ.get("PATH", "")
    apktool = download(APKTOOL_URL, TOOLS / "apktool_2.11.1.jar")
    bt = build_tools_dir()
    exe = ".exe" if platform.system() == "Windows" else ""

    work = HERE / "work"
    if work.exists():
        shutil.rmtree(work)
    work.mkdir(parents=True)

    # 1) Merge splits if needed.
    if is_split_bundle(src):
        apkeditor = download(APKEDITOR_URL, TOOLS / "APKEditor-1.4.3.jar")
        merged = work / "merged.apk"
        log("Merging split APKs ...")
        run([java, "-jar", apkeditor, "m", "-i", src, "-o", merged])
        single = merged
    else:
        single = src

    # 2) Decode.
    decoded = work / "decoded"
    log("Decoding APK ...")
    run([java, "-jar", apktool, "d", "-f", "-o", decoded, single])

    # apktool turns assets/audience_network/classes2.dex into a root
    # assets.dex (smali_assets) that was never in the original; drop it so
    # the output matches the original layout (the asset copy stays).
    with zipfile.ZipFile(single) as z:
        original_entries = set(z.namelist())
    smali_assets = decoded / "smali_assets"
    if smali_assets.exists() and "assets.dex" not in original_entries:
        shutil.rmtree(smali_assets)

    # 3) Replace the native-backed class with the pure-Java version.
    target = decoded / C_SMALI_REL
    if not target.exists():
        die("This does not look like a supported YTV Pro build "
            f"(missing {C_SMALI_REL}). The app structure may have changed; "
            "please open an issue with the app version.")
    original = target.read_text(encoding="utf-8", errors="replace")
    if "native" not in original and "enc" not in original:
        log("Warning: target class has no native methods; continuing anyway.")
    shutil.copyfile(HERE / "C.smali", target)
    log("Replaced libpk-lib.so functions (enc/dec/wma) with pure Java.")

    # 4) Drop 64-bit libraries, add the official 32-bit DataStore library.
    lib_dir = decoded / "lib"
    removed = []
    if lib_dir.exists():
        for abi in SIXTY_FOUR_BIT_DIRS:
            d = lib_dir / abi
            if d.exists():
                removed.append(abi)
                shutil.rmtree(d)
    log(f"Removed 64-bit native libraries: {', '.join(removed) or 'none found'}")

    aar = download(DATASTORE_AAR_URL, TOOLS / "datastore-core-android-1.1.7.aar")
    dest_lib = lib_dir / "armeabi-v7a" / "libdatastore_shared_counter.so"
    dest_lib.parent.mkdir(parents=True, exist_ok=True)
    with zipfile.ZipFile(aar) as z:
        data = z.read("jni/armeabi-v7a/libdatastore_shared_counter.so")
    dest_lib.write_bytes(data)
    log("Added 32-bit libdatastore_shared_counter.so (official AndroidX build).")

    # 5) Android TV launcher entry.
    patch_manifest(decoded / "AndroidManifest.xml")
    log("Added Leanback (Android TV) launcher entry.")

    # 6) Rebuild, align, sign.
    unsigned = work / "unsigned.apk"
    log("Rebuilding APK ...")
    run([java, "-jar", apktool, "b", "-o", unsigned, decoded])

    aligned = work / "aligned.apk"
    run([bt / f"zipalign{exe}", "-f", "-p", "4", unsigned, aligned])

    if not KEYSTORE.exists():
        log("Generating signing key (kept for future conversions) ...")
        run([keytool, "-genkeypair", "-keystore", KEYSTORE,
             "-alias", KEY_ALIAS, "-keyalg", "RSA", "-keysize", "2048",
             "-validity", "10950", "-storepass", KEY_PASS,
             "-keypass", KEY_PASS, "-dname", "CN=YTV32 Converter"])

    log("Signing ...")
    run([bt / f"apksigner{exe}", "sign",
         "--ks", KEYSTORE, "--ks-key-alias", KEY_ALIAS,
         "--ks-pass", f"pass:{KEY_PASS}", "--key-pass", f"pass:{KEY_PASS}",
         "--out", out, aligned])

    # 7) Verify: signature valid, no 64-bit libraries left.
    run([bt / f"apksigner{exe}", "verify", out],
        stdout=subprocess.DEVNULL)
    with zipfile.ZipFile(out) as z:
        libs = [n for n in z.namelist() if n.startswith("lib/")]
    bad = [n for n in libs if any(f"/{abi}/" in n for abi in SIXTY_FOUR_BIT_DIRS)]
    if bad:
        die(f"64-bit libraries still present: {bad}")
    log(f"Native libraries in output: {libs or 'none'}")

    if not args.keep_work:
        shutil.rmtree(work, ignore_errors=True)

    print(f"\nDone: {out}")
    print("Install it on your Android TV / 32-bit device. "
          "Note: it is signed with your own converter key, so if the "
          "original app is installed on that device, uninstall it first.")


if __name__ == "__main__":
    main()
