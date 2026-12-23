# RankPulse Android

تطبيق أندرويد لفتح RankPulse بواجهة أقرب للتطبيقات الأصلية، مع إبقاء محتوى المنصة مستضافاً على موقع RankPulse.

## المزايا

- شاشة بداية بألوان وعلامة النبض الخاصة بالموقع.
- شريط علوي لعلامة RankPulse وحالة الاتصال.
- تنقّل سفلي بين الصفحة الرئيسية، النظرة العامة، المراقبات، السجل، والتنبيهات.
- شاشة Skeleton قصيرة أثناء تحميل الصفحات.
- تنبيه عند انقطاع الإنترنت، مع زر لإعادة المحاولة.
- فتح روابط RankPulse داخل التطبيق، وفتح الروابط الخارجية بمتصفح الجهاز.

## متطلبات المشروع

- Android Studio مع Android SDK 37.
- Gradle Wrapper المرفق بالمشروع، الإصدار 9.6.0.
- الحد الأدنى للنظام: Android 8.0 (API 26).
- معرّف التطبيق: `com.rankpulse.mobile`.

## فتح المشروع وتشغيله

1. افتح مجلد المشروع `RankPulse` في Android Studio.
2. انتظر مزامنة Gradle.
3. شغّل إعداد `app` على محاكي أو جهاز أندرويد.

يحتاج التطبيق إلى اتصال بالإنترنت لعرض محتوى الموقع. الرابط الأساسي هو:

- الصفحة الرئيسية: https://rankpulse-api.whitebush-33c646e4.francecentral.azurecontainerapps.io/
- لوحة التحكم: https://rankpulse-api.whitebush-33c646e4.francecentral.azurecontainerapps.io/dashboard

## بناء نسخة Debug

من PowerShell داخل مجلد المشروع:

```powershell
.\gradlew.bat :app:assembleDebug
```

ينتج ملف التثبيت هنا:

```text
app\build\outputs\apk\debug\app-debug.apk
```

هذه نسخة Debug للتجربة. للنشر أو التسليم كنسخة Release، أنشئ إعداد توقيع Release بمفتاح يملكه صاحب التطبيق، ولا تضف ملف المفتاح أو بياناته إلى Git.

## ملفات أساسية

- `app/src/main/java/com/rankpulse/mobile/MainActivity.kt` — WebView، التنقّل، وحالة الاتصال.
- `app/src/main/res/layout/activity_main.xml` — واجهة التطبيق والـSkeleton.
- `app/src/main/res/menu/bottom_navigation.xml` — وجهات شريط التنقّل السفلي.
- `app/src/main/res/values/themes.xml` — الثيم وشاشة البداية.

## ملاحظة عن المحتوى

التنقّل والهيكل الخارجي أصليان في أندرويد، بينما صفحات RankPulse نفسها تُحمّل من الموقع داخل WebView. عند عدم توفر الإنترنت يعرض التطبيق حالة اتصال من دون محتوى الموقع، ثم يتيح إعادة المحاولة بعد عودة الاتصال.
