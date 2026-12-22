# YTV Pro 32-bit Converter — تشغيل YTV Pro (ياسين) على التلفزيون وأجهزة 32 بت

**حوّل نسخة YTV Pro الـ 64 بت اللي عندك إلى نسخة 32 بت تشتغل على التلفزيون
(Android TV) وعلى أي جهاز 32 بت.**

تطبيق YTV Pro (ياسين تي في) بينزل بنسخة 64 بت فقط (`arm64-v8a`)، فما بيتثبّت
على تلفزيونات وأجهزة أندرويد 32 بت مثل Xiaomi Mi Box وغيرها — بيطلع لك خطأ
إن التطبيق غير متوافق أو ما بيظهر أصلًا. هالأداة بتحل المشكلة: بتعطيها ملف
التطبيق اللي عندك، وبتطلّع لك نسخة 32 بت (`armeabi-v7a`) جاهزة للتثبيت على
التلفزيون، مع أيقونة بتظهر بالشاشة الرئيسية للتلفزيون (Leanback).

> **ملاحظة مهمة:** هالريبو ما فيه ملف التطبيق نفسه، ولا بيوزّعه. الأداة بس،
> وأنت بتجيب نسخة YTV Pro تبعتك بنفسك وبتحوّلها على جهازك.

## طريقتين للتحويل: تطبيق أو أوامر

### 1) تطبيق الجوال (الأسهل)

نزّل تطبيق المحوّل من صفحة
[Releases](https://github.com/richomeless/YTV-Pro-32bit-Converter/releases)،
ثبّته على جوالك الأندرويد، اختر ملف YTV Pro اللي عندك، واضغط تحويل.
بيطلّع لك ملف 32 بت جاهز تحفظه أو تشاركه للتلفزيون. ما بده كمبيوتر
ولا أوامر ولا إنترنت.

### 2) الأوامر على الكمبيوتر

المتطلبات: كمبيوتر عليه Python 3.8+ و JDK 17 أو أحدث (Java). باقي الأدوات
بتنزّل لحالها أول مرة.

```bash
git clone https://github.com/richomeless/YTV-Pro-32bit-Converter.git
cd YTV-Pro-32bit-Converter/converter
python convert.py YTV_PRO.apks
```

- الإدخال: ملف YTV Pro اللي عندك، سواء حزمة مقسّمة (`.apks` / `.xapk`)
  أو ملف `.apk` واحد.
- الإخراج: `YTV_PRO_32bit.apk` جنب الملف الأصلي، جاهز تنقله للتلفزيون
  وتثبّته.
- إذا التطبيق الأصلي مثبّت على نفس الجهاز، احذفه أول، لأن النسخة المحوّلة
  موقّعة بمفتاحك أنت (بينعمل على جهازك وبيضل محفوظ، فالتحديثات الجاية
  بتتثبّت فوق القديمة عادي).

## كيف بتشتغل؟

المشكلة كلها بمكتبة أصلية وحدة صغيرة (`libpk-lib.so`) فيها ثلاث دوال
(`enc` / `dec` / `wma`)، وهي سبب اشتراط 64 بت. الأداة:

1. بتدمج ملفات الحزمة المقسّمة بملف APK واحد.
2. بتستبدل دوال المكتبة الأصلية بتنفيذ Java نقي بيطابق سلوكها، فما عاد
   في حاجة للمكتبة الـ 64 بت أصلًا.
3. بتشيل كل المكتبات الـ 64 بت، وبتحط بدال المكتبة القياسية الوحيدة
   الباقية (AndroidX DataStore) نسختها الـ 32 بت الرسمية.
4. بتضيف مدخل Leanback حتى تظهر أيقونة التطبيق بشاشة التلفزيون الرئيسية.
5. بتعيد البناء والتوقيع بمفتاح بينعمل على جهازك.

اتجرّبت الأداة على YTV Pro 15.0 وطلّعت نسخة 32 بت سليمة التوقيع وبدون أي
مكتبة 64 بت. إذا غيّرت نسخة أجدد بنية التطبيق، افتح Issue برقم النسخة.

---

# YTV Pro 32-bit Converter (English)

**Convert your own 64-bit YTV Pro package into a 32-bit APK that installs
on Android TV and any 32-bit Android device** (Xiaomi Mi Box, older TV
boxes, 32-bit phones/tablets).

YTV Pro ships 64-bit only (`arm64-v8a`), so it refuses to install on
32-bit devices. This tool takes the YTV Pro file you already have
(`.apks` / `.xapk` split bundle or a single `.apk`) and produces a
32-bit (`armeabi-v7a`) APK with a Leanback launcher entry, so it shows
up on the Android TV home screen.

> This repository does **not** contain or distribute the YTV Pro app.
> It only contains the converter; you supply your own copy and convert
> it on your own machine.

## Usage: app or command line

**Phone app (easiest):** download the converter app from
[Releases](https://github.com/richomeless/YTV-Pro-32bit-Converter/releases),
install it on your Android phone, pick your YTV Pro file, tap convert.
No computer, no commands, no internet needed.

**Command line (computer):** requires Python 3.8+ and JDK 17+.
Everything else downloads automatically on first run.

```bash
git clone https://github.com/richomeless/YTV-Pro-32bit-Converter.git
cd YTV-Pro-32bit-Converter/converter
python convert.py YTV_PRO.apks
```

Output: `YTV_PRO_32bit.apk`, signed with a key generated on your machine
(kept for future conversions, so updates install over previous ones).
If the original app is installed on the target device, uninstall it
first, since the converted build has a different signature.

## How it works

The whole 64-bit requirement comes from one small native library
(`libpk-lib.so`, three functions: `enc` / `dec` / `wma`). The converter
merges the split bundle, replaces those functions with a pure-Java
reimplementation, removes all 64-bit native libraries, swaps the one
remaining standard library (AndroidX DataStore) for its official 32-bit
build, adds the Leanback TV launcher entry, then rebuilds and signs.

Tested with YTV Pro 15.0: output verified, no 64-bit libraries left.
If a newer app version changes its structure, open an issue with the
version number.

---

*Keywords: YTV Pro 32 bit, YTV Pro Android TV, Yacine TV on TV box,
ياسين على التلفزيون, تشغيل YTV Pro على جهاز 32 بت, تحويل تطبيق 64 بت إلى 32 بت,
armeabi-v7a, Mi Box.*

*Not affiliated with YTV Pro / Yacine TV. The `app/` folder contains the
Android converter app; `converter/` contains the command-line version.*
